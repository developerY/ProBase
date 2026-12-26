# GoSwift Release Readiness Report — Open Pre-Alpha Testing

- **Last Updated:** 2026-12-25
- **Release:** `0.1.0-alpha01` — Mobile `versionCode = 1001`, Wear OS `versionCode = 2001` (shared `applicationId = com.zoewave.probase.goswift`)
- **Track:** Google Play Open Testing (Pre-Alpha)
- **Scope:** `applications/goswift` (Mobile + Wear OS apps, 6 mobile features, 2 wear features, `data`, `database`, `model`, `features/main`)
- **Status:** **PHONE: code blockers fixed 2026-12-25; sign-offs below still open. WEAR OS: two-way sync of logs, plus settings from phone to watch, is implemented but NOT yet verified between a real watch and phone**

## Verified Results

| Area | Status | Evidence |
|---|---|---|
| Mobile debug build | Pass | `mobile-debug.apk` = 36 MB (DEX compression enabled) |
| Wear debug build | Pass | `wear-debug.apk` = 40 MB |
| Mobile release (R8) | Pass | `mobile-release.aab` = 10 MB, minify + shrinkResources, `mapping.txt` generated, Nav3 + core engine symbols retained |
| Wear release (R8) | Pass | `wear-release.aab` = 11 MB, minify + shrinkResources |
| Release lint | Pass | Mobile & Wear `lintRelease`: 0 Fatal, 0 Error, no baseline |
| Unit tests | Pass | 77 tests / 17 suites, 0 failures, 0 skipped, zero placeholder assertions |
| Instrumented tests | Pass | `GoSwiftSmokeTest` (5 tests, including Water and Calories without Health Connect permission, and importing queued watch logs, and publishing the phone snapshot) passed on a Pixel 9a; `PhoneSnapshotSyncTest` (1 test) passed on a Wear OS 7 emulator; `CalculatorProfileSectionTest` compiles |
| Caffeine decay engine | Pass | Config validation, multi-dose superposition, past/future timeline continuity, DST/timezone coverage |
| Persistence | Pass | Room v2 (caffeine, water, and meal logs; v1 → v2 upgrade checked on a Pixel 9a) + Jetpack DataStore (PK config, theme, units, calculator profile) |
| Health Connect | Pass | 8 foreground permissions, 30-day clamp, no history/background permissions, rationale + Android 14 usage intents, in-app revoke |
| AI advisory | Pass | 100% on-device deterministic 7-day summary; `SanitizedCaffeineContext` Privacy Wall excludes all HC + profile data |
| Fake / clinical content | Removed | Zero fabricated metrics, fake peripherals, or banned clinical vocabulary in code or Play docs |
| Disclosures | Pass | Launch-time **Open Pre-Alpha Testing** notice (`PreAlphaNoticeDialog`), dismissible General Wellness banner, hosted Privacy Policy link |
| Backup / privacy | Pass | `allowBackup="false"` + `database` and `datastore/` exclusions on Mobile & Wear |
| 16 KB page alignment | Pass | All 64-bit native `.so` files (12) aligned to 16 KB |
| Wear OS | Pass | Shared `CaffeineDecayEngine`, `NonCancellable` quick-log writes, standalone meta-data, `POST_NOTIFICATIONS`, saveable Nav3 back stack |

## Known Warnings (Non-Blocking)
1. `--fast` mode warning (Gradle steps were run separately in Android Studio).
2. `@Ignore` text matches in `Docs/Archive/Dev/*.md` prose only — no ignored tests.
3. AAB has no bundled native debug symbols for prebuilt third-party `.so` files (`libsqliteJni.so`); `ndk.debugSymbolLevel = "FULL"` is configured.

## Remaining Human Sign-Offs
1. Sign release AABs in Android Studio and upload to the Open Testing track (Mobile + Wear).
2. Smoke test on a physical phone and Pixel Watch: log intake → ring updates → force-stop → data persists.
3. Verify Health Connect hydration/nutrition round-trip on a physical device.
4. Check 200% font scale, TalkBack, and tablet/foldable navigation rail.
5. Submit the Health Connect declaration (`PlayStore/HEALTH_CONNECT_DECLARATION.md`), Data Safety form (`PlayStore/DATA_SAFETY_ANSWERS.md`), and store listing (`PlayStore/STORE_LISTING.md`).
6. Push to `main` so the hosted Privacy Policy stays byte-identical (live parity check needs network access).
