# AshBike Production Readiness Evaluation

| | |
|---|---|
| **Date** | 26 December 2026 |
| **Commit** | `dbd6c1cd9` (branch `GotMind`) |
| **Mobile** | `0.0.5` (versionCode 5), minSdk 34, targetSdk 37 |
| **Wear OS** | `0.0.1` (versionCode 2), minSdk 35, targetSdk 37 |
| **Method** | Source and docs review, unit tests, merged release manifests, release lint, R8 output |
| **Not done** | No physical device, watch, or Play Console testing. Phone emulator checks cover P0-1, P0-2, P0-3, and P0-5 only. |

## 1. Verdict

| Target | Verdict |
|---|---|
| **Phone, production** | **Not ready.** Play Console steps are open, no bundle signed with the real upload key has been tested, and the P0-1 to P0-5 fixes need final checks. |
| **Phone, internal testing** | Reasonable once the updated privacy policy is live and a release build passes a smoke test. |
| **Wear OS, any Play track** | **Nearly ready for internal testing.** Permissions and release sync are fixed (P0-6, P0-7) and the watch screens are finished, but nothing has run on a real watch, and sync has not been run between a real watch and phone. |
| **Glasses (XR)** | **Not shipping yet.** The module is no longer part of the phone app. Its source stays in the repository. |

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
| Privacy and policy | 🟡 Publish | Policy, backup, and logs fixed. Policy must go live; Data safety form must be submitted |
| Permissions, phone | 🟢 Fixed | One flow, checked on an emulator |
| Permissions, watch | 🟢 Fixed | Only what a ride needs; a test guards the full list |
| Feature completeness | 🟡 Verify | Unfinished controls are hidden and their permissions removed |
| Database upgrades | 🟠 High | Schema changes will erase rides |
| Release build | 🟡 Verify | Watch sync and signing fixed. Needs a real watch and phone, both on release builds |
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
- Fixed: on the watch, only the last location of each Health Services batch was used, so batched rides could
  cut corners.
- The first GPS fix took about 4 seconds after Start on the emulator; movement before it is not counted.

### P0-3. The privacy policy is not accurate (fixed in the repo, not yet live)

| Was | Now |
|---|---|
| Policy and in-app text said location is never shared | Both name OpenWeather, Yelp, and Google, with what is sent and when |
| Policy described sensors, NFC pairing, and heart rate export that do not exist | Policy describes only what this version does |
| Profile and settings were backed up to the cloud; the watch app had no backup rules | All app data is excluded from backup and transfer on both apps |
| Release builds logged location, name, height, and weight | Those logs are removed, and release builds strip all debug and info logs |
| No privacy policy link inside the app, which Google Play requires | Linked from the location disclosure and Settings > About |

**Checked:** the phone's minified release code no longer contains the location log messages.

**Still to do, by a person:**

- Merge to `main`. The app and Play Console link to the policy there, so the old text stays live until then.
- Submit the Data safety form using [DATA_SAFETY_FORM.md](DATA_SAFETY_FORM.md).
- Confirm Google Analytics retention is 2 months, as the policy says.
- In the Play Console, untick heart rate in the Health apps declaration. The app no longer requests it.

### P0-4. Visible controls do nothing (fixed, checked on an emulator)

| Was | Now |
|---|---|
| Bluetooth sensor and NFC cards led to empty handlers | Hidden; `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT`, and `NFC` removed |
| Heart rate always showed "-- bpm" | Hidden; `WRITE_HEART_RATE` and the heart rate export removed |
| Bike configuration, Notifications, and Units were disabled controls | Hidden; the app shows km and km/h |
| Tapping "E-bike Stats" started a demo with fake data | E-bike card removed, including its glasses button |
| Start and Stop were both shown, and Start looked like a pause while riding | Only the button that works is shown |
| Listing promised four languages, automatic sync, heart rate, m/s, and barometer use | Those claims are removed from `Info.md` |

The code behind the hidden features is still there. To bring one back, restore its card and its
permission together, and update `scripts/test_ashbike_e2e.sh`, which now fails if the Bluetooth, NFC,
or heart rate permissions ship.

`CAMERA` is removed too. The QR scanner runs in Google Play services and does not need it.

**Limits:** heart rate is not exported to Health Connect. The watch shows it but does not save it with a ride.

