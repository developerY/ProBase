package com.zoewave.probase.gotmind.data.repository

import com.github.luben.zstd.Zstd
import com.google.crypto.tink.subtle.Ed25519Sign
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.zoewave.probase.gotmind.data.cdn.LearnBundleVerifier
import com.zoewave.probase.gotmind.data.cdn.LearnCdnApi
import com.zoewave.probase.gotmind.data.cdn.LearnSecurityConstants
import com.zoewave.probase.gotmind.database.LearnCrosswordEntity
import com.zoewave.probase.gotmind.database.LearnDailyWordEntity
import com.zoewave.probase.gotmind.database.LearnLessonEntity
import com.zoewave.probase.gotmind.database.LearnPathEntity
import com.zoewave.probase.gotmind.database.LearnSubjectEntity
import com.zoewave.probase.gotmind.database.dao.LearnCatalogDao
import com.zoewave.probase.gotmind.model.learn.LearnBundleManifest
import com.zoewave.probase.gotmind.model.learn.LearnCanonicalBundle
import com.zoewave.probase.gotmind.model.learn.LearnCrossword
import com.zoewave.probase.gotmind.model.learn.LearnCrosswordClue
import com.zoewave.probase.gotmind.model.learn.LearnCrosswordClues
import com.zoewave.probase.gotmind.model.learn.LearnDailyWord
import com.zoewave.probase.gotmind.model.learn.LearnKnowledgeCheck
import com.zoewave.probase.gotmind.model.learn.LearnLessonPoint
import com.zoewave.probase.gotmind.model.learn.LearnQuizChoice
import com.zoewave.probase.gotmind.model.learn.LearnRemoteLesson
import com.zoewave.probase.gotmind.model.learn.LearnRemotePath
import com.zoewave.probase.gotmind.model.learn.LearnRemoteSubject
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.io.File
import java.security.MessageDigest
import java.util.Base64
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit

