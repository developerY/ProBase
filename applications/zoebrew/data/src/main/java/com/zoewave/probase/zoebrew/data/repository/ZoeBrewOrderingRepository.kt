package com.zoewave.probase.zoebrew.data.repository

import com.zoewave.probase.core.util.HashUtils
import com.zoewave.probase.zoebrew.data.di.ZoeBrewJson
import com.zoewave.probase.zoebrew.data.domain.CustomizationCalculator
import com.zoewave.probase.zoebrew.db.AcademyProgressEntity
import com.zoewave.probase.zoebrew.db.CartItemEntity
import com.zoewave.probase.zoebrew.db.FavoriteDrinkEntity
import com.zoewave.probase.zoebrew.db.OrderEntity
import com.zoewave.probase.zoebrew.db.PointsTransactionEntity
import com.zoewave.probase.zoebrew.db.SupportCaseEntity
import com.zoewave.probase.zoebrew.db.ZoeBrewDao
import com.zoewave.probase.zoebrew.model.CartItem
import com.zoewave.probase.zoebrew.model.CartQuote
import com.zoewave.probase.zoebrew.model.FavoriteDrinkPreset
import com.zoewave.probase.zoebrew.model.Order
import com.zoewave.probase.zoebrew.model.OrderStatus
import com.zoewave.probase.zoebrew.model.OrderTimelineStep
import com.zoewave.probase.zoebrew.model.PointsTransaction
import com.zoewave.probase.zoebrew.model.Product
import com.zoewave.probase.zoebrew.model.ReorderValidationResult
import com.zoewave.probase.zoebrew.model.RewardCatalogueItem
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.model.SupportCase
import com.zoewave.probase.zoebrew.model.SupportIssueType
import com.zoewave.probase.zoebrew.model.ZoeBrewLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong

sealed interface PlaceOrderResult {
    data class Confirmed(val order: Order, val wasDeduplicated: Boolean = false) : PlaceOrderResult
    data class ValidationFailed(val reason: String) : PlaceOrderResult
}

