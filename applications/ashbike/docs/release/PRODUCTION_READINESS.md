# AshBike Production Readiness Evaluation

| | |
|---|---|
| **Date** | 26 December 2026 |
| **Commit** | `dbd6c1cd9` (branch `GotMind`) |
| **Mobile** | `0.0.5` (versionCode 5), minSdk 34, targetSdk 37 |
| **Wear OS** | `0.0.1` (versionCode 2), minSdk 35, targetSdk 37 |
| **Method** | Source and docs review, unit tests, merged release manifests, release lint, R8 output |
| **Not done** | No physical device, watch, or Play Console testing. One phone emulator check covers P0-1 and P0-2 only. |

## 1. Verdict

| Target | Verdict |
|---|---|
| **Phone, production** | **Not ready.** Ride saving and distance are fixed but need a field test; the privacy policy does not match the code. |
| **Phone, internal testing** | Reasonable once P0-3 is fixed and a release build passes a smoke test. |
| **Wear OS, any Play track** | **Not ready.** It declares dozens of unrelated health permissions, shows fake data, and its release sync to the phone is broken. |
| **Glasses (XR)** | **Not ready.** Voice control cannot work, and its tests fail. Leave it out of v1. |

The architecture is sound and most fixes are small and local. The main risk is trust: a ride tracker
must not lose or misreport rides, and its privacy statements must be true.

