# TASK: Fix Settings BLE Permission Gate & Wire v1 BLE Hub + NFC Handover UI

## SYMPTOM OBSERVED ON DEVICE
In Android App Info, "Nearby devices" (BLUETOOTH_SCAN + BLUETOOTH_CONNECT) is already granted, yet AshBike Settings -> Connectivity -> Bluetooth LE still displays:
- "BLE Status: Not Scanning"
- "Bluetooth permissions are denied. Please enable them in settings." + "Open Settings" button

## STEPS (READ BEFORE EDITING)
1. Grep for "Bluetooth permissions are denied" and "BLE Status" across `applications/ashbike` and `features/ble` and read the Settings Connectivity screen and its ViewModel completely.
2. Fix the BLE permission check for Android 14+ (`minSdk 34`):
   - Check ONLY `Manifest.permission.BLUETOOTH_SCAN` and `Manifest.permission.BLUETOOTH_CONNECT` (NEVER check `BLUETOOTH_ADVERTISE`, legacy `BLUETOOTH`, `BLUETOOTH_ADMIN`, or `ACCESS_BACKGROUND_LOCATION`).
   - Re-evaluate permission state on `Lifecycle.Event.ON_RESUME` (via `LifecycleResumeEffect`) so granting permission via "Open Settings" updates the UI immediately on return without restarting the app.
   - Request permissions via `ActivityResultContracts.RequestMultiplePermissions` when tapping Scan, and only fall back to "Open Settings" if permanently denied.
3. Verify the Settings -> Connectivity -> Bluetooth LE and NFC sections render the REAL v1 Multi-Sensor BLE Hub & NFC Handover UI (not a legacy `:features:ble` stub):
   - Live Scan / Stop Scan + discovered sensors with RSSI & profile badges (`HR`, `Power`, `Speed/Cadence`, `Smart Trainer`, `Bike Control`)
   - Saved / Connected sensors with battery %, Connect/Disconnect, Forget, and "Write NFC Tag"
   - Wheel Circumference (mm) picker
   - "Tap NFC Sensor to Pair" action wired to `NfcBleHandoverManager` + `BleSensorHub.connectFromOob(...)`
4. Add/update unit tests proving:
   - Permission helper returns granted when ONLY `BLUETOOTH_SCAN` + `BLUETOOTH_CONNECT` are granted.
   - Returning from Settings (`ON_RESUME` refresh) transitions UI out of the denied state.
5. Run:
   `./gradlew :applications:ashbike:apps:mobile:features:settings:testDebugUnitTest :applications:ashbike:apps:mobile:testDebugUnitTest`
   and `./scripts/test_ashbike_e2e.sh --fast`
   and report exact files changed + verbatim test output.