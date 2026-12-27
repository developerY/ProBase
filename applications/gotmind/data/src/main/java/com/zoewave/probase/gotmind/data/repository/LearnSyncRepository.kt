package com.zoewave.probase.gotmind.data.repository

import android.content.Context
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.zoewave.probase.gotmind.data.cdn.LearnBundleVerificationException
import com.zoewave.probase.gotmind.data.cdn.LearnBundleVerifier
import com.zoewave.probase.gotmind.data.cdn.LearnCdnApi
import com.zoewave.probase.gotmind.data.cdn.LearnSecurityConstants
import com.zoewave.probase.gotmind.database.LearnCrosswordEntity
import com.zoewave.probase.gotmind.database.LearnDailyWordEntity
import com.zoewave.probase.gotmind.database.LearnLessonEntity
import com.zoewave.probase.gotmind.database.LearnPathEntity
import com.zoewave.probase.gotmind.database.LearnSubjectEntity
import com.zoewave.probase.gotmind.database.dao.LearnCatalogDao
import com.zoewave.probase.gotmind.model.learn.LearnCanonicalBundle
import com.zoewave.probase.gotmind.model.learn.LearnContainerTone
import com.zoewave.probase.gotmind.model.learn.LearnCrossword
import com.zoewave.probase.gotmind.model.learn.LearnCrosswordClues
import com.zoewave.probase.gotmind.model.learn.LearnDailyWord
import com.zoewave.probase.gotmind.model.learn.LearnKnowledgeCheck
import com.zoewave.probase.gotmind.model.learn.LearnLesson
import com.zoewave.probase.gotmind.model.learn.LearnLessonPoint
import com.zoewave.probase.gotmind.model.learn.LearnPath
import com.zoewave.probase.gotmind.model.learn.LearnSubjectCategory
import com.zoewave.probase.gotmind.model.learn.LearnVocabularyWord
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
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
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

sealed interface LearnSyncOutcome {
    data class UpToDate(val bundleVersion: Int) : LearnSyncOutcome
    data class Updated(val bundleVersion: Int) : LearnSyncOutcome
    data class Failed(val error: Throwable) : LearnSyncOutcome
}

