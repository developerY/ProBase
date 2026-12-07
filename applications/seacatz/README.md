# SeaCatz — Android Mobile Application

**SeaCatz** is an ocean-conditions intelligence Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Hilt**, **Room**, and **Ktor**, following the *SeaCatz Product Requirements & Technical Specification v1.0* and *SeaCatz Coastal Intelligence Design System*.

## Architecture & Module Structure

```text
seacatz/
├── gradle/libs.versions.toml      # Centralized Gradle version catalog
├── core/
│   ├── domain/                    # Pure Kotlin/JVM models, canonical SI units, provenance & repository contracts
│   ├── network/                   # Ktor client + isolated Open-Meteo Forecast & Marine DTO adapters
│   └── database/                  # Room entities, DAOs & offline persistence database
├── intelligence/
│   ├── wind/                      # Wind Intelligence analyzer (direction FROM/TOWARD, gusts, freshness)
│   ├── wave/                      # Wave Intelligence analyzer (offshore vs breaking caveats, swell components)
│   ├── tidal/                     # Tidal Intelligence analyzer (mandatory vertical datum, next high/low)
│   ├── water/                     # Water Intelligence analyzer (SST, strict authoritative water-quality checks)
│   ├── marine/                    # Marine Intelligence analyzer (modeled currents, official warnings)
│   ├── weather/                   # Weather Intelligence analyzer (temp, UV, precip vs official alerts)
│   └── forecast/                  # Forecast Intelligence analyzer (24h/3d/7d trends, reversal detection)
├── brain/                         # Pure Kotlin SeaCatz Brain deterministic engine & versioned ActivityRuleBook
├── data/                          # Repositories combining Room offline cache, Open-Meteo live fetch & pilot data
└── app/                           # Compose Material 3 app, Coastal Design System, 5 screens, Onboarding & Settings
```

## Implemented Features

- **5 Primary Destinations**:
  1. **Home (Ocean Dashboard)**: Active warning banner (Hierarchy Level 1), 7-sport selector chips (`Wing Foiling`, `Surfing`, `Kitesurfing`, `Windsurfing`, `Parawing`, `SUP`, `Sailing`), SeaCatz Brain summary card, 6 tappable current-condition cards with Source & Provenance detail bottom sheets, and Forecast Intelligence summary.
  2. **Ocean Map (Explore)**: Search by coast/spot/coordinates, explicit one-time foreground location rationale dialog, filter chips (`Verified spots`, active warning overlay, drop custom pin), interactive Canvas coastal map with AEMET warning boundary and verified vs unverified pins, spot detail sheet, and accessible directory list.
  3. **Forecast (Timelines)**: 24-hour, 3-day, and 7-day horizons with distinct confidence disclosures, Forecast Intelligence & sport outlook card, Wind & Tide dual Canvas chart with mandatory textual summary, and combined 4-column timeline rows.
  4. **Brain (Activity Assessment)**: Warning gate banner (never overridden by favorable scores), assessment hero card with explicit safety notice, positive drivers, limiting/missing drivers, all 7 per-system contribution rows, and deterministic provenance disclosure.
  5. **Safety (Warnings & Prep)**: Official warnings with issuer/severity/validity/source link (or explicit "No warning feed supplied" state — never "All clear"), explicit water-quality missing-reading banner, offline-ready local hazards, Room-persisted sport-specific prep checklists, and trip plan share/local check-in reminder.
- **Supporting Flows**: First-run Onboarding (no account or location permission required), Location Picker & Custom User Pin creation, and Settings & Data Sources (units, light/dark/system theme, provider attribution, cache clearing, safety disclaimer).

## Build & Test Commands

```bash
# Run all JVM & Android unit tests
./gradlew test testDebugUnitTest

# Assemble debug APK
./gradlew assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
