Adding **Age** and **Weight** to Settings directly solves the 16–17 vs. 18+ daily limit problem and gives the calculator a grounded way to suggest a weight-scaled reference ceiling. **Height**, however, plays almost no direct role in caffeine elimination—caffeine distribution scales primarily with body mass (or lean body mass), not height—so it is best kept **optional** (or skipped for v1 to keep Settings clean).

### How Each Setting Should Feed the Calculator

| Setting | Role in GoSwift Calculator | Transparent Formula / Reference | V1 Recommendation |
| --- | --- | --- | --- |
| **Age** (years) | Selects teen (16–17) vs. adult (18+) reference ceiling | `16–17`: capped at `100 mg/day` · `18+`: capped at `400 mg/day` | **Include** (integer age, not exact DOB, to minimize sensitive data) |
| **Weight** (`kg` or `lb`) | Scales suggested daily reference limit and optional hydration baseline | Teen: `min(100 mg, 2.5 mg/kg)` · Adult: `min(400 mg, 5.7 mg/kg)` · Hydration ref: `~30 mL/kg` | **Include** with metric/imperial toggle |
| **Height** (`cm` or `ft/in`) | Only useful if computing an estimated lean-mass ratio; does **not** alter hepatic half-life | Optional (do not wire into clearance half-life) | **Optional** or defer to v1.1 to reduce onboarding friction |

### 4 Guardrails Before Adding These Fields

* **Keep them strictly local in DataStore:** Store `ageYears`, `weightKg`, and `heightCm` (in canonical metric units) inside `PreferencesRepository` (DataStore) on-device—never upload them to a server and never add them to `SanitizedCaffeineTrendPayload` so your AI privacy wall and Play Console Data Safety form ("no personal data collected") stay intact.


* **Do not add Health Connect Height/Weight permissions for v1:** Reading weight/height from Health Connect would require adding `READ_WEIGHT` and `READ_HEIGHT` to your manifest and Play Console Health Connect declaration. Keep them as manual local settings for v1 so your 8-permission Health Connect review isn't delayed.


* **Keep outputs as suggestions, not clinical measurements:** Use weight to suggest a **reference daily limit** that updates (or offers to update) the user's daily limit slider, and optionally display `mg/kg` intake intensity—never convert weight into a claimed serum concentration (`mg/dL`) or alter half-life automatically without user control.


* **Let the user override everything:** Always let the user manually adjust `dailyLimitMg` and `halfLifeHours` afterward, and allow leaving Age/Weight blank (falling back to the standard configurable defaults).



### Drop-In Kotlin Contract (`data/caffeine` + DataStore)

```kotlin
package com.zoewave.probase.goswift.data.caffeine

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Optional local-only body profile stored in Jetpack DataStore.
 * PRIVACY WALL: Never serialize into Cloud AI prompts or analytics.
 */
data class UserCalculatorProfile(
    val ageYears: Int? = null,      // Validated range: 16..120
    val weightKg: Double? = null,   // Stored canonically in kg; validated range: 30.0..250.0
    val heightCm: Double? = null    // Optional; stored canonically in cm; validated range: 120.0..230.0
) {
    init {
        ageYears?.let { require(it in 16..120) { "Age must be between 16 and 120." } }
        weightKg?.let { require(it.isFinite() && it in 30.0..250.0) { "Weight must be between 30 and 250 kg." } }
        heightCm?.let { require(it.isFinite() && it in 120.0..230.0) { "Height must be between 120 and 230 cm." } }
    }
}

data class ReferenceLimitSuggestion(
    val suggestedDailyLimitMg: Double,
    val suggestedHydrationTargetMl: Int?,
    val basisLabel: String
)

object ReferenceLimitCalculator {

    /**
     * Computes a non-medical reference daily caffeine limit from optional age and weight.
     * - Ages 16–17: min(100 mg, 2.5 mg/kg) per general adolescent reference guidelines.
     * - Ages 18+ (or unset): min(400 mg, 5.7 mg/kg) per general adult reference guidelines.
     */
    fun suggestReferenceLimits(profile: UserCalculatorProfile): ReferenceLimitSuggestion {
        val isMinorBracket = profile.ageYears != null && profile.ageYears < 18

        val rawLimitMg = when {
            isMinorBracket && profile.weightKg != null ->
                min(100.0, profile.weightKg * 2.5).coerceAtLeast(50.0)
            isMinorBracket ->
                100.0
            profile.weightKg != null ->
                min(400.0, profile.weightKg * 5.7).coerceAtLeast(100.0)
            else ->
                400.0
        }

        // Round to nearest 5 mg for clean slider steps
        val roundedLimitMg = ((rawLimitMg / 5.0).roundToInt() * 5).toDouble()

        val hydrationMl = profile.weightKg?.let { kg ->
            (((kg * 30.0) / 50.0).roundToInt() * 50).coerceIn(1500, 4000)
        }

        val basis = when {
            isMinorBracket && profile.weightKg != null ->
                "General teen reference (ages 16–17, weight-scaled, max 100 mg)"
            isMinorBracket ->
                "General teen reference (ages 16–17, max 100 mg)"
            profile.weightKg != null ->
                "General adult reference (weight-scaled, max 400 mg)"
            else ->
                "Standard adult default (400 mg)"
        }

        return ReferenceLimitSuggestion(
            suggestedDailyLimitMg = roundedLimitMg,
            suggestedHydrationTargetMl = hydrationMl,
            basisLabel = basis
        )
    }
}

```

Would you like the Compose UI section for `SettingsUiRoute.kt` (with metric/imperial unit conversion and an **"Apply suggested limit"** button) plus the matching unit tests?