@Singleton
class ZoeBrewOrderingRepository @Inject constructor(
    private val dao: ZoeBrewDao,
    private val catalogRepository: ZoeBrewCatalogSyncRepository,
    private val preferencesRepository: ZoeBrewPreferencesRepository,
    @ZoeBrewJson private val json: Json,
    private val monitor: DataCorruptionMonitor
) {
    private val checkoutMutex = Mutex()

    companion object {
         // Matches $10.20 taxable -> $0.96 estimated tax
    }

    val cartItemsFlow: Flow<List<CartItem>> = dao.observeCartItems().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<CartItem>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e); null } }
    }

    val ordersFlow: Flow<List<Order>> = dao.observeOrders().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<Order>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e); null } }
    }

    val pointsTransactionsFlow: Flow<List<PointsTransaction>> = dao.observePointsTransactions().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<PointsTransaction>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e); null } }
    }

    val favoritesFlow: Flow<List<FavoriteDrinkPreset>> = dao.observeFavorites().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<FavoriteDrinkPreset>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e); null } }
    }

    val completedAcademyLessonIdsFlow: Flow<Set<String>> = dao.observeAcademyProgress().map { rows ->
        rows.filter { it.isCompleted }.map { it.lessonId }.toSet()
    }

    val bookmarkedAcademyLessonIdsFlow: Flow<Set<String>> = dao.observeAcademyProgress().map { rows ->
        rows.filter { it.isBookmarked }.map { it.lessonId }.toSet()
    }

    val supportCasesFlow: Flow<List<SupportCase>> = dao.observeSupportCases().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<SupportCase>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e); null } }
    }

    suspend fun selectLocationAndMode(location: ZoeBrewLocation, serviceMode: ServiceMode, tableToken: String? = null) {
        preferencesRepository.selectLocationAndMode(location.locationId, serviceMode, tableToken)
    }

    val selectedLocationFlow: Flow<ZoeBrewLocation?> = combine(
        catalogRepository.locationsFlow,
        preferencesRepository.selectedLocationIdFlow
    ) { locations, selectedId ->
        locations.firstOrNull { it.locationId == selectedId } ?: locations.firstOrNull()
    }

    val cartQuoteFlow: Flow<CartQuote> = combine(
        cartItemsFlow,
        selectedLocationFlow,
        preferencesRepository.selectedServiceModeFlow,
        preferencesRepository.rewardsAccountFlow,
        combine(
            preferencesRepository.appliedRewardIdFlow,
            catalogRepository.rewardCatalogueFlow,
            catalogRepository.productsFlow
        ) { rewardId, rewards, products -> Triple(rewardId, rewards, products) }
    ) { items, location, mode, rewardsAccount, (appliedRewardId, rewardCatalogue, products) ->
        val resolvedLocation = location
        val resolvedMode = if (resolvedLocation != null && mode in resolvedLocation.supportedServiceModes) {
            mode
        } else {
            resolvedLocation?.primaryFormat ?: mode
        }

        val productById = products.associateBy { it.productId }
        val unavailableReasons = LinkedHashMap<String, String>()
        items.forEach { cartItem ->
            val prod = productById[cartItem.productId]
            when {
                prod == null -> unavailableReasons[cartItem.cartItemId] = "No longer offered on current menu."
                prod.isSoldOut -> unavailableReasons[cartItem.cartItemId] = "${prod.name} is temporarily sold out."
                resolvedMode !in prod.supportedServiceModes ->
                    unavailableReasons[cartItem.cartItemId] = "Unavailable for ${resolvedMode.displayLabel}."
                resolvedLocation != null && !resolvedLocation.supportsEquipment(prod.requiredEquipment) ->
                    unavailableReasons[cartItem.cartItemId] =
                        resolvedLocation.stationInterruptionNotice ?: "Production station temporarily paused."
            }
        }

        val subtotal = items.sumOf { it.lineTotalCents }
        val matchedReward: RewardCatalogueItem? = appliedRewardId?.let { id ->
            rewardCatalogue.firstOrNull { it.rewardId == id && rewardsAccount.pointsBalance >= it.pointsCost }
        }
        val discount = if (subtotal > 0L && matchedReward != null) {
            matchedReward.discountCents.coerceAtMost(subtotal)
        } else {
            0L
        }
        val taxable = (subtotal - discount).coerceAtLeast(0L)
        val estimatedTax = (taxable * (resolvedLocation?.taxRate ?: 0.094118)).roundToLong()
        val total = taxable + estimatedTax

        CartQuote(
            locationId = resolvedLocation?.locationId ?: "loc_marina_dt",
            locationName = resolvedLocation?.displayName ?: "Marina District Kiosk",
            serviceMode = resolvedMode,
            items = items,
            subtotalCents = subtotal,
            rewardDiscountCents = discount,
            redeemedPoints = if (discount > 0L) (matchedReward?.pointsCost ?: 0) else 0,
            appliedRewardTitle = if (discount > 0L) matchedReward?.title else null,
            estimatedTaxCents = estimatedTax,
            totalCents = total,
            unavailableItemReasons = unavailableReasons
        )
    }

    suspend fun addOrUpdateCustomizedProduct(
        product: Product,
        selectedOptionsByGroup: Map<String, List<String>>,
        quantity: Int = 1,
        editingCartItemId: String? = null
    ): Result<CartItem> {
        val evaluated = CustomizationCalculator.evaluate(product, selectedOptionsByGroup)
        if (!evaluated.isValid) {
            return Result.failure(IllegalArgumentException(evaluated.groupErrors.values.firstOrNull() ?: "Invalid customization"))
        }
        val itemId = editingCartItemId ?: "cart_${UUID.randomUUID().toString().take(8)}"
        val cartItem = CartItem(
            cartItemId = itemId,
            productId = product.productId,
            productName = product.name,
            imageUrl = product.imageUrl,
            blurHash = product.blurHash,
            artworkPaletteKey = product.artworkPaletteKey,
            quantity = quantity.coerceAtLeast(1),
            selectedOptionsByGroup = evaluated.selectedOptionsByGroup,
            customizationSummary = evaluated.summaryText,
            unitPriceCents = evaluated.unitPriceCents,
            estimatedCalories = evaluated.estimatedCalories,
            estimatedCaffeineMg = evaluated.estimatedCaffeineMg,
            allergenSummary = evaluated.allergens,
            recipeReference = "${product.recipeId}@v${product.recipeVersion}"
        )
        dao.upsertCartItem(
            CartItemEntity(
                cartItemId = cartItem.cartItemId,
                addedAtEpochMs = System.currentTimeMillis(),
                payloadJson = json.encodeToString(cartItem)
            )
        )
        return Result.success(cartItem)
    }

    suspend fun updateCartItemQuantity(cartItemId: String, delta: Int) {
        val existing = dao.getCartItemsSnapshot()
            .firstOrNull { it.cartItemId == cartItemId }
            ?: return
        val decoded = try {
            json.decodeFromString<CartItem>(existing.payloadJson)
        } catch (e: Exception) {
            monitor.reportCorruption(e)
            return
        }
        val newQty = decoded.quantity + delta
        if (newQty <= 0) {
            dao.deleteCartItem(cartItemId)
        } else {
            val updated = decoded.copy(quantity = newQty)
            dao.upsertCartItem(existing.copy(payloadJson = json.encodeToString(updated)))
        }
    }

    /**
     * Idempotent order submission (Specification §5.5, §13.1–13.3, §15.1, §15.4).
     * Revalidates location capabilities, product stock, table token (when table delivery is chosen),
     * deduplicates repeated `idempotencyKey` submissions, and creates an opaque rotating QR token.
     */
    suspend fun placeOrder(idempotencyKey: String): PlaceOrderResult = checkoutMutex.withLock {
        require(idempotencyKey.isNotBlank()) { "idempotencyKey must not be blank" }

        // 1. Idempotency check: repeated taps or network retries return the original confirmed order
        dao.getOrderByIdempotencyKey(idempotencyKey)?.let { existingRow ->
            val existingOrder = json.decodeFromString<Order>(existingRow.payloadJson)
            return@withLock PlaceOrderResult.Confirmed(order = existingOrder, wasDeduplicated = true)
        }

        val quote = cartQuoteFlow.first()
        if (quote.items.isEmpty()) {
            return@withLock PlaceOrderResult.ValidationFailed("Your cart is empty.")
        }
        if (quote.unavailableItemReasons.isNotEmpty()) {
            val firstReason = quote.unavailableItemReasons.values.first()
            return@withLock PlaceOrderResult.ValidationFailed(firstReason)
        }

        val location = selectedLocationFlow.first()
            ?: return@withLock PlaceOrderResult.ValidationFailed("Please select an active ZoeBrew location.")

        if (quote.serviceMode !in location.supportedServiceModes) {
            return@withLock PlaceOrderResult.ValidationFailed(
                "${location.displayName} does not support ${quote.serviceMode.displayLabel}."
            )
        }

        val tableToken = preferencesRepository.activeTableTokenFlow.first()
        if (quote.serviceMode == ServiceMode.CAFE_TABLE_DELIVERY) {
            if (tableToken == null || tableToken !in location.validTableTokens) {
                return@withLock PlaceOrderResult.ValidationFailed(
                    "Scan a valid table QR token at ${location.displayName} before placing a Table Delivery order."
                )
            }
        }

        val paymentMethod = preferencesRepository.selectedPaymentMethodFlow.first()
        val session = preferencesRepository.customerSessionFlow.first()
        val nowMs = System.currentTimeMillis()
        val pickupCode = java.security.SecureRandom().nextInt(9000).plus(1000).toString()
        val orderNumber = "ZB-" + java.util.UUID.randomUUID().toString().take(8).uppercase()
        val opaqueQrToken = "ZB-PKP-" + HashUtils.calculateSha256("$idempotencyKey:$nowMs")
            .take(12)
            .uppercase()

        val initialConfirmedStatus = when (quote.serviceMode) {
            ServiceMode.DRIVE_THROUGH -> OrderStatus.READY_FOR_ARRIVAL
            else -> OrderStatus.CONFIRMED
        }

        val pickupPoint = when (quote.serviceMode) {
            ServiceMode.DRIVE_THROUGH -> "Pickup Window 1"
            ServiceMode.WALK_UP_KIOSK -> "Secure Locker Bay 2"
            ServiceMode.CAFE_COUNTER_PICKUP -> "Copper Hand-Off Counter"
            ServiceMode.CAFE_DINE_IN -> "Dine-In Ceramic Bar"
            ServiceMode.CAFE_TABLE_DELIVERY -> "Table ${tableToken?.removePrefix("ZB-TABLE-") ?: "04"}"
        }

        val pointsEarned = if (session.isGuest) 0 else com.zoewave.probase.zoebrew.data.domain.RewardsCalculator.calculateEarnedPoints(quote.totalCents)

        val confirmedOrder = Order(
            orderId = "ord_${UUID.randomUUID().toString().take(8)}",
            displayOrderNumber = orderNumber,
            pickupCode = pickupCode,
            rotatingQrToken = opaqueQrToken,
            idempotencyKey = idempotencyKey,
            locationId = location.locationId,
            locationName = location.displayName,
            locationAddress = location.addressLine,
            serviceMode = quote.serviceMode,
            tableToken = tableToken,
            items = quote.items,
            subtotalCents = quote.subtotalCents,
            discountCents = quote.rewardDiscountCents,
            taxCents = quote.estimatedTaxCents,
            totalPaidCents = quote.totalCents,
            pointsEarned = pointsEarned,
            pointsRedeemed = quote.redeemedPoints,
            paymentMethodLabel = paymentMethod.displayName,
            paymentReference = "pay_${paymentMethod.tokenId}_${pickupCode}",
            orderStatus = initialConfirmedStatus,
            pickupPointLabel = pickupPoint,
            pickupInstructions = location.pickupInstructionFor(quote.serviceMode),
            createdAtEpochMs = nowMs,
            updatedAtEpochMs = nowMs
        )

        dao.upsertOrder(
            OrderEntity(
                orderId = confirmedOrder.orderId,
                idempotencyKey = confirmedOrder.idempotencyKey,
                createdAtEpochMs = confirmedOrder.createdAtEpochMs,
                statusName = confirmedOrder.orderStatus.name,
                payloadJson = json.encodeToString(confirmedOrder)
            )
        )
        dao.clearCart()

        if (!session.isGuest) {
            val netDelta = pointsEarned - quote.redeemedPoints
            preferencesRepository.adjustPointsBalance(netDelta)
            preferencesRepository.setAppliedRewardId(null)

            if (quote.redeemedPoints > 0) {
                val redeemTx = PointsTransaction(
                    transactionId = "pt_red_${confirmedOrder.orderId}",
                    title = "Redeemed on $orderNumber",
                    pointsDelta = -quote.redeemedPoints,
                    timestampLabel = "Just now",
                    epochMs = nowMs - 1L
                )
                dao.insertPointsTransaction(
                    PointsTransactionEntity(
                        transactionId = redeemTx.transactionId,
                        epochMs = redeemTx.epochMs,
                        payloadJson = json.encodeToString(redeemTx)
                    )
                )
            }
            val earnTx = PointsTransaction(
                transactionId = "pt_earn_${confirmedOrder.orderId}",
                title = "${location.displayName} ($orderNumber)",
                pointsDelta = pointsEarned,
                timestampLabel = "Just now",
                epochMs = nowMs
            )
            dao.insertPointsTransaction(
                PointsTransactionEntity(
                    transactionId = earnTx.transactionId,
                    epochMs = earnTx.epochMs,
                    payloadJson = json.encodeToString(earnTx)
                )
            )
        }

        PlaceOrderResult.Confirmed(order = confirmedOrder, wasDeduplicated = false)
    }

    suspend fun advanceOrderLifecycle(orderId: String): Order? {
        val row = dao.getOrderById(orderId) ?: return null
        val order = json.decodeFromString<Order>(row.payloadJson)
        val nextStatus = when (order.orderStatus) {
            OrderStatus.CONFIRMED -> OrderStatus.IN_PREPARATION
            OrderStatus.QUEUED -> OrderStatus.IN_PREPARATION
            OrderStatus.IN_PREPARATION -> OrderStatus.QUALITY_CHECK
            OrderStatus.QUALITY_CHECK ->
                if (order.serviceMode == ServiceMode.DRIVE_THROUGH) OrderStatus.READY_FOR_ARRIVAL
                else OrderStatus.READY_FOR_PICKUP
            OrderStatus.READY_FOR_ARRIVAL -> OrderStatus.ARRIVAL_CONFIRMED
            OrderStatus.ARRIVAL_CONFIRMED -> OrderStatus.AT_PICKUP_POINT
            OrderStatus.READY_FOR_PICKUP -> OrderStatus.COMPLETED
            OrderStatus.AT_PICKUP_POINT -> OrderStatus.COMPLETED
            else -> order.orderStatus
        }
        val now = System.currentTimeMillis()
        val rotatedToken = "ZB-PKP-" + HashUtils.calculateSha256("${order.orderId}:$now")
            .take(12)
            .uppercase()
        val updated = order.copy(
            orderStatus = nextStatus,
            rotatingQrToken = rotatedToken,
            updatedAtEpochMs = now
        )
        dao.upsertOrder(
            row.copy(
                statusName = updated.orderStatus.name,
                payloadJson = json.encodeToString(updated)
            )
        )
        return updated
    }

    suspend fun confirmArrivalViaQr(orderId: String, scannedPayload: String): Order? {
        val row = dao.getOrderById(orderId) ?: return null
        val order = json.decodeFromString<Order>(row.payloadJson)
        val now = System.currentTimeMillis()
        val nextStatus = if (order.serviceMode == ServiceMode.DRIVE_THROUGH) {
            OrderStatus.AT_PICKUP_POINT
        } else {
            OrderStatus.READY_FOR_PICKUP
        }
        val rotatedToken = "ZB-PKP-" + HashUtils.calculateSha256("$scannedPayload:$now").take(12).uppercase()
        val updated = order.copy(
            orderStatus = nextStatus,
            rotatingQrToken = rotatedToken,
            updatedAtEpochMs = now
        )
        dao.upsertOrder(
            row.copy(
                statusName = updated.orderStatus.name,
                payloadJson = json.encodeToString(updated)
            )
        )
        return updated
    }

    suspend fun requestCancelOrder(orderId: String): Result<Order> {
        val row = dao.getOrderById(orderId)
            ?: return Result.failure(IllegalArgumentException("Order not found"))
        val order = json.decodeFromString<Order>(row.payloadJson)
        // Spec §5.5: Orders cannot be canceled once brewing/preparation starts
        if (order.orderStatus != OrderStatus.CONFIRMED && order.orderStatus != OrderStatus.QUEUED) {
            return Result.failure(
                IllegalStateException("Preparation has already completed or started; please use Order Help for support.")
            )
        }
        val canceled = order.copy(
            orderStatus = OrderStatus.CANCELED,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        dao.upsertOrder(
            row.copy(
                statusName = canceled.orderStatus.name,
                payloadJson = json.encodeToString(canceled)
            )
        )
        return Result.success(canceled)
    }

    /**
     * Revalidates every item against current location menu, prices, modifiers & station capability
     * before adding to cart; never silently substitutes an unavailable drink (Specification §5.7).
     */
    suspend fun reorderValidated(itemsToReorder: List<CartItem>): ReorderValidationResult {
        val productsById = dao.getProductsSnapshot()
            .mapNotNull { try { json.decodeFromString<Product>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e); null } }
            .associateBy { it.productId }
        val currentLocation = selectedLocationFlow.first()

        var addedCount = 0
        val skippedNames = mutableListOf<String>()

        for (priorItem in itemsToReorder) {
            val liveProduct = productsById[priorItem.productId]
            val stationAvailable = liveProduct != null &&
                !liveProduct.isSoldOut &&
                (currentLocation == null || currentLocation.supportsEquipment(liveProduct.requiredEquipment))

            if (liveProduct != null && stationAvailable) {
                addOrUpdateCustomizedProduct(
                    product = liveProduct,
                    selectedOptionsByGroup = priorItem.selectedOptionsByGroup,
                    quantity = priorItem.quantity
                )
                addedCount++
            } else {
                skippedNames.add(priorItem.productName)
            }
        }

        val message = when {
            skippedNames.isEmpty() -> "Added to your cart at current prices."
            addedCount == 0 -> "${skippedNames.joinToString()} currently unavailable at ${currentLocation?.displayName ?: "selected location"}."
            else -> "Added $addedCount item(s). Unavailable right now: ${skippedNames.joinToString()}."
        }
        return ReorderValidationResult(
            addedItemsCount = addedCount,
            unavailableProductNames = skippedNames,
            message = message
        )
    }

    fun buildTimelineFor(order: Order): List<OrderTimelineStep> {
        return when (order.serviceMode) {
            ServiceMode.DRIVE_THROUGH -> {
                val stage = when (order.orderStatus) {
                    OrderStatus.CONFIRMED, OrderStatus.QUEUED -> 1
                    OrderStatus.IN_PREPARATION, OrderStatus.QUALITY_CHECK -> 2
                    OrderStatus.READY_FOR_ARRIVAL -> 3
                    OrderStatus.ARRIVAL_CONFIRMED, OrderStatus.AT_PICKUP_POINT -> 4
                    OrderStatus.COMPLETED -> 5
                    else -> 1
                }
                listOf(
                    OrderTimelineStep("Order confirmed & queued", isCompleted = stage >= 1, isCurrent = stage == 1),
                    OrderTimelineStep("Crafted & quality check complete", isCompleted = stage >= 3, isCurrent = stage == 2),
                    OrderTimelineStep(
                        label = if (stage >= 4) "Arrived · Collect at ${order.pickupPointLabel}"
                        else "Ready for arrival at ${order.pickupPointLabel}",
                        isCompleted = stage >= 5,
                        isCurrent = stage == 3 || stage == 4
                    )
                )
            }
            else -> {
                val stage = when (order.orderStatus) {
                    OrderStatus.CONFIRMED, OrderStatus.QUEUED -> 1
                    OrderStatus.IN_PREPARATION, OrderStatus.QUALITY_CHECK -> 2
                    OrderStatus.READY_FOR_PICKUP -> 3
                    OrderStatus.COMPLETED -> 4
                    else -> 1
                }
                listOf(
                    OrderTimelineStep("Order confirmed & queued", isCompleted = stage >= 1, isCurrent = stage == 1),
                    OrderTimelineStep("Handcrafting & quality check", isCompleted = stage >= 3, isCurrent = stage == 2),
                    OrderTimelineStep("Ready at ${order.pickupPointLabel}", isCompleted = stage >= 4, isCurrent = stage == 3)
                )
            }
        }
    }

    suspend fun toggleFavoriteDrink(
        product: Product,
        selectedOptionsByGroup: Map<String, List<String>>
    ): Boolean {
        val existing = dao.getFavoriteByProductId(product.productId)
        return if (existing != null) {
            dao.deleteFavoriteByProductId(product.productId)
            false
        } else {
            val evaluated = CustomizationCalculator.evaluate(product, selectedOptionsByGroup)
            val preset = FavoriteDrinkPreset(
                favoriteId = "fav_${product.productId}",
                productId = product.productId,
                productName = product.name,
                customizationSummary = evaluated.summaryText,
                selectedOptionsByGroup = evaluated.selectedOptionsByGroup,
                unitPriceCents = evaluated.unitPriceCents
            )
            dao.upsertFavorite(
                FavoriteDrinkEntity(
                    favoriteId = preset.favoriteId,
                    productId = product.productId,
                    savedAtEpochMs = System.currentTimeMillis(),
                    payloadJson = json.encodeToString(preset)
                )
            )
            true
        }
    }

    suspend fun toggleAcademyLessonCompleted(lessonId: String, completed: Boolean, bookmarked: Boolean) {
        dao.upsertAcademyProgress(
            AcademyProgressEntity(
                lessonId = lessonId,
                isCompleted = completed,
                isBookmarked = bookmarked,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun createSupportCase(
        orderNumber: String?,
        issueType: SupportIssueType,
        notes: String
    ): SupportCase {
        val now = System.currentTimeMillis()
        val supportCase = SupportCase(
            caseId = "CASE-${((now % 8999) + 1000)}",
            orderNumber = orderNumber,
            issueType = issueType,
            notes = notes.ifBlank { "Submitted from ZoeBrew mobile app" },
            statusLabel = "Saved on this phone · not sent yet",
            createdAtEpochMs = now
        )
        dao.insertSupportCase(
            SupportCaseEntity(
                caseId = supportCase.caseId,
                createdAtEpochMs = now,
                payloadJson = json.encodeToString(supportCase)
            )
        )
        return supportCase
    }

    /** Signs a member in, first removing anything a different member left on this phone. */
    suspend fun signInMember(displayName: String, email: String) {
        val previousEmail = preferencesRepository.lastMemberEmailFlow.first()
        if (previousEmail != null && !previousEmail.equals(email.trim(), ignoreCase = true)) {
            dao.clearOrders()
            dao.clearPointsTransactions()
            dao.clearFavorites()
            dao.clearAcademyProgress()
            dao.clearSupportCases()
        }
        preferencesRepository.signInMember(displayName, email)
    }

    suspend fun requestAccountDeletion() {
        dao.clearPersonalAccountData()
        preferencesRepository.wipeAccountPreferences()
    }
}
