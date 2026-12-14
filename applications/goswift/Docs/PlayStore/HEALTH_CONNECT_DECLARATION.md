# Health Connect Permission Declaration

## Permissions Requested
- `android.permission.health.READ_SLEEP`
- `android.permission.health.READ_HEART_RATE_VARIABILITY`
- `android.permission.health.READ_HEART_RATE`
- `android.permission.health.READ_STEPS`
- `android.permission.health.READ_NUTRITION`
- `android.permission.health.WRITE_NUTRITION`
- `android.permission.health.READ_HYDRATION`
- `android.permission.health.WRITE_HYDRATION`

## Feature Justification
GoSwift uses Health Connect data strictly to improve caffeine and energy tracking functionality.
- **Sleep Data**: Used to analyze clear-out times relative to actual sleep patterns and provide feedback on potential caffeine disruption.
- **Heart Rate & HRV**: Used to represent baseline physiological states to contextualize caffeine intake across the day.
- **Steps**: Used to model baseline activity levels.
- **Nutrition & Hydration**: GoSwift reads and dual-writes recorded caffeine/fluid intake back to Health Connect so other health apps can utilize the data seamlessly.

## Alternative Scrutiny
There is no viable alternative to Health Connect to securely and privately access cross-device health telemetry on Android.

## Data Isolation & Security
Health data is processed entirely on-device via a strict "Local-First" architecture. It is never shared, sold, or synced with remote servers. If the user opts into the Cloud AI features, a strict "Privacy Wall" ensures that raw health data (Sleep, Heart Rate, HRV, Steps) is stripped out entirely before any telemetry payload is sent to the cloud.
