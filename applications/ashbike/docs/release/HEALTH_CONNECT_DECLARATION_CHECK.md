# Google Play Console: Health Connect Declaration Audit

This document serves as the final truth for the Health Connect permissions actively bundled into the AshBike Mobile Release App Bundle (.aab). 
It was generated from the merged release AndroidManifest.xml in November 2026 and updated by hand in December 2026 when heart rate was removed.

**App Version:** v0.0.5 (Build 5)
**Date Generated:** November 22, 2026

## 1. Verified Release Permissions
The following table reflects the EXACT 3 Health Connect permissions (`WRITE` ONLY) that Google Play Console will detect when this App Bundle is uploaded. All `READ_*` permissions and other data types have been stripped to comply with Google Play policies (since AshBike exports rides to Health Connect and displays local data in-app).

| Data Type | Permission | Justification for Play Console Declaration |
|---|---|---|
| **Distance** | `WRITE_DISTANCE` | Syncs completed bike ride distance to Health Connect so users can track their cycling mileage over time alongside other fitness apps. |
| **Exercise Session** | `WRITE_EXERCISE` | Logs structured cycling workouts (ExerciseSession) to Health Connect so users can review their ride history in Health Connect. |
| **Calories Burned** | `WRITE_TOTAL_CALORIES_BURNED` | Saves estimated energy expenditure for tracked bike rides to Health Connect. |

## 2. Privacy Policy Configuration Verification
The merged manifest has been verified to include the mandatory Health Connect privacy intent handlers.

- `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE` (Present)
- `android.intent.action.VIEW_PERMISSION_USAGE` (Present)
- `android.permission.START_VIEW_PERMISSION_USAGE` (Present on alias)
- `android.intent.category.HEALTH_PERMISSIONS` (Present on alias)

## 3. Play Console Action Required (PENDING HUMAN VERIFICATION)
Before clicking "Send for review" on the Google Play Console:

1. **Verify Checkboxes:** Navigate to **App content → Health apps**. Ensure only the 3 `WRITE` permissions in the table above (Distance, Exercise Session, Calories Burned) are checked. Ensure `Heart Rate` is UNCHECKED; it was removed in December 2026 because the app never writes it. Ensure `CyclingPedalingCadence` is UNCHECKED (do NOT check `CyclingPedalingCadence` because the manifest declares `WRITE_EXERCISE`, not `WRITE_CYCLING_PEDALING_CADENCE`). Ensure `Steps`, `Sleep`, `Hydration`, `Speed`, `Elevation`, and `Weight` are UNCHECKED.
2. **Copy Justifications:** Paste the exact justification text from the table above into the corresponding text boxes in the Play Console declaration form.
3. **Verify Privacy Policy URL:** Ensure the exact URL displayed in **App content → Privacy policy** perfectly matches the URL opened when the Android 14 Health Connect settings screen invokes the privacy intent.
4. **Confirm Declaration Status:** Ensure the Health apps declaration status reads **Approved**.
