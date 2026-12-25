package com.zoewave.probase.zoebrew.data.repository

import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewOfflinePreviewProvider
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import com.zoewave.probase.zoebrew.data.cdn.ZoeBrewBundleVerifier
import com.zoewave.probase.zoebrew.data.cdn.ZoeBrewCdnApi
import com.zoewave.probase.zoebrew.data.cdn.ZoeBrewCdnVerificationException
import com.zoewave.probase.zoebrew.data.cdn.ZoeBrewSecurityConstants
import com.zoewave.probase.zoebrew.data.di.ZoeBrewJson
import com.zoewave.probase.zoebrew.data.monitor.ConnectivityMonitor
import com.zoewave.probase.zoebrew.db.AcademyLessonEntity
import com.zoewave.probase.zoebrew.db.AcademyProgressEntity
import com.zoewave.probase.zoebrew.db.CartItemEntity
import com.zoewave.probase.zoebrew.db.LocationEntity
import com.zoewave.probase.zoebrew.db.OrderEntity
import com.zoewave.probase.zoebrew.db.PointsTransactionEntity
import com.zoewave.probase.zoebrew.db.ProductEntity
import com.zoewave.probase.zoebrew.db.RewardCatalogueEntity
import com.zoewave.probase.zoebrew.db.RewardOfferEntity
import com.zoewave.probase.zoebrew.db.ZoeBrewDao
import com.zoewave.probase.zoebrew.model.AcademyLesson
import com.zoewave.probase.zoebrew.model.AppAvailabilityMode
import com.zoewave.probase.zoebrew.model.CatalogOrigin
import com.zoewave.probase.zoebrew.model.Product
import com.zoewave.probase.zoebrew.model.RewardCatalogueItem
import com.zoewave.probase.zoebrew.model.RewardOffer
import com.zoewave.probase.zoebrew.model.ZoeBrewCatalogBundle
import com.zoewave.probase.zoebrew.model.ZoeBrewLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ZoeBrewCdnSyncOutcome {
    data class SyncedFromCdn(val catalogVersion: Int, val endpoint: String) : ZoeBrewCdnSyncOutcome
    data class UpToDate(val catalogVersion: Int) : ZoeBrewCdnSyncOutcome
    data class CachedFallback(val catalogVersion: Int, val reason: String) : ZoeBrewCdnSyncOutcome
}

/**
 * Coordinates local Room 3 catalog caching with KoColor-style Cloudflare Pages `.kpkg` CDN sync:
 * - Instant bootstrap from [ZoeBrewSeedCatalog] so first launch & offline browsing work immediately.
 * - Multi-endpoint Cloudflare CDN failover (`zoebrew-catalog-cdn.pages.dev` -> `cdn.zoebrew.com`)
 *   with strict Ed25519 + SHA-256 + bounded Zstd verification before updating Room.
 */
