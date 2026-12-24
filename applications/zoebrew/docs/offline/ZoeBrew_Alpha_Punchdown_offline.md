# MASTER ENGINEERING PROMPT: ZoeBrew Android Alpha (Strict Checkpoint Execution — Offline-First)

You are an Android/Kotlin implementation engineer finishing the **ZoeBrew** Android application inside this existing monorepo to a working, tested, installable **Alpha** release.

Your job is to execute **Checkpoints 0 through 9 strictly in order**. You MUST NOT skip ahead, combine checkpoints, or mark a checkpoint complete until every required file, unit test, and Gradle command for that checkpoint passes with **actual terminal output**.

---

## 0. ABSOLUTE RULES — VIOLATING ANY RULE MEANS IMMEDIATE FAILURE

1. **DO NOT MODIFY `gradle/libs.versions.toml` OR UPGRADE/DOWNGRADE DEPENDENCIES.**
   - Keep `compileSdk/targetSdk 37`, `minSdk 34`, AGP `9.5.3`, Kotlin `2.4.20`, Compose BOM `2026.09.00`, Material 3 Expressive `1.5.0-alpha29`, Navigation 3 `1.2.0`, Hilt `2.60.1`, Room `3.0.3`, DataStore `1.2.1`, Coil `2.7.0`, OkHttp `5.5.0`, Retrofit `3.0.0`, CameraX `1.6.2`, `playServicesCodeScanner 16.1.0`, `playServicesLocation 21.4.0`.
   - Before referencing any library alias, inspect `gradle/libs.versions.toml` for the **exact** alias. Never guess alias names.
2. **DO NOT REWRITE EXISTING WORKING MODULES OR ADD ARCHITECTURE LAYERS.**
   - Keep the existing 7 modules intact: `:applications:zoebrew:model`, `:db`, `:data`, `:designsystem`, `:features:onboarding`, `:features:home`, `:features:locations`.
   - Do NOT add new Gradle modules or extra layers (no UseCase layer, no MVI rewrite).
   - ViewModels MUST ONLY call `ZoeBrewCatalogSyncRepository`, `ZoeBrewOrderingRepository`, and `ZoeBrewPreferencesRepository`. **ZERO direct Room DAO, DataStore, or `ConnectivityManager` usage inside `:features:*` or Composables.**
   - Do NOT modify ProBase `:app` or make ZoeBrew depend on `:app`.
3. **USE NAVIGATION 3 (`androidx.navigation3`), NEVER NAVIGATION 2.**
   - Do NOT import `androidx.navigation.compose.NavHost` or `NavController`.
   - Use `NavDisplay`, `entryProvider`, `entry<ZoeBrewRoute.X>`, `rememberSavedStateNavEntryDecorator()`, `rememberViewModelStoreNavEntryDecorator()`, and typed `SnapshotStateList<ZoeBrewRoute>` back stacks.
   - Use the existing `ZoeBrewRoute` sealed types and `TopLevelTab` enum in `:applications:zoebrew:model`. Do NOT invent a second route hierarchy.
4. **OFFLINE STRUCTURAL PARITY & HONEST DEGRADATION ARE NON-NEGOTIABLE.**
   - Build the offline foundation (**Checkpoint 2**, `ZB-P0-13`..`ZB-P0-19`) BEFORE implementing any P1 feature screen.
   - Every route, tab, category, card slot, and button MUST keep its exact layout position in `ONLINE_LIVE`, `OFFLINE_CACHED`, and `OFFLINE_FIRST_BOOT`. Never render blank error walls; use generic bundled artwork and grayed-out disabled states with TalkBack semantics.
   - **Never** insert `isPlaceholder = true` preview items into Room.
   - **Never** show real-looking prices, calories, caffeine, or certified allergen claims on placeholder items (always `"—"` + `"Offline preview"`).
   - **Never** gray out, dim, or hide an active paid order's `pickupCode`, QR matrix, or `pickupInstructions` when offline.
   - **Never** check network connectivity ad hoc inside feature screens — consume `AvailabilityState(mode, isOnline)` from `ZoeBrewCatalogSyncRepository` only.
5. **ALPHA SCOPE BOUNDARY (NO P2 BACKEND WORK, NO DEFERRED FEATURES).**
   - Keep ordering, payments, and rewards local through the existing repositories for Alpha.
   - Do NOT build gift cards, subscriptions, referrals, scheduled/group/catering orders, reviews/social, admin tools, iOS code, or direct equipment control.
6. **NEVER CHEAT ON TESTS OR BUILDS.**
   - Never use `@Ignore`, `@Disabled`, empty test bodies, `assertTrue(true)`, or commented-out assertions.
   - Never use silent `runCatching { ... }.getOrNull()` to hide broken JSON decoding or business logic.
7. **STOP AT EVERY CHECKPOINT GATE.**
   - Output the **Mandatory Checkpoint Report** (template at the bottom) with real terminal output and **STOP** until the human reviewer approves moving to the next checkpoint.

---

## CHECKPOINT 0: Repository Reconnaissance (READ-ONLY — NO CODE CHANGES)

### Goal
Prove you understand the exact existing codebase, convention plugins, package names, and broken build baseline before touching any file.

### Files You MUST Read First
1. `settings.gradle.kts` (verify all 13 `:applications:zoebrew:*` project paths)
2. `gradle/libs.versions.toml` (record exact aliases for Nav3, Room 3 + `room3-testing`, Hilt, Compose, Coil, CameraX, ML Kit code scanner, Accompanist permissions, Location, Splashscreen, JUnit 5, Turbine, MockK, MockWebServer, ZXing/QR encoder if present)
3. `applications/zoebrew/features/home/build.gradle.kts` and `:app/build.gradle.kts` (to verify exact convention plugin IDs)
4. `applications/zoebrew/db/build.gradle.kts`, `ZoeBrewDatabase.kt`, `ZoeBrewDao.kt`
5. All 7 files in `applications/zoebrew/model/` (especially `ZoeBrewRoute.kt`, `MenuModels.kt`, `LocationModels.kt`, `OrderModels.kt`, `RewardsAcademyModels.kt`)
6. All files in `applications/zoebrew/data/` (`ZoeBrewSeedCatalog.kt`, `ZoeBrewCatalogSyncRepository.kt`, `ZoeBrewOrderingRepository.kt`, `ZoeBrewPreferencesRepository.kt`, `CustomizationCalculator.kt`, `ZoeBrewSecurityConstants.kt`, `ZoeBrewBundleVerifier.kt`, `ZoeBrewNetworkModule.kt`)
7. All files in `applications/zoebrew/designsystem/` (`ZoeBrewTheme`, `ZoeBrewPalette`, `ZoeBrewBrandComponents`, `ZoeBrewIcons`)
8. All Screens and ViewModels in `features/onboarding`, `features/home`, `features/locations`
9. `docs/ZoeBrew_Mobile_App_Full_Specification.md` (§22, §23), `docs/Offline.md` (if present), and list `docs/screens/`

