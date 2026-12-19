package com.zoewave.probase.gotmind.data.catalog

import com.zoewave.probase.gotmind.model.learn.LearnContainerTone
import com.zoewave.probase.gotmind.model.learn.LearnKnowledgeCheck
import com.zoewave.probase.gotmind.model.learn.LearnLesson
import com.zoewave.probase.gotmind.model.learn.LearnLessonPoint
import com.zoewave.probase.gotmind.model.learn.LearnPath
import com.zoewave.probase.gotmind.model.learn.LearnQuizChoice
import com.zoewave.probase.gotmind.model.learn.LearnSubjectCategory
import com.zoewave.probase.gotmind.model.learn.LearnVocabularyWord

object LearnCatalog {

    val dailyDiscoveryLessonId: String = "ocean_tides"
    val wordOfTheDay: LearnVocabularyWord get() = vocabularyWords.first()

    val allInterests = listOf(
        "Science",
        "Nature",
        "History",
        "Technology",
        "Language",
        "Philosophy"
    )

    val subjects: List<LearnSubjectCategory> = listOf(
        LearnSubjectCategory(
            id = "science",
            title = "Science & Discovery",
            subtitle = "Physics, astronomy, biology, the brain",
            iconType = "science",
            containerTone = LearnContainerTone.SURFACE_VARIANT_PRIMARY,
            defaultLessonId = "galaxies"
        ),
        LearnSubjectCategory(
            id = "history",
            title = "History & Civilization",
            subtitle = "Ancient worlds, inventions, artifacts",
            iconType = "history",
            containerTone = LearnContainerTone.SECONDARY_CONTAINER,
            defaultLessonId = "ancient_egypt"
        ),
        LearnSubjectCategory(
            id = "nature",
            title = "Nature & Environment",
            subtitle = "Oceans, ecosystems, weather, geology",
            iconType = "nature",
            containerTone = LearnContainerTone.SURFACE_VARIANT_PRIMARY,
            defaultLessonId = "ocean_tides"
        ),
        LearnSubjectCategory(
            id = "technology",
            title = "Technology & Innovation",
            subtitle = "Computers, AI, robotics, space",
            iconType = "technology",
            containerTone = LearnContainerTone.SURFACE_CONTAINER_PRIMARY,
            defaultLessonId = "neural_networks"
        ),
        LearnSubjectCategory(
            id = "language",
            title = "Language & Words",
            subtitle = "Etymology, vocabulary, expressions",
            iconType = "language",
            containerTone = LearnContainerTone.SECONDARY_CONTAINER,
            defaultLessonId = "etymology_roots"
        ),
        LearnSubjectCategory(
            id = "culture",
            title = "Art, Music & Culture",
            subtitle = "Architecture, literature, tea traditions",
            iconType = "culture",
            containerTone = LearnContainerTone.SURFACE_VARIANT_PRIMARY,
            defaultLessonId = "japanese_chado"
        ),
        LearnSubjectCategory(
            id = "math",
            title = "Mathematics & Patterns",
            subtitle = "Geometry, probability, number puzzles",
            iconType = "math",
            containerTone = LearnContainerTone.SURFACE_CONTAINER_PRIMARY,
            defaultLessonId = "fibonacci_nature"
        ),
        LearnSubjectCategory(
            id = "philosophy",
            title = "Ideas & Philosophy",
            subtitle = "Critical thinking, ethics, human behavior",
            iconType = "philosophy",
            containerTone = LearnContainerTone.SURFACE_CONTAINER_SECONDARY,
            defaultLessonId = "stoic_calm"
        ),
        LearnSubjectCategory(
            id = "everyday",
            title = "Everyday Knowledge",
            subtitle = "How things work, cooking science, myths",
            iconType = "everyday",
            containerTone = LearnContainerTone.SURFACE_VARIANT_PRIMARY,
            defaultLessonId = "bread_science"
        )
    )

