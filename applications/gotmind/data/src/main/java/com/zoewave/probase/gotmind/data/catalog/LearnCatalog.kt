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

    val dailyDiscoveryLessonId = "ocean_tides"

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
            title = "Why Ocean Tides?",
            hook = "\"Why does the ocean rise and fall regardless of the the weather?\"",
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
        ),
        LearnLesson(
            id = "solar_system",
            subjectId = "science",
            categoryLabel = "Science & Discovery",
            title = "The Solar System",
            hook = "\"Why are the inner planets small and rocky while the outer worlds grew into sweeping gas giants?\"",
            readMinutes = 4,
            imageRes = 0,
            imageContentDescription = "Orbits of the solar system planets",
            points = listOf(
                LearnLessonPoint(
                    number = 1,
                    title = "Born from one spinning cloud",
                    body = "About 4.6 billion years ago, a collapsing nebula flattened into a disk—the Sun lit up at the center, and dust clumped into planets."
                ),
                LearnLessonPoint(
                    number = 2,
                    title = "The frost line divide",
                    body = "Close to the young Sun, only rock and metal could stay solid. Beyond the frost line, ice let Jupiter and Saturn grow massive."
                ),
                LearnLessonPoint(
                    number = 3,
                    title = "The Sun holds 99.8%",
                    body = "Almost all mass in our solar neighborhood sits inside the Sun, keeping everything from Mercury to distant comets in steady orbit."
                ),
                LearnLessonPoint(
                    number = 4,
                    title = "Tiny worlds in harmony",
                    body = "Moons, dwarf planets like Pluto, and icy Kuiper Belt objects round out a remarkably orderly cosmic neighborhood."
                )
            ),
            knowledgeCheck = LearnKnowledgeCheck(
                question = "What allowed Jupiter and Saturn to grow much larger than Earth?",
                choices = listOf(
                    LearnQuizChoice("Cold temperatures beyond the frost line let ice accumulate", true),
                    LearnQuizChoice("They formed billions of years earlier than the Sun", false)
                ),
                explanation = "Beyond the frost line, abundant water, ammonia, and methane ices helped giant cores assemble rapidly and capture gas."
            )
        ),
        LearnLesson(
            id = "stars_born",
            subjectId = "science",
            categoryLabel = "Science & Discovery",
            title = "How Stars Are Born",
            hook = "\"How does a drifting chill cloud of interstellar dust ignite into a blazing sun?\"",
            readMinutes = 5,
            imageRes = 0,
            imageContentDescription = "Nebula dust swirling into stars",
            points = listOf(
                LearnLessonPoint(
                    number = 1,
                    title = "Stellar nurseries",
                    body = "Stars begin inside dense pockets of cold hydrogen gas called molecular clouds, often thousands of times heavier than our Sun."
                ),
                LearnLessonPoint(
                    number = 2,
                    title = "Gravity tips the balance",
                    body = "A gentle shockwave from a nearby exploding star can nudge a gas knot inward, starting a slow gravitational collapse."
                ),
                LearnLessonPoint(
                    number = 3,
                    title = "Heat builds at the core",
                    body = "As matter compresses into a protostar, pressure drives the core temperature toward 15 million degrees Celsius."
                ),
                LearnLessonPoint(
                    number = 4,
                    title = "Fusion lights the sky",
                    body = "Once hydrogen atoms fuse into helium, outward radiation balances gravity—and a steady star begins to shine."
                )
            ),
            knowledgeCheck = LearnKnowledgeCheck(
                question = "What keeps a mature star from collapsing under its own gravity?",
                choices = listOf(
                    LearnQuizChoice("Outward energy from nuclear fusion in its core", true),
                    LearnQuizChoice("Fast orbital motion around nearby planets", false)
                ),
                explanation = "Hydrostatic equilibrium occurs when the inward pull of gravity precisely balances the outward pressure of fusion heat."
            )
        ),
        LearnLesson(
            id = "ancient_egypt",
            subjectId = "history",
            categoryLabel = "History & Civilization",
            title = "How the Nile Shaped Ancient Egypt",
            hook = "\"Why did one of history's longest-lasting civilizations thrive in the middle of a vast desert?\"",
            readMinutes = 5,
            imageRes = 0,
            imageContentDescription = "Calm waters curving gently along the shore",
            points = listOf(
                LearnLessonPoint(
                    number = 1,
                    title = "A predictable annual flood",
                    body = "Unlike wilder rivers, the Nile rose on a reliable rhythm each summer, blanketing fields in rich black silt called kemet."
                ),
                LearnLessonPoint(
                    number = 2,
                    title = "Birth of the solar calendar",
                    body = "Egyptian astronomers tracked the star Sirius alongside the flood cycle, dividing the year into three farming seasons of four months."
                ),
                LearnLessonPoint(
                    number = 3,
                    title = "Natural desert walls",
                    body = "Barren sands on either side protected Egypt from invasion, allowing art, writing, and architecture to evolve steadily."
                ),
                LearnLessonPoint(
                    number = 4,
                    title = "The river as a highway",
                    body = "Currents carried boats north toward the Mediterranean, while steady winds blew sails back south."
                )
            ),
            knowledgeCheck = LearnKnowledgeCheck(
                question = "How did travelers easily sail south upstream on the Nile?",
                choices = listOf(
                    LearnQuizChoice("Prevailing winds pushed sailboats against the gentle current", true),
                    LearnQuizChoice("The river reversed direction every autumn", false)
                ),
                explanation = "This natural two-way transport system unified Upper and Lower Egypt into a connected kingdom."
            )
        ),
        LearnLesson(
            id = "neural_networks",
            subjectId = "technology",
            categoryLabel = "Technology & Innovation",
            title = "How Machines Learn Patterns",
            hook = "\"Instead of following hand-written rules, how does a computer learn to recognize a handwritten letter?\"",
            readMinutes = 4,
            imageRes = 0,
            imageContentDescription = "Connected geometric orbits representing neural patterns",
            points = listOf(
                LearnLessonPoint(
                    number = 1,
                    title = "Examples before rules",
                    body = "Traditional software follows explicit recipes. Machine learning models study thousands of labeled examples to discover statistical patterns."
                ),
                LearnLessonPoint(
                    number = 2,
                    title = "Weighted guesses",
                    body = "Each connection in a neural network holds a number called a weight, controlling how strongly one clue influences the next layer."
                ),
                LearnLessonPoint(
                    number = 3,
                    title = "Learning from errors",
                    body = "After every guess, the system measures how far off it was and nudges its weights slightly in the direction of a better answer."
                ),
                LearnLessonPoint(
                    number = 4,
                    title = "Patterns without understanding",
                    body = "Even impressive models can stumble on rare edge cases because they match learned patterns rather than living in the physical world."
                )
            ),
            knowledgeCheck = LearnKnowledgeCheck(
                question = "What does a neural network adjust during training?",
                choices = listOf(
                    LearnQuizChoice("Numerical weights that shape how clues combine", true),
                    LearnQuizChoice("The physical wiring inside a phone processor", false)
                ),
                explanation = "By gently nudging millions of weights after measuring errors, a model gradually improves its predictions."
            )
        ),
        LearnLesson(
            id = "etymology_roots",
            subjectId = "language",
            categoryLabel = "Language & Words",
            title = "Secret Stories Inside Everyday Words",
            hook = "\"Why is a mistake sometimes called a 'disaster,' and why does 'salary' echo the taste of salt?\"",
            readMinutes = 4,
            imageRes = 0,
            imageContentDescription = "Quiet ceramic cup and natural botanical forms",
            points = listOf(
                LearnLessonPoint(
                    number = 1,
                    title = "Written in the stars",
                    body = "Disaster blends the Italian dis- (bad) and astro (star)—born when people blamed sudden misfortunes on misaligned constellations."
                ),
                LearnLessonPoint(
                    number = 2,
                    title = "Worth its salt",
                    body = "Salary traces back to Latin salarium, connected to the salt allowances once given to Roman soldiers to preserve food."
                ),
                LearnLessonPoint(
                    number = 3,
                    title = "Petrichor's modern poetry",
                    body = "Two Australian scientists coined petrichor in 1964 from Greek petra (stone) and ichor (the mythical fluid in gods' veins)."
                ),
                LearnLessonPoint(
                    number = 4,
                    title = "Living fossils of speech",
                    body = "Every language quietly archives how past generations cooked, sailed, traded, and made sense of the sky."
                )
            ),
            knowledgeCheck = LearnKnowledgeCheck(
                question = "Which language gave us the word 'disaster' meaning 'ill-starred'?",
                choices = listOf(
                    LearnQuizChoice("Italian, from roots meaning bad star", true),
                    LearnQuizChoice("Old Norse, from a storm-god's name", false)
                ),
                explanation = "Disastro entered English in the late 1500s via French from the Italian word for an unlucky alignment of the stars."
            )
        ),
        LearnLesson(
            id = "fibonacci_nature",
            subjectId = "math",
            categoryLabel = "Mathematics & Patterns",
            title = "Why Nature Loves the Fibonacci Sequence",
            hook = "\"Why do pinecones, sunflower seeds, and fern fronds keep landing on the exact same family of numbers?\"",
            readMinutes = 4,
            imageRes = 0,
            imageContentDescription = "Balanced spiral geometry reminiscent of natural growth",
            points = listOf(
                LearnLessonPoint(
                    number = 1,
                    title = "A simple addition rule",
                    body = "Start with 1 and 1, then add the previous two numbers: 1, 1, 2, 3, 5, 8, 13, 21, 34, 55."
                ),
                LearnLessonPoint(
                    number = 2,
                    title = "Packing sunlight efficiently",
                    body = "When new leaves sprout near the golden angle of 137.5 degrees, each avoids shading the one directly beneath it."
                ),
                LearnLessonPoint(
                    number = 3,
                    title = "No wasted gaps",
                    body = "Count the clockwise and counterclockwise spirals on a daisy or pinecone—they're almost always neighboring Fibonacci numbers."
                ),
                LearnLessonPoint(
                    number = 4,
                    title = "Efficiency, not magic",
                    body = "Plants aren't solving equations; natural selection simply favored growth rhythms that give every seed room to thrive."
                )
            ),
            knowledgeCheck = LearnKnowledgeCheck(
                question = "What comes next in the Fibonacci sequence: 5, 8, 13, 21, ...?",
                choices = listOf(
                    LearnQuizChoice("34 (13 + 21)", true),
                    LearnQuizChoice("32 (21 + 11)", false)
                ),
                explanation = "Each new term is simply the sum of the two terms immediately before it."
            )
        ),
        LearnLesson(
            id = "stoic_calm",
            subjectId = "philosophy",
            categoryLabel = "Ideas & Philosophy",
            title = "The Art of Calm Judgment",
            hook = "\"What if peace of mind begins by sorting daily worries into two remarkably small baskets?\"",
            readMinutes = 4,
            imageRes = 0,
            imageContentDescription = "Calm matcha tea ceremony setting symbolizing quiet clarity",
            points = listOf(
                LearnLessonPoint(
                    number = 1,
                    title = "The circle of control",
                    body = "Ancient Stoic thinkers like Epictetus began each morning by separating what is up to us from what lies beyond our hands."
                ),
                LearnLessonPoint(
                    number = 2,
                    title = "Space between event and reaction",
                    body = "Weather, delays, and other people's moods happen on their own. Our pause before responding is where calm lives."
                ),
                LearnLessonPoint(
                    number = 3,
                    title = "Reframing, not suppressing",
                    body = "Calm judgment isn't about hiding feelings—it's noticing them clearly without letting a brief frustration steer the whole day."
                ),
                LearnLessonPoint(
                    number = 4,
                    title = "Evening reflection",
                    body = "A two-minute note on one thing handled well and one thing to try gently tomorrow builds steady clarity over time."
                )
            ),
            knowledgeCheck = LearnKnowledgeCheck(
                question = "What does the Stoic 'dichotomy of control' invite you to focus on?",
                choices = listOf(
                    LearnQuizChoice("Your own choices, attention, and responses", true),
                    LearnQuizChoice("Controlling how other people react to you", false)
                ),
                explanation = "Directing energy toward your own actions frees you from exhausting battles with outcomes you cannot steer."
            )
        ),
        LearnLesson(
            id = "bread_science",
            subjectId = "everyday",
            categoryLabel = "Everyday Knowledge",
            title = "Why Fresh Bread Smells So Good",
            hook = "\"How do flour, water, yeast, and salt transform into hundreds of warm, nutty aroma compounds?\"",
            readMinutes = 3,
            imageRes = 0,
            imageContentDescription = "Warm coastal tones representing everyday curiosity",
            points = listOf(
                LearnLessonPoint(
                    number = 1,
                    title = "Tiny bubbles of patience",
                    body = "As dough rests, yeast digests simple sugars into carbon dioxide gas and gentle floral alcohols that perfume the crumb."
                ),
                LearnLessonPoint(
                    number = 2,
                    title = "The Maillard reaction",
                    body = "Above 140°C in the oven, proteins and sugars rearrange into golden crust pigments and roasted, toasted scent molecules."
                ),
                LearnLessonPoint(
                    number = 3,
                    title = "Caramelization joins late",
                    body = "As the outer crust dries even further, leftover sugars brown cleanly on their own, adding hints of honey and malt."
                ),
                LearnLessonPoint(
                    number = 4,
                    title = "Why waiting helps",
                    body = "A loaf finishes setting its structure as it cools—letting steam settle keeps the inside springy instead of gummy."
                )
            ),
            knowledgeCheck = LearnKnowledgeCheck(
                question = "What chemical reaction creates a loaf's golden, toasted crust aroma?",
                choices = listOf(
                    LearnQuizChoice("The Maillard reaction between sugars and proteins", true),
                    LearnQuizChoice("Condensation freezing moisture inside the crust", false)
                ),
                explanation = "The Maillard reaction is the same delicious browning that perfumes roasted coffee, seared mushrooms, and toasted oats."
            )
        )
    )

    val learningPaths: List<LearnPath> = listOf(
        LearnPath(
            id = "universe",
            title = "Understanding the Universe",
            subtitle = "1. Solar System · 2. How Stars Are Born · 3. Galaxies · 4. Black Holes · 5. Dark Matter · 6. The Big Bang · 7. Open Questions",
            totalLessons = 7,
            lessonTitles = listOf(
                "Solar System",
                "How Stars Are Born",
                "Galaxies",
                "Black Holes",
                "Dark Matter",
                "The Big Bang",
                "Open Questions"
            ),
            lessonIds = listOf(
                "solar_system",
                "stars_born",
                "galaxies",
                "galaxies",
                "galaxies",
                "stars_born",
                "solar_system"
            ),
            isFeatured = true
        ),
        LearnPath(
            id = "human_brain",
            title = "Understanding the Human Brain",
            subtitle = "Memory, focus, sleep & neuroplasticity",
            totalLessons = 6,
            lessonTitles = listOf("Neurons", "Focus & Attention", "Memory Loops", "Sleep Cleaning", "Habits", "Neuroplasticity"),
            lessonIds = listOf("neural_networks", "stoic_calm", "neural_networks", "stoic_calm", "etymology_roots", "neural_networks")
        ),
        LearnPath(
            id = "ocean_wonders",
            title = "The Wonders of the Ocean",
            subtitle = "Tides, currents, deep-sea life",
            totalLessons = 5,
            lessonTitles = listOf("Ocean Tides", "Global Currents", "Coral Reefs", "Deep-Sea Glow", "Coastal Ecosystems"),
            lessonIds = listOf("ocean_tides", "ocean_tides", "ocean_tides", "ocean_tides", "ocean_tides")
        ),
        LearnPath(
            id = "ancient_egypt",
            title = "The Story of Ancient Egypt",
            subtitle = "Nile calendars, hieroglyphs, architecture",
            totalLessons = 6,
            lessonTitles = listOf("The Nile Gift", "Solar Calendars", "Hieroglyphs", "Pyramid Craft", "Daily Life", "Trade Routes"),
            lessonIds = listOf("ancient_egypt", "ancient_egypt", "etymology_roots", "fibonacci_nature", "ancient_egypt", "ancient_egypt")
        ),
        LearnPath(
            id = "understanding_ai",
            title = "Understanding Artificial Intelligence",
            subtitle = "How models learn patterns & limits",
            totalLessons = 5,
            lessonTitles = listOf("Pattern Learning", "Weights & Layers", "Training Data", "Reasoning Limits", "Human Collaboration"),
            lessonIds = listOf("neural_networks", "neural_networks", "neural_networks", "stoic_calm", "neural_networks")
        )
    )

    val vocabularyWords: List<LearnVocabularyWord> = listOf(
        LearnVocabularyWord(
            id = "petrichor",
            word = "Petrichor",
            pronunciation = "/ˈpe.trɪ.kɔːr/",
            partOfSpeech = "noun",
            definition = "The distinctive earthy scent that accompanies rain falling on dry ground—from Greek petra (stone) and ichor.",
            origin = "Greek · coined 1964"
        ),
        LearnVocabularyWord(
            id = "komorebi",
            word = "Komorebi",
            pronunciation = "/ko.moˈɾe.bi/",
            partOfSpeech = "noun",
            definition = "Sunlight filtering gently through tree leaves.",
            origin = "Japanese"
        ),
        LearnVocabularyWord(
            id = "apricity",
            word = "Apricity",
            pronunciation = "/əˈprɪs.ɪ.ti/",
            partOfSpeech = "noun",
            definition = "The gentle warmth of the sun felt on a crisp winter day.",
            origin = "Latin · apricus"
        ),
        LearnVocabularyWord(
            id = "sonder",
            word = "Sonder",
            pronunciation = "/ˈsɒn.dər/",
            partOfSpeech = "noun",
            definition = "The sudden realization that every passerby lives a story as vivid and complex as your own.",
            origin = "Modern coinage"
        )
    )

    val wordOfTheDay = vocabularyWords.first()

    fun lessonById(id: String?): LearnLesson? = lessons.find { it.id == id } ?: lessons.firstOrNull()
    fun getLessonById(id: String?): LearnLesson? = lessonById(id)
}