This evaluation disagrees with `PRODUCTION_READINESS_AUDIT.md` ("ready for Production Deployment")
and `FINAL_MAD_AUDIT_v0.0.4.md` ("GREEN LIGHT"). Several of their claims do not hold in the current
code; see [section 6](#6-corrections-to-earlier-docs).

**How findings are labelled**

- **Confirmed**: visible directly in code, build output, or test results.
- **Needs device check**: the code strongly suggests it, but it has not been reproduced.

## 2. Scorecard

| Area | Status | Summary |
|---|---|---|
| Architecture | 🟢 Good | Clear modules, Hilt, StateFlow, shared tracking service |
| Ride data safety | 🟡 Verify | Fixed: ride saved while riding. Needs a long real ride |
| Tracking accuracy | 🟡 Verify | Fixed in code and tests. Needs a field comparison |
| Privacy and policy | 🔴 Blocker | Policy contradicts network and backup behaviour |
| Permissions, phone | 🟡 Fix | Manifest is tidy, but the request flow is wrong |
| Permissions, watch | 🔴 Blocker | Full Health Connect set, `AD_ID`, `RECORD_AUDIO` |
| Feature completeness | 🔴 Blocker | Sensor, NFC, units, and language controls do nothing |
| Database upgrades | 🟠 High | Schema changes will erase rides |
| Release build | 🔴 Blocker | Watch sync breaks under R8; debug-signing fallback |
| Tests | 🟠 High | 3 failures, 3 modules do not compile, no CI |
| Lint | 🟢 Good | 0 errors on both apps |

## 3. P0: fix before production

### P0-1. An interrupted ride is lost completely (fixed, needs a field test)

**Was:** points and totals stayed in memory until Stop, so a crash or kill lost the whole ride.

**Now:** the ride is saved at start, then every 10 points or 15 seconds, checked as each GPS fix
arrives. An unfinished ride is hidden from history and completed on the next launch. The ride and its
points are written in one transaction. The database schema did not change.

**Checked:** on a phone emulator, killing the process mid-ride kept 97 m and 15 points, and the ride
appeared in history after relaunch.

**Limits:** recording does not resume after a kill; the rider must start a new ride. An interrupted
ride with no GPS points is deleted.

### P0-2. Distance, elevation, and calories can be wrong (fixed, needs a field test)

| Was | Now (`RideDistanceTracker.kt`) |
|---|---|
| Moves under 5 m were lost, so slow riding could record no distance | Short moves add up until they count |
| The 30 m accuracy filter never rejected anything | Real GPS accuracy is used; poor fixes and impossible jumps are rejected |
| Missing speed was read as 0 | Speed is worked out from movement |
| Missing altitude was read as 0 | Missing altitude is ignored; changes under 5 m are treated as noise |
| The previous ride's position leaked into the next | Tracking resets at each ride start |
| Calories dropped time while waiting for distance | That time is held and counted once distance arrives |

**Checked:** unit tests cover each case and replay `central_park_variable_speed.gpx` to within 1%.
Emulator rides starting about 2 km apart recorded no distance between them.

**Limits:**

- Climb uses raw GPS altitude, so a sudden altitude error above 5 m still counts.
- On the watch, only the last location of each Health Services batch is used, so batched rides may
  cut corners. The watch changes compile but have not been run.
- The first GPS fix took about 4 seconds after Start on the emulator; movement before it is not counted.

### P0-3. The privacy policy is not accurate
**Confirmed.** `docs/data_and_privacy/PRIVACY_POLICY_PUBLIC.md`

| Policy says | Code does |
|---|---|
| Location is never shared with third parties or sent to external servers | Sends coordinates to OpenWeather when the dashboard loads, and to Yelp for the café search |
| Rider profile is excluded from cloud backup | Profile and settings use DataStore, stored under `files/`. The backup rules exclude only `database` and `sharedpref`. |
| Bluetooth sensors and NFC pairing are supported | Neither is implemented (P0-4) |
| Heart rate is saved to Health Connect | Heart rate is never stored on a ride, so it is never exported |

The policy needs to name OpenWeather and Yelp and describe any Google Maps and geocoding use. The Play
Data safety form must match. Release builds also log location (`HomeViewModel.kt:165`) and the rider's
name, height, and weight (`SettingsViewModel.kt:150`).

**Fix:** correct the policy and Data safety form, exclude the DataStore files from backup, and strip
sensitive logs from release builds.

### P0-4. Visible controls do nothing
**Confirmed.**

| Feature | State |
|---|---|
| Bluetooth sensors | `BleSensorHub.connect()` and scan handlers are empty; `RideSensorFusionEngine` is a stub |
| NFC pairing and tag writing | Both buttons in `BleSensorsRoute.kt` have empty click handlers |
| Heart rate on phone | `BleHeartRateRepository` is a disabled simulator and emits nothing |
| Units | The setting is saved, but the phone UI always shows km/h |
| Language | The setting is saved but unused, and no translations exist |
| Demo mode | Tapping the "e-bike stats" title in the release UI shows a fake connection and a random battery level |

`docs/release/Info.md` also advertises four languages and automatic Health Connect sync. Sync is a
manual action for each ride.

**Fix for v1:** hide unfinished features and the demo toggle, remove the unused Bluetooth, NFC, and
`WRITE_HEART_RATE` permissions, and correct the listing. Restore each when it works.

### P0-5. The location permission flow is wrong
**Confirmed in code; system behaviour needs a device check.** `MainActivity.kt:126`

- `MainActivity` launches the system location prompt on first start. The disclosure dialog is in
  `AshBikeMainScreen`, which appears only **after** permission is granted, so new users do not see it first.
- That dialog is also the only place `POST_NOTIFICATIONS` is requested. In the normal flow, it is
  never requested, so the ride notification may not appear in the notification drawer.
- The prompt asks for fine location alone. Android
  [recommends requesting fine and coarse together](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime);
  some Android 12 releases ignore a fine-only request.
- Users who choose approximate location cannot get past the permission screen.

**Fix:** use one flow: disclosure, then fine and coarse together. Request notifications when the user
first starts a ride.

### P0-6. The Wear OS app cannot be submitted as it is
**Confirmed, except where noted.** This blocks only the watch release.

- The merged release manifest contains the full shared Health Connect set, including reproductive
  health, sleep, and nutrition. It also has `AD_ID`, `RECORD_AUDIO`, `CAMERA`, and
  `FOREGROUND_SERVICE_DATA_SYNC`. Only the phone manifest strips these.
- The watch-face complication always shows a hardcoded **"Last Ride: 12.4 km"**
  (`AshBikeComplicationService.kt`).
- `allowBackup="true"` has no exclusion rules, so watch rides can be backed up, contrary to the policy.
- **Needs device check:** the app requires `BODY_SENSORS`. For apps targeting Android 16 or later, heart-rate access
  [moves to `READ_HEART_RATE`](https://developer.android.com/about/versions/16/behavior-changes-16).
  The permission screen needs every listed permission, so it may block users on Wear OS 6.
- The phone's telemetry opt-out has no equivalent on the watch, which also includes Firebase.

**Fix:** remove the shared health and AI dependencies from the watch build, or strip their permissions;
use real complication data; add backup rules; migrate the heart-rate permission.

### P0-7. Watch sync breaks in release builds, and no release build is proven
**Sync mismatch confirmed in R8 output; not yet reproduced on devices.** No signed-off test result exists in the repository, and
`BLE_HUB_HARDWARE_TEST.md` is blank.

R8 creates two specific problems:

- **Watch-to-phone sync:** rides are sent as Gson JSON, and R8 renames the fields differently in each
  app. For `RideLocationEntity`, the watch sends `a` = `rideId` (text), but the phone reads `a` as `id`
  (a number). Parsing should fail, so the ride is neither saved on the phone nor acknowledged. Debug
  builds are not minified, so they do not show the problem.
- **Weather:** Gson response classes have no keep rules reaching the app, and R8's usage report lists
  several as removed. Weather may fail only in release builds. **Needs device check.**

**Fix:** use `kotlinx.serialization` with explicit names and a payload version, or add
`@SerializedName` and keep rules. Then run the full ride loop on release builds.

## 4. P1: fix before a wide rollout

| # | Finding | Fix |
|---|---|---|
| 1 | **Updates can erase rides.** Destructive migration is enabled and `exportSchema = false`. Harmless at version 1, but the first schema change without a migration deletes history. | Export schemas now, remove the destructive fallback, and test migrations. |
| 2 | **"Delete all" has no confirmation.** One tap in the ride history header erases every ride (`TripSectionHeader.kt:92`). | Add a confirmation or undo. |
| 3 | **Release signing falls back to debug keys** when credentials are missing, with only a console message. That happened in this evaluation. | Fail release bundles unless a local-only flag is set. |
| 4 | **Tests are not green**, and no CI configuration was found. | Repair the tests and require them, plus lint, on every PR. |
| 5 | **Long rides and large histories do extra work.** The full path is copied on the main thread at every GPS update, and history loads every point of every ride. | Append incrementally and use the summary query for lists. |
| 6 | **Health Connect re-sync can duplicate data.** Only the exercise session has a `clientRecordId`; distance and calories do not. Recorded rides are also marked as manual entries. | Add stable IDs to all records and use the correct recording method. |
| 7 | **API keys ship inside the app** (OpenWeather, Yelp, Maps). Keys in an APK can be extracted. | Restrict the Maps key. Proxy OpenWeather and Yelp, or enforce quotas. |
| 8 | **Analytics and crash reporting are on by default**, with no first-run choice. They may start before the saved opt-out is applied. | Decide on opt-in with legal advice for your markets. Disable collection in the manifest until the preference loads. |
| 9 | **Ride duration uses the wall clock**, so a time change mid-ride alters duration and average speed. | Use `elapsedRealtime()`. |
| 10 | **Glasses voice control is broken.** The code requests `RECORD_AUDIO`, which the phone manifest removes. | Remove glasses from v1 or restore and declare the permission. |

## 5. P2: cleanup

- There is no pause control, although the docs describe start, pause, and resume. Add it or correct the docs.
- `startRide()` creates a new `HandlerThread` without stopping the previous one.
- `FakeRitualRepository` is bound in production dependency injection.
- 26 Kotlin files sit in `unused/` folders, and placeholder `Example*Test` files remain on the watch.
- The Bluetooth settings screen has hardcoded English text.
- The release bundle built on 18 December is 56 MB. Check whether the AI and camera dependencies are needed.
- The Health Connect client is an alpha version (`1.2.0-alpha06`). Consider a stable release.
- The privacy policy is a GitHub `blob/main` page, so it changes with every merge. A dedicated page is safer.

## 6. Corrections to earlier docs

| Earlier claim | Current finding |
|---|---|
| "100% passing" unit tests | 3 failures and 3 modules that do not compile |
| Disclosure appears before the system prompt | The system prompt comes first (P0-5) |
| Accuracy threshold protects distance | The filter never rejected a fix; now fixed (P0-2) |
| Speed fallback handles devices without speed | It was unreachable; now fixed (P0-2) |
| Strings are 100% extracted | Hardcoded text remains in the Bluetooth and glasses screens |
| `HEALTH_PERMISSIONS.md`: 13 read and write permissions | The phone app requests 4, all write-only |
| `Permissions.md`: GPS hardware is required | The manifest marks it optional |
| `PHONE_FIELD_TEST_SIGNOFF.md` was created | The file does not exist |

Mark the two older audits as superseded so nobody releases on their conclusions.

## 7. Verification results

This table is from the original evaluation, before the P0-1 and P0-2 fixes. After them, unit tests passed in
`features/main`, `database`, `data`, `apps/mobile`, its home and rides features, and `apps/wear/data`.
The phone debug app built and the Wear app compiled. Lint and release builds were not rerun.

| Check | Result |
|---|---|
| Unit tests | **91 run, 88 passed, 3 failed** |
| Failed | `GlassViewModelTest` (2), `WearRidesViewModelTest` (1) |
| Did not compile | Tests in `apps/wear`, `apps/wear/features/home`, and `apps/wear/features/settings` (missing test dependencies) |
| Phone `lintRelease` | 0 errors, 14 warnings. The `Instantiatable` check is disabled. |
| Wear `lintRelease` | 0 errors, 71 warnings |
| Phone R8 | Succeeded |
| Wear R8 | Succeeded; output shows the sync mismatch in P0-7 |
| Phone release manifest | 4 Health Connect permissions, all write-only; no background location or `AD_ID` |
| Privacy policy URL | Reachable (HTTP 200) |

The passing count overstates coverage. `NotificationPermissionTimingTest` only compares a constant,
`TelemetryConsentTest` only tests its own mocks, and `AshBikeHealthManifestJvmTest` passes when the
manifest is missing. No test covers `BikeForegroundService` itself; its distance,
saving, and recovery logic now has separate tests.

The Crashlytics mapping upload was deliberately skipped.

## 8. What is already good

- Clear module boundaries, with one tracking service shared through platform-specific engines.
- No background location permission, and a correctly typed location foreground service.
- The phone's Health Connect permissions are minimal, with the required privacy-policy intents.
- The wake lock has a time limit and is released when a ride stops.
- Bluetooth decoders are well tested (28 tests) and ready for a real connection layer.
- Backup rules already exclude the phone's ride database.
- Watch rides are acknowledged by the phone after they are saved.

## 9. Recommended path

1. **Reduce v1 to a phone-only GPS ride tracker.** Hide sensors, NFC, glasses, and unfinished settings.
2. **Field-test ride safety and accuracy** (P0-1, P0-2, now fixed in code).
3. **Fix permissions, policy, and listing** (P0-3 to P0-5).
4. **Fix P1 items 1 to 4** before real users have data to lose.
5. **Smoke-test a properly signed release build**, then use the internal and closed tracks.
6. **Use a staged rollout**, watching crashes and ANRs.
7. **Release Wear OS separately** after P0-6 and a sync test between two release builds.

### Release gate

- [x] Process kill mid-ride: ride recovered (emulator)
- [ ] Process kill mid-ride on a physical phone
- [x] GPX replay and slow-riding tests pass
- [ ] One-hour ride compared with a reference device
- [ ] Two-hour ride with the screen off
- [ ] Fresh install: disclosure, location, approximate location, and notification flows
- [ ] Release build: start, stop, history, detail, weather, Health Connect sync
- [ ] All tests compile and pass in CI
- [ ] Release bundle signed with the upload key
- [ ] Privacy policy, Data safety form, and listing match the build
- [ ] Health Connect and foreground service declarations approved in Play Console
- [ ] API keys restricted
