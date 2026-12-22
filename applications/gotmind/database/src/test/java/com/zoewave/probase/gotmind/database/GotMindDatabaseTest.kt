package com.zoewave.probase.gotmind.database

import androidx.room3.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GotMindDatabaseTest {

    private lateinit var database: GotMindDatabase

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, GotMindDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndReplaceLearnCatalogAtomicallyPreservesHallOfFameAndZenTables() = runTest {
        val scoreDao = database.scoreDao()
        val calmDao = database.calmDao()
        val learnDao = database.learnCatalogDao()

        scoreDao.insertScore(ScoreEntity(value = 9500, timestamp = 1_700_000_000L))
        calmDao.insertSession(
            SessionRecordEntity(
                id = "zen_session_1",
                title = "Morning Breath",
                subtitle = "5 min box breathing",
                durationMinutes = 5,
                timestamp = 1_700_000_100L
            )
        )

        assertEquals(0, learnDao.countLessons())

        learnDao.replaceAllCatalog(
            subjects = listOf(
                LearnSubjectEntity(
                    id = "science",
                    sortOrder = 0,
                    title = "Science",
                    subtitle = "Physics & cosmos",
                    iconType = "science",
                    containerTone = "SURFACE_VARIANT_PRIMARY",
                    defaultLessonId = "ocean_tides"
                )
            ),
            paths = listOf(
                LearnPathEntity(
                    id = "universe",
                    sortOrder = 0,
                    title = "Understanding the Universe",
                    subtitle = "7 lessons",
                    totalLessons = 7,
                    lessonTitlesJson = "[\"Solar System\"]",
                    lessonIdsJson = "[\"ocean_tides\"]",
                    remoteImageUrl = "https://cdn.gotmind.app/v1/assets/img_learn_cosmos_path.8315fcef.webp",
                    isFeatured = true
                )
            ),
            lessons = listOf(
                LearnLessonEntity(
                    id = "ocean_tides",
                    sortOrder = 0,
                    subjectId = "science",
                    categoryLabel = "DAILY DISCOVERY",
                    title = "How Ocean Tides Work",
                    hook = "The Moon gently pulls Earth's oceans.",
                    readMinutes = 2,
                    remoteImageUrl = "https://cdn.gotmind.app/v1/assets/img_learn_ocean_tides.4a8813f6.webp",
                    imageContentDescription = "Ocean shoreline",
                    pointsJson = "[{\"number\":1,\"title\":\"Gravity\",\"body\":\"Tidal bulge\"}]",
                    knowledgeCheckJson = "{\"question\":\"Why two tides?\",\"choices\":[{\"label\":\"Moon + inertia\",\"isCorrect\":true},{\"label\":\"Wind\",\"isCorrect\":false}],\"explanation\":\"Two bulges\"}",
                    zenConnectionTitle = "Listen to Ocean Waves",
                    zenSoundscapeId = "ocean_waves"
                )
            ),
            dailyWords = listOf(
                LearnDailyWordEntity(
                    id = "petrichor",
                    publishDate = "2026-12-21",
                    word = "Petrichor",
                    pronunciation = "/ˈpe.trɪ.kɔːr/",
                    partOfSpeech = "noun",
                    definition = "Earthy scent after rain.",
                    exampleSentence = "Petrichor rose from the trail.",
                    origin = "Greek"
                )
            ),
            crosswords = listOf(
                LearnCrosswordEntity(
                    id = "cw_cosmic_01",
                    title = "Cosmic Tides",
                    difficulty = "Gentle",
                    publishDate = "2026-12-21",
                    width = 5,
                    height = 5,
                    solutionGridJson = "[\"STARS\",\"ORBIT\",\"LUNAR\",\"ATLAS\",\"RAYS.\"]",
                    cluesJson = "{\"across\":[],\"down\":[]}"
                )
            )
        )

        assertEquals(1, learnDao.countLessons())
        assertEquals("ocean_tides", learnDao.observeLessons().first().single().id)
        assertEquals("petrichor", learnDao.observeDailyWords().first().single().id)
        assertEquals("cw_cosmic_01", learnDao.observeCrosswords().first().single().id)

        // Second atomic replacement must swap Learn rows while preserving Hall of Fame & Zen rows
        learnDao.replaceAllCatalog(
            subjects = listOf(
                LearnSubjectEntity(
                    id = "culture",
                    sortOrder = 1,
                    title = "Culture",
                    subtitle = "Rituals & craft",
                    iconType = "culture",
                    containerTone = "SECONDARY_CONTAINER",
                    defaultLessonId = "japanese_chado"
                )
            ),
            paths = emptyList(),
            lessons = listOf(
                LearnLessonEntity(
                    id = "japanese_chado",
                    sortOrder = 0,
                    subjectId = "culture",
                    categoryLabel = "CULTURE",
                    title = "The Art of Japanese Tea (Chado)",
                    hook = "Mindful hospitality.",
                    readMinutes = 2,
                    remoteImageUrl = "https://cdn.gotmind.app/v1/assets/img_learn_japanese_chado.a135ee9b.webp",
                    imageContentDescription = "Matcha bowl",
                    pointsJson = "[]",
                    knowledgeCheckJson = "{\"question\":\"Q\",\"choices\":[],\"explanation\":\"E\"}",
                    zenConnectionTitle = "Listen to Bamboo Rain",
                    zenSoundscapeId = "gentle_rain"
                )
            ),
            dailyWords = listOf(
                LearnDailyWordEntity(
                    id = "komorebi",
                    publishDate = "2026-12-22",
                    word = "Komorebi",
                    pronunciation = "/ko.moˈɾe.bi/",
                    partOfSpeech = "noun",
                    definition = "Sunlight filtering through leaves.",
                    exampleSentence = "Komorebi dappled the moss.",
                    origin = "Japanese"
                )
            ),
            crosswords = emptyList()
        )

        assertEquals(listOf("japanese_chado"), learnDao.observeLessons().first().map { it.id })
        assertEquals(listOf("culture"), learnDao.observeSubjects().first().map { it.id })
        assertEquals(listOf("komorebi"), learnDao.observeDailyWords().first().map { it.id })
        assertTrue(learnDao.observeCrosswords().first().isEmpty())

        // Verify Hall of Fame & Zen session records remain 100% untouched
        val topScores = scoreDao.getTopScores().first()
        assertEquals(1, topScores.size)
        assertEquals(9500, topScores.single().value)

        val zenSessions = calmDao.getAllSessions().first()
        assertEquals(1, zenSessions.size)
        assertEquals("zen_session_1", zenSessions.single().id)
    }
}
