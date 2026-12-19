package com.zoewave.probase.gotmind.data.catalog

import com.zoewave.probase.gotmind.model.calm.*

object ZenCatalog {
    const val HERO_MOMENT_OF_CALM_IMAGE_URL = "https://lh3.googleusercontent.com/aida/ALJJyrAVUEoRZ8Ah6UMUk-c8JPwFRksK2z-pWZvB6sXKcZWz0f-w_GrUvy-T7UYRAnG07gD6DHK9y6hEn8CNcpOxbZaJktghtJDtYc7oCQPZLxwf3y9zSFcg4dxKNhLupPLqYlnsiJqvYiUUk4jBF5LwZeuz0GOQ4qzMxAzKpsmA57-I9xG6Pfxp0wWkk6bvlwd3HgajhI8rbothjr8yPVKCIJ0uDkOpJWNWSx8Df0mk80ldhOHmLdDQnLR6420"

    val featuredMeditation = MeditationSession(
        id = "moment_of_calm",
        categoryId = MeditationCategoryId.CALM,
        categoryName = "Calm & Relaxation",
        title = "A Moment of Calm",
        description = "A gentle 5-minute guided meditation to reset and refocus.",
        durationMinutes = 5,
        guidanceSteps = listOf(
            "Settle into a comfortable position and let your shoulders soften.",
            "Take three slow, unhurried breaths—feeling the air enter and leave.",
            "Let any tension in your forehead, jaw, and hands melt downward.",
            "Rest your attention gently on the quiet rhythm of your breath.",
            "When you are ready, bring this calm clarity back into your day."
        )
    )