### P0-5. The location permission flow is wrong (fixed)

- One flow (`LocationPermissionGate.kt`): disclosure, a deliberate tap, then the system prompt. Nothing
  else on the normal path asks for location first.
- Fine and coarse are requested together.
- Approximate location gets into the app, with a banner explaining that rides cannot be measured and a
  button to switch to precise.
- Notification permission is requested when a ride starts. Recording starts first, so the prompt never
  delays it.

**Checked on an emulator (one recent Android version):** first launch, Not Now, refusing until Android stops asking, approximate,
upgrading to precise without a restart, returning from Settings, and the ride notification.

**Limits:** the app still cannot be used without location, even to view history. With approximate
location, a phone that has no recent position can wait on the GPS screen. Older Android versions,
including 12, were not tested.

### P0-6. Watch permissions and fake data (fixed, checked on an emulator)

| Was | Now |
|---|---|
| About 80 Health Connect permissions, plus `AD_ID`, `RECORD_AUDIO`, `CAMERA`, and `NFC` | Unused AI, health, NFC, and glasses modules removed from the build; `WearManifestTest` fails if any unlisted permission appears |
| `BODY_SENSORS` only, which Android 16 no longer grants to this app | `READ_HEART_RATE` on Android 16 and later, `BODY_SENSORS` before that |
| Every permission was required, so one refusal blocked the app | Only precise location is required; the reason is shown before Android asks |
| Sensors started before permission was given | The tracking service starts only after location is allowed |
| The watch face always showed "Last Ride: 12.4 km" | It shows the last saved ride, or "No rides yet" |
| Firebase collected data with no way to opt out | Analytics and crash reporting are off on the watch |

**Also fixed:** the watch reported unknown altitude as `NaN`, which made the final save of a ride fail.
The ride stayed hidden until the next launch.

**Limits:**

- Crashes on the watch are visible only in Play Console (Android vitals).
- Heart rate is shown but not saved with the ride.
- Fixed: "AshBike Labs" led to placeholder screens and a crash. It is gone; map, elevation, weekly
  distance, and weather now show real data.

### P0-7. Watch sync broke in release builds (fixed in code, needs two real devices)

| Was | Now |
|---|---|
| Rides were sent with field names that R8 shortened differently in each app | One shared format, `RideSyncPayload`, with fixed names and a version number |
| The phone saved in a background task that could be cancelled when its service stopped | Saving and acknowledging finish before the service returns |
| A ride that failed to send was never retried, and "Tap to Sync" did nothing | Unacknowledged rides are resent when the watch app opens, and the button works |
| A resent ride would have replaced the phone's copy, including its Health Connect status | A ride already on the phone is acknowledged and left alone |
| Synced rides, including routes, stayed in the Data Layer | Removed once the phone confirms |
| Weather replies relied on field names that R8 renamed | Those classes are kept |

**Checked:** both minified apps contain the same field names. On emulators, the minified watch app saved a
ride and queued it for the phone, and the minified phone app recorded a ride and loaded live weather. Unit
tests cover the format, resending, and duplicate rides.

**Still to check:** a full ride from a real watch to a real phone, both on release builds. Update both apps
together: a new watch app cannot sync with an old phone app, but it keeps the rides and resends them.

## 4. P1: fix before a wide rollout

