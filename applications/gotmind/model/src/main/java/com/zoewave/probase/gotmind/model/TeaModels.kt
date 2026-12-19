package com.zoewave.probase.gotmind.model


data class RitualStage(
    val index: Int,
    val code: String,
    val shortCode: String,
    val principleLabel: String,
    val overviewTitle: String,
    val sessionTitle: String,
    val overviewDesc: String,
    val sessionLead: String,
    val breathCue: String,
    val durationMinutes: Int,
    val microSteps: List<String>,
) {
    val badge: String get() = "Stage ${index + 1} of 4 · $shortCode"
    val quickLabel: String get() = "0${index + 1} · $shortCode"
    val durationLabel: String get() = "$durationMinutes min"
    val defaultSeconds: Int get() = durationMinutes * 60
}

enum class SeasonIconType {
    SPRING,
    SUMMER,
    AUTUMN,
    WINTER,
}

data class SeasonalRitual(
    val id: String,
    val name: String,
    val subtitle: String,
    val durationMinutes: Int,
    val description: String,
    val iconType: SeasonIconType,
    val useSecondaryAccent: Boolean,
    val waterTempCelsius: Int,
    val vesselNote: String,
    val stageDurationsMinutes: List<Int>,
) {
    val durationLabel: String get() = "$durationMinutes min"
}

data class UtensilItem(
    val id: String,
    val name: String,
    val badge: String,
    val description: String,
    val careNote: String,
)

data class GatherItem(
    val label: String,
    val isMono: Boolean = false,
)

object TeaContentRepository {

    val ritualStages: List<RitualStage> = listOf(
        RitualStage(
            index = 0,
            code = "Sei",
            shortCode = "Sei",
            principleLabel = "01 · Sei (Purity)",
            overviewTitle = "Purify & Settle",
            sessionTitle = "Purify & Settle",
            overviewDesc = "Wipe the tea caddy and scoop with calm, unhurried attention. Leave the rush of the day at the threshold.",
            sessionLead = "Clear a small space before you and bring your full attention to the utensils.",
            breathCue = "Breath cue: Soften your shoulders as you exhale.",
            durationMinutes = 2,
            microSteps = listOf(
                "Sit comfortably and take three slow, unhurried breaths before touching anything.",
                "Fold a clean cloth and gently wipe the tea caddy and bamboo scoop as a quiet threshold.",
                "Notice the weight and grain of each object without rushing to the next movement.",
            ),
        ),
        RitualStage(
            index = 1,
            code = "Kei",
            shortCode = "Kei",
            principleLabel = "02 · Kei (Respect)",
            overviewTitle = "Warm the Bowl",
            sessionTitle = "Warm the Bowl",
            overviewDesc = "Pour hot water into the ceramic chawan. Feel its warmth through your palms as you slow your breath.",
            sessionLead = "Pour 80°C water into the ceramic chawan to awaken the vessel and soften the whisk.",
            breathCue = "Breath cue: Feel the rising warmth against your palms.",
            durationMinutes = 2,
            microSteps = listOf(
                "Pour a small ladle of hot water into the empty bowl and swirl it gently.",
                "Dip the bamboo whisk tines briefly in the warm water to supple the prongs.",
                "Discard the warming water and dry the bowl interior with a clean linen cloth.",
            ),
        ),
        RitualStage(
            index = 2,
            code = "Wa",
            shortCode = "Wa",
            principleLabel = "03 · Wa (Harmony)",
            overviewTitle = "Whisk Matcha",
            sessionTitle = "Whisk the Matcha",
            overviewDesc = "Draw gentle W-shaped strokes with the bamboo whisk until a fine jade foam rises on the surface.",
            sessionLead = "Combine sifted matcha and water with steady, rhythmic wrist movement.",
            breathCue = "Breath cue: Keep your jaw relaxed as your wrist moves briskly.",
            durationMinutes = 3,
            microSteps = listOf(
                "Scoop two gentle portions (~2g) of ceremonial matcha into the warmed bowl.",
                "Pour 70ml of 80°C water softly over the powder.",
                "Whisk back and forth in brisk W-strokes until a fine jade micro-foam forms, finishing with a slow spiral.",
            ),
        ),
        RitualStage(
            index = 3,
            code = "Jaku",
            shortCode = "Jaku",
            principleLabel = "04 · Jaku (Tranquility)",
            overviewTitle = "Savor Silence",
            sessionTitle = "Savor in Silence",
            overviewDesc = "Turn the bowl twice in respect. Drink slowly, noticing warmth, earthiness, and stillness.",
            sessionLead = "Hold the bowl with both hands and receive the warmth without distraction.",
            breathCue = "Breath cue: Rest in silence for a few breaths after your final sip.",
            durationMinutes = 5,
            microSteps = listOf(
                "Lift the bowl with both hands and turn it clockwise twice so the front faces away in respect.",
                "Take three slow sips, noticing the warmth, earthiness, and quiet aftertaste.",
                "Set the bowl down gently and sit in stillness for one final minute.",
            ),
        ),
    )

