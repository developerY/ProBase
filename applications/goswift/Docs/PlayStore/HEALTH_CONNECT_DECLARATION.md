# Health Connect Permission Declaration

## Permissions Requested
- `android.permission.health.READ_SLEEP`
- `android.permission.health.READ_HEART_RATE_VARIABILITY`
- `android.permission.health.READ_HEART_RATE`
- `android.permission.health.READ_STEPS`
- `android.permission.health.READ_NUTRITION`
- `android.permission.health.WRITE_NUTRITION`

## Feature Justification
GoSwift uses Health Connect data strictly to improve caffeine tracking accuracy.
- **Sleep Data**: Used to project clear-out times relative to wake-up and actual sleep patterns.
- **Heart Rate & HRV**: Used in the optional deterministic decay modifier to represent activity levels influencing clearance rate.
- **Steps & Active Calories**: Used to model baseline metabolic load.
- **Nutrition**: Allows the user to dual-write recorded hydration back to Health Connect so other apps can consume it.

## Alternative Scrutiny
There are no alternatives to Health Connect to access this cross-device telemetry securely on Android.

## Data Isolation
Data is processed entirely on-device and is never shared, sold, or synced with cloud servers for AI modeling.