### Required Output for Checkpoint 0
Produce a concise **Reconnaissance Manifest** listing:
- Exact base package name across `applications/zoebrew/*`
- Exact Gradle convention plugin IDs for library/compose/hilt and application/compose/hilt
- Exact signatures of `ZoeBrewRoute`, `TopLevelTab`, `ZoeBrewBottomNavigationBar`, and `ZoeBrewBeverageImage`
- Exact `libs.versions.toml` aliases for Nav3, Room 3, CameraX, ML Kit code scanner, Accompanist permissions, Location, Splashscreen, and whether a QR bit-matrix library exists in the catalog
- Exact current Gradle failure output

**GATE 0:** Do NOT create or edit any files yet. Submit the Reconnaissance Manifest and STOP.

---

## CHECKPOINT 1: P0 Part 1 — Missing Modules, Installable App Shell, Nav3 Host & Seed Flags

### Scope IDs
`ZB-P0-01`, `ZB-P0-02`, `ZB-P0-03`, `ZB-P0-04`, `ZB-P0-05`, `ZB-P0-06`, `ZB-P0-07`, `ZB-P0-08`, `ZB-P0-09`, `ZB-P0-10`, `ZB-P0-11`, `ZB-P0-12`

### Implementation Checklist

1. **ZB-P0-01 — Create 5 missing feature modules**
   - Create `features/menu/`, `features/cart/`, `features/orders/`, `features/rewards/`, `features/account/`.
   - Copy `features/home/build.gradle.kts`, changing ONLY `namespace` and project dependencies (`model`, `data`, `designsystem`, `:core:ui`, lifecycle runtime/viewmodel compose).
   - Add an empty library `src/main/AndroidManifest.xml` (`<manifest />`) and one compiling placeholder `@Composable` screen per module.

2. **ZB-P0-02 — Create `:applications:zoebrew:apps:mobile`**
   - Apply `composetemplate.android.application`, `composetemplate.android.application.compose`, `composetemplate.android.hilt`, and `kotlin.serialization`.
   - Set `namespace = "com.zoewave.probase.zoebrew"`, `applicationId = "com.zoewave.probase.zoebrew"`, `versionCode = 1`, `versionName = "0.1.0-alpha"`.
   - Enable `buildFeatures { buildConfig = true }` and define **three separate BuildConfig flags**:
     - `DEMO_USER_FIXTURES`: `false` in `defaultConfig` (gates ONLY fake cart items, seed orders, seed points ledger, and 3 pre-completed Academy lessons).
     - `ALLOW_ALPHA_SEED_CATALOG`: `true` in `debug`, `false` in `release` (gates ONLY `ZoeBrewSeedCatalog.buildDefaultBundle()` fallback when no CDN bundle exists).
     - `ALLOW_OFFLINE_SIMULATED_ORDERING`: `false` in `defaultConfig` (production semantics: offline writes gated; debug testers may opt in via explicit flag override).
   - Depend on all **8 feature modules** (3 existing: `onboarding`, `home`, `locations` + 5 new: `menu`, `cart`, `orders`, `rewards`, `account`) plus `designsystem`, `data`, `db`, `model`, Nav3, `core-splashscreen`, Hilt, and Compose UI tooling. Zero dependency on `:app`.

3. **ZB-P0-04, ZB-P0-05, ZB-P0-06, ZB-P0-07 — App Entry & Navigation 3 Host**
   - Create `ZoeBrewApplication : Application()` (`@HiltAndroidApp`) and `MainActivity : ComponentActivity()` (`@AndroidEntryPoint`).
   - Call `installSplashScreen()` before `super.onCreate(savedInstanceState)` and `enableEdgeToEdge()`.
   - Render `ZoeBrewTheme { ZoeBrewNavHost(...) }` with inset-aware Scaffold/padding for Android 15/16+ enforced edge-to-edge.
   - Build `ZoeBrewNavHost` exclusively on **Navigation 3** (`NavDisplay`, `entryProvider`, `rememberSavedStateNavEntryDecorator()`, `rememberViewModelStoreNavEntryDecorator()`):
     - Start destination = `Onboarding` when `!customerSessionFlow.hasCompletedOnboarding`, else `Home` (hold splash / cream surface until first session emission so Onboarding never flashes).
     - Independent **per-tab back stacks** for all 5 `TopLevelTab` entries using `ZoeBrewBottomNavigationBar` (cart badge from `cartQuoteFlow.totalItemCount`, rewards badge hidden for guests).
     - Push `Menu`, `CustomizeDrink`, `CartCheckout`, `Locations`, `QrScanner`, `Academy` onto the active stack (hide bottom bar on Onboarding, CustomizeDrink, CartCheckout, QrScanner, Locations).
     - Wire **every** callback in `HomeScreen`, `LocationsScreen`, and `OnboardingScreen` (zero remaining no-op `{}` defaults).

4. **ZB-P0-08 & ZB-P0-09 — Launcher Icon, Splash & Manifest**
   - Add adaptive launcher icon (`ic_launcher` + `ic_launcher_round`) with botanical mark on `DeepGreen` + `<monochrome>` layer.
   - Add splash theme (`Theme.SplashScreen`, `CreamBackground`, animated icon, `postSplashScreenTheme`).
   - Configure `apps/mobile/src/main/AndroidManifest.xml`:
     - `android.permission.INTERNET`
     - **`android.permission.ACCESS_NETWORK_STATE`** (MANDATORY — `ConnectivityManager.registerDefaultNetworkCallback` throws `SecurityException` without it)
     - `android.permission.POST_NOTIFICATIONS`
     - `android.permission.CAMERA` + `<uses-feature android:name="android.hardware.camera" android:required="false" />`
     - Omit `ACCESS_*_LOCATION` until Checkpoint 8 (`ZB-P1-24`/`ZB-P1-25`).
     - `android:allowBackup="false"` + `dataExtractionRules` and `fullBackupContent` XML files excluding Room DB and DataStore preferences.

5. **ZB-P0-10 & ZB-P0-11 — Separate Seed Flags & Clean First-Run Defaults**
   - Inject `@Named("demoUserFixtures")`, `@Named("allowAlphaSeedCatalog")`, and `@Named("allowOfflineSimulatedOrdering")` booleans from `apps/mobile` Hilt module into `:data`.
   - When `demoUserFixtures == false`: `initialSeedCartItems()`, `initialSeedOrders()`, `initialPointsLedger()`, and 3 pre-completed Academy lessons MUST NOT run.
   - Fresh install state: empty cart (`0`), `0` orders, `0` points, guest session, `appliedRewardIdFlow = null` (NEVER auto-apply `rew_200_checkout`), explicit `"Select a location"` state until chosen.

6. **ZB-P0-12 — Room 3 Schema Export & Migration Harness**
   - Set `exportSchema = true` on `ZoeBrewDatabase` and configure Room 3 schema output directory (`applications/zoebrew/db/schemas`).
   - Restrict `fallbackToDestructiveMigration` strictly to debug builds (`isDebug == true`), never release.
   - Add v1 schema verification test confirming `1.json` is exported and valid.