@Singleton
class ZoeBrewCatalogSyncRepository(
    private val dao: ZoeBrewDao,
    private val preferencesRepository: ZoeBrewPreferencesRepository,
    private val cdnApi: ZoeBrewCdnApi,
    private val bundleVerifier: ZoeBrewBundleVerifier,
    private val monitor: DataCorruptionMonitor,
    private val connectivityMonitor: ConnectivityMonitor,
    private val json: Json,
    private val cdnEndpoints: List<String> = ZoeBrewSecurityConstants.CDN_ENDPOINTS,
    private val allowLoopbackHttpForTests: Boolean = false,
    private val demoFixturesEnabled: Boolean = false,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    @Inject
    constructor(
        dao: ZoeBrewDao,
        preferencesRepository: ZoeBrewPreferencesRepository,
        cdnApi: ZoeBrewCdnApi,
        bundleVerifier: ZoeBrewBundleVerifier,
        monitor: DataCorruptionMonitor,
        connectivityMonitor: ConnectivityMonitor,
        @ZoeBrewJson json: Json,
        @javax.inject.Named("demoFixturesEnabled") demoFixturesEnabled: Boolean
    ) : this(
        dao = dao,
        preferencesRepository = preferencesRepository,
        cdnApi = cdnApi,
        bundleVerifier = bundleVerifier,
        monitor = monitor,
        connectivityMonitor = connectivityMonitor,
        json = json,
        cdnEndpoints = ZoeBrewSecurityConstants.CDN_ENDPOINTS,
        demoFixturesEnabled = demoFixturesEnabled
    )

    private val syncMutex = Mutex()

    val isOnlineFlow: Flow<Boolean> = connectivityMonitor.isOnlineFlow

    val unreadableDataFlow: Flow<Set<StoredData>> = monitor.unreadableDataFlow

    val availabilityModeFlow: Flow<AppAvailabilityMode> = combine(
        connectivityMonitor.isOnlineFlow,
        preferencesRepository.catalogOriginFlow
    ) { isOnline, origin ->
        when {
            origin == CatalogOrigin.NONE -> AppAvailabilityMode.OFFLINE_FIRST_BOOT
            isOnline -> AppAvailabilityMode.ONLINE_LIVE
            else -> AppAvailabilityMode.OFFLINE_CACHED
        }
    }
    private val _lastCdnSyncStatusFlow = kotlinx.coroutines.flow.MutableStateFlow<ZoeBrewCdnSyncOutcome?>(null)
    val lastCdnSyncStatusFlow: kotlinx.coroutines.flow.StateFlow<ZoeBrewCdnSyncOutcome?> = _lastCdnSyncStatusFlow

    val rawLocationsFlow: Flow<List<ZoeBrewLocation>> = dao.observeLocations().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<ZoeBrewLocation>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e, StoredData.CATALOG); null } }
    }

    val locationsFlow: Flow<List<ZoeBrewLocation>> = combine(rawLocationsFlow, availabilityModeFlow) { locations, mode ->
        if (mode == AppAvailabilityMode.OFFLINE_FIRST_BOOT && locations.isEmpty()) {
            ZoeBrewOfflinePreviewProvider.previewLocations
        } else {
            locations
        }
    }

    val rawProductsFlow: Flow<List<Product>> = dao.observeProducts().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<Product>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e, StoredData.CATALOG); null } }
    }

    val productsFlow: Flow<List<Product>> = combine(rawProductsFlow, availabilityModeFlow) { products, mode ->
        if (mode == AppAvailabilityMode.OFFLINE_FIRST_BOOT && products.isEmpty()) {
            ZoeBrewOfflinePreviewProvider.previewProducts
        } else {
            products
        }
    }

    val rewardOffersFlow: Flow<List<RewardOffer>> = dao.observeRewardOffers().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<RewardOffer>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e, StoredData.CATALOG); null } }
    }

    val rewardCatalogueFlow: Flow<List<RewardCatalogueItem>> = dao.observeRewardCatalogue().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<RewardCatalogueItem>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e, StoredData.CATALOG); null } }
    }

    val academyLessonsFlow: Flow<List<AcademyLesson>> = dao.observeAcademyLessons().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<AcademyLesson>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e, StoredData.CATALOG); null } }
    }

    suspend fun ensureSeeded(): Unit = withContext(ioDispatcher) {
        syncMutex.withLock {
            seedLockedIfEmpty()
        }
    }

    suspend fun syncCatalogFromCdn(force: Boolean = false): ZoeBrewCdnSyncOutcome = withContext(ioDispatcher) {
        syncMutex.withLock {
            seedLockedIfEmpty()
            val localVersion = preferencesRepository.syncedCatalogVersionFlow.first()
            var lastFailureReason = "No CDN endpoints configured"

            for (rawBase in cdnEndpoints) {
                val baseUrl = if (rawBase.endsWith("/")) rawBase else "$rawBase/"
                try {
                    val manifestUrl = validateCdnUrl("${baseUrl}manifest.json")
                    var manifestJson: String? = null
                    var retryCount = 0
                    while (retryCount < 3) {
                        try {
                            manifestJson = cdnApi.getManifestRaw(manifestUrl).use { it.string() }
                            break
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            retryCount++
                            if (retryCount >= 3) throw e
                            kotlinx.coroutines.delay((1000L * (1 shl retryCount)))
                        }
                    }
                    if (manifestJson == null) throw Exception("Failed to fetch manifest")
                    val verifiedManifest = bundleVerifier.verifyAndDecodeManifest(manifestJson)

                    val catalogPack = verifiedManifest.data.packs.firstOrNull()
                        ?: throw ZoeBrewCdnVerificationException("CDN manifest contains no catalog packs")

                    if (!force && catalogPack.version <= localVersion) {
                        preferencesRepository.recordCdnSyncResult(
                            version = localVersion,
                            statusSummary = "Verified CDN Up-to-Date · v$localVersion (${verifiedManifest.data.keyId})"
                        )
                        val outcome = ZoeBrewCdnSyncOutcome.UpToDate(localVersion)
                    _lastCdnSyncStatusFlow.value = outcome
                    return@withLock outcome
                    }

                    val packUrl = resolvePackUrl(baseUrl, catalogPack.endpoint)
                    val compressedBytes = downloadBoundedPackageBytes(packUrl)
                    val verifiedBundle = bundleVerifier.verifyAndDecodePackage(
                        packInfo = catalogPack,
                        keyId = verifiedManifest.data.keyId,
                        compressedBytes = compressedBytes
                    )

                    persistBundleLocked(verifiedBundle)
                    preferencesRepository.setCatalogOrigin(CatalogOrigin.VERIFIED_CDN)
                    preferencesRepository.recordCdnSyncResult(
                        version = verifiedBundle.catalogVersion,
                        statusSummary = "Synced Verified .kpkg v${verifiedBundle.catalogVersion} from CDN"
                    )
                    val outcome = ZoeBrewCdnSyncOutcome.SyncedFromCdn(
                        catalogVersion = verifiedBundle.catalogVersion,
                        endpoint = baseUrl
                    )
                    _lastCdnSyncStatusFlow.value = outcome
                    return@withLock outcome
                } catch (e: CancellationException) {
                    throw e
                } catch (e: ZoeBrewCdnVerificationException) {
                    // Cryptographic tampering fails hard onto local verified cache and records reason
                    lastFailureReason = "Crypto gate rejected payload: ${e.message}"
                } catch (e: Exception) {
                    lastFailureReason = e.message ?: "Network unreachable"
                }
            }

            if (StoredData.CATALOG in monitor.unreadableDataFlow.value &&
                preferencesRepository.catalogOriginFlow.first() == CatalogOrigin.ALPHA_LOCAL_SEED
            ) {
                persistSeedLocked()
            }
            preferencesRepository.recordCdnSyncResult(
                version = localVersion,
                statusSummary = "Offline Cached Catalog v$localVersion ($lastFailureReason)"
            )
            val outcome = ZoeBrewCdnSyncOutcome.CachedFallback(
                catalogVersion = localVersion,
                reason = lastFailureReason
            )
            _lastCdnSyncStatusFlow.value = outcome
            outcome
        }
    }

    private suspend fun seedLockedIfEmpty() {
        if (dao.getProductCount() == 0) {
            persistSeedLocked()

            if (demoFixturesEnabled) {
                val now = System.currentTimeMillis()
                ZoeBrewSeedCatalog.initialSeedCartItems().forEachIndexed { index, item ->
                    dao.upsertCartItem(
                        CartItemEntity(
                            cartItemId = item.cartItemId,
                            addedAtEpochMs = now + index,
                            payloadJson = json.encodeToString(item)
                        )
                    )
                }
                ZoeBrewSeedCatalog.initialSeedOrders(now).forEach { order ->
                    dao.upsertOrder(
                        OrderEntity(
                            orderId = order.orderId,
                            idempotencyKey = order.idempotencyKey,
                            createdAtEpochMs = order.createdAtEpochMs,
                            statusName = order.orderStatus.name,
                            payloadJson = json.encodeToString(order)
                        )
                    )
                }
                if (dao.getPointsTransactionCount() == 0) {
                    dao.insertPointsTransactions(
                        ZoeBrewSeedCatalog.initialPointsLedger(now).map { tx ->
                            PointsTransactionEntity(
                                transactionId = tx.transactionId,
                                epochMs = tx.epochMs,
                                payloadJson = json.encodeToString(tx)
                            )
                        }
                    )
                }
                if (dao.getAcademyProgressCount() == 0) {
                    dao.upsertAcademyProgressList(
                        listOf("acad_ceremonial_matcha", "acad_espresso_oat", "acad_zero_proof_balance").map { id ->
                            AcademyProgressEntity(
                                lessonId = id,
                                isCompleted = true,
                                isBookmarked = id == "acad_ceremonial_matcha",
                                updatedAtEpochMs = now
                            )
                        }
                    )
                }
            }
        } else if (preferencesRepository.catalogOriginFlow.first() != CatalogOrigin.VERIFIED_CDN) {
            // Installs that predate origin tracking already hold a catalog, which can only be the seed.
            if (preferencesRepository.seedRevisionFlow.first() < ZoeBrewSeedCatalog.REVISION) {
                persistSeedLocked()
            } else {
                preferencesRepository.setCatalogOrigin(CatalogOrigin.ALPHA_LOCAL_SEED)
            }
        }
    }

    private suspend fun persistSeedLocked() {
        persistBundleLocked(ZoeBrewSeedCatalog.buildDefaultBundle())
        preferencesRepository.setCatalogOrigin(CatalogOrigin.ALPHA_LOCAL_SEED)
        preferencesRepository.setSeedRevision(ZoeBrewSeedCatalog.REVISION)
    }

    private suspend fun persistBundleLocked(bundle: ZoeBrewCatalogBundle) {
        val locationEntities = bundle.locations.mapIndexed { idx, loc ->
            LocationEntity(
                locationId = loc.locationId,
                sortIndex = idx,
                payloadJson = json.encodeToString(loc)
            )
        }
        val productEntities = bundle.products.mapIndexed { idx, prod ->
            ProductEntity(
                productId = prod.productId,
                categoryId = prod.categoryId.id,
                sortIndex = idx,
                payloadJson = json.encodeToString(prod)
            )
        }
        val offerEntities = bundle.rewardOffers.mapIndexed { idx, offer ->
            RewardOfferEntity(
                offerId = offer.offerId,
                sortIndex = idx,
                payloadJson = json.encodeToString(offer)
            )
        }
        val rewardEntities = bundle.rewardCatalogue.map { reward ->
            RewardCatalogueEntity(
                rewardId = reward.rewardId,
                pointsCost = reward.pointsCost,
                payloadJson = json.encodeToString(reward)
            )
        }
        val lessonEntities = bundle.academyLessons.mapIndexed { idx, lesson ->
            AcademyLessonEntity(
                lessonId = lesson.lessonId,
                sortIndex = idx,
                payloadJson = json.encodeToString(lesson)
            )
        }
        dao.replaceCatalog(
            locations = locationEntities,
            products = productEntities,
            offers = offerEntities,
            rewards = rewardEntities,
            lessons = lessonEntities
        )
        monitor.markRepaired(StoredData.CATALOG)
    }

    private fun resolvePackUrl(baseUrl: String, endpoint: String): String {
        val candidate = if (endpoint.startsWith("https://") || endpoint.startsWith("http://")) {
            endpoint
        } else {
            baseUrl + endpoint.removePrefix("/")
        }
        return validateCdnUrl(candidate)
    }

    private fun validateCdnUrl(rawUrl: String): String {
        val parsed = rawUrl.toHttpUrlOrNull()
            ?: throw ZoeBrewCdnVerificationException("Malformed CDN URL: $rawUrl")
        val isLoopbackTest = allowLoopbackHttpForTests &&
            (parsed.host == "localhost" || parsed.host == "127.0.0.1")
        if (!parsed.isHttps && !isLoopbackTest) {
            throw ZoeBrewCdnVerificationException("Insecure non-HTTPS CDN URL rejected: $rawUrl")
        }
        if (!isLoopbackTest && parsed.host !in ZoeBrewSecurityConstants.TRUSTED_CDN_HOSTS) {
            throw ZoeBrewCdnVerificationException("Untrusted CDN host rejected: ${parsed.host}")
        }
        return parsed.toString()
    }

    private suspend fun downloadBoundedPackageBytes(url: String): ByteArray {
        val maxBytes = ZoeBrewSecurityConstants.MAX_COMPRESSED_PACKAGE_BYTES
        return cdnApi.downloadPackageBinary(url).use { body ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0L
            body.byteStream().use { input ->
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) {
                        throw ZoeBrewCdnVerificationException(
                            "Downloaded .kpkg stream exceeded max cap of $maxBytes bytes"
                        )
                    }
                    out.write(buf, 0, read)
                }
            }
            out.toByteArray()
        }
    }
}