| # | Finding | Fix |
|---|---|---|
| 1 | **Updates can erase rides.** Destructive migration is enabled and `exportSchema = false`. Harmless at version 1, but the first schema change without a migration deletes history. | Export schemas now, remove the destructive fallback, and test migrations. |
| 2 | **"Delete all" has no confirmation.** One tap in the ride history header erases every ride (`TripSectionHeader.kt:92`). | Add a confirmation or undo. |
| 3 | **Fixed: release signing fell back to debug keys** when credentials were missing. Packaging a phone or watch release now fails without the upload key (`apps/release-signing.gradle.kts`). `-PashbikeLocalRelease=true` allows a debug-signed local build. | Set up the upload key and sign one bundle with it. |
| 4 | **Tests are not green**, and no CI configuration was found. | Repair the tests and require them, plus lint, on every PR. |
| 5 | **Long rides and large histories do extra work.** The full path is copied on the main thread at every GPS update, and history loads every point of every ride. | Append incrementally and use the summary query for lists. |
| 6 | **Health Connect re-sync can duplicate data.** Only the exercise session has a `clientRecordId`; distance and calories do not. Recorded rides are also marked as manual entries. | Add stable IDs to all records and use the correct recording method. |
| 7 | **API keys ship inside the app** (OpenWeather, Yelp, Maps). Keys in an APK can be extracted. | Restrict the Maps key. Proxy OpenWeather and Yelp, or enforce quotas. |
| 8 | **Analytics and crash reporting are on by default**, with no first-run choice. They may start before the saved opt-out is applied. | Decide on opt-in with legal advice for your markets. Disable collection in the manifest until the preference loads. |
| 9 | **Ride duration uses the wall clock**, so a time change mid-ride alters duration and average speed. | Use `elapsedRealtime()`. |
| 10 | **Glasses are not in this release.** Their voice control needs `RECORD_AUDIO`, which the phone manifest removes. | Before shipping them, restore the module dependency, launch button, and permission, and fix `GlassViewModelTest`. |

## 5. P2: cleanup

- The phone has no pause control, although the docs describe one. The shared service supports it, and the watch uses it.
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
| Disclosure appears before the system prompt | The system prompt came first; now fixed (P0-5) |
| Accuracy threshold protects distance | The filter never rejected a fix; now fixed (P0-2) |
| Speed fallback handles devices without speed | It was unreachable; now fixed (P0-2) |
| Strings are 100% extracted | Hardcoded text remains in the Bluetooth and glasses screens |
| `HEALTH_PERMISSIONS.md`: 13 read and write permissions | The phone app requests 4, all write-only |
| `Permissions.md`: GPS hardware is required | The manifest marks it optional |
| `PHONE_FIELD_TEST_SIGNOFF.md` was created | The file does not exist |

Mark the two older audits as superseded so nobody releases on their conclusions.

## 7. Verification results

This table is from the original evaluation, before the P0 fixes. After them, unit tests passed in
`features/main`, `database`, `data`, `apps/mobile`, its home and rides features, and `apps/wear/data`.
After the P0-6 and P0-7 fixes, tests in `apps/wear`, `apps/wear/features/rides`, and `apps/mobile/data` also pass. Lint was rerun on both apps: 0 errors, with the same warning counts. Phone R8 was rerun after the P0-3 and P0-5 fixes and succeeded.

| Check | Result |
|---|---|
| Unit tests | **91 run, 88 passed, 3 failed** |
| Failed | `GlassViewModelTest` (2), `WearRidesViewModelTest` (1) |
| Did not compile | Tests in `apps/wear`, `apps/wear/features/home`, and `apps/wear/features/settings` (missing test dependencies) |
| Phone `lintRelease` | 0 errors, 14 warnings. The `Instantiatable` check is disabled. |
| Wear `lintRelease` | 0 errors, 71 warnings |
| Phone R8 | Succeeded |
| Wear R8 | Succeeded; output showed the sync mismatch, since fixed (P0-7) |
| Phone release manifest | 3 Health Connect permissions, all write-only (4 at the original evaluation); no background location or `AD_ID` |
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
3. **Publish the policy and submit the Data safety form** (P0-3).
4. **Fix P1 items 1, 2, and 4** before real users have data to lose.
5. **Smoke-test a properly signed release build**, then use the internal and closed tracks.
6. **Use a staged rollout**, watching crashes and ANRs.
7. **Release Wear OS separately** after a sync test between two release builds.

### Release gate

- [x] Process kill mid-ride: ride recovered (emulator)
- [ ] Process kill mid-ride on a physical phone
- [x] GPX replay and slow-riding tests pass
- [ ] One-hour ride compared with a reference device
- [ ] Two-hour ride with the screen off
- [x] Fresh install: disclosure, location, approximate location, and notification flows (emulator)
- [ ] The same flows on a physical phone and on Android 12
- [ ] Release build: start, stop, history, detail, weather, Health Connect sync
- [ ] All tests compile and pass in CI
- [x] Packaging a release without a signing key fails (phone and watch)
- [ ] Release bundle signed with the upload key
- [ ] Privacy policy, Data safety form, and listing match the build
- [ ] Health Connect and foreground service declarations approved in Play Console
- [ ] API keys restricted