7. **ZB-P0-03 — Verification Script**
   - Ensure `./gradlew :applications:zoebrew:apps:mobile:assembleDebug` is green.

### Checkpoint 1 Tests to Write
- `applications/zoebrew/data/src/test/.../FreshInstallSeedingTest.kt`:
  1. With `demoUserFixtures = false`: cart, orders, points ledger, and completed Academy lessons are ALL empty.
  2. `appliedRewardIdFlow` defaults to `null` even for signed-in users.
- `applications/zoebrew/apps/mobile/src/test/.../ZoeBrewNavStateTest.kt`:
  1. Start destination routes cleanly to `Onboarding` vs `Home` based on `hasCompletedOnboarding`.
  2. Switching tabs preserves independent back stacks; back pops without corrupting other tabs.

### Checkpoint 1 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
./gradlew :applications:zoebrew:data:testDebugUnitTest :applications:zoebrew:apps:mobile:testDebugUnitTest
```
Verify `applications/zoebrew/db/schemas/` contains `1.json`.

**GATE 1:** Output the Mandatory Checkpoint Report and STOP.

---

## CHECKPOINT 2: P0 Part 2 — Offline Foundation (`ZB-P0-13`..`ZB-P0-19` + `ZB-T-09`)

Build this ENTIRE foundation before touching any P1 feature screen so every feature screen consumes it from day one.

### Scope IDs
`ZB-P0-13`, `ZB-P0-14`, `ZB-P0-15`, `ZB-P0-16`, `ZB-P0-17`, `ZB-P0-18`, `ZB-P0-19`, `ZB-T-09`

### Implementation Checklist

1. **ZB-P0-13 — Shared Connectivity, CatalogOrigin & AvailabilityState (`:model`, `:data`)**
   - Add to `:applications:zoebrew:model`:
     ```kotlin
     enum class AppAvailabilityMode { ONLINE_LIVE, OFFLINE_CACHED, OFFLINE_FIRST_BOOT }
     enum class CatalogOrigin { NONE, VERIFIED_CDN, ALPHA_LOCAL_SEED }
     data class AvailabilityState(
         val mode: AppAvailabilityMode,
         val isOnline: Boolean,
         val catalogOrigin: CatalogOrigin,
     ) {
         val isInitialSyncing: Boolean
             get() = mode == AppAvailabilityMode.OFFLINE_FIRST_BOOT && isOnline
     }
     ```
   - Implement `ConnectivityMonitor` interface + `AndroidConnectivityMonitor` singleton in `:data`:
     - Uses `ConnectivityManager.registerDefaultNetworkCallback` checking `NET_CAPABILITY_INTERNET` AND `NET_CAPABILITY_VALIDATED`.
     - Exposes `isOnlineFlow: StateFlow<Boolean>` via `callbackFlow` + `distinctUntilChanged()`.
   - Persist `CatalogOrigin` in `ZoeBrewPreferencesRepository` (DataStore key next to `SYNCED_CATALOG_VERSION`, default `CatalogOrigin.NONE`):
     - Set `VERIFIED_CDN` ONLY inside `persistBundleLocked()` after a verified `.kpkg` bundle is stored.
     - Set `ALPHA_LOCAL_SEED` ONLY when `allowAlphaSeedCatalog == true` actually seeds from `ZoeBrewSeedCatalog`.
   - Derive `availabilityStateFlow: StateFlow<AvailabilityState>` (and convenience `availabilityModeFlow`) in `ZoeBrewCatalogSyncRepository` with **complete mapping (zero unmapped pairs)**:
     - `isOnline && (VERIFIED_CDN || ALPHA_LOCAL_SEED)` → `ONLINE_LIVE`
     - `!isOnline && (VERIFIED_CDN || ALPHA_LOCAL_SEED)` → `OFFLINE_CACHED`
     - `NONE` (whether online or offline) → `OFFLINE_FIRST_BOOT`
   - **Alpha seeding timing:** When `allowAlphaSeedCatalog == true`, DEFER the `seedLockedIfEmpty()` insert until the first **online** moment (driven by `ZB-P0-15`). That way, launching a fresh Alpha install in Airplane Mode stays at `CatalogOrigin.NONE → OFFLINE_FIRST_BOOT`, and turning Airplane Mode off hydrates to `ALPHA_LOCAL_SEED → ONLINE_LIVE`. When `allowAlphaSeedCatalog == false` (release/pilot), origin stays `NONE` until a verified `.kpkg` lands.

2. **ZB-P0-14 — Placeholder Isolation (`:model`, `:data`)**
   - Add `val isPlaceholder: Boolean = false` to `Product`, `ZoeBrewLocation`, `RewardOffer`, `RewardCatalogueItem`, and `AcademyLesson` (with default `false` so existing JSON deserialization never breaks).
   - Create `ZoeBrewOfflinePreviewProvider` in `:data` emitting generic in-memory preview lists:
     - Generic products across ALL 10 `MenuCategoryId`s (with valid `artworkPaletteKey`, `basePriceCents = 0L`, `isPlaceholder = true`, generic modifier groups matching `ModifierGroupStyle`, zero fake price/allergen certifications).
     - 3 generic location format cards (Walk-Up Kiosk, Drive-Through, Beverage House Café — `isPlaceholder = true`).
     - Generic reward offer + 4 generic reward catalogue tiers (`isPlaceholder = true`).
     - Bundled generic Academy craft primers (`isPlaceholder = true`).
   - In `ZoeBrewCatalogSyncRepository`, combine Room flows with `catalogOriginFlow`:
     - Emit Room rows whenever `origin != CatalogOrigin.NONE`.
     - Emit `ZoeBrewOfflinePreviewProvider` rows ONLY when `origin == CatalogOrigin.NONE`.
   - **HARD RULE:** NEVER insert any `isPlaceholder = true` item into Room.

3. **ZB-P0-15 — Reconnect Hydration (`:data`)**
   - In `ZoeBrewCatalogSyncRepository` (application-scoped coroutine, never a ViewModel), observe `isOnlineFlow` (`false -> true` transitions and online cold start) and trigger `syncCatalogFromCdn(force = false)`.
   - Retry with exponential backoff ONLY on transient `IOException` / HTTP 5xx errors. On HTTP 404 (expected in Alpha before P2 CDN bundles exist), **do NOT stall in backoff**: if `allowAlphaSeedCatalog == true`, immediately run `seedLockedIfEmpty()` and flip origin to `ALPHA_LOCAL_SEED`; if `false`, emit `CachedFallback` immediately.

4. **ZB-P0-16 — Four-Tier Image Resolution & Explicit Coil Disk Cache (`:designsystem`, `:apps:mobile`)**
   - Add bundled lightweight Compose vector artwork / botanical drawables for:
     - All 10 `artworkPaletteKey` values (`coffee_amber`, `matcha_emerald`, `boba_caramel`, `kombucha_ruby`, `botanical_rose`, `mocktail_citrus`, `seasonal_blossom`, `smoothie_tropical`, `refresher_citrus`, `pastry_golden`)
     - Onboarding hero illustration
     - Storefront location illustration
     - Generic ZoeBrew brand emblem fallback
   - Upgrade `ZoeBrewBeverageImage` (and hero/location/Academy image composables) to resolve strictly in order:
     1. Coil memory/disk cache or live network URL
     2. BlurHash preview (when present)
     3. Bundled category artwork keyed by `artworkPaletteKey`
     4. Generic brand emblem fallback
   - Blank URL, Coil load error, or offline uncached image MUST render Tier 3/4 — never an empty box.
   - Configure Coil `ImageLoader` in `ZoeBrewApplication` with an explicit disk cache (e.g., 50 MB under `cacheDir/zoebrew_image_cache`) and its own standard OkHttp client (NEVER the hardened catalog CDN OkHttp client).

5. **ZB-P0-17 — Grayed-Out Design System Primitives (`:designsystem`)**
   - Build these reusable primitives once in `:applications:zoebrew:designsystem`:
     - `ZoeBrewOfflineStatusBar(availabilityState: AvailabilityState, onRetryClick: () -> Unit)`:
       - Hidden when `ONLINE_LIVE`.
       - `OFFLINE_CACHED`: `"Offline — showing saved menu. Reconnect to confirm prices and order."` + Retry chip.
       - `OFFLINE_FIRST_BOOT && !isOnline`: `"You're offline — previewing ZoeBrew. Connect to load live stores & menu."` + Retry chip.
       - `OFFLINE_FIRST_BOOT && isOnline` (`isInitialSyncing`): `"Loading ZoeBrew stores & menu…"` with subtle linear/circular progress indicator (NEVER say `"You're offline"` to an online user!).
     - `Modifier.offlineGrayedOut(isDisabled: Boolean)`: muted container `alpha(0.45f)` / muted text & icons `onSurface.copy(alpha = 0.38f)` while keeping layout bounds intact.
     - `ZoeBrewOfflineActionButton(text, onClick, availabilityState, requiresNetwork, ...)`:
       - When gated offline (`requiresNetwork && !availabilityState.isOnline`, or `mode == OFFLINE_FIRST_BOOT`): renders muted button with cloud-off icon + caption (`"Loading menu…"` if `isInitialSyncing`, else `"Requires connection"`), sets `semantics { disabled(); stateDescription = if (isInitialSyncing) "Loading menu" else "Unavailable offline" }`, and shows an optional explanatory snackbar when tapped on its outer wrapper rather than silently ignoring taps.
     - Shared state primitives: `ZoeBrewLoadingSkeleton`, `ZoeBrewEmptyState`, `ZoeBrewStationOutageBanner`.

6. **ZB-P0-18 — Single Scaffold Wiring (`:apps:mobile`)**
   - `ZoeBrewNavHost` collects `availabilityStateFlow` ONCE, renders `ZoeBrewOfflineStatusBar` in the top-level scaffold across all tabs and pushed routes, and passes `AvailabilityState` (or provides `LocalZoeBrewAvailabilityState`) to all 11 routes.
   - All 11 routes remain navigable in both offline modes — navigation NEVER blocks on connectivity.

7. **ZB-P0-19 — Repository Write Guards (`:data`)**
   - In `ZoeBrewOrderingRepository` & `ZoeBrewPreferencesRepository`:
     - Reject `addOrUpdateCustomizedProduct()` when `product.isPlaceholder == true`.
     - Reject `toggleFavoriteDrink()` when `product.isPlaceholder == true`.
     - Reject `selectLocationAndMode()` when `location.isPlaceholder == true`.
     - Gate `placeOrder()`, `requestCancelOrder()`, `confirmArrivalViaQr()`, and `createSupportCase()` behind `connectivityMonitor.isOnlineFlow.value || allowOfflineSimulatedOrdering`, returning `ValidationFailed("Connect to the internet to complete this action")` (or typed failure) if invoked offline.
     - Keep local cart edits on real cached items and local support-case note drafts editable offline.

### Checkpoint 2 Tests to Write (`ZB-T-09` — ZERO SKIPPED TESTS)
1. `AppAvailabilityModeTest.kt` (`:data`):
   - Verifies full matrix: `(offline, NONE) -> OFFLINE_FIRST_BOOT`, `(online, NONE) -> OFFLINE_FIRST_BOOT (isInitialSyncing=true)`, `(online, VERIFIED_CDN) -> ONLINE_LIVE`, `(online, ALPHA_LOCAL_SEED) -> ONLINE_LIVE`, `(offline, VERIFIED_CDN) -> OFFLINE_CACHED`, `(offline, ALPHA_LOCAL_SEED) -> OFFLINE_CACHED`.
   - Verifies Alpha fresh boot in Airplane Mode stays `OFFLINE_FIRST_BOOT`, then reconnect hydrates to `ONLINE_LIVE`, then dropping offline transitions to `OFFLINE_CACHED`.
2. `OfflinePreviewIsolationTest.kt` (`:data`):
   - In `OFFLINE_FIRST_BOOT`, `productsFlow` (all 10 categories), `locationsFlow` (3 formats), `rewardOffersFlow`, `rewardCatalogueFlow`, and `academyLessonsFlow` emit non-empty `isPlaceholder = true` lists while **every Room DAO table has 0 rows**.
   - After a verified CDN sync lands, real Room rows replace placeholders completely with 0 leftover placeholder IDs.
3. `OfflineWriteGuardTest.kt` (`:data`):
   - `addOrUpdateCustomizedProduct()`, `toggleFavoriteDrink()`, and `selectLocationAndMode()` all reject `isPlaceholder = true` items without modifying Room or DataStore.
   - `placeOrder()`, `requestCancelOrder()`, `confirmArrivalViaQr()`, and `createSupportCase()` reject offline calls when `allowOfflineSimulatedOrdering = false` and succeed when `allowOfflineSimulatedOrdering = true`.

### Checkpoint 2 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:data:testDebugUnitTest :applications:zoebrew:designsystem:compileDebugKotlin
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
```