    val lessons: List<LearnLesson> = listOf(
        LearnLesson(
            id = "ocean_tides",
            subjectId = "nature",
            categoryLabel = "Nature & Physics",
            title = "Why Does the Ocean Have Tides?",
            hook = "\"Why does the ocean rise and fall even when the weather is completely calm?\"",
            readMinutes = 4,
            imageRes = 0,
            imageContentDescription = "Crescent moon pulling coastal ocean tides around Earth",
            points = listOf(
                LearnLessonPoint(
                    number = 1,
                    title = "The Moon's gravitational pull",
                    body = "Water on the side of Earth nearest the Moon feels a stronger pull, creating a gentle bulge of high tide."
                ),
                LearnLessonPoint(
                    number = 2,
                    title = "The Sun joins in",
                    body = "Although farther away, the Sun's immense gravity also tugs on Earth's oceans—amplifying tides during full and new moons."
                ),
                LearnLessonPoint(
                    number = 3,
                    title = "Two highs, two lows",
                    body = "As Earth spins once every 24 hours, most coasts pass through two tidal bulges and two low troughs each day."
                ),
                LearnLessonPoint(
                    number = 4,
                    title = "Coastlines shape the rise",
                    body = "Funnel-shaped bays like the Bay of Fundy can experience tidal swings over 15 meters, while open seas shift gently."
                )
            ),
            knowledgeCheck = LearnKnowledgeCheck(
                question = "Which celestial body has the strongest pull on Earth's tides?",
                choices = listOf(
                    LearnQuizChoice("The Moon, because it is much closer to Earth", true),
                    LearnQuizChoice("The Sun, because it has the largest mass", false)
                ),
                explanation = "Even though the Sun is far more massive, the Moon is about 390 times closer—giving it roughly twice the tide-generating force."
            ),
            zenConnectionTitle = "Listen to Ocean Waves",
            zenSoundscapeId = "ocean_waves"
        ),
        LearnLesson(
            id = "japanese_chado",
            subjectId = "culture",
            categoryLabel = "Art & Culture",
            title = "The History of Japanese Chado",
            hook = "\"How did a simple bowl of powdered green tea become a centuries-old philosophy of stillness?\"",
            readMinutes = 5,
            imageRes = 0,
            imageContentDescription = "Ceramic matcha tea bowl with bamboo whisk and gentle curling steam",
            points = listOf(
                LearnLessonPoint(
                    number = 1,
                    title = "Roots in Zen practice",
                    body = "Buddhist monks brought powdered tea from China to Japan in the 12th century to stay alert and serene during long meditations."
                ),
                LearnLessonPoint(
                    number = 2,
                    title = "Sen no Rikyu's simplicity",
                    body = "In the 16th century, tea master Sen no Rikyu moved gatherings out of lavish halls into tiny, humble rooms made of wood and paper."
                ),
                LearnLessonPoint(
                    number = 3,
                    title = "Four guiding principles",
                    body = "Chado rests on wa (harmony), kei (respect), sei (purity), and jaku (tranquility)—values woven into every gesture."
                ),
                LearnLessonPoint(
                    number = 4,
                    title = "One time, one meeting",
                    body = "The phrase ichigo ichie reminds hosts and guests that no exact gathering can ever repeat, inviting quiet presence."
                )
            ),
            knowledgeCheck = LearnKnowledgeCheck(
                question = "What does the tea ceremony phrase 'ichigo ichie' celebrate?",
                choices = listOf(
                    LearnQuizChoice("Each shared moment is unique and unrepeatable", true),
                    LearnQuizChoice("Tea tastes finest when harvested during winter", false)
                ),
                explanation = "Ichigo ichie literally means 'one time, one meeting,' honoring the impermanent beauty of every gathering."
            ),
            zenConnectionTitle = "Listen to Pine Rain",
            zenSoundscapeId = "pine_rain"
        ),
        LearnLesson(
            id = "galaxies",
            subjectId = "science",
            categoryLabel = "Science & Discovery",
            title = "Galaxies: Islands of Stars",
            hook = "\"How can hundreds of billions of stars hold together in a slow, luminous swirl across empty space?\"",
            readMinutes = 5,
            imageRes = 0,
            imageContentDescription = "Minimalist solar system and spiral galaxy illustration",
            points = listOf(
                LearnLessonPoint(
                    number = 1,
                    title = "Bound by gravity",
                    body = "A galaxy is a vast system of stars, gas, dust, and dark matter all tethered together by mutual gravitational attraction."
                ),
                LearnLessonPoint(
                    number = 2,
                    title = "Spiral arms are waves",
                    body = "The graceful arms of the Milky Way aren't solid spokes—they're slow traffic jams of gas where bright young stars form."
                ),
                LearnLessonPoint(
                    number = 3,
                    title = "Three main silhouettes",
                    body = "Astronomers sort most galaxies into spirals like Andromeda, rounded ellipticals, and tangled irregular clouds."
                ),
                LearnLessonPoint(
                    number = 4,
                    title = "Mostly open space",
                    body = "Even when two galaxies slowly collide over billions of years, individual stars almost never touch because the gaps between them are vast."
                )
            ),
            knowledgeCheck = LearnKnowledgeCheck(
                question = "Why don't stars usually crash into one another when two galaxies merge?",
                choices = listOf(
                    LearnQuizChoice("The empty distances between stars are enormous", true),
                    LearnQuizChoice("Magnetic shields push stars away from collisions", false)
                ),
                explanation = "Stars are tiny compared to the light-years separating them, so merging galaxies pass through each other like swarms of distant fireflies."
            ),
            zenConnectionTitle = "Listen to Night Stillness",
            zenSoundscapeId = "night_stillness"
        )
    )

    val learningPaths: List<LearnPath> = listOf(
        LearnPath(
            id = "wonders_of_cosmos",
            title = "Wonders of the Cosmos",
            subtitle = "From planetary nebulae to gravity wells",
            totalLessons = 3,
            lessonTitles = listOf(
                "Why Does the Ocean Have Tides?",
                "Galaxies: Islands of Stars",
                "How Stars Are Born"
            ),
            lessonIds = listOf("ocean_tides", "galaxies", "stars_born"),
            isFeatured = true
        )
    )

    val vocabularyWords: List<LearnVocabularyWord> = listOf(
        LearnVocabularyWord(
            id = "petrichor",
            word = "Petrichor",
            pronunciation = "[PEH-trih-kor]",
            partOfSpeech = "noun",
            definition = "The pleasant, earthy scent produced when rain falls on dry soil or stones.",
            origin = "Coined in 1964 from Greek petra (stone) + ichor (fluid of the gods)."
        ),
        LearnVocabularyWord(
            id = "komorebi",
            word = "Komorebi",
            pronunciation = "[koh-moh-REH-bee]",
            partOfSpeech = "noun",
            definition = "Sunlight filtering through the leaves of trees, creating shifting patterns of light and shadow.",
            origin = "Japanese: tree (ko) + leak (more) + sun (bi)."
        )
    )

    fun lessonById(id: String?): LearnLesson? = lessons.find { it.id == id } ?: lessons.firstOrNull()
    fun getLessonById(id: String?): LearnLesson? = lessonById(id)
}