    val meditationCategories: List<MeditationCategory> = listOf(
        MeditationCategory(
            id = MeditationCategoryId.CALM,
            title = "Calm & Relaxation",
            description = "Reduce the pace of the day, release tension and settle your attention.",
            durationRangeLabel = "3–15 minutes",
            sessions = listOf(
                MeditationSession(
                    id = "softening_shoulders",
                    categoryId = MeditationCategoryId.CALM,
                    categoryName = "Calm & Relaxation",
                    title = "Softening the Shoulders",
                    description = "Let go of physical tension carried from a busy day.",
                    durationMinutes = 5,
                    guidanceSteps = listOf(
                        "Notice where your shoulders rest right now without forcing them.",
                        "With each exhale, allow them to drop a fraction closer to ease.",
                        "Unclench your jaw and soften the space behind your eyes.",
                        "Stay with quiet, unhurried breathing."
                    )
                ),
                featuredMeditation,
                MeditationSession(
                    id = "evening_unwind",
                    categoryId = MeditationCategoryId.CALM,
                    categoryName = "Calm & Relaxation",
                    title = "Evening Unwind",
                    description = "Slow down after work and transition gently into rest.",
                    durationMinutes = 12,
                    guidanceSteps = listOf(
                        "Leave today's unfinished tasks outside this quiet space.",
                        "Feel the weight of your body supported beneath you.",
                        "Breathe out slowly, letting the day settle like dust in still water."
                    )
                )
            )
        ),
        MeditationCategory(
            id = MeditationCategoryId.FOCUS,
            title = "Focus & Clarity",
            description = "Prepare for work, studying or a mentally demanding activity.",
            durationRangeLabel = "3–10 minutes",
            sessions = listOf(
                MeditationSession(
                    id = "clear_mental_desk",
                    categoryId = MeditationCategoryId.FOCUS,
                    categoryName = "Focus & Clarity",
                    title = "Clear Mental Desk",
                    description = "Gather scattered attention into a single, calm anchor.",
                    durationMinutes = 6,
                    guidanceSteps = listOf(
                        "Imagine placing every open mental tab aside for six minutes.",
                        "Choose one clear intention for what comes next.",
                        "Follow ten steady breaths to sharpen quiet focus."
                    )
                ),
                MeditationSession(
                    id = "morning_reset",
                    categoryId = MeditationCategoryId.FOCUS,
                    categoryName = "Focus & Clarity",
                    title = "Morning Clarity",
                    description = "Start with steady attention before checking messages.",
                    durationMinutes = 4,
                    guidanceSteps = listOf(
                        "Sit upright yet relaxed, feeling alert and grounded.",
                        "Notice the crisp sensation of each inhale.",
                        "Carry one calm priority into your morning."
                    )
                ),
                MeditationSession(
                    id = "deep_work_anchor",
                    categoryId = MeditationCategoryId.FOCUS,
                    categoryName = "Focus & Clarity",
                    title = "Deep Work Anchor",
                    description = "A calm 10-minute reset before deep concentration.",
                    durationMinutes = 10,
                    guidanceSteps = listOf(
                        "Relax your gaze or close your eyes softly.",
                        "Notice thoughts arise without chasing them—return to the breath.",
                        "Open your eyes slowly, ready to work with steadiness."
                    )
                )
            )
        ),
        MeditationCategory(
            id = MeditationCategoryId.MINDFULNESS,
            title = "Mindfulness",
            description = "Practice being present, observing thoughts and paying attention without judgment.",
            durationRangeLabel = "5–20 minutes",
            sessions = listOf(
                MeditationSession(
                    id = "noticing_the_breath",
                    categoryId = MeditationCategoryId.MINDFULNESS,
                    categoryName = "Mindfulness",
                    title = "Noticing the Breath",
                    description = "Observe your natural breath just as it is.",
                    durationMinutes = 10,
                    guidanceSteps = listOf(
                        "You do not need to change your breath—simply witness it.",
                        "When the mind wanders, gently welcome your attention back.",
                        "Notice the quiet pause at the end of each exhale."
                    )
                ),
                MeditationSession(
                    id = "open_awareness",
                    categoryId = MeditationCategoryId.MINDFULNESS,
                    categoryName = "Mindfulness",
                    title = "Open Awareness",
                    description = "Let sounds, sensations, and thoughts pass like clouds.",
                    durationMinutes = 15,
                    guidanceSteps = listOf(
                        "Widen your awareness to the space around you.",
                        "Notice sensations without labeling them good or bad.",
                        "Rest in simple presence."
                    )
                ),
                MeditationSession(
                    id = "midday_pause",
                    categoryId = MeditationCategoryId.MINDFULNESS,
                    categoryName = "Mindfulness",
                    title = "Midday Check-In",
                    description = "A five-minute pause to reconnect with the present moment.",
                    durationMinutes = 5,
                    guidanceSteps = listOf(
                        "Feel your feet on the floor and your hands resting softly.",
                        "Ask gently: what am I noticing right now?",
                        "Take one mindful breath before moving on."
                    )
                )
            )
        ),
        MeditationCategory(
            id = MeditationCategoryId.GRATITUDE,
            title = "Gratitude & Positivity",
            description = "Reflect on appreciation, kindness and positive moments.",
            durationRangeLabel = "3–10 minutes",
            sessions = listOf(
                MeditationSession(
                    id = "quiet_appreciation",
                    categoryId = MeditationCategoryId.GRATITUDE,
                    categoryName = "Gratitude & Positivity",
                    title = "Quiet Appreciation",
                    description = "Rest in three simple moments of gratitude from today.",
                    durationMinutes = 5,
                    guidanceSteps = listOf(
                        "Bring to mind one small comfort you experienced today.",
                        "Picture someone whose kindness eased your week.",
                        "Let a warm sense of appreciation settle in your chest."
                    )
                ),
                MeditationSession(
                    id = "gentle_kindness",
                    categoryId = MeditationCategoryId.GRATITUDE,
                    categoryName = "Gratitude & Positivity",
                    title = "Gentle Kindness",
                    description = "Offer calm warmth to yourself and those around you.",
                    durationMinutes = 8,
                    guidanceSteps = listOf(
                        "Breathe in ease, breathe out tension.",
                        "Silently wish yourself steadiness and peace.",
                        "Extend that same quiet wish outward."
                    )
                )
            )
        ),
        MeditationCategory(
            id = MeditationCategoryId.SLEEP,
            title = "Sleep Wind-Down",
            description = "Gentle audio and relaxation sessions to help prepare for bedtime.",
            durationRangeLabel = "5–20 minutes",
            sessions = listOf(
                MeditationSession(
                    id = "drifting_into_rest",
                    categoryId = MeditationCategoryId.SLEEP,
                    categoryName = "Sleep Wind-Down",
                    title = "Drifting into Rest",
                    description = "Slow body release to prepare your mind for sleep.",
                    durationMinutes = 15,
                    guidanceSteps = listOf(
                        "Let your mattress hold your entire weight.",
                        "Soften your feet, calves, hips, and shoulders in turn.",
                        "Allow each exhale to grow a little slower and quieter."
                    )
                ),
                MeditationSession(
                    id = "quiet_night_breath",
                    categoryId = MeditationCategoryId.SLEEP,
                    categoryName = "Sleep Wind-Down",
                    title = "Quiet Night Breath",
                    description = "Unwind racing thoughts before turning off the light.",
                    durationMinutes = 8,
                    guidanceSteps = listOf(
                        "Nothing else needs your attention tonight.",
                        "Follow a gentle 4-second inhale and 6-second exhale.",
                        "Let thoughts drift away on the quiet."
                    )
                ),
                MeditationSession(
                    id = "deep_slumber_calm",
                    categoryId = MeditationCategoryId.SLEEP,
                    categoryName = "Sleep Wind-Down",
                    title = "Deep Slumber Calm",
                    description = "Twenty minutes of steady stillness for restful sleep.",
                    durationMinutes = 20,
                    guidanceSteps = listOf(
                        "Close your eyes and soften your expression.",
                        "Notice the quiet warmth beneath your blanket.",
                        "Rest effortlessly in stillness."
                    )
                )
            )
        )
    )