**GATE 2:** Output the Mandatory Checkpoint Report and STOP.

---

## CHECKPOINT 3: P1.5 — Data Layer Bug Fixes & Core Unit Test Suite

### Scope IDs
`ZB-FIX-01`, `ZB-FIX-02`, `ZB-FIX-03`, `ZB-FIX-04`, `ZB-FIX-05`, `ZB-FIX-06`, `ZB-FIX-07`, `ZB-T-01`, `ZB-T-02`, `ZB-T-03`, `ZB-T-05`

### Implementation Checklist

1. **ZB-FIX-01 — Unique Order Numbers & Separate Pickup Codes**
   - Remove `(nowMs % 8999) + 1000` in `ZoeBrewOrderingRepository.placeOrder()`.
   - Generate collision-free `displayOrderNumber` (e.g., `"ZB-" + UUID.randomUUID().toString().take(8).uppercase()`) and separate `SecureRandom` `pickupCode` checked against active orders.

2. **ZB-FIX-02 — Remove Unsplash from `TRUSTED_CDN_HOSTS`**
   - Remove `images.unsplash.com` from `ZoeBrewSecurityConstants.TRUSTED_CDN_HOSTS`. Confirm Coil uses its own standard client (configured in Checkpoint 2), never the CDN OkHttp client.

