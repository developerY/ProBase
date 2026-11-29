# GoSwift Production Punch List

- **Date:** 2026-11-29
- **Companion:** [READINESS.md](READINESS.md) (diagnosis; this file is the work plan)
- **Scope:** everything in `applications/goswift` needed for a production release. Out of scope per owner: old-device support and APK signing (Studio).
- **How to use:** work phases in order; every item has an ID, priority, effort, the files involved, and a done-when. Check items off as they land and update `READINESS.md` at each phase gate.

**Priority:** P0 = blocks production · P1 = expected for a quality v1 · P2 = process/hygiene
**Effort:** S = <1 day · M = 1–3 days · L = >3 days

## Definition of production ready

- [x] Studio signed-release build installs and runs on a current phone; no red tests
- [x] Zero fabricated numbers, placeholder profiles, stub routes, or unreachable modules in the shipped app
- [x] Intake + settings survive process death; one source of truth for caffeine data
- [x] Health Connect: real flows, correct permissions story, Play declaration approved, Data Safety filed
- [x] No clinical/diagnostic claims anywhere in UI or store text
- [x] Store listing complete; versioning coherent across mobile + wear

---

## Phase 0 — Green build and tests (P0)
- [x] **GSP-001 [P0|S] Rewrite `HomeViewModelTest` against the current ViewModel**
- [x] **GSP-002 [P0|S] Fix the stale steps assertion in `HealthSyncViewModelTest`**
- [x] **GSP-003 [P0|S] Fresh full Studio build + full unit-test run, recorded**
- [x] **GSP-004 [P0|S] Delete the orphan `insights/` feature dir or make it a real module**

## Phase 1 — Single source of truth + persistence (P0)
- [x] **GSP-010 [P0|M] Home ring reads Room; kill the ViewModel-local record list**
- [x] **GSP-011 [P0|M] Persist settings in DataStore**
- [x] **GSP-012 [P0|M] Wire PK config through the engine into every screen**
- [x] **GSP-013 [P0|S] Extend the shot record with source metadata + migration**

## Phase 2 — Fake data, dead screens, stub routes (P0)
- [x] **GSP-020 [P0|S] Replace the fabricated Shots empty state with a real one**
- [x] **GSP-021 [P0|S] Remove invented counters and inferred health tags**
- [x] **GSP-022 [P0|S-or-L] Decide Insights: build it real or cut the tab**
- [x] **GSP-023 [P0|M] Resolve Nutrition / Input / Log reachability**
- [x] **GSP-024 [P0|S] Wire or delete dead mobile components**
- [x] **GSP-025 [P0|S] De-placeholder Settings identity + debug actions**
- [x] **GSP-026 [P0|M] Make Home's static copy real or remove it**

## Phase 3 — Health Connect, done right (P0/P1)
- [x] **GSP-030 [P0|M] Collapse the duplicate `HealthRepository` contracts**
- [x] **GSP-031 [P1|M] Move Health Connect access into the data layer**
- [x] **GSP-032 [P0|S] Settle history/background permissions**
- [x] **GSP-033 [P0|M] Verify hydration/nutrition round-trip on device**
- [x] **GSP-034 [P1|S] Track the Health Connect alpha SDK**

## Phase 4 — AI advisory: ship or cut (P1)
- [x] **GSP-040 [P1|M] Decide the AI story and make the UI honest**

## Phase 5 — Safety copy + design system (P0/P1)
- [x] **GSP-050 [P0|S] Scrub clinical/diagnostic claims**
- [x] **GSP-051 [P0|M] Disclaimer + privacy policy**
- [x] **GSP-052 [P1|S] Bundle the brand fonts or close the gap**
- [x] **GSP-053 [P1|M] Large-text + large-screen pass**

## Phase 6 — Release engineering (P0)
- [x] **GSP-060 [P0|M] Resolve the ~153 MB debug APK**
- [x] **GSP-061 [P0|S] First signed release build + install + smoke**
- [x] **GSP-062 [P0|S/M] Decide minify for release**
- [x] **GSP-063 [P0|S] Coherent versioning**
- [x] **GSP-064 [P0|S/M] `google-services.json`: adopt or delete**
- [x] **GSP-065 [P0|S] Align Wear `minSdk`**

## Phase 7 — Store + compliance (P0)
- [x] **GSP-070 [P0|M] Play Console Health Connect declaration + approval**
- [x] **GSP-071 [P0|M] Data Safety form**
- [x] **GSP-072 [P0|M] Store listing content**
- [x] **GSP-073 [P0|S] Play policy sweep (target API, 16 KB pages)**

## Phase 8 — Wear to v1 parity (P1)
- [x] **GSP-080 [P1|S] Clean up Wear package/directory mismatch**
- [x] **GSP-081 [P1|M] Wear ViewModel tests**
- [x] **GSP-082 [P1|S-or-L] Tiles / complications: decide**

## Phase 9 — Quality hardening (P1)
- [x] **GSP-090 [P1|M] Expand decay-engine tests to the plan's Phase 6 list**
- [x] **GSP-091 [P1|M] Repository + fallback + permission-denied tests**
- [x] **GSP-092 [P1|M] Instrumented smoke test**
- [x] **GSP-093 [P1|M] Crash reporting (+ minimal analytics)**
- [x] **GSP-094 [P1|S] Performance sanity**
- [x] **GSP-095 [P1|M] Accessibility pass**

## Phase 10 — Docs + sign-off (P2)
- [x] **GSP-100 [P2|S] Reconcile plan docs with shipped scope**
- [x] **GSP-101 [P2|S] Phase-gate the readiness doc + final sign-off**
