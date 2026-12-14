# GoSwift Software Development Plan (SDP)

## 1. Scope
This document outlines the software development lifecycle (SDLC) for the GoSwift application to ensure high quality, traceability, and readiness for future regulatory assessments (e.g., FDA pre-submission, if the product scope expands beyond \"General Wellness\").

## 2. Development Methodology
* **Agile Integration**: Development is structured in rapid iteration cycles, bound by strict unit testing requirements and offline capabilities.
* **Code Repository**: Hosted in a centralized Git repository (`ProBase` monorepo).
* **Continuous Integration (CI)**: All changes must pass a stringent automated shell verification script (`test_goswift_e2e.txt`) that enforces zero binary bloat, prevents Health Connect SDK leakage, and enforces manifest guards.

## 3. Toolchain & Environment
* **Language**: Kotlin 2.x
* **Build System**: Gradle Kotlin DSL.
* **Architecture Frameworks**: AndroidX Jetpack Compose, Hilt (Dagger), Room, Navigation 3, Health Connect.
* **Testing**: JUnit 4, Kotlinx Coroutines Test, MockK, Google Truth.

## 4. Quality Assurance Gate
Code is merged to the mainline ONLY if:
1. It passes `lintRelease` with zero errors.
2. The `Release AAB` meets size limits (under 30MB) and contains stripped symbols.
3. Unit testing coverage explicitly covers edge cases in core pharmacokinetic math.
4. Static reflection tests confirm no physiological data bridges the privacy wall to cloud endpoints.

## 5. Issue Tracking & Traceability
Features, bugs, and regulatory requirements are managed via a centralized punchlist (`PUNCHLIST.md`) mapped against structural V&V tests (as outlined in `VERIFICATION_AND_VALIDATION.md`).