3. **ZB-FIX-03 — Per-Location Tax Rate**
   - Add `taxRate: Double` (default `0.094118` on SF seed locations for JSON backward compatibility) to `ZoeBrewLocation`.
   - Remove hardcoded `SF_TAX_RATE` from `ZoeBrewOrderingRepository`; compute estimated tax from the selected location's `taxRate`.

4. **ZB-FIX-04 — Reconcile Points Math**
   - Create a single pure `RewardsCalculator.calculateEarnedPoints(totalCents: Long): Int = (totalCents / 20L).toInt()`. Remove the hidden `coerceAtLeast(15)` floor so UI copy and repository match 1:1.
   - Reconcile DataStore/Room so `pointsBalance == pointsTransactions.sumOf { it.pointsDelta }` holds as a strict invariant.

5. **ZB-FIX-05 — Eliminate Silent JSON Drops**
   - Replace silent `runCatching { decodeFromString(...) }.getOrNull()` + `mapNotNull` patterns in `:data` with a helper that logs decode failures and exposes `catalogCorruptionDetectedFlow: StateFlow<Boolean>` / decode failure count so corrupt Room rows trigger a recoverable refresh state.

6. **ZB-FIX-06 — Zero Demo Defaults in `HomeViewModel` / `HomeUiState`**
   - Reset `HomeUiState` initial defaults to empty/zero (`cartCount = 0`, `pointsBalance = 0`, empty lists, `isLoading = true`). Frame 1 must NEVER flash `"420 pts"`, `"2 items"`, or `"Marina"`.

7. **ZB-FIX-07 — Propagate CDN Sync Outcome to Single Offline Bar**
   - Surface `lastCdnSyncStatusFlow` (`SyncedFromCdn` / `UpToDate` / `CachedFallback(reason)`) through the existing `ZoeBrewOfflineStatusBar` / repository state. Do NOT build a second ad-hoc offline banner.

8. **Pre-requisite for ZB-P1-03 — Fix `CustomizationCalculator` Over-Max Bug**
   - Stop silently truncating selections over `group.maxSelections` with `.take(...)`.
   - If `selectedCount < group.minSelections` OR `selectedCount > group.maxSelections`, return `isValid = false` with `groupErrors: Map<String, String>`.
   - Reject `!evaluated.isValid` inside `ZoeBrewOrderingRepository.addOrUpdateCustomizedProduct()`.

### Checkpoint 3 Tests to Write (ZERO SKIPPED TESTS)
1. **`ZB-T-01` — `CustomizationCalculatorTest.kt`**: defaults valid; under-min invalid; over-max invalid (not truncated); price/calorie/caffeine deltas; oat milk removes Dairy & almond adds Tree Nuts; dietary label recomputation.
2. **`ZB-T-02` — `ZoeBrewOrderingRepositoryTest.kt`**: sold-out / unsupported mode / station outage quote gating; per-location tax rate (test 2 different rates); opt-in reward apply; idempotent `placeOrder` (`wasDeduplicated == true`, no double points); unique `displayOrderNumber` within same ms; `ValidationFailed` on empty cart/unavailable item/bad table token; cancel rules (`CONFIRMED`/`QUEUED` allowed, `PREPARING`+ rejected); `reorderValidated` skips unavailable and names them; points ledger consistency (`balance == sum(deltas)`); rejects invalid customization.
3. **`ZB-T-03` — `ZoeBrewBundleVerifierAndSyncTest.kt`** (`MockWebServer` + generated **test** Ed25519 keypair, NEVER production key): valid manifest+Zstd round-trip; tampered signature/SHA/size/schema rejections; decompression bomb bound; untrusted host (including `images.unsplash.com`) rejected; CDN failover order; `UpToDate` vs `SyncedFromCdn` vs `CachedFallback`.
4. **`ZB-T-05` — `ZoeBrewDaoAndCorruptionTest.kt`**: DAO round-trips, `replaceCatalog` atomicity, corrupt JSON payload triggers decode-error signal without crashing.