@Singleton
class LearnSyncRepository(
    private val learnCatalogDao: LearnCatalogDao,
    private val preferencesRepository: LearnPreferencesRepository,
    private val learnCdnApi: LearnCdnApi,
    private val bundleVerifier: LearnBundleVerifier,
    private val cdnBaseUrl: String,
    private val seedJsonProvider: () -> String,
    private val nonFatalLogger: (Throwable) -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val allowLoopbackHttpForTests: Boolean = false
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        learnCatalogDao: LearnCatalogDao,
        preferencesRepository: LearnPreferencesRepository,
        learnCdnApi: LearnCdnApi,
        bundleVerifier: LearnBundleVerifier,
        @Named("LearnCdnBaseUrl") cdnBaseUrl: String
    ) : this(
        learnCatalogDao = learnCatalogDao,
        preferencesRepository = preferencesRepository,
        learnCdnApi = learnCdnApi,
        bundleVerifier = bundleVerifier,
        cdnBaseUrl = cdnBaseUrl,
        seedJsonProvider = {
            context.assets.open(SEED_ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        },
        nonFatalLogger = { error ->
            runCatching { FirebaseCrashlytics.getInstance().recordException(error) }
        }
    )

    private val syncMutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    val subjectsFlow: Flow<List<LearnSubjectCategory>> =
        learnCatalogDao.observeSubjects().map { entities ->
            entities.map { entity -> entity.toDomain() }
        }

    val pathsFlow: Flow<List<LearnPath>> =
        learnCatalogDao.observePaths().map { entities ->
            entities.mapNotNull { entity -> entity.toDomainOrNull() }
        }

    val lessonsFlow: Flow<List<LearnLesson>> =
        learnCatalogDao.observeLessons().map { entities ->
            entities.mapNotNull { entity -> entity.toDomainOrNull() }
        }

    val dailyWordsFlow: Flow<List<LearnDailyWord>> =
        learnCatalogDao.observeDailyWords().map { entities ->
            entities.map { entity -> entity.toDomain() }
        }

    val vocabularyWordsFlow: Flow<List<LearnVocabularyWord>> =
        dailyWordsFlow.map { words ->
            words.map { it.toVocabularyWord() }
        }

    val wordOfTheDayFlow: Flow<LearnVocabularyWord?> =
        dailyWordsFlow.map { words ->
            if (words.isEmpty()) {
                null
            } else {
                val today = LocalDate.now()
                val latest = words.indexOfLast { it.publishDate <= today.toString() }.coerceAtLeast(0)
                // Past the last scheduled word, cycle through the catalog instead of repeating one.
                val daysPast = runCatching {
                    today.toEpochDay() - LocalDate.parse(words[latest].publishDate).toEpochDay()
                }.getOrDefault(0L)
                words[rotatedIndex(latest, daysPast, words.size)].toVocabularyWord()
            }
        }

    val crosswordsFlow: Flow<List<LearnCrossword>> =
        learnCatalogDao.observeCrosswords().map { entities ->
            entities.mapNotNull { entity -> entity.toDomainOrNull() }
        }

    val dailyDiscoveryLessonFlow: Flow<LearnLesson?> =
        combine(
            lessonsFlow,
            preferencesRepository.dailyDiscoveryLessonIdFlow,
            preferencesRepository.dailyDiscoverySetOnFlow
        ) { lessons, discoveryId, setOnEpochDay ->
            if (lessons.isEmpty()) {
                null
            } else {
                val start = lessons.indexOfFirst { it.id == discoveryId }.coerceAtLeast(0)
                lessons[rotatedIndex(start, LocalDate.now().toEpochDay() - setOnEpochDay, lessons.size)]
            }
        }

    val allInterestsFlow: Flow<List<String>> = preferencesRepository.allInterestsFlow

    suspend fun ensureSeededIfEmpty(): Boolean = withContext(ioDispatcher) {
        syncMutex.withLock {
            seedLockedIfEmpty()
        }
    }

    suspend fun syncIfNeeded(force: Boolean = false): LearnSyncOutcome = withContext(ioDispatcher) {
        syncMutex.withLock {
            try {
                seedLockedIfEmpty()

                val localVersion = preferencesRepository.syncedBundleVersionFlow.first()
                val manifest = learnCdnApi.getManifest()

                if (!force && manifest.bundleVersion <= localVersion) {
                    return@withLock LearnSyncOutcome.UpToDate(localVersion)
                }

                val resolvedBundleUrl = resolveAndValidateCdnUrl(manifest.bundlePath)
                val compressedBytes = downloadBoundedBytes(resolvedBundleUrl)
                val verifiedBundle = bundleVerifier.verifyAndDecode(manifest, compressedBytes)

                persistBundle(verifiedBundle)
                LearnSyncOutcome.Updated(verifiedBundle.bundleVersion)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                // Offline or CDN unreachable: expected, and the cached catalog still works.
                LearnSyncOutcome.Failed(e)
            } catch (e: Exception) {
                nonFatalLogger(e)
                LearnSyncOutcome.Failed(e)
            }
        }
    }

    private suspend fun seedLockedIfEmpty(): Boolean {
        if (learnCatalogDao.countLessons() > 0) {
            return false
        }
        return try {
            val rawSeed = seedJsonProvider()
            val seedBundle = json.decodeFromString(LearnCanonicalBundle.serializer(), rawSeed)
            persistBundle(seedBundle)
            true
        } catch (e: Exception) {
            nonFatalLogger(e)
            false
        }
    }

    private suspend fun persistBundle(bundle: LearnCanonicalBundle) {
        val subjectEntities = bundle.subjects.map { subject ->
            LearnSubjectEntity(
                id = subject.id,
                sortOrder = subject.sortOrder,
                title = subject.title,
                subtitle = subject.subtitle,
                iconType = subject.iconType,
                containerTone = subject.containerTone,
                defaultLessonId = subject.defaultLessonId
            )
        }

        val pathEntities = bundle.paths.map { path ->
            LearnPathEntity(
                id = path.id,
                sortOrder = path.sortOrder,
                title = path.title,
                subtitle = path.subtitle,
                totalLessons = path.totalLessons,
                lessonTitlesJson = json.encodeToString(ListSerializer(String.serializer()), path.lessonTitles),
                lessonIdsJson = json.encodeToString(ListSerializer(String.serializer()), path.lessonIds),
                remoteImageUrl = resolveAssetUrl(path.imagePath),
                isFeatured = path.isFeatured
            )
        }

        val lessonEntities = bundle.lessons.map { lesson ->
            LearnLessonEntity(
                id = lesson.id,
                sortOrder = lesson.sortOrder,
                subjectId = lesson.subjectId,
                categoryLabel = lesson.categoryLabel,
                title = lesson.title,
                hook = lesson.hook,
                readMinutes = lesson.readMinutes,
                remoteImageUrl = resolveAssetUrl(lesson.imagePath),
                imageContentDescription = lesson.imageContentDescription,
                pointsJson = json.encodeToString(
                    ListSerializer(LearnLessonPoint.serializer()),
                    lesson.points
                ),
                knowledgeCheckJson = json.encodeToString(
                    LearnKnowledgeCheck.serializer(),
                    lesson.knowledgeCheck
                ),
                zenConnectionTitle = lesson.zenConnectionTitle,
                zenSoundscapeId = lesson.zenSoundscapeId
            )
        }

        val dailyWordEntities = bundle.dailyWords.map { word ->
            LearnDailyWordEntity(
                id = word.id,
                publishDate = word.publishDate,
                word = word.word,
                pronunciation = word.pronunciation,
                partOfSpeech = word.partOfSpeech,
                definition = word.definition,
                exampleSentence = word.exampleSentence,
                origin = word.origin
            )
        }

        val crosswordEntities = bundle.crosswords.map { cw ->
            LearnCrosswordEntity(
                id = cw.id,
                title = cw.title,
                difficulty = cw.difficulty,
                publishDate = cw.publishDate,
                width = cw.width,
                height = cw.height,
                solutionGridJson = json.encodeToString(
                    ListSerializer(String.serializer()),
                    cw.solutionGrid
                ),
                cluesJson = json.encodeToString(LearnCrosswordClues.serializer(), cw.clues)
            )
        }

        learnCatalogDao.replaceAllCatalog(
            subjects = subjectEntities,
            paths = pathEntities,
            lessons = lessonEntities,
            dailyWords = dailyWordEntities,
            crosswords = crosswordEntities
        )
        preferencesRepository.updateCatalogMetadata(
            bundleVersion = bundle.bundleVersion,
            dailyDiscoveryLessonId = bundle.dailyDiscoveryLessonId,
            allInterests = bundle.allInterests
        )
    }

    private suspend fun downloadBoundedBytes(bundleUrl: String): ByteArray {
        val responseBody = learnCdnApi.downloadBundle(bundleUrl)
        return responseBody.use { body ->
            val declaredLength = body.contentLength()
            if (declaredLength > LearnSecurityConstants.MAX_BUNDLE_COMPRESSED_BYTES) {
                throw LearnBundleVerificationException(
                    "Remote bundle contentLength=$declaredLength exceeds ${LearnSecurityConstants.MAX_BUNDLE_COMPRESSED_BYTES}"
                )
            }
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            body.byteStream().use { stream ->
                while (true) {
                    val read = stream.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > LearnSecurityConstants.MAX_BUNDLE_COMPRESSED_BYTES) {
                        throw LearnBundleVerificationException(
                            "Downloaded bundle exceeded ${LearnSecurityConstants.MAX_BUNDLE_COMPRESSED_BYTES} bytes"
                        )
                    }
                    output.write(buffer, 0, read)
                }
            }
            output.toByteArray()
        }
    }

    internal fun resolveAndValidateCdnUrl(rawPathOrUrl: String): String {
        val baseHttpUrl = cdnBaseUrl.toHttpUrlOrNull()
            ?: throw LearnBundleVerificationException("Invalid configured CDN base URL: $cdnBaseUrl")
        val resolved = baseHttpUrl.resolve(rawPathOrUrl.trim())
            ?: throw LearnBundleVerificationException("Invalid bundle path in manifest: '$rawPathOrUrl'")

        val isLoopback = resolved.host == "127.0.0.1" || resolved.host == "localhost"
        val schemeAllowed = resolved.scheme == "https" || (allowLoopbackHttpForTests && isLoopback && resolved.scheme == "http")
        if (!schemeAllowed) {
            throw LearnBundleVerificationException("Bundle download URL must use HTTPS (got '${resolved.scheme}')")
        }
        if (!resolved.host.equals(baseHttpUrl.host, ignoreCase = true)) {
            throw LearnBundleVerificationException(
                "Bundle download host '${resolved.host}' does not match pinned CDN host '${baseHttpUrl.host}'"
            )
        }
        return resolved.toString()
    }

    private fun resolveAssetUrl(imagePath: String): String {
        val trimmed = imagePath.trim()
        if (trimmed.isEmpty()) return ""
        val baseHttpUrl = cdnBaseUrl.toHttpUrlOrNull() ?: return trimmed
        val resolved = baseHttpUrl.resolve(trimmed) ?: return trimmed
        return if (resolved.host.equals(baseHttpUrl.host, ignoreCase = true)) {
            resolved.toString()
        } else {
            ""
        }
    }

    private fun LearnSubjectEntity.toDomain(): LearnSubjectCategory {
        val parsedTone = runCatching {
            LearnContainerTone.valueOf(containerTone)
        }.getOrDefault(LearnContainerTone.SURFACE_VARIANT_PRIMARY)

        return LearnSubjectCategory(
            id = id,
            title = title,
            subtitle = subtitle,
            iconType = iconType,
            containerTone = parsedTone,
            defaultLessonId = defaultLessonId,
            sortOrder = sortOrder
        )
    }

    private fun LearnPathEntity.toDomainOrNull(): LearnPath? = runCatching {
        val titles = json.decodeFromString(ListSerializer(String.serializer()), lessonTitlesJson)
        val ids = json.decodeFromString(ListSerializer(String.serializer()), lessonIdsJson)
        LearnPath(
            id = id,
            title = title,
            subtitle = subtitle,
            totalLessons = totalLessons,
            lessonTitles = titles,
            lessonIds = ids,
            imageRes = null,
            remoteImageUrl = remoteImageUrl,
            isFeatured = isFeatured,
            sortOrder = sortOrder
        )
    }.getOrNull()

    private fun LearnLessonEntity.toDomainOrNull(): LearnLesson? = runCatching {
        val points = json.decodeFromString(
            ListSerializer(LearnLessonPoint.serializer()),
            pointsJson
        )
        val knowledgeCheck = json.decodeFromString(
            LearnKnowledgeCheck.serializer(),
            knowledgeCheckJson
        )
        LearnLesson(
            id = id,
            subjectId = subjectId,
            categoryLabel = categoryLabel,
            title = title,
            hook = hook,
            readMinutes = readMinutes,
            imageRes = 0,
            remoteImageUrl = remoteImageUrl,
            imageContentDescription = imageContentDescription,
            points = points,
            knowledgeCheck = knowledgeCheck,
            zenConnectionTitle = zenConnectionTitle,
            zenSoundscapeId = zenSoundscapeId,
            sortOrder = sortOrder
        )
    }.getOrNull()

    private fun LearnDailyWordEntity.toDomain(): LearnDailyWord = LearnDailyWord(
        id = id,
        publishDate = publishDate,
        word = word,
        pronunciation = pronunciation,
        partOfSpeech = partOfSpeech,
        definition = definition,
        exampleSentence = exampleSentence,
        origin = origin
    )

    private fun LearnCrosswordEntity.toDomainOrNull(): LearnCrossword? = runCatching {
        val grid = json.decodeFromString(ListSerializer(String.serializer()), solutionGridJson)
        val clues = json.decodeFromString(LearnCrosswordClues.serializer(), cluesJson)
        LearnCrossword(
            id = id,
            title = title,
            difficulty = difficulty,
            publishDate = publishDate,
            width = width,
            height = height,
            solutionGrid = grid,
            clues = clues
        )
    }.getOrNull()

    companion object {
        const val SEED_ASSET_NAME: String = "learn_seed.json"

        internal fun rotatedIndex(start: Int, daysElapsed: Long, size: Int): Int =
            (start + daysElapsed.coerceAtLeast(0L)).mod(size)
    }
}