@OptIn(ExperimentalCoroutinesApi::class)
class LearnSyncRepositoryTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var fakeDao: FakeLearnCatalogDao
    private lateinit var preferencesRepository: LearnPreferencesRepository
    private lateinit var verifier: LearnBundleVerifier
    private lateinit var keyPair: Ed25519Sign.KeyPair
    private lateinit var api: LearnCdnApi

    private val syncedVersionState = MutableStateFlow(0)
    private val dailyDiscoveryIdState = MutableStateFlow("ocean_tides")
    private val allInterestsState = MutableStateFlow(LearnPreferencesRepository.DEFAULT_INTERESTS)
    private val loggedErrors = mutableListOf<Throwable>()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        keyPair = Ed25519Sign.KeyPair.newKeyPair()
        val pubB64 = Base64.getEncoder().encodeToString(keyPair.publicKey)
        verifier = LearnBundleVerifier(
            trustedPublicKeys = mapOf(LearnSecurityConstants.TRUSTED_KEY_ID to pubB64),
            maxCompressedBytes = LearnSecurityConstants.MAX_BUNDLE_COMPRESSED_BYTES,
            maxDecompressedBytes = LearnSecurityConstants.MAX_BUNDLE_DECOMPRESSED_BYTES
        )

        fakeDao = FakeLearnCatalogDao()
        syncedVersionState.value = 0
        dailyDiscoveryIdState.value = "ocean_tides"
        allInterestsState.value = LearnPreferencesRepository.DEFAULT_INTERESTS
        loggedErrors.clear()

        preferencesRepository = mockk(relaxed = true)
        every { preferencesRepository.syncedBundleVersionFlow } returns syncedVersionState
        every { preferencesRepository.dailyDiscoveryLessonIdFlow } returns dailyDiscoveryIdState
        every { preferencesRepository.dailyDiscoverySetOnFlow } returns MutableStateFlow(java.time.LocalDate.now().toEpochDay())
        every { preferencesRepository.allInterestsFlow } returns allInterestsState
        coEvery {
            preferencesRepository.updateCatalogMetadata(any(), any(), any())
        } answers {
            syncedVersionState.value = firstArg()
            dailyDiscoveryIdState.value = secondArg()
            val interests = thirdArg<List<String>>()
            if (interests.isNotEmpty()) {
                allInterestsState.value = interests
            }
        }

        api = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .client(OkHttpClient.Builder().followRedirects(false).build())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(LearnCdnApi::class.java)
    }

    @Test
    fun `daily content rotates once per day and wraps`() {
        assertEquals(2, LearnSyncRepository.rotatedIndex(start = 2, daysElapsed = 0, size = 11))
        assertEquals(3, LearnSyncRepository.rotatedIndex(start = 2, daysElapsed = 1, size = 11))
        assertEquals(1, LearnSyncRepository.rotatedIndex(start = 2, daysElapsed = 10, size = 11))
        assertEquals(2, LearnSyncRepository.rotatedIndex(start = 2, daysElapsed = -4, size = 11))
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    private fun createRepository(seedJson: String = loadRealSeedAssetJson()): LearnSyncRepository =
        LearnSyncRepository(
            learnCatalogDao = fakeDao,
            preferencesRepository = preferencesRepository,
            learnCdnApi = api,
            bundleVerifier = verifier,
            cdnBaseUrl = mockWebServer.url("/").toString(),
            seedJsonProvider = { seedJson },
            nonFatalLogger = { loggedErrors.add(it) },
            ioDispatcher = UnconfinedTestDispatcher(),
            allowLoopbackHttpForTests = true
        )

    private fun loadRealSeedAssetJson(): String {
        val candidates = listOf(
            File("src/main/assets/learn_seed.json"),
            File("applications/gotmind/data/src/main/assets/learn_seed.json")
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("Could not locate learn_seed.json in test working directory")
        return file.readText(Charsets.UTF_8)
    }

    private fun buildSignedPayload(
        bundle: LearnCanonicalBundle,
        signingKey: ByteArray = keyPair.privateKey
    ): Pair<LearnBundleManifest, ByteArray> {
        val rawBytes = json.encodeToString(LearnCanonicalBundle.serializer(), bundle)
            .toByteArray(Charsets.UTF_8)
        val compressed = Zstd.compress(rawBytes, 19)
        val shaHex = MessageDigest.getInstance("SHA-256")
            .digest(compressed)
            .joinToString("") { "%02x".format(it) }
        val sigB64 = Base64.getEncoder().encodeToString(Ed25519Sign(signingKey).sign(compressed))

        val manifest = LearnBundleManifest(
            schemaVersion = 1,
            bundleVersion = bundle.bundleVersion,
            keyId = LearnSecurityConstants.TRUSTED_KEY_ID,
            bundlePath = "/v1/bundles/learn-v${bundle.bundleVersion}.${shaHex.take(12)}.json.zst",
            sha256 = shaHex,
            signature = sigB64,
            uncompressedBytes = rawBytes.size.toLong(),
            compressedBytes = compressed.size.toLong(),
            generatedAt = bundle.generatedAt
        )
        return manifest to compressed
    }

    private fun remoteBundleV2(): LearnCanonicalBundle = LearnCanonicalBundle(
        schemaVersion = 1,
        bundleVersion = 2,
        generatedAt = "2026-12-22T00:00:00Z",
        dailyDiscoveryLessonId = "aurora_physics",
        allInterests = listOf("Science", "Space", "Culture"),
        subjects = listOf(
            LearnRemoteSubject(
                id = "science",
                sortOrder = 0,
                title = "Science",
                subtitle = "Physics & space weather",
                iconType = "science",
                containerTone = "SURFACE_VARIANT_PRIMARY",
                defaultLessonId = "aurora_physics"
            )
        ),
        paths = listOf(
            LearnRemotePath(
                id = "universe",
                sortOrder = 0,
                title = "Cosmic Light",
                subtitle = "1. How Auroras Glow",
                totalLessons = 1,
                lessonTitles = listOf("How Auroras Glow"),
                lessonIds = listOf("aurora_physics"),
                imagePath = "/v1/assets/img_learn_cosmos_path.8315fcef.webp",
                isFeatured = true
            )
        ),
        lessons = listOf(
            LearnRemoteLesson(
                id = "aurora_physics",
                sortOrder = 0,
                subjectId = "science",
                categoryLabel = "DAILY DISCOVERY",
                title = "How Auroras Glow",
                hook = "Solar particles excite oxygen and nitrogen high above the poles.",
                readMinutes = 3,
                imagePath = "/v1/assets/img_learn_cosmos_path.8315fcef.webp",
                imageContentDescription = "Green aurora borealis",
                points = listOf(
                    LearnLessonPoint(1, "Magnetosphere", "Earth's magnetic shield guides particles poleward.")
                ),
                knowledgeCheck = LearnKnowledgeCheck(
                    question = "Which gas produces the classic emerald-green aurora?",
                    choices = listOf(
                        LearnQuizChoice("Atomic oxygen around 100-300 km altitude", true),
                        LearnQuizChoice("Water vapor in low clouds", false)
                    ),
                    explanation = "Excited oxygen atoms emit green light at 557.7 nm."
                ),
                zenConnectionTitle = "Listen to Night Sky",
                zenSoundscapeId = "ocean_waves"
            )
        ),
        dailyWords = listOf(
            LearnDailyWord(
                id = "vellichor",
                publishDate = "2026-12-22",
                word = "Vellichor",
                pronunciation = "/ˈvɛl.ɪ.kɔːr/",
                partOfSpeech = "noun",
                definition = "The wistful aroma of secondhand bookstores.",
                exampleSentence = "Vellichor greeted her at the wooden threshold.",
                origin = "Modern coinage"
            )
        ),
        crosswords = listOf(
            LearnCrossword(
                id = "cw_aurora_02",
                title = "Polar Glow",
                difficulty = "Gentle",
                publishDate = "2026-12-22",
                width = 3,
                height = 3,
                solutionGrid = listOf("SKY", "ION", "ARC"),
                clues = LearnCrosswordClues(
                    across = listOf(LearnCrosswordClue(1, 0, 0, 3, "Vault above")),
                    down = listOf(LearnCrosswordClue(1, 0, 0, 3, "Charged particle"))
                )
            )
        )
    )

    @Test
    fun firstOfflineLaunchSeedsRoomCleanlyFromBundledSeedJson() = runTest {
        val repo = createRepository()
        assertEquals(0, fakeDao.countLessons())

        val seeded = repo.ensureSeededIfEmpty()
        assertTrue(seeded)
        assertEquals(11, repo.lessonsFlow.first().size)
        assertEquals(9, repo.subjectsFlow.first().size)
        assertEquals(5, repo.pathsFlow.first().size)
        assertEquals(6, repo.dailyWordsFlow.first().size)
        assertEquals(3, repo.crosswordsFlow.first().size)
        assertEquals(1, syncedVersionState.value)
        assertTrue(loggedErrors.isEmpty())
    }

    @Test
    fun syncSkipsBundleDownloadWhenRemoteBundleVersionIsNotNewer() = runTest {
        val repo = createRepository()
        repo.ensureSeededIfEmpty()
        assertEquals(1, syncedVersionState.value)

        val (manifestV1, _) = buildSignedPayload(remoteBundleV2().copy(bundleVersion = 1))
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(json.encodeToString(LearnBundleManifest.serializer(), manifestV1))
        )

        val outcome = repo.syncIfNeeded()
        assertEquals(LearnSyncOutcome.UpToDate(1), outcome)
        assertEquals(1, mockWebServer.requestCount)
        assertEquals("/v1/manifest.json", mockWebServer.takeRequest().path)
        assertEquals(11, repo.lessonsFlow.first().size)
    }

    @Test
    fun syncDownloadsVerifiesAtomicallyReplacesRoomAndUpdatesVersionWhenNewer() = runTest {
        val repo = createRepository()
        repo.ensureSeededIfEmpty()

        val (manifestV2, zstBytesV2) = buildSignedPayload(remoteBundleV2())
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(json.encodeToString(LearnBundleManifest.serializer(), manifestV2))
        )
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(Buffer().write(zstBytesV2))
        )

        val outcome = repo.syncIfNeeded()
        assertEquals(LearnSyncOutcome.Updated(2), outcome)
        assertEquals(2, mockWebServer.requestCount)
        assertEquals(2, syncedVersionState.value)
        assertEquals("aurora_physics", dailyDiscoveryIdState.value)

        val lessons = repo.lessonsFlow.first()
        assertEquals(1, lessons.size)
        assertEquals("aurora_physics", lessons.single().id)
        assertTrue(lessons.single().remoteImageUrl.endsWith("/v1/assets/img_learn_cosmos_path.8315fcef.webp"))
        assertEquals("vellichor", repo.dailyWordsFlow.first().single().id)
        assertEquals("cw_aurora_02", repo.crosswordsFlow.first().single().id)
        assertTrue(loggedErrors.isEmpty())
    }

    @Test
    fun syncPreservesExistingRoomDataAndLogsNonFatalErrorOnNetworkFailureOrForgedSignature() = runTest {
        val repo = createRepository()
        repo.ensureSeededIfEmpty()
        assertEquals(11, repo.lessonsFlow.first().size)

        // Case 1: Network failure (HTTP 503)
        mockWebServer.enqueue(MockResponse().setResponseCode(503))
        val netOutcome = repo.syncIfNeeded()
        assertTrue(netOutcome is LearnSyncOutcome.Failed)
        assertEquals(1, loggedErrors.size)
        assertEquals(11, repo.lessonsFlow.first().size)
        assertEquals(1, syncedVersionState.value)

        // Case 2: Forged Ed25519 signature on v2 bundle
        val attackerKey = Ed25519Sign.KeyPair.newKeyPair().privateKey
        val (forgedManifest, forgedZst) = buildSignedPayload(remoteBundleV2(), signingKey = attackerKey)
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(json.encodeToString(LearnBundleManifest.serializer(), forgedManifest))
        )
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(Buffer().write(forgedZst))
        )

        val sigOutcome = repo.syncIfNeeded()
        assertTrue(sigOutcome is LearnSyncOutcome.Failed)
        assertEquals(2, loggedErrors.size)
        // Local Room cache and synced version remain 100% intact
        assertEquals(11, repo.lessonsFlow.first().size)
        assertEquals(1, syncedVersionState.value)
    }

    private class FakeLearnCatalogDao : LearnCatalogDao {
        private val subjects = MutableStateFlow<List<LearnSubjectEntity>>(emptyList())
        private val paths = MutableStateFlow<List<LearnPathEntity>>(emptyList())
        private val lessons = MutableStateFlow<List<LearnLessonEntity>>(emptyList())
        private val dailyWords = MutableStateFlow<List<LearnDailyWordEntity>>(emptyList())
        private val crosswords = MutableStateFlow<List<LearnCrosswordEntity>>(emptyList())

        override fun observeSubjects(): Flow<List<LearnSubjectEntity>> = subjects
        override fun observePaths(): Flow<List<LearnPathEntity>> = paths
        override fun observeLessons(): Flow<List<LearnLessonEntity>> = lessons
        override fun observeDailyWords(): Flow<List<LearnDailyWordEntity>> = dailyWords
        override fun observeCrosswords(): Flow<List<LearnCrosswordEntity>> = crosswords

        override suspend fun countLessons(): Int = lessons.value.size

        override suspend fun clearSubjects() { subjects.value = emptyList() }
        override suspend fun clearPaths() { paths.value = emptyList() }
        override suspend fun clearLessons() { lessons.value = emptyList() }
        override suspend fun clearDailyWords() { dailyWords.value = emptyList() }
        override suspend fun clearCrosswords() { crosswords.value = emptyList() }

        override suspend fun insertSubjects(subjects: List<LearnSubjectEntity>) {
            this.subjects.value = subjects.sortedWith(compareBy({ it.sortOrder }, { it.id }))
        }

        override suspend fun insertPaths(paths: List<LearnPathEntity>) {
            this.paths.value = paths.sortedWith(compareBy({ it.sortOrder }, { it.id }))
        }

        override suspend fun insertLessons(lessons: List<LearnLessonEntity>) {
            this.lessons.value = lessons.sortedWith(compareBy({ it.sortOrder }, { it.id }))
        }

        override suspend fun insertDailyWords(dailyWords: List<LearnDailyWordEntity>) {
            this.dailyWords.value = dailyWords.sortedWith(compareBy({ it.publishDate }, { it.id }))
        }

        override suspend fun insertCrosswords(crosswords: List<LearnCrosswordEntity>) {
            this.crosswords.value = crosswords.sortedWith(compareBy({ it.publishDate }, { it.id }))
        }
    }
}