### Checkpoint 3 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:db:testDebugUnitTest :applications:zoebrew:data:testDebugUnitTest
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
```

**GATE 3:** Output the Mandatory Checkpoint Report (with test totals) and STOP.

---

## CHECKPOINT 4: P1 — Menu & Customize (`features:menu`) + Expanded Alpha Catalog + Offline Parity

### Scope IDs
`ZB-P1-01`, `ZB-P1-02`, `ZB-P1-03`, `ZB-P1-04`, `ZB-P1-05`, `ZB-P1-27`, `ZB-P1-28`, `ZB-P1-31`, `ZB-P1-34`

### Reference Files to Read First
- `docs/screens/Customize.png`
- `applications/zoebrew/features/home/.../HomeScreen.kt`
- `applications/zoebrew/designsystem/` (including Checkpoint 2 offline primitives & 4-tier `ZoeBrewBeverageImage`)

### Implementation Checklist

1. **ZB-P1-27 & ZB-P1-28 — Expanded Alpha Catalog (20–30 SKUs)**
   - Expand `ZoeBrewSeedCatalog.kt` to **20–30 sellable products** (≥2–3 SKUs per `MenuCategoryId` across all 10 categories) with accurate `requiredEquipment`, `supportedServiceModes`, family-appropriate modifier groups, ≥1 `isSoldOut = true` SKU, and accessibility `imageAltText` per product.
   - Replace high-entropy hex strings in `initialSeedOrders()` with obvious low-entropy fixture strings (`"ZB-DEMO-QR-0001"` / `"ZB-DEMO-QR-0002"`) so GitGuardian does not fire false positives.

2. **ZB-P1-01, ZB-P1-05, ZB-P1-31 — `MenuScreen` & `MenuViewModel`**
   - Category chip row sorted by `MenuCategoryId.sortOrder`:
     - When `catalogOrigin != NONE`: filter `productsFlow` by selected location + `ServiceMode` + `supportsEquipment()`, and hide category chips with 0 products.
     - **CRITICAL (`ZB-P1-01` / `ZB-P1-31`)**: When `availabilityState.mode == OFFLINE_FIRST_BOOT` (or `product.isPlaceholder`), **bypass location/service-mode/equipment filtering completely and display ALL 10 category chips** with generic preview cards (price `"—"`, badge `"Offline preview"`, bundled category artwork).
   - Search input + dietary/caffeine filter chips: interactive on cached/live data; dietary filters grayed out in `OFFLINE_FIRST_BOOT` (*"Connect for verified dietary data"*).
   - In `OFFLINE_CACHED`, show cached prices labeled `"Est. — confirmed at checkout"`, cached sold-out overlays (tap disabled), and station-outage banner.

3. **ZB-P1-02, ZB-P1-03, ZB-P1-04, ZB-P1-31, ZB-P1-34 — `CustomizeDrinkScreen` & `CustomizeDrinkViewModel`**
   - Render `product.modifierGroups` generically by `ModifierGroupStyle` (`CARD_GRID`, `SEGMENTED_TWO`, `PILL_ROW`, `ADDON_LIST`) — never hardcode groups by product ID.
   - Support both new add and `editingCartItemId != null` (loads prior selections, CTA `"Update Cart — $X.XX"`).
   - Live `CustomizationCalculator.evaluate()` updates price, calories, caffeine, allergens, and dietary labels; invalid selections (`!isValid`) disable CTA and display inline group errors.
   - Nutrition/allergen panel: label calories/caffeine `"Estimated"` (or `"Estimated — offline"` in `OFFLINE_CACHED`); show persistent severe-allergy shared-equipment disclaimer; highlight `dietaryPreferencesFlow` matches without hiding items.
   - **`OFFLINE_FIRST_BOOT` parity (`ZB-P1-31` / `ZB-P1-34`)**:
     - Show full modifier layout with `"—"` for price, calories, and caffeine + `"Connect to view verified pricing, nutrition & allergens"`.
     - Gray out sticky **"Add to Cart"** and **Favorite heart** via `ZoeBrewOfflineActionButton` / `offlineGrayedOut`.
     - **Reconnect pop-back (`ZB-P0-15`)**: if viewing a `isPlaceholder` product when `availabilityState` hydrates to `ONLINE_LIVE`, emit a one-shot event popping back to `Menu` with snackbar `"Back online — live menu loaded"`.

4. **Wire into `ZoeBrewNavHost`**: Replace Menu and Customize placeholders.

### Checkpoint 4 Tests to Write
- `MenuViewModelTest.kt`: location/mode/equipment filtering when `ONLINE_LIVE`; bypasses filtering and shows all 10 categories in `OFFLINE_FIRST_BOOT`; dietary filters grayed in `OFFLINE_FIRST_BOOT`; search & filters work in `ONLINE_LIVE`/`OFFLINE_CACHED`.
- `CustomizeDrinkViewModelTest.kt`: live price/calorie/caffeine updates; invalid/over-max blocks add-to-cart; edit mode preserves item ID; `OFFLINE_FIRST_BOOT` disables Add to Cart & Favorite and displays `"—"` nutrition; hydrating from `OFFLINE_FIRST_BOOT -> ONLINE_LIVE` on a placeholder triggers pop-back event.
- Seed catalog invariant test: all 10 categories have ≥2 SKUs and ≥1 SKU is `isSoldOut = true`.

### Checkpoint 4 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:features:menu:testDebugUnitTest :applications:zoebrew:data:testDebugUnitTest
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
```

**GATE 4:** Output the Mandatory Checkpoint Report and STOP.

---

## CHECKPOINT 5: P1 — Cart & Checkout (`features:cart`) + Offline Parity

### Scope IDs
`ZB-P1-06`, `ZB-P1-07`, `ZB-P1-08`, `ZB-P1-09`, `ZB-P1-32`, `ZB-P1-34`

### Implementation Checklist

1. **ZB-P1-06, ZB-P1-07, ZB-P1-08, ZB-P1-09 — `CartCheckoutScreen` & `CartCheckoutViewModel`**
   - Prominent location + `serviceMode` header with `"Change"` → `Locations` (in `OFFLINE_FIRST_BOOT`: `"No store selected — offline"`).
   - Line items: image (`ZoeBrewBeverageImage`), name, `customizationSummary`, qty stepper, remove button, tap → `CustomizeDrink(editingCartItemId)`. Per-item `unavailableItemReasons` block checkout.
   - Price breakdown: Subtotal, Reward Discount, **"Estimated tax"**, Total (`formatUsdCents`; `$0.00` in preview).
   - One UUID `pendingIdempotencyKey` per checkout attempt: reused across double-taps/retries; regenerated ONLY after `Confirmed` or cart mutation. Disable button while submitting.
   - Simulated payment selector (`ZoeBrewSeedCatalog.paymentMethods`) clearly labeled Alpha simulated; guest checkout allowed; members see `RewardsCalculator.calculateEarnedPoints(totalCents)` and opt-in affordable rewards from `rewardCatalogueFlow`.
   - Draft cancellation/refund disclosure copy above submit button.
