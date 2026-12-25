# GoSwift Software Development Plan (SDP)

- **Last Updated:** 2026-12-23
- **Product Version:** `0.1.0-alpha01` (Open Testing)

## 1. Scope
This document defines the software development lifecycle (SDLC), toolchain, and automated quality gates governing `applications/goswift` (Mobile + Wear OS) within the `ProBase` monorepo.

## 2. Development Methodology & Automated Verification
* **Modular Architecture**: Scoped strictly under `applications/goswift/` across 14 Gradle modules (`model`, `database`, `data`, `features/main`, `apps/mobile` + 6 feature modules, `apps/wear` + 2 feature modules).
* **End-to-End Release Gate**: Every release candidate must pass `./scripts/test_goswift_e2e.sh` with `0 FAIL`, validating compilation, unit tests, release lint, R8 minification, merged manifest security, clinical/placeholder copy scrubbing, Health Connect isolation, AI Privacy Wall reflection invariants, 16 KB ELF page alignment, and live hosted Privacy Policy parity.

## 3. Toolchain & Frameworks
* **Language**: Kotlin 2.x (JVM target 11) with KSP annotation processing.
* **UI & Navigation**: Jetpack Compose (Material 3 & Wear Compose Material 3), Adaptive `NavigationSuiteScaffold`, Jetpack Navigation 3 (`androidx.navigation3`).
* **DI & Persistence**: Dagger Hilt, Room 3 (`androidx.room3` with `BundledSQLiteDriver` and exported v1 and v2 schemas), Jetpack DataStore Preferences.
* **Health Integration**: AndroidX Health Connect Client (`androidx.health.connect.client`).
* **Testing**: JUnit 4, Google Truth, MockK, `kotlinx-coroutines-test`, and Jetpack Compose UI Test (`createComposeRule` / `createAndroidComposeRule`).

## 4. Release Promotion Criteria (Open Testing / Alpha)
A build is eligible for Google Play Open Testing promotion only when:
1. `:applications:goswift:apps:mobile:lintRelease` reports `0 Fatal` and `0 Error` without a `lint-baseline.xml`.
2. Both `:applications:goswift:apps:mobile:bundleRelease` (`versionCode = 1001`) and `:applications:goswift:apps:wear:bundleRelease` (`versionCode = 2001`) succeed with R8 shrinking enabled and produce AAB artifacts under `30 MB`.
3. All mandatory unit test suites across `:data`, Mobile features, and Wear OS features execute and pass (`0` failures), and AndroidTest suites compile cleanly.
4. `./scripts/test_goswift_e2e.sh` completes with `0 FAIL`.

## 5. Traceability
Requirements in [SOFTWARE_REQUIREMENTS.md](../Requirements/SOFTWARE_REQUIREMENTS.md) trace directly to work items in [PUNCHLIST.md](../PUNCHLIST.md), automated checks in [VERIFICATION_AND_VALIDATION.md](../QA/VERIFICATION_AND_VALIDATION.md), and the final release sign-off in [READINESS.md](../READINESS.md).
