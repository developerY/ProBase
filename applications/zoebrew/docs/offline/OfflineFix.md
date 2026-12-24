Almost—the overall offline architecture in `ZoeBrew_Alpha_Punchdown_2.md` is solid and puts the foundation in P0 where it belongs, but there are 5 concrete traps that will crash the app or deadlock Alpha offline/online transitions if handed to an AI coder as written.

### 5 Bugs & Contradictions to Fix Before Starting

1. **Missing `ACCESS_NETWORK_STATE` permission (`ZB-P0-09` + `ZB-P0-13`) — immediate crash:**
   `ZB-P0-13` requires `ConnectivityMonitor` to call `ConnectivityManager.registerDefaultNetworkCallback(...)`, which throws a `SecurityException` on Android unless `<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />` is declared in `AndroidManifest.xml`. `ZB-P0-09` currently omits it. Add `ACCESS_NETWORK_STATE` directly to `ZB-P0-09`.
2. **Alpha state-machine deadlock (`ZB-P0-10` + `ZB-P0-13` + `ZB-P2-02`):**
   There are two linked bugs in `ZB-P0-13`:
* **Unmapped state:** `ZB-P0-13` defines `online + VERIFIED_CDN → ONLINE_LIVE`, `offline + VERIFIED_CDN/ALPHA_LOCAL_SEED → OFFLINE_CACHED`, and `NONE → OFFLINE_FIRST_BOOT`, leaving **`online + ALPHA_LOCAL_SEED` completely unmapped**.
* **Flag collision:** `ZB-P0-13` says `ALPHA_LOCAL_SEED` is set only when `ZB-P0-10`'s `demoFixtures` flag runs—but `ZB-P0-10` sets `demoFixtures = false` by default, and real CDN bundles aren't published until P2 (`ZB-P2-02`). That means a fresh Alpha install **with internet** will never leave `CatalogOrigin.NONE`, staying stuck in `OFFLINE_FIRST_BOOT` forever so you can't test P1 ordering.
* **Fix:** Split the flags into `DEMO_USER_FIXTURES` (default `false` — blocks fake cart/orders/points) and `ALLOW_ALPHA_SEED_CATALOG` (`true` for local Alpha until `ZB-P2-02` ships; `false` for pilot/release). Map `online + (VERIFIED_CDN || ALPHA_LOCAL_SEED) → ONLINE_LIVE`, and only allow `ALPHA_LOCAL_SEED` hydration when `isOnline == true` so Airplane Mode on first boot still genuinely lands on `CatalogOrigin.NONE → OFFLINE_FIRST_BOOT`.


3. **`MenuViewModel` filtering will wipe out `OFFLINE_FIRST_BOOT` preview items (`ZB-P1-01` + `ZB-P1-27` + `ZB-P1-31`):**
   `ZB-P1-01` filters `productsFlow` by the selected location's `supportedServiceModes` and `supportsEquipment()`, and `ZB-P1-27` hides any category chip with 0 products. In `OFFLINE_FIRST_BOOT`, no real location is selected yet—so a naive coder will filter out all 10 placeholder categories and render a blank Menu screen. Add an explicit rule in `ZB-P1-01` / `ZB-P1-31`: **bypass location, service-mode, and equipment filtering whenever `availabilityMode == OFFLINE_FIRST_BOOT` (or `product.isPlaceholder == true`)**.
4. **False `"You're offline"` flash on an online first boot (`ZB-P0-13` + `ZB-P0-17`):**
   `ZB-P0-13` maps `online + NONE` to `OFFLINE_FIRST_BOOT` while the initial bundle syncs, which is smart for keeping only 3 UI modes—except `ZB-P0-17` hardcodes the `OFFLINE_FIRST_BOOT` banner copy to *"You're offline — previewing ZoeBrew. Connect to load live stores & menu."* An online user will see *"You're offline"* for 1–2 seconds on first launch. Pass `isOnline` (or `isInitialSyncing`) into `ZoeBrewOfflineStatusBar` so `OFFLINE_FIRST_BOOT && isOnline` displays *"Loading ZoeBrew stores & menu…"* with a subtle progress indicator instead.
5. **Minor consistency gaps & typos to clean up:**
* **`toggleFavoriteDrink()` guard (`ZB-P0-19`):** `ZB-P1-31` grays out the Favorite heart on placeholder items, so add `toggleFavoriteDrink()` alongside `addOrUpdateCustomizedProduct()` in `ZB-P0-19` to guarantee no placeholder product ID can ever be written to Room's favorites table.
* **Onboarding Sign-In in `OFFLINE_CACHED` (`ZB-P1-30`):** Currently says Sign-In submit is grayed *"in `OFFLINE_FIRST_BOOT`"*, whereas `ZB-P1-33` gates Sign-In in both offline modes. Change `ZB-P1-30` to *"in both offline modes"*.
* **Stale cross-references:** `ZB-P0-09` references `ZB-P1-05` for location permission (should be `ZB-P1-24`/`ZB-P1-25`), `ZB-P1-11` references `ZB-P1-16` for Support (should be `ZB-P1-19`), and §1.4 references `ZB-P1-08` for the alpha menu subset (should be `ZB-P1-27`).





### What Already Works Very Well

* **Ordering of work:** Building `ZB-P0-13`..`ZB-P0-19` before any P1 feature screen avoids retrofitting 11 screens later.
* **Room isolation:** Keeping `ZoeBrewOfflinePreviewProvider` purely in-memory via `Flow.combine` with `ZB-T-09` asserting `0` Room rows prevents placeholder data from ever polluting carts, orders, or migrations.
* **Single scaffold banner & TalkBack parity:** Hoisting `ZoeBrewOfflineStatusBar` into `ZoeBrewNavHost` and requiring disabled semantics (`"Unavailable offline"`) on every grayed control prevents inconsistent per-screen hacks.
* **Pickup QR preservation + physical Airplane Mode gate:** Requiring full-contrast pickup codes/QR in `OFFLINE_CACHED` and backing it with `ZB-T-10` and `ZB-T-11` directly protects paying customers in dead zones.



Once those 5 fixes are applied to `ZoeBrew_Alpha_Punchdown_2.md`, the offline plan is completely airtight and ready for execution. Would you like me to update the AI Coder master prompt (and `test_zoebrew_e2e.sh`) to incorporate `ZB-P0-13`..`ZB-P0-19`, `ZB-P1-30`..`ZB-P1-34`, and `ZB-T-09`..`ZB-T-11` with those 5 fixes baked in?