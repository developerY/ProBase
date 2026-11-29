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