    val soundscapes: List<SoundscapeItem> = listOf(
        SoundscapeItem(
            id = SoundscapeId.OCEAN_WAVES,
            title = "Ocean Waves",
            imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrC1K0rGXELHKQf-k833CeQ9_Kk2erJLLPvOZFSZSXhQRgL9ghYEyHmfdQSC_KSoTX_tBZQ3_HQ6YVQoe72VDdizEiHV_1SAXScfzhoQAJBiMS-fpgm8rTke6TrsoO4MOoLcmIlpu-7mGg4OTIxDdcxkVB6X_oGMOo5DHVVbwpXArN6dOFNsMTYaj1-UAUnA4RuRqlps8MBzIGzV9fG3aLSU2ss3suZhDMq3ddVIDegQ3NJI-LUqBOPbXg"
        ),
        SoundscapeItem(
            id = SoundscapeId.RAIN,
            title = "Rain",
            imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrA3ce4esWWhyWOlLmev4E33_Ja9_QnG7N-j1G5BM_hh50X_bK2qFFdqMUcJvkg5H2_oNy7qBdO8B-E9HKHCQ__Qi4c4zjOHTCXbt1s5YiWA5FI7gNbejeb3jLkbcgDyXpUiqIyqipzekek9Rk_rdsgtIEnh6n3jVuL90Hn-mmhsoSPkUpgN9aOOzJcVBMsSM1X2LHaaAUPxjZsWSAlgATPWdfYIqLxG_zl8bo8bhvgq1AZ0"
        ),
        SoundscapeItem(
            id = SoundscapeId.FOREST,
            title = "Forest",
            imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrB8ZM6ra484GM2-kBInJYqV0WEhef3YRMIxH--80gGdRMNH2Gl5S5z86_GPgt-2xEyMHJyPNiT29BV0MIZz4ZOw6swiaCTx6AHWoqoXKy1c7Xcrc_gyCEiqD-PczMADhdV7RmfjXLbQIH_28E_qfqnFxC2I2OHPahklRm_l95cmwhOsHHRJ2FHOiKWAizyKZDBpdtn4Q4-9cfCIkCaSy_-xuic1Gb73U78eJxVPB6is3kLHYBY"
        ),
        SoundscapeItem(
            id = SoundscapeId.GENTLE_RAINFALL,
            title = "Gentle Rainfall",
            imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrAlMSKS4XEoYDwK4K3DYU6CcRnwpt-zVB43VqVqiyzNwwVxqKNaSdM2m-LXlaU_ATFm_PgNiH-9_fRlh8Ai0TU36CYH3jHLJvZTS2aw1JTmcdb18kRTyESf0Db3s2wGUP5vxUm4jW33KzskydP4DaPN76CGHcx15mlkN0uSMYQ1Xz1rrgd1nkS9g4DcHucYJpDMogvI1qU2MSmmm2fzIa219NnIDBJ5I38y3lFZQHEXprQK4lzn7g-n6nJf0krr"
        ),
        SoundscapeItem(
            id = SoundscapeId.WATER_STREAM,
            title = "Water Stream",
            imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrC-YOOjJuWvHYKwLUg4PnZ4OCrxMu314QcvVu27Ba9xCi4xFB-FSM8_Cs2Xc_adV3PaV1eiV-l-87GB8_jmj7pFyoAyNtKmJx93cdNSagxcr7tUWgHvJyv81XQbwxIgsoxmtFKWLTPq6AetgWxB745b0XLobhG7bgqGMS5ghjXggXgh-pJaa0bK75fKr7r0OClwLqYTzfZiDN-BJIxg-rKJA-5_FkIngXsLFep5Jx9efc7JQDfT9bg5S70M"
        ),
        SoundscapeItem(
            id = SoundscapeId.NIGHT_AMBIENCE,
            title = "Night Ambience",
            imageUrl = "https://lh3.googleusercontent.com/aida/ALJJyrDRFJ1V7zdW9N026sYsCdMdz9CYPfOsv6j2RXmXUWQB65JuEfpc9xJgq-RZvt8tLlJZnyqrvsELOBAP-70NbKSC7H6d7IvQQ2SuvrEC-gKovEKomLgy16shJ8ORt9UqQbsZyCHsEJodnjuhAdWgTdzDeuwvnrew4bF09ROznUm1oJNIzzm8aN8opJzChFq763ZrUV68isZ7x3nD99nJ2K68iFh4XD3OaIv4ez_GebBkB5AKnbQYrjUNGCwi6Q"
        )
    )