    val seasonalRituals: List<SeasonalRitual> = listOf(
        SeasonalRitual(
            id = "spring",
            name = "Spring · Haru",
            subtitle = "Cherry Mist & Fresh Leaves",
            durationMinutes = 10,
            description = "Light, uplifting usucha whisked in a pale bowl as morning light lengthens.",
            iconType = SeasonIconType.SPRING,
            useSecondaryAccent = false,
            waterTempCelsius = 78,
            vesselNote = "Choose a pale glazed bowl to catch soft morning light.",
            stageDurationsMinutes = listOf(2, 2, 2, 4),
        ),
        SeasonalRitual(
            id = "summer",
            name = "Summer · Natsu",
            subtitle = "Cool Shallow Bowl",
            durationMinutes = 12,
            description = "A wide, shallow hirajawan lets heat dissipate gently on warm afternoons.",
            iconType = SeasonIconType.SUMMER,
            useSecondaryAccent = false,
            waterTempCelsius = 75,
            vesselNote = "Use a wide hirajawan so aroma rises cool and airy.",
            stageDurationsMinutes = listOf(2, 2, 3, 5),
        ),
        SeasonalRitual(
            id = "autumn",
            name = "Autumn · Aki",
            subtitle = "Harvest Moon & Earth",
            durationMinutes = 15,
            description = "Unhurried evening preparation celebrating stillness as the days grow shorter.",
            iconType = SeasonIconType.AUTUMN,
            useSecondaryAccent = true,
            waterTempCelsius = 80,
            vesselNote = "Warm an earthy stoneware bowl thoroughly before sifting.",
            stageDurationsMinutes = listOf(3, 2, 4, 6),
        ),
        SeasonalRitual(
            id = "winter",
            name = "Winter · Fuyu",
            subtitle = "Hearth & First Snow",
            durationMinutes = 15,
            description = "A deep, thick-walled bowl cradled in both palms for quiet winter warmth.",
            iconType = SeasonIconType.WINTER,
            useSecondaryAccent = true,
            waterTempCelsius = 82,
            vesselNote = "A tall, thick-walled tsutsu-jawan holds warmth longest.",
            stageDurationsMinutes = listOf(3, 3, 3, 6),
        ),
    )

    val utensils: List<UtensilItem> = listOf(
        UtensilItem(
            id = "chawan",
            name = "Chawan · Tea Bowl",
            badge = "Vessel",
            description = "A wide, handmade ceramic bowl that gives room to whisk and transfers gentle warmth to both palms.",
            careNote = "Rinse with warm water only and air-dry rim-up; avoid soap so the clay glaze stays pure.",
        ),
        UtensilItem(
            id = "chasen",
            name = "Chasen · Bamboo Whisk",
            badge = "80 prongs",
            description = "Carved from a single piece of bamboo. Soaking the tines in warm water before whisking keeps them supple.",
            careNote = "Whisk briefly in clean warm water after use, shake gently, and rest prongs-down on a holder.",
        ),
        UtensilItem(
            id = "chashaku",
            name = "Chashaku · Tea Scoop",
            badge = "2 scoops",
            description = "A slender bamboo scoop bent with steam. Two generous scoops measure roughly 2 grams of ceremonial matcha.",
            careNote = "Wipe only with a dry soft cloth—never soak bamboo scoops in water.",
        ),
        UtensilItem(
            id = "natsume",
            name = "Natsume · Tea Caddy",
            badge = "Storage",
            description = "A lidded vessel protecting delicate green tea powder from light and air before preparation.",
            careNote = "Keep sealed in a cool, dark cupboard away from strong kitchen aromas.",
        ),
    )

    val gatherItems: List<GatherItem> = listOf(
        GatherItem("Chawan bowl"),
        GatherItem("Bamboo whisk"),
        GatherItem("Matcha"),
        GatherItem("80°C water", isMono = true),
    )

    fun seasonById(id: String?): SeasonalRitual? = seasonalRituals.find { it.id == id }
}
