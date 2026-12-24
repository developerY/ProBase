# Health Connect Permission Declaration

**Last Updated:** 2026-12-23
**Target Packages:** `com.zoewave.probase.goswift` (Mobile `v0.1.0-alpha01` / `1001` & Wear OS `v0.1.0-alpha01` / `2001`)

## Permissions Requested (8 Foreground Data-Type Permissions)
- `android.permission.health.READ_SLEEP`
- `android.permission.health.READ_HEART_RATE_VARIABILITY`
- `android.permission.health.READ_HEART_RATE`
- `android.permission.health.READ_STEPS`
- `android.permission.health.READ_NUTRITION`
- `android.permission.health.WRITE_NUTRITION`
- `android.permission.health.READ_HYDRATION`
- `android.permission.health.WRITE_HYDRATION`

### Restricted Permissions Explicitly NOT Requested
- `android.permission.health.READ_HEALTH_DATA_HISTORY` — **Not declared or requested.** All Health Connect queries in `HealthConnectRepositoryImpl` enforce a strict 30-day rolling lookback clamp (`resolveSafeWindow`).
- `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` — **Not declared or requested.** Reads and writes occur strictly in the foreground while the user actively views or logs entries in GoSwift.

## Feature Justification (Per Permission)
GoSwift uses Health Connect data strictly to deliver user-visible caffeine, hydration, and sleep-readiness wellness features:
- **`READ_SLEEP`**: Displays recent sleep duration and sleep stage breakdowns (Deep, REM, Light, Awake) on the **Home** and **Health Sync** screens so users can compare their estimated caffeine clearance times against their actual sleep schedule.
- **`READ_HEART_RATE` & `READ_HEART_RATE_VARIABILITY`**: Displays recent resting/latest heart rate (BPM) and HRV (RMSSD ms) on the **Health Sync** dashboard to help users observe personal wellness baselines alongside daily caffeine intake.
- **`READ_STEPS`**: Displays daily step totals on **Home**, **Health Sync**, and the **Wear OS** companion dashboard to contextualize daily activity alongside hydration and energy pacing.
- **`READ_NUTRITION` & `WRITE_NUTRITION`**: Dual-writes logged caffeine servings (`NutritionRecord.caffeine`) and optional quick-logged macro entries (`calories`, `protein`, `carbs`, `fat`) to Health Connect, and reads daily nutrition totals in the **Log → Nutrition** tab so intake stays synchronized across the user's wellness ecosystem.
- **`READ_HYDRATION` & `WRITE_HYDRATION`**: Dual-writes quick-logged water intake (`+250 mL`, `+500 mL`, `+750 mL`) as `HydrationRecord` entries and reads daily fluid volume on **Home**, **Log → Water**, and **Wear OS** against the user's daily hydration goal.

## Least-Privilege & User Control
- GoSwift operates without Health Connect if permissions are declined; core local caffeine decay tracking remains 100% functional.
- Users can grant individual permissions or revoke all GoSwift Health Connect permissions at any time from **Health Sync → Revoke GoSwift Health Connect Permissions** or **Settings → Health Connect Permissions**, as well as via Android's system Health Connect settings (`ACTION_SHOW_PERMISSIONS_RATIONALE` and `VIEW_PERMISSION_USAGE` entry points wired directly into GoSwift).

## Data Isolation & Security
Health Connect data is processed **100% on-device** within a local-first architecture:
- No Health Connect data is persisted to unencrypted external files, included in Android cloud backups (`android:allowBackup="false"`), or transmitted to analytics/ad SDKs.
- A compile-time **AI Privacy Wall** (`SanitizedCaffeineContext`) structurally excludes all Health Connect records (Sleep, Heart Rate, HRV, Steps, Nutrition, Hydration) from ever entering any advisory AI service interface.