    val mindfulnessExercises: List<MindfulnessExercise> = listOf(
        MindfulnessExercise(
            id = "54321",
            name = "5-4-3-2-1",
            subtitle = "Notice things through your senses",
            nextActionLabel = "Next sense",
            steps = listOf(
                MindfulnessStep(
                    "Notice 5 things you can see",
                    "Look slowly around you. Let your eyes rest on five everyday details—shapes, light, or colors."
                ),
                MindfulnessStep(
                    "Notice 4 things you can feel",
                    "Feel the chair beneath you, the texture of your sleeve, or cool air on your hands."
                ),
                MindfulnessStep(
                    "Notice 3 things you can hear",
                    "Listen for distant traffic, a quiet hum, or birds outside without naming them good or bad."
                ),
                MindfulnessStep(
                    "Notice 2 things you can smell",
                    "Take a gentle breath and notice any subtle scent in the room or fresh air."
                ),
                MindfulnessStep(
                    "Notice 1 thing you can taste",
                    "Rest your attention on the simple sensation in your mouth, then take one slow breath."
                )
            )
        ),
        MindfulnessExercise(
            id = "bodyscan",
            name = "Body Scan",
            subtitle = "Gently direct attention through the body",
            nextActionLabel = "Next step",
            steps = listOf(
                MindfulnessStep(
                    "Soften your forehead and jaw",
                    "Let your eyebrows drop and unclench your teeth."
                ),
                MindfulnessStep(
                    "Drop your shoulders",
                    "Notice if they are lifted toward your ears and let them settle down."
                ),
                MindfulnessStep(
                    "Rest attention on your hands and feet",
                    "Feel the weight of your body supported right where you are."
                )
            )
        ),
        MindfulnessExercise(
            id = "thoughts",
            name = "Thought Observation",
            subtitle = "Notice thoughts without following them",
            nextActionLabel = "Next step",
            steps = listOf(
                MindfulnessStep(
                    "Watch a thought arrive",
                    "Imagine each thought as a leaf floating past on a calm stream."
                ),
                MindfulnessStep(
                    "Let it pass without chasing it",
                    "You do not need to solve or judge it—just notice it is there."
                )
            )
        ),
        MindfulnessExercise(
            id = "listening",
            name = "Mindful Listening",
            subtitle = "Pay attention to surrounding sounds",
            nextActionLabel = "Next step",
            steps = listOf(
                MindfulnessStep(
                    "Listen to the farthest sound",
                    "Reach your attention outward to the quietest sound in the distance."
                ),
                MindfulnessStep(
                    "Listen to the closest sound",
                    "Notice the rhythm of your own breathing or a nearby hum."
                )
            )
        ),
        MindfulnessExercise(
            id = "gratitude",
            name = "Gratitude Moment",
            subtitle = "Reflect on three things you appreciate",
            nextActionLabel = "Next step",
            steps = listOf(
                MindfulnessStep(
                    "First appreciation",
                    "Think of one small comfort from today—a warm drink, a quiet moment, or a kind word."
                ),
                MindfulnessStep(
                    "Second appreciation",
                    "Bring to mind a person or place that helps you feel grounded."
                ),
                MindfulnessStep(
                    "Third appreciation",
                    "Notice one thing your body or mind helped you do today."
                )
            )
        ),
        MindfulnessExercise(
            id = "walking",
            name = "Mindful Walking",
            subtitle = "Guided attention while walking",
            nextActionLabel = "Next step",
            steps = listOf(
                MindfulnessStep(
                    "Feel each footstep",
                    "Notice the heel lifting, moving forward, and meeting the ground."
                ),
                MindfulnessStep(
                    "Match your pace to your breath",
                    "Walk a little slower than usual and feel the air as you move."
                )
            )
        )
    )

    val mindModePrompts: List<MindPrompt> = listOf(
        MindPrompt(
            id = "single_priority",
            title = "Single Clear Intention",
            prompt = "What is the one thing that truly deserves your calm focus over the next hour?",
            tag = "Clarity · 2 min"
        ),
        MindPrompt(
            id = "mental_declutter",
            title = "Mental Unload",
            prompt = "Name one worry you can set down for today—and one small step you can take tomorrow.",
            tag = "Reflection · 3 min"
        ),
        MindPrompt(
            id = "compassionate_reframe",
            title = "Kind Perspective",
            prompt = "If a close friend were in your shoes right now, what steady encouragement would you offer them?",
            tag = "Perspective · 2 min"
        )
    )

    val quietBackgroundSounds: List<String> = listOf(
        "Gentle Rain",
        "Ocean Waves",
        "Forest",
        "Water Stream",
        "Night Ambience",
        "None"
    )
}