2. **ZB-P1-32 & ZB-P1-34 — Offline Parity**
   - In `OFFLINE_FIRST_BOOT`: full layout visible (empty/preview card, Browse Menu CTA, grayed payment/rewards/breakdown/policy/**Place Order**).
   - In `OFFLINE_CACHED`: cart line items stay editable (qty/remove/re-customize/browse), while **Place Order**, **Apply/Change Reward**, and **Add/Change Payment** are grayed out via `ZoeBrewOfflineActionButton` (unless `allowOfflineSimulatedOrdering == true` in debug).
3. **Wire into `ZoeBrewNavHost`**: Replace Cart placeholder.

### Checkpoint 5 Tests to Write
- `CartCheckoutViewModelTest.kt`: unavailable/empty/in-flight disables checkout; double-tap reuses exact idempotency key; cart edit rotates idempotency key; `ValidationFailed` preserves cart; guest checkout succeeds; opt-in reward apply/remove; offline modes keep cached cart editable while graying out Place Order / Reward / Payment when `allowOfflineSimulatedOrdering == false`.

### Checkpoint 5 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:features:cart:testDebugUnitTest
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
```

**GATE 5:** Output the Mandatory Checkpoint Report and STOP.

---

## CHECKPOINT 6: P1 — Orders, Real QR, Shared QR Scanner (`features:orders`) + Pickup QR Preservation

### Scope IDs
`ZB-P1-10`, `ZB-P1-11`, `ZB-P1-12`, `ZB-P1-13`, `ZB-P1-14`, `ZB-P1-15`, `ZB-P1-32`, `ZB-P1-34`

### Implementation Checklist

1. **ZB-P1-10, ZB-P1-11, ZB-P1-12, ZB-P1-13, ZB-P1-14 — `OrdersScreen` & Order Detail**
   - Active / Past / Canceled-Refunded tabs over `ordersFlow`. In `OFFLINE_FIRST_BOOT`, show muted silhouette empty state (*"Your active pickup codes & receipts will appear here"*).
   - Order Detail: timeline from `buildTimelineFor(order)`, `pickupInstructions`, `pickupPointLabel`, itemized customizations, payment summary, points earned/redeemed, **Share Receipt** (`Intent.ACTION_SEND`), `"Order Help"` → Support prefilled with `displayOrderNumber`.
   - **ZB-P1-12 Real QR**: replace decorative `ZoeBrewTokenQrMatrix` with a real scannable QR bit-matrix encoding `order.rotatingQrToken` + large high-contrast `order.pickupCode`. Copy accurately states `"Code refreshes when your order status updates"`.
   - **ZB-P1-13 Cancel**: allowed ONLY in `CONFIRMED`/`QUEUED`; surface `IllegalStateException` message verbatim otherwise; no refund promises.
   - **ZB-P1-14 Debug Status Driver**: gate `"Simulate Next Status"` (`advanceOrderLifecycle`) strictly behind `isDebugBuild == true`.
   - **ZB-P1-32 & ZB-P1-34 CRITICAL OFFLINE RULE**: In `OFFLINE_CACHED`, active order `pickupCode`, real QR matrix, `pickupInstructions`, receipts, and **Share Receipt** MUST stay at **100% full contrast and fully readable (NEVER grayed or hidden)**; show `"Live updates paused offline"` on the timeline and gray out **Cancel Order**, **Scan Arrival submit**, and **Reorder**.

2. **ZB-P1-15 & ZB-P1-32 — Shared QR Scanner**
   - Single reusable `ZoeBrewQrScannerScreen(purpose: QrScanPurpose, orderId: String?)` using CameraX + ML Kit code scanner + Accompanist permissions:
     - Contextual `CAMERA` permission request with rationale + denied state + manual code entry fallback + torch toggle.
     - `DRIVE_THROUGH_ARRIVAL`: safety banner `"Only scan when parked or stopped."` → `confirmArrivalViaQr`.
     - `CAFE_TABLE_TOKEN`: validate against `location.validTableTokens` → `selectLocationAndMode(..., tableToken)`.
     - `KIOSK_PAIRING`: requires explicit **"Confirm Pairing"** step (never auto-submit/auto-charge).
     - **Offline parity**: camera viewfinder, torch, and manual entry stay open offline with the offline banner, while final arrival/pairing/table-token submit buttons are grayed out (*"Connect to confirm arrival / table"*).

3. **Wire into `ZoeBrewNavHost`**: Replace Orders and QrScanner placeholders.

### Checkpoint 6 Tests to Write
- `OrdersViewModelTest.kt`: tab filtering; drive-through vs standard timeline; cancel gating + verbatim error; `reorderValidated` skipped-item message; debug lifecycle button hidden when `!isDebugBuild`; in `OFFLINE_CACHED`, pickup code/QR remain active while Cancel & Reorder are disabled.
- `QrScannerViewModelTest.kt`: drive-through arrival, café table token valid/invalid, kiosk pairing explicit confirm, offline submit gating.
- `QrEncoderTest.kt`: deterministic, square, valid QR dimension (`21 + 4*n`) bit-matrix output.

### Checkpoint 6 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:features:orders:testDebugUnitTest
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
```

**GATE 6:** Output the Mandatory Checkpoint Report and STOP.

---

## CHECKPOINT 7: P1 — Rewards, Account, Academy, Support & Legal (`features:rewards`, `features:account`)

### Scope IDs
`ZB-P1-16`, `ZB-P1-17`, `ZB-P1-18`, `ZB-P1-19`, `ZB-P1-20`, `ZB-P1-33`

### Implementation Checklist

1. **ZB-P1-16 & ZB-P1-33 — `RewardsScreen` (`features:rewards`)**
   - Guest state (Join CTA) vs Member state (balance/tier/progress, offers, catalogue affordability, ledger history, Alpha local-ledger disclosure, draft Program Terms).
   - **Offline parity**: `OFFLINE_FIRST_BOOT` renders generic `0 pts` ring + grayed preview offer & 4 catalogue tiers + readable terms; `OFFLINE_CACHED` shows cached balance/offers/ledger with `"Offline — balance updates when reconnected"`; **Join / Redeem / Apply** CTAs grayed in both offline modes.

2. **ZB-P1-17, ZB-P1-18, ZB-P1-19, ZB-P1-20, ZB-P1-33 — `AccountScreen`, `AcademyScreen`, Support & Legal (`features:account`)**
   - **Account**: profile, favorites (tap → Customize; delete), simulated payment selector, dietary toggles, notification toggles (essential vs promotional + quiet hours + contextual `POST_NOTIFICATIONS` request), location summary, Academy/Help/Legal links, Sign Out, Delete Account (typed `"DELETE"` confirmation explaining Room + DataStore wipe).
   - **Academy**: lesson list + detail with distinct `"Traditional Heritage"` (`heritageSummary`) and `"The ZoeBrew Interpretation"` (`zoebrewInterpretation`), techniques, pairings, linked product CTA, complete/bookmark toggles.
   - **Support & Legal**: `SupportIssueType` picker, notes field, prefilled order ref, `supportCasesFlow` list, local FAQs (wrong location/mode, pickup code, lane help, duplicate-charge check), and static Alpha Legal notices (Terms, Privacy, Shared-Equipment Allergen, Non-Alcoholic, Data Export/Deletion).
   - **Offline parity (`ZB-P1-33`)**:
     - Academy lessons/primers, FAQs, and Legal notices are **100% readable offline** (lesson complete/bookmark works locally in `OFFLINE_CACHED`; linked-drink Customize CTA grayed in `OFFLINE_FIRST_BOOT`).
     - Dietary & notification toggles stay editable locally in `OFFLINE_CACHED` (persisted to DataStore).
     - Support case notes stay editable as a draft offline; **Submit Support Case**, **Sign In / Sign Out**, **Manage Payment**, and **Delete Account** (*"Connect to delete your account"*) are grayed out offline.

3. **Wire into `ZoeBrewNavHost`**: Replace Rewards, Account, Academy, Support, Legal placeholders.

### Checkpoint 7 Tests to Write
- `RewardsViewModelTest.kt`: guest/member states, affordability, offline gating of Join/Redeem while keeping terms/history readable.
- `AccountViewModelTest.kt`: dietary/notification toggles, typed `"DELETE"` guard, Academy completion, Support prefilled order reference, offline draft-editable + submit-grayed + Delete/Sign-In grayed checks.

### Checkpoint 7 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:features:rewards:testDebugUnitTest :applications:zoebrew:features:account:testDebugUnitTest
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
```

**GATE 7:** Output the Mandatory Checkpoint Report and STOP.

---

## CHECKPOINT 8: P1 — Finish Existing Features (Home, Locations, Onboarding) & Contextual Permissions

### Scope IDs
`ZB-P1-21`, `ZB-P1-22`, `ZB-P1-23`, `ZB-P1-24`, `ZB-P1-25`, `ZB-P1-26`, `ZB-P1-29`, `ZB-P1-30`

### Implementation Checklist

1. **ZB-P1-21 & ZB-P1-30 — Finish `HomeScreen` & `HomeViewModel`**
   - Time-aware greeting (injectable `hourProvider: () -> Int`) + `firstName` (remove hardcoded `"GOOD AFTERNOON, MAYA"`).
   - Explore grid shows all populated categories (and all 10 generic category cards in `OFFLINE_FIRST_BOOT`).
   - `quickReorderItem` derived from most recent completed order's first item (never hardcoded `prod_golden_hour_latte`); instant-add gated offline.
   - Explicit `"Select a location"` callout when none selected (or `"Connect to choose a store"` in `OFFLINE_FIRST_BOOT`).
   - Pull-to-refresh (`PullToRefreshBox`) calls `syncCatalogFromCdn(force = true)`; live station status displays `"Status unverified offline"` when offline.

2. **ZB-P1-22, ZB-P1-23, ZB-P1-24, ZB-P1-29, ZB-P1-30 — Finish `LocationsScreen` & `LocationsViewModel`**
   - Add `city: String = ""` and `postalCode: String = ""` to `ZoeBrewLocation`; populate seed locations; remove the `"San Francisco 94123 94111 94102"` search hack.
   - Fix `"List View"` / `"List View"` ternary bug; remove fake `Canvas` `"LIVE STATION MAP"` completely (ship accessible list-only + `"Directions"` `geo:` intent using `location.coordinates`).
   - Remove hardcoded fake `distanceLabel`; add contextual `"Near me"` button requesting `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` (add permissions to manifest now) and computing haversine distance via `FusedLocationProviderClient` when granted; omit distance when not granted.
   - Gate `"Demo Verified Table Token (ZB-TABLE-04)"` behind `isDebugBuild`.
   - **Offline parity**: `OFFLINE_FIRST_BOOT` displays the 3 generic format cards with grayed Select/Scan-Table-QR/Near-me controls; `OFFLINE_CACHED` shows cached locations + `"Cached hours — connect to verify"` + interactive `"Directions"` while graying live open/outage badge and Near-me lookup.

3. **ZB-P1-25 & ZB-P1-26 & ZB-P1-30 — Finish `OnboardingScreen` & Permissions Audit**
   - Empty initial name/email fields (remove `"Maya Lin"` / `"maya.lin@zoebrew-member.com"`), pure-Kotlin inline validation, `ImeAction.Next`/`Done`, honest Alpha sign-in copy, permission primers as content only (ZERO runtime permission dialogs on cold start).
   - Bundled offline hero artwork (never Unsplash-only blank space).
   - Guest + `"Find a Location First"` stay interactive in both offline modes; **Sign-In submit** grayed (*"Connect to sign in"*) in **both** offline modes.

### Checkpoint 8 Tests to Write
- `HomeViewModelTest.kt`: greeting by hour; zero demo defaults on frame 1; quickReorder from latest completed order; all 10 categories in preview; pull-to-refresh calls `syncCatalogFromCdn(force = true)`.
- `LocationsViewModelTest.kt`: search over name/address/city/postalCode; distance null without coords and accurate with coords; table token validation; `OFFLINE_FIRST_BOOT` 3 format cards & disabled select.
- `OnboardingViewModelTest.kt`: empty defaults; blank/bad email inline errors; Sign-In submit disabled in both `OFFLINE_FIRST_BOOT` and `OFFLINE_CACHED` while Guest stays enabled.

### Checkpoint 8 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:features:home:testDebugUnitTest \
          :applications:zoebrew:features:locations:testDebugUnitTest \
          :applications:zoebrew:features:onboarding:testDebugUnitTest
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
```

**GATE 8:** Output the Mandatory Checkpoint Report and STOP.

---

## CHECKPOINT 9: Compose Golden-Path + Offline Crawl UI Tests, R8 Release Check & E2E Script

### Scope IDs
`ZB-T-04`, `ZB-T-06`, `ZB-T-10`, `ZB-T-11` (runbook/checklist), §1.4 doc audit, §9 Alpha DoD

### Implementation Checklist

1. **ZB-T-06 — Compose UI Golden-Path Tests** (`applications/zoebrew/apps/mobile/src/androidTest/`):
   - Cold-start guest browse → 0 cart/orders/points on fresh install.
   - Location + mode selection (Walk-Up, Drive-Through, Café counter + table QR rejecting invalid token & accepting valid token).
   - Menu search + sold-out disabled + Customize invalid/valid CTA & live price.
   - Cart double-tap dedup (1 order), member reward apply/remove, unavailable item blocking checkout.
   - Order detail pickup code + QR + timeline + cancel in `CONFIRMED` + reorder skipped-item message + Account deletion `"DELETE"` wipe.

2. **ZB-T-10 — Offline Compose UI Tests** (`applications/zoebrew/apps/mobile/src/androidTest/`):
   - **First-Boot Full-App Crawl**: force `OFFLINE_FIRST_BOOT`, navigate all 5 bottom tabs + `Onboarding`, `Locations`, `Menu`, `CustomizeDrink`, `CartCheckout`, `Orders`, `Rewards`, `Account`, `Academy`, `QrScanner`; assert zero crashes/blank screens, generic artwork rendered, `ZoeBrewOfflineStatusBar` visible, and transactional CTAs pass `assertIsNotEnabled()` with offline semantics.
   - **Cached Active-Order Preservation**: seed verified catalog + 1 active order, switch to `OFFLINE_CACHED`, assert `pickupCode` + QR matrix render at full visibility while `Place Order` and `Cancel Order` are disabled.
   - **Coil Disk Cache Check**: verify cached product image renders after switching offline.

3. **R8 Release Build & ProGuard Rules**:
   - Configure `applications/zoebrew/apps/mobile/proguard-rules.pro` keeping `@Serializable` models (`$$serializer`), Room 3 entities/DAOs, Retrofit interfaces, Nav3 `ZoeBrewRoute`, and Hilt classes.
   - Confirm `./gradlew :applications:zoebrew:apps:mobile:bundleRelease` succeeds cleanly.

4. **Run the Full E2E Gate Script**:
   - Execute `./scripts/test_zoebrew_e2e.sh` (and `--device` if an emulator/device is attached).
   - Note remaining human-only items (`ZB-T-11` physical Airplane-Mode drill on Pixel + Galaxy and §1.4 screenshot re-capture) in the final report.

---

## MANDATORY CHECKPOINT REPORT TEMPLATE (REQUIRED AT EVERY GATE)

At the end of **every** checkpoint, you MUST output this exact report and STOP:

```text
=== CHECKPOINT [N] REPORT ===
Tracking IDs Completed: [list exact ZB-* IDs]
Files Created: [exact paths]
Files Modified: [exact paths]

Verification Commands Run:
- Command: `<exact command>`
  Exit Code: 0
  Summary Output: <paste actual Gradle BUILD SUCCESSFUL + test count lines>

Test Verification:
- Total Tests Run: X | Passed: X | Failed: 0 | Skipped/Ignored: 0

Rule Compliance Check:
- [ ] Zero changes to gradle/libs.versions.toml
- [ ] Zero direct Room/DataStore/ConnectivityManager calls in features/ or Composables
- [ ] Navigation 3 (NavDisplay) used exclusively (zero Nav2 imports)
- [ ] Zero demo cart/order/points seeded on fresh install
- [ ] Zero placeholder rows written to Room
- [ ] Zero @Ignore/@Disabled or weakened assertions

Known Gaps / Questions for Human Reviewer:
- [list any blockers, or write "None"]

READY FOR HUMAN APPROVAL TO PROCEED TO CHECKPOINT [N+1].
```