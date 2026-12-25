# GoSwift Documentation Directory

**Last Updated:** 2026-12-23  
**Release Version:** `0.1.0-alpha01` (Mobile `versionCode = 1001`, Wear OS `versionCode = 2001`)  
**Status:** Ready for Google Play Open Testing (Alpha)

Welcome to the GoSwift product documentation root. This directory contains the complete software specification, architecture, regulatory positioning, verification records, and Google Play compliance artifacts for the GoSwift mobile and Wear OS applications (`applications/goswift`).

All active documents are aligned with FDA General Wellness Product guidance, Google Play Health Connect policies, and Android 15/16 (16 KB ELF page size, target SDK 36, local-first backup exclusion) release standards.

## Directory Structure

* **`Architecture/`**: Core software design & mathematical specifications.
    * [`SYSTEM_ARCHITECTURE.md`](Architecture/SYSTEM_ARCHITECTURE.md): Module topology across all 14 Gradle modules (`model`, `database`, `data`, Mobile app + 6 features, Wear OS app + 2 features), Navigation 3 saved-state routing, and data flow.
    * [`PHARMACOKINETICS_MODEL.md`](Architecture/PHARMACOKINETICS_MODEL.md): Complete mathematical specification of `CaffeineDecayEngine`, multi-dose superposition, sleep clearance closed-form projection, past/future timeline continuity, and the weight-based (`5.7 mg/kg` adult) Reference Limit Calculator.
    * [`DATA_PRIVACY_AND_SECURITY.md`](Architecture/DATA_PRIVACY_AND_SECURITY.md): Local-first storage boundaries, Room + Jetpack DataStore backup exclusions, foreground-only 30-day Health Connect clamping, and the compile-time `SanitizedCaffeineContext` AI Privacy Wall.
* **`Requirements/`**: Product & engineering requirements.
    * [`SOFTWARE_REQUIREMENTS.md`](Requirements/SOFTWARE_REQUIREMENTS.md): Software Requirements Specification (SRS) covering pharmacokinetic modeling, Mobile 4-tab UI, Wear OS companion parity, Health Connect 8-permission sync, data portability/deletion, and non-functional release gates.
* **`Regulatory/`**: General Wellness compliance, hazard analysis, and lifecycle governance.
    * [`FDA_STRATEGY.md`](Regulatory/FDA_STRATEGY.md): Rationale mapping GoSwift strictly to FDA's *General Wellness: Policy for Low Risk Devices* guidance, including banned clinical vocabulary controls.
    * [`RISK_MANAGEMENT_PLAN.md`](Regulatory/RISK_MANAGEMENT_PLAN.md): ISO 14971-inspired hazard analysis and verified software mitigations (bounds clamping, deterministic fallback, 30-day HC window, Wear `NonCancellable` persistence).
    * [`SOFTWARE_DEVELOPMENT_PLAN.md`](Regulatory/SOFTWARE_DEVELOPMENT_PLAN.md): Configuration management, R8 minification, and automated CI/E2E release gating (`scripts/test_goswift_e2e.sh`).
* **`QA/`**: Verification & Validation records.
    * [`VERIFICATION_AND_VALIDATION.md`](QA/VERIFICATION_AND_VALIDATION.md): Traceability across 12 JUnit/Robolectric unit test suites (54 unit tests), 2 Compose AndroidTest suites, `lintRelease`, R8 release bundle verification, and the 8-section E2E audit script.
* **`PlayStore/`**: Google Play Console submission copy & legal policies.
    * [`STORE_LISTING.md`](PlayStore/STORE_LISTING.md): Open Testing (`v0.1.0-alpha01`) title, short description, and full feature listing with General Wellness disclaimer.
    * [`HEALTH_CONNECT_DECLARATION.md`](PlayStore/HEALTH_CONNECT_DECLARATION.md): Per-permission justification for all 8 foreground Health Connect permissions and 30-day scope declaration.
    * [`DATA_SAFETY_ANSWERS.md`](PlayStore/DATA_SAFETY_ANSWERS.md): Google Play Data Safety questionnaire answers reflecting local-first storage and in-app deletion controls.
    * **`Legal/`**: Web-facing user legal documents:
        * [`PRIVACY_POLICY.md`](PlayStore/Legal/PRIVACY_POLICY.md): Live end-user Privacy Policy (verified byte-identical against hosted GitHub URL).
        * [`TERMS_OF_SERVICE.md`](PlayStore/Legal/TERMS_OF_SERVICE.md): End-user Terms of Service.
        * [`MEDICAL_DISCLAIMER.md`](PlayStore/Legal/MEDICAL_DISCLAIMER.md): Non-medical General Wellness disclaimer and safety limits notice.
        * [`DATA_DELETION.md`](PlayStore/Legal/DATA_DELETION.md): Step-by-step instructions for in-app one-tap log deletion, Health Connect revocation, and device storage clearing.
    * **`Graphics/`**: Play Store icons and feature graphics.
* **`Archive/`**: Historical planning and migration notes (`Archive/Dev/`, `Archive/GenAI/`, `Archive/MetaMuse/`, `Archive/AGENT_BUILD_SPEC.md`) retained strictly for historical provenance.

## Release Readiness Sign-Off
* [`PUNCHLIST.md`](PUNCHLIST.md): Master engineering punch list tracking Phases 0–11 through Open Testing Alpha hardening.
* [`READINESS.md`](READINESS.md): Final production (Open Testing Alpha) sign-off report with verified build, test, security, and binary metrics.
