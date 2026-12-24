**This is ready to hand off—it works cleanly for offline and resolves all five blockers from the previous draft.** Every state transition is now completely mapped, the fresh-install Airplane Mode path no longer deadlocks Alpha, and the offline foundation sits in P0 where every P1 screen can build directly on it.

### What Landed Cleanly

* **Manifest permission (`ZB-P0-09`):** `ACCESS_NETWORK_STATE` is now explicitly required alongside `ConnectivityManager.registerDefaultNetworkCallback`, preventing the immediate `SecurityException`.
* **No Alpha deadlock (`ZB-P0-10`, `ZB-P0-13`):** Splitting `DEMO_USER_FIXTURES` from `ALLOW_ALPHA_SEED_CATALOG`, mapping `online + ALPHA_LOCAL_SEED → ONLINE_LIVE`, and deferring the alpha seed until the first online moment lets you test both `OFFLINE_FIRST_BOOT` in Airplane Mode and full P1 ordering online.
* **No blank Menu in preview (`ZB-P1-01`, `ZB-P1-27`):** Both items explicitly bypass location/equipment filtering and chip-hiding in `OFFLINE_FIRST_BOOT` so all 10 placeholder categories stay visible.
* **No false offline banner on online first boot (`ZB-P0-17`):** `ZoeBrewOfflineStatusBar(availabilityMode, isOnline)` now renders *"Loading ZoeBrew stores & menu…"* with a progress indicator when `OFFLINE_FIRST_BOOT && isOnline`.
* **Consistency & cross-references (`ZB-P0-19`, `ZB-P1-30`, `ZB-T-09`):** `toggleFavoriteDrink()` is guarded and tested against `isPlaceholder`, Onboarding Sign-In is consistently gated in both offline modes, and the stale task ID references are fixed.



### 3 Small Edge Cases Worth Tightening (Especially for a Weak AI Coder)

* **Pass one combined state in `ZB-P0-18`:** `ZB-P0-17` passes `(availabilityMode, isOnline)` into `ZoeBrewOfflineStatusBar`, while `ZB-P0-18` only mentions collecting `availabilityModeFlow`. Expose a single `data class AvailabilityState(val mode: AppAvailabilityMode, val isOnline: Boolean)` from `ZoeBrewCatalogSyncRepository` so `ZoeBrewNavHost` collects one flow—and have `ZoeBrewOfflineActionButton` show *"Loading menu…"* instead of *"Connect to the internet…"* when `mode == OFFLINE_FIRST_BOOT && isOnline`.
* **Avoid a slow Alpha first-boot backoff loop (`ZB-P0-15`):** Because real `.kpkg` bundles aren't published to the CDN until P2 (`ZB-P2-02`), running multi-step exponential backoff on a CDN 404 before falling back to `seedLockedIfEmpty()` will leave Alpha testers stuck on *"Loading ZoeBrew stores & menu…"* for 10–15 seconds on first launch. Add a one-line note to `ZB-P0-15`: only retry transient IO/5xx errors, and fall back to `ALPHA_LOCAL_SEED` immediately on 404 when `ALLOW_ALPHA_SEED_CATALOG = true`.
* **Two minor cleanup nits:** `ZB-P0-02` says *"all 5 existing + 5 new feature modules"* (it's **3** existing—`onboarding`, `home`, `locations`—plus **5** new = 8 feature modules), and `ZB-P0-19` is slightly safer if it also rejects `location.isPlaceholder` inside `selectLocationAndMode()` alongside cart adds and favorites.



None of those three require restructuring anything—they are one-line clarifications you can drop straight in before updating the AI coder prompt and `test_zoebrew_e2e.sh`. Would you like me to regenerate the AI Coder master prompt and `test_zoebrew_e2e.sh` synced to `ZoeBrew_Alpha_Punchdown_3.md`?