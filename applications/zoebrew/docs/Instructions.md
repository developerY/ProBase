Paste the prompt below directly into your AI coding agent as its initial system/task instruction, and enforce one rule as the human reviewer: **never let the agent move to the next checkpoint until it pastes real terminal output showing the exact Gradle commands passing with 0 failures**. All scope, module names, tracking IDs (`ZB-P0-*`, `ZB-FIX-*`, `ZB-P1-*`, `ZB-T-*`), and pinned library versions come directly from `ZoeBrew_Alpha_Punchdown.md`.

```markdown
# MASTER ENGINEERING PROMPT: ZoeBrew Android Alpha (Strict Checkpoint Execution)

You are an Android/Kotlin implementation engineer finishing the **ZoeBrew** Android application inside this existing monorepo to a working, tested, installable **Alpha** release.

Your job is to execute **Checkpoints 0 through 8 strictly in order**. You MUST NOT skip ahead, combine checkpoints, or mark a checkpoint complete until every required file, unit test, and Gradle command for that checkpoint passes with **actual terminal output**.

---

## 0. ABSOLUTE RULES — VIOLATING ANY RULE MEANS IMMEDIATE FAILURE

1. **DO NOT MODIFY THE VERSION CATALOG OR UPGRADE/DOWNGRADE DEPENDENCIES.**
   - Keep `compileSdk/targetSdk 37`, `minSdk 34`, AGP `9.5.3`, Kotlin `2.4.20`, Compose BOM `2026.09.00`, Material 3 Expressive `1.5.0-alpha29`, Navigation 3 `1.2.0`, Hilt `2.60.1`, Room `3.0.3`, DataStore `1.2.1`, Coil `2.7.0`, OkHttp `5.5.0`, Retrofit `3.0.0`, CameraX `1.6.2`, `playServicesCodeScanner 16.1.0`, `playServicesLocation 21.4.0`.
   - Before referencing any library alias, inspect `gradle/libs.versions.toml` to get the **exact** catalog alias name. Never guess alias names.
2. **DO NOT REWRITE EXISTING WORKING MODULES OR CHANGE THE ARCHITECTURE.**
   - Keep the existing 7 modules intact: `:applications:zoebrew:model`, `:db`, `:data`, `:designsystem`, `:features:onboarding`, `:features:home`, `:features:locations`.
   - Do NOT add new architecture layers (no UseCase layer, no new DI frameworks, no MVI rewrite).
   - ViewModels MUST ONLY call `ZoeBrewCatalogSyncRepository`, `ZoeBrewOrderingRepository`, and `ZoeBrewPreferencesRepository`. **ZERO direct Room DAO or DataStore access from any Composable or ViewModel.**
   - Do NOT modify ProBase `:app` or make ZoeBrew depend on `:app`.
3. **USE NAVIGATION 3 (`androidx.navigation3`), NEVER NAVIGATION 2.**
   - Do NOT import `androidx.navigation.compose.NavHost` or `NavController`.
   - Use `NavDisplay`, `entryProvider`, `entry<ZoeBrewRoute.X>`, `rememberSavedStateNavEntryDecorator()`, `rememberViewModelStoreNavEntryDecorator()`, and typed `SnapshotStateList<ZoeBrewRoute>` back stacks.
   - Use the existing `ZoeBrewRoute` sealed types and `TopLevelTab` enum in `:applications:zoebrew:model`. Do NOT invent a second route hierarchy.
4. **ALPHA SCOPE BOUNDARY (NO P2 BACKEND WORK, NO DEFERRED FEATURES).**
   - Keep ordering, payments, and rewards local through the existing repositories for Alpha. Do NOT invent fake HTTP servers, Stripe checkout backends, or FCM push implementations.
   - Do NOT build gift cards, subscriptions, referrals, scheduled/group/catering orders, reviews/social, admin tools, iOS code, or direct equipment control.
5. **NEVER CHEAT ON TESTS OR BUILDS.**
   - Never use `@Ignore`, `@Disabled`, empty test bodies, `assertTrue(true)`, or commented-out assertions to make a test suite pass.
   - Never silence errors with `runCatching { ... }.getOrNull()` to hide broken logic.
6. **READ BEFORE WRITING.**
   - Before editing or creating any file in a checkpoint, read the existing sibling files listed in that checkpoint so your package names, Gradle convention plugins, Hilt annotations, Material 3 tokens, and code style match 100%.
7. **STOP AT EVERY CHECKPOINT GATE.**
   - After completing a checkpoint's code, tests, and Gradle commands, output the **Mandatory Checkpoint Report** (template at the bottom) and **STOP**. Wait for human approval before starting the next checkpoint.

---

## CHECKPOINT 0: Repository Reconnaissance (READ-ONLY — NO CODE CHANGES)

### Goal
Prove you understand the exact existing codebase, convention plugins, package names, and broken build baseline before touching any file.

### Files You MUST Read First
1. `settings.gradle.kts` (verify all 13 `:applications:zoebrew:*` project paths)
2. `gradle/libs.versions.toml` (record exact aliases for Nav3, Room 3, Hilt, Compose, CameraX, ML Kit code scanner, Accompanist permissions, Location, Splashscreen, JUnit 5, Turbine, MockK, MockWebServer, ZXing/QR encoder if present)
3. `applications/zoebrew/features/home/build.gradle.kts`
4. `applications/zoebrew/db/build.gradle.kts` and `ZoeBrewDatabase.kt`
5. `applications/zoebrew/model/src/main/java/.../navigation/ZoeBrewRoute.kt` (and all 7 files in `model`)
6. `applications/zoebrew/data/` (all repository files, `CustomizationCalculator.kt`, `ZoeBrewSeedCatalog.kt`, `ZoeBrewSecurityConstants.kt`, `ZoeBrewBundleVerifier.kt`, `ZoeBrewNetworkModule.kt`)
7. `applications/zoebrew/designsystem/` (`ZoeBrewTheme`, `ZoeBrewPalette`, `ZoeBrewBrandComponents`, `ZoeBrewIcons`)
8. `applications/zoebrew/features/onboarding/`, `home/`, and `locations/` (all Screens and ViewModels)
9. `docs/ZoeBrew_Mobile_App_Full_Specification.md` (§22, §23) and `docs/screens/` (list filenames)

### Required Output for Checkpoint 0
Produce a concise **Reconnaissance Manifest** listing:
- Exact base package name used across `applications/zoebrew/*`
- Exact Gradle convention plugin IDs used by `features/home` and by an existing Android application module (inspect `:app/build.gradle.kts` for the application convention plugin IDs)
- Exact signatures of `ZoeBrewRoute`, `TopLevelTab`, and `ZoeBrewBottomNavigationBar`
- Exact version catalog aliases for: Nav3, Room 3 + `room3-testing`, CameraX, ML Kit Code Scanner, Accompanist Permissions, Location, Splashscreen, and whether ZXing (or another QR bit-matrix library) already exists in `libs.versions.toml`
- Confirmation of the exact current Gradle failure command output

**GATE 0:** Do NOT create or edit any files yet. Submit the Reconnaissance Manifest and STOP.

---

## CHECKPOINT 1: P0 — Build, Installable App Shell, Nav3 Host & Seed Gating

### Scope IDs
`ZB-P0-01`, `ZB-P0-02`, `ZB-P0-03`, `ZB-P0-04`, `ZB-P0-05`, `ZB-P0-06`, `ZB-P0-07`, `ZB-P0-08`, `ZB-P0-09`, `ZB-P0-10`, `ZB-P0-11`, `ZB-P0-12`

### Implementation Checklist

1. **ZB-P0-01 — Create 5 missing feature modules**
   - Create directories matching `settings.gradle.kts`:
     - `applications/zoebrew/features/menu/`
     - `applications/zoebrew/features/cart/`
     - `applications/zoebrew/features/orders/`
     - `applications/zoebrew/features/rewards/`
     - `applications/zoebrew/features/account/`
   - For each module, copy `applications/zoebrew/features/home/build.gradle.kts` and change ONLY `namespace` and project dependencies (`model`, `data`, `designsystem`, `:core:ui`, lifecycle runtime/viewmodel compose).
   - Add an empty library `src/main/AndroidManifest.xml` (`<manifest />`).
   - Add one compiling placeholder `@Composable` screen per module (replaced in Checkpoints 3–6).

2. **ZB-P0-02 — Create `:applications:zoebrew:apps:mobile`**
   - Create `applications/zoebrew/apps/mobile/build.gradle.kts` using the repo's convention plugins: `composetemplate.android.application`, `composetemplate.android.application.compose`, `composetemplate.android.hilt`, and `kotlin.serialization`.
   - Set:
     - `namespace = "com.zoewave.probase.zoebrew"`
     - `applicationId = "com.zoewave.probase.zoebrew"`
     - `versionCode = 1`
     - `versionName = "0.1.0-alpha"`
   - Add `buildFeatures { buildConfig = true }` and define `buildConfigField("boolean", "DEMO_FIXTURES", "false")` in `defaultConfig` (and optionally `true` ONLY in a dedicated debug fixture flag if needed — default debug & release MUST be `false` so fresh installs are clean).
   - Depend on all 10 ZoeBrew feature modules (`onboarding`, `home`, `locations`, `menu`, `cart`, `orders`, `rewards`, `account`) + `designsystem`, `data`, `db`, `model`, plus Nav3, `core-splashscreen`, Hilt, and Compose UI tooling.
   - Zero dependency on `:app`.

3. **ZB-P0-04, ZB-P0-05, ZB-P0-06, ZB-P0-07 — App Entry & Navigation 3 Host**
   - Create `ZoeBrewApplication : Application()` annotated with `@HiltAndroidApp`.
   - Create `MainActivity : ComponentActivity()` annotated with `@AndroidEntryPoint`:
     - Install splash screen (`installSplashScreen()`) before `super.onCreate(savedInstanceState)`.
     - Call `enableEdgeToEdge()`.
     - Render `ZoeBrewTheme { ZoeBrewNavHost(...) }` with inset-aware Scaffold/padding so Android 15/16+ enforced edge-to-edge never overlaps status bars or gesture nav bars.
   - Build `ZoeBrewNavHost` using **Navigation 3**:
     - Structure pattern (adapt to exact `ZoeBrewRoute` types found in Checkpoint 0):
       ```kotlin
       NavDisplay(
           backStack = activeBackStack,
           onBack = { onBack() },
           entryDecorators = listOf(
               rememberSavedStateNavEntryDecorator(),
               rememberViewModelStoreNavEntryDecorator(),
           ),
           entryProvider = entryProvider {
               entry<ZoeBrewRoute.Onboarding> { ... }
               entry<ZoeBrewRoute.Home> { ... }
               // map ALL ZoeBrewRoute subtypes
           },
       )
       ```
     - Start destination: `ZoeBrewRoute.Onboarding` if `!customerSessionFlow.hasCompletedOnboarding`, else `ZoeBrewRoute.Home`. Wait for the first emission (keep splash screen up or show neutral CreamBackground) so Onboarding does not flash for returning users.
     - Implement **per-tab back stacks** for all 5 `TopLevelTab` entries using the existing `ZoeBrewBottomNavigationBar`:
       - Switching tabs preserves each tab's back stack and scroll state.
       - Show cart badge from `cartQuoteFlow.totalItemCount` (hide when 0).
       - Hide rewards badge when user is a guest.
       - `Menu`, `CustomizeDrink`, `CartCheckout`, `Locations`, `QrScanner`, and `Academy` are pushed onto the active stack (hide bottom bar on Onboarding, CustomizeDrink, CartCheckout, QrScanner, and Locations).
     - Wire **every single** callback in `HomeScreen`, `LocationsScreen`, and `OnboardingScreen` (replace all empty `{}` defaults):
       - Home: `onLocationSelectorClick -> Locations`, `onCartClick -> CartCheckout`, `onOrderNowClick` / `onFullMenuClick -> Menu(null)`, `onCategoryClick -> Menu(category)`, `onProductClick -> CustomizeDrink(productId)`, `onAcademyClick -> Academy(lessonId)`, `onPickupClick -> Orders`, `onPointsClick -> Rewards`.
       - Locations: `onBackClick -> pop`, `onScanTableQrClick -> QrScanner(QrScanPurpose.CAFE_TABLE_TOKEN)`.
       - Onboarding: `onContinueAsGuest`, `onConfirmSignIn`, `onFindLocationFirst -> Locations` (WITHOUT marking onboarding completed).

4. **ZB-P0-08 & ZB-P0-09 — Launcher Icon, Splash & Manifest**
   - Add adaptive launcher icon (`mipmap-anydpi-v26/ic_launcher.xml` + `ic_launcher_round.xml`) with botanical vector foreground on `DeepGreen` background and a `<monochrome>` layer for themed icons.
   - Add splash theme in `res/values/themes.xml` using `Theme.SplashScreen`, `windowSplashScreenBackground = CreamBackground`, `windowSplashScreenAnimatedIcon`, `postSplashScreenTheme`.
   - Configure `apps/mobile/src/main/AndroidManifest.xml`:
     - Permissions: `INTERNET`, `POST_NOTIFICATIONS`, `CAMERA` (`<uses-feature android:name="android.hardware.camera" android:required="false" />`). Omit `ACCESS_*_LOCATION` until Checkpoint 7 adds runtime location support.
     - `android:allowBackup="false"` and declare `android:dataExtractionRules` + `android:fullBackupContent` XML files excluding the Room DB and DataStore preferences.

5. **ZB-P0-10 & ZB-P0-11 — Disable Demo Pollution & Fix Fresh-Install Defaults**
   - Inject a `@Named("demoFixturesEnabled") Boolean` (default `false` from `BuildConfig.DEMO_FIXTURES`) into the data seeding path.
   - When `false`: catalog products, locations, reward offers, reward catalogue, and Academy lessons still seed (the store catalog), **BUT** `initialSeedCartItems()`, `initialSeedOrders()`, `initialPointsLedger()`, and the 3 pre-completed Academy lessons MUST NOT be inserted.
   - Fresh install state MUST be: empty cart (`0` items), `0` orders, `0` points, guest session, `appliedRewardIdFlow` = `null` (never auto-apply `rew_200_checkout`).
   - Do NOT silently assume `loc_marina_dt` is selected before the user chooses a location: expose an explicit `selectedLocationId: String?` (or `hasExplicitLocationSelection` flag) so Home/Locations clearly show a **"Select a location"** prompt until chosen.

6. **ZB-P0-12 — Room 3 Schema Export & Migration Harness**
   - In `ZoeBrewDatabase`: set `exportSchema = true`.
   - In `applications/zoebrew/db/build.gradle.kts`: configure Room 3 schema export (`room3 { schemaDirectory("$projectDir/schemas") }` — verify exact plugin syntax from Checkpoint 0).
   - Ensure `fallbackToDestructiveMigration` is ONLY applied in debug builds (inject `isDebug: Boolean`), NEVER in release.
   - Add `applications/zoebrew/db/src/androidTest/` (or JVM test if supported by `room3-testing`) v1 schema verification test proving `schemas/.../1.json` is exported and valid.

7. **ZB-P0-03 — Verification Script**
   - Add a checked-in script `scripts/verify_zoebrew.sh` (chmod +x) running `./gradlew :applications:zoebrew:apps:mobile:assembleDebug` and unit tests.

### Checkpoint 1 Tests to Write
- `applications/zoebrew/data/src/test/.../FreshInstallSeedingTest.kt`:
  1. When `demoFixturesEnabled = false`: catalog products/locations/lessons ARE seeded, while cart is empty, orders list is empty, points transactions list is empty, and completed Academy lessons is empty.
  2. `appliedRewardIdFlow` defaults to `null` even for a signed-in user.
- `applications/zoebrew/apps/mobile/src/test/.../ZoeBrewNavStateTest.kt`:
  1. Start route is `Onboarding` when `hasCompletedOnboarding == false` and `Home` when `true`.
  2. Switching tabs preserves each tab's independent back stack.
  3. Pushing `CustomizeDrink` then calling `onBack` returns to previous route without clearing other tabs.

### Checkpoint 1 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
./gradlew :applications:zoebrew:data:testDebugUnitTest :applications:zoebrew:apps:mobile:testDebugUnitTest
```
Verify `applications/zoebrew/db/schemas/` contains the generated `1.json` schema file.

**GATE 1:** Output the Mandatory Checkpoint Report with command outputs and STOP.

---

## CHECKPOINT 2: P1.5 — Data Layer Bug Fixes & Core Unit Test Suite

### Scope IDs
`ZB-FIX-01`, `ZB-FIX-02`, `ZB-FIX-03`, `ZB-FIX-04`, `ZB-FIX-05`, `ZB-FIX-06`, `ZB-FIX-07`, `ZB-T-01`, `ZB-T-02`, `ZB-T-03`, `ZB-T-05`

### Implementation Checklist

1. **ZB-FIX-01 — Unique Order Numbers & Separate Pickup Codes**
   - Replace `(nowMs % 8999) + 1000` in `ZoeBrewOrderingRepository.placeOrder()`.
   - Generate a collision-free `displayOrderNumber` (e.g., `"ZB-" + UUID.randomUUID().toString().take(8).uppercase()`).
   - Generate `pickupCode` separately using `SecureRandom` (4-digit or alphanumeric code, checked against active orders to prevent active collisions).

2. **ZB-FIX-02 — Remove Unsplash from Trusted CDN Hosts**
   - Remove `images.unsplash.com` from `ZoeBrewSecurityConstants.TRUSTED_CDN_HOSTS`.
   - Ensure Coil image loading uses its own standard OkHttp client, NOT the hardened catalog CDN OkHttp client.

3. **ZB-FIX-03 — Per-Location Tax Rate**
   - Add `taxRate: Double` (or `taxRateBasisPoints: Int`, e.g., `941` / `0.094118` for SF seed locations) to `ZoeBrewLocation` (with a sensible default for backward JSON compatibility).
   - Update `ZoeBrewOrderingRepository` cart quote and order creation to read the selected location's tax rate instead of hardcoded `SF_TAX_RATE`.

4. **ZB-FIX-04 — Reconcile Points Math**
   - Centralize earn math in a single pure function (e.g., `RewardsCalculator.calculateEarnedPoints(totalCents: Int): Int = totalCents / 20`). Remove the hidden `coerceAtLeast(15)` floor (or make any minimum explicit in `RewardsCalculator` and surfaced in UI copy — removing the hidden floor is preferred so `totalCents / 20` matches UI copy everywhere).
   - Ensure every earn/redeem updates the Room points ledger AND derives/reconciles the balance so `currentBalance == sum(ledger deltas)` holds as a strict invariant.

5. **ZB-FIX-05 — Eliminate Silent JSON Drops**
   - Audit every `runCatching { ...decodeFromString(...) }.getOrNull()` + `mapNotNull` across `applications/zoebrew/data/`.
   - Replace with a shared helper that logs decode failures, increments/exposes a `catalogCorruptionDetectedFlow: StateFlow<Boolean>` (or `decodeErrorCountFlow`), so corrupt Room rows trigger a recoverable "Catalog needs refresh" state instead of silently disappearing.

6. **ZB-FIX-06 — Zero Demo Defaults in `HomeViewModel` / `HomeUiState`**
   - Change `HomeUiState` defaults to empty/zero (`cartCount = 0`, `pointsBalance = 0`, empty location name, empty lists, `isLoading = true` until first flow emission). Never flash `"420 pts"`, `"2 items"`, or `"Marina"` on frame 1.

7. **ZB-FIX-07 — Propagate CDN Sync State & Retry**
   - Expose `lastCdnSyncStatusFlow` + structured sync outcome (`SyncedFromCdn`, `UpToDate`, `CachedFallback(reason)`) to UI state (Home & Menu).
   - Add exponential backoff retry (e.g., 3 attempts on IO/5xx) ONLY for idempotent GET requests in `ZoeBrewCatalogSyncRepository`. Never auto-retry non-idempotent writes without an idempotency key.

8. **Pre-requisite for ZB-P1-03 — Fix `CustomizationCalculator` Over-Max Bug Now**
   - In `CustomizationCalculator.evaluate()`, stop silently dropping selections above `group.maxSelections` with `.take(...)`.
   - If a group has `selectedCount < group.minSelections` OR `selectedCount > group.maxSelections`, mark `isValid = false` and attach a structured validation error keyed by `group.id` (e.g., `groupErrors: Map<String, String>`).
   - Update `ZoeBrewOrderingRepository.addOrUpdateCustomizedProduct()` to reject any evaluation where `!evaluated.isValid` (return a typed failure result or throw `IllegalArgumentException` — prefer returning a sealed result `AddToCartResult.Success` / `AddToCartResult.InvalidCustomization(reasons)`).

### Checkpoint 2 Tests to Write (ZERO SKIPPED TESTS)

1. **`ZB-T-01` — `CustomizationCalculatorTest.kt`** (`:applications:zoebrew:data` unit test)
   - Default selections evaluate as valid with expected base price/calories/caffeine.
   - Missing required group (`selected < minSelections`) returns `isValid == false` with error for that group.
   - Over-max selection (`selected > maxSelections`) returns `isValid == false` (NOT silently truncated!).
   - Price, calorie, and caffeine deltas sum accurately across multiple groups.
   - Allergen add/remove works: swapping dairy milk to oat milk removes `"Dairy"`, selecting almond milk adds `"Tree Nuts"`.
   - Dietary labels recompute accurately after customization.

2. **`ZB-T-02` — `ZoeBrewOrderingRepositoryTest.kt`** (`:applications:zoebrew:data` unit test)
   - `cartQuoteFlow` flags sold-out items, unsupported service mode items, and station-outage items in `unavailableItemReasons` and blocks checkout.
   - Tax uses the selected location's `taxRate` (test two locations with different tax rates).
   - Reward discount applies only when explicitly selected and affordable; never auto-applied.
   - `placeOrder(idempotencyKey)` called twice with the SAME key returns ONE order with `wasDeduplicated == true` on the second call and does NOT double-deduct or double-award points.
   - Two consecutive `placeOrder()` calls with different keys produce unique `displayOrderNumber` values even within the same millisecond.
   - `placeOrder()` returns `ValidationFailed` on empty cart, unavailable item, or invalid café table token, leaving cart intact.
   - `requestCancelOrder()` succeeds in `CONFIRMED` and `QUEUED`, and fails with explicit message in `PREPARING`/`READY`/`COMPLETED`.
   - `reorderValidated()` adds available items, skips unavailable items, and names skipped items in `message` (never substitutes).
   - Points ledger invariant: after earn + redeem orders, `rewardsAccount.pointsBalance == pointsTransactions.sumOf { it.pointsDelta }`.
   - `addOrUpdateCustomizedProduct()` rejects invalid customization (`isValid == false`).

3. **`ZB-T-03` — `ZoeBrewBundleVerifierAndSyncTest.kt`** (`:applications:zoebrew:data` unit test with `MockWebServer` + dynamically generated **test** Ed25519 keypair — NEVER use any production private key)
   - Valid signed manifest + Zstd bundle round-trips and verifies.
   - Tampered signature fails verification.
   - Tampered SHA-256 hash fails verification.
   - Oversized payload / decompression bomb exceeds bound and fails before memory exhaustion.
   - Untrusted host (including `images.unsplash.com`!) is rejected by the CDN client interceptor.
   - CDN failover falls back to secondary host, and offline falls back to `CachedFallback` with reason preserved.
   - `UpToDate` vs `SyncedFromCdn` vs `CachedFallback` outcomes emit accurately.

4. **`ZB-T-05` — `ZoeBrewDaoAndCorruptionTest.kt`** (`:applications:zoebrew:db` / `:data` test)
   - DAO round-trip for products, cart items, orders, points transactions, favorites, Academy progress, support cases.
   - `replaceCatalog` atomicity (old catalog replaced cleanly without partial state).
   - Inserting a corrupt JSON payload row does NOT crash AND triggers the decode-failure/corruption signal (ZB-FIX-05).

### Checkpoint 2 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:db:testDebugUnitTest :applications:zoebrew:data:testDebugUnitTest
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
```

**GATE 2:** Output the Mandatory Checkpoint Report with test counts (total, passed, 0 failed, 0 skipped) and STOP.

---

## CHECKPOINT 3: P1 — Menu & Customize (`:applications:zoebrew:features:menu`) + Expanded Alpha Catalog

### Scope IDs
`ZB-P1-01`, `ZB-P1-02`, `ZB-P1-03`, `ZB-P1-04`, `ZB-P1-05`, `ZB-P1-27`, `ZB-P1-28`

### Reference Files to Read First
- `docs/screens/Customize.png` (visual layout target for `CustomizeDrinkScreen`)
- `applications/zoebrew/features/home/src/main/java/.../HomeScreen.kt` (reuse designsystem components, typography, spacing, station-outage banner pattern)
- `applications/zoebrew/designsystem/` (all components and icons)
- `applications/zoebrew/data/.../ZoeBrewSeedCatalog.kt`

### Implementation Checklist

1. **ZB-P1-27 & ZB-P1-28 — Credible Alpha Catalog (20–30 SKUs)**
   - Expand `ZoeBrewSeedCatalog.kt` from 11 products to **20–30 sellable SKUs** (minimum 2–3 per `MenuCategoryId` across all 10 categories).
   - Ensure each product has:
     - Accurate `requiredEquipment` and `supportedServiceModes`
     - Family-appropriate `modifierGroups` (e.g., pastries get warming only; refreshers get ice/garnish; espresso/matcha get size, milk, sweetness, temperature, add-ons)
     - At least 1 product with `isSoldOut = true` for testing
     - Non-empty accessibility `imageAltText` (add field to product model if missing, with default fallback to `name`)
     - Note clearly in a TODO comment on seed URLs that Unsplash URLs are debug/alpha placeholders to be replaced by ZoeBrew CDN assets before pilot (never add Unsplash back to `TRUSTED_CDN_HOSTS`).
   - Add a shared UI state component set in `:applications:zoebrew:designsystem` (`ZoeBrewLoadingState`, `ZoeBrewEmptyState`, `ZoeBrewErrorBanner`, `ZoeBrewStationOutageBanner`) so Menu, Home, Cart, and Orders reuse one consistent implementation.

2. **ZB-P1-01 & ZB-P1-05 — `MenuScreen` & `MenuViewModel`**
   - Constructor/route accepts `initialCategory: MenuCategoryId?`.
   - Category chip row sorted by `MenuCategoryId.sortOrder`: **hide chips for any category that has 0 products** for the current location/mode.
   - Product list/grid from `productsFlow` filtered by selected location + `ServiceMode` (`supportedServiceModes`, `location.supportsEquipment(product.requiredEquipment)`).
   - Client-side text search (name + shortDescription) + filter chips: Caffeine-Free, Dairy-Free, Vegan, Gluten-Free.
   - Each product card displays: `ZoeBrewBeverageImage` (with `contentDescription = product.imageAltText`), name, `shortDescription`, starting price (`formatUsdCents(basePriceCents)`), `badgeAttribute`, caffeine/allergen flags, and a **Sold Out** overlay that disables tap (`enabled = !product.isSoldOut`).
   - Show `stationInterruptionNotice` banner if present, offline/sync fallback banner from `lastCdnSyncStatusFlow`, and clean empty state when search/filters match 0 items.

3. **ZB-P1-02, ZB-P1-03, ZB-P1-04 — `CustomizeDrinkScreen` & `CustomizeDrinkViewModel`**
   - Route accepts `productId: String` and `editingCartItemId: String?`.
   - When `editingCartItemId != null`, pre-populate saved modifier selections and quantity from the cart item; CTA reads `"Update Cart — $X.XX"`. Otherwise `"Add to Cart — $X.XX"`.
   - Render `product.modifierGroups` **generically** by `ModifierGroupStyle`:
     - `CARD_GRID`, `SEGMENTED_TWO`, `PILL_ROW`, `ADDON_LIST`
     - **NEVER hardcode modifier groups by product ID.**
   - Re-evaluate `CustomizationCalculator.evaluate()` on every selection change:
     - Live price (`unitPriceCents * quantity`), live calories, live caffeine mg.
     - Disable sticky bottom CTA whenever `!evaluated.isValid`.
     - Highlight offending modifier group(s) with inline error text from `evaluated.groupErrors`.
   - Quantity stepper (min 1, max 20).
   - Favorite heart button wired to `toggleFavoriteDrink()`.
   - When `product.academyLessonId != null`, render an inline "Learn the craft" card navigating to `ZoeBrewRoute.Academy(lessonId)`.
   - **Nutrition & Allergen Panel (ZB-P1-04)**:
     - Label calories and caffeine explicitly as **"Estimated"** whenever `nutritionStatus == ESTIMATE`.
     - Render recomputed `evaluated.allergens` and `evaluated.dietaryLabels` chips.
     - Highlight matches against `dietaryPreferencesFlow` (highlight ONLY — never silently hide options).
     - Show persistent severe-allergy disclaimer: `"Items are prepared on shared equipment. If you have a severe allergy, please contact the location before ordering."`

4. **Wire into `ZoeBrewNavHost`**: Replace the placeholder Menu and Customize routes with the real screens.

### Checkpoint 3 Tests to Write
- `applications/zoebrew/features/menu/src/test/.../MenuViewModelTest.kt` (using Turbine):
  1. Filters products by selected location equipment and service mode.
  2. Hides category chips that have 0 products.
  3. Search query and dietary filter toggles narrow results accurately and reset cleanly.
  4. Sold-out products remain visible with `isSoldOut == true`.
- `applications/zoebrew/features/menu/src/test/.../CustomizeDrinkViewModelTest.kt` (using Turbine):
  1. Live price, calories, and caffeine update immediately when modifier option toggled.
  2. CTA `canAddToCart` becomes `false` and group error appears when required group unselected OR over-max selected.
  3. Calling `submit()` while invalid does NOT call repository add-to-cart.
  4. Editing an existing cart item loads prior selections and updates instead of duplicating.
  5. Seed catalog invariant test: all 10 categories have ≥2 products and at least 1 product is `isSoldOut`.

### Checkpoint 3 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:features:menu:testDebugUnitTest :applications:zoebrew:data:testDebugUnitTest
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
```

**GATE 3:** Output the Mandatory Checkpoint Report and STOP.

---

## CHECKPOINT 4: P1 — Cart & Checkout (`:applications:zoebrew:features:cart`)

### Scope IDs
`ZB-P1-06`, `ZB-P1-07`, `ZB-P1-08`, `ZB-P1-09`

### Implementation Checklist

1. **ZB-P1-06 — `CartCheckoutScreen` & `CartCheckoutViewModel`**
   - Observe `cartQuoteFlow`, `customerSessionFlow`, `selectedPaymentMethodFlow`, `rewardCatalogueFlow`, `rewardsAccountFlow`.
   - Prominent header showing selected location name + `serviceMode` badge + `"Change"` button navigating to `ZoeBrewRoute.Locations`. If no location selected, show blocking warning + `"Select Location"` button.
   - Line items: product image, name, `customizationSummary`, unit/line price, quantity stepper (`updateCartItemQuantity`), remove button (`deleteCartItem`), row tap → `ZoeBrewRoute.CustomizeDrink(productId, editingCartItemId = item.id)`.
   - Per-item `unavailableItemReasons`: display inline red warning on each affected item and disable checkout until removed/resolved.
   - Price breakdown: Subtotal, Reward Discount (if applied), **"Estimated tax"** (ZB-FIX-03), Total — all formatted via `formatUsdCents`.
   - Empty-cart state with `"Browse Menu"` CTA → `ZoeBrewRoute.Menu(null)`.

2. **ZB-P1-07 — Idempotent Checkout**
   - Hold a single `pendingIdempotencyKey: String?` in `CartCheckoutViewModel`:
     - Generate a new `UUID.randomUUID().toString()` when a checkout attempt begins (or when cart contents change).
     - Reuse the **exact same** key across retries/double-taps of the same checkout attempt.
     - Clear/rotate the key ONLY after a `Confirmed` order or when the cart is mutated.
   - Disable the "Place Order" button while `isSubmitting == true`.
   - Handle `PlaceOrderResult.Confirmed`: emit one-shot navigation event to `ZoeBrewRoute.Orders` (with the new `orderId` / `displayOrderNumber` highlighted).
   - Handle `PlaceOrderResult.ValidationFailed(reason)`: show inline error banner and preserve cart intact.
   - Display draft cancellation/refund policy disclosure text above submit button, explicitly tagged in comments/copy as draft Alpha policy (cancel allowed only prior to preparation; no tips).

3. **ZB-P1-08 — Simulated Payment Selector & Guest Checkout**
   - Render selectable payment methods from `ZoeBrewSeedCatalog.paymentMethods` wired to `selectPaymentMethod()`, clearly labeled **"Simulated Alpha Payment"**.
   - **Allow guest checkout** — NEVER force sign-in to place an order.
   - For signed-in members: show points earn estimate (`RewardsCalculator.calculateEarnedPoints(quote.totalCents)`).
   - For guests: show subtle `"Join ZoeBrew Rewards to earn points on future orders"` row (non-blocking).

4. **ZB-P1-09 — Opt-In Rewards Application**
   - For signed-in members, show eligible/ineligible items from `rewardCatalogueFlow` based on `rewardsAccountFlow.pointsBalance`.
   - Tap to apply via `setAppliedRewardId(reward.id)` or remove via `setAppliedRewardId(null)`.
   - Reflect `rewardDiscountCents`, `redeemedPoints`, and `appliedRewardTitle` in the price breakdown.

5. **Wire into `ZoeBrewNavHost`**: Replace the Cart placeholder route.

### Checkpoint 4 Tests to Write
- `applications/zoebrew/features/cart/src/test/.../CartCheckoutViewModelTest.kt` (using Turbine):
  1. Checkout button disabled when cart empty, when any item has an `unavailableItemReasons` entry, or while `isSubmitting == true`.
  2. Double-tap / retry during same cart revision passes the **exact same** idempotency key to `placeOrder()`.
  3. Mutating cart quantity generates a NEW idempotency key on the next checkout attempt.
  4. `ValidationFailed` surfaces error message and keeps cart intact.
  5. `Confirmed` emits navigation event with created order ID.
  6. Guest user can check out without signing in and sees guest join prompt instead of points earn.
  7. Member can apply and remove an affordable reward; unaffordable reward cannot be applied.

### Checkpoint 4 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:features:cart:testDebugUnitTest
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
```

**GATE 4:** Output the Mandatory Checkpoint Report and STOP.

---

## CHECKPOINT 5: P1 — Orders, Real QR Rendering & Shared QR Scanner (`:applications:zoebrew:features:orders`)

### Scope IDs
`ZB-P1-10`, `ZB-P1-11`, `ZB-P1-12`, `ZB-P1-13`, `ZB-P1-14`, `ZB-P1-15`

### Implementation Checklist

1. **ZB-P1-10 — `OrdersScreen` & `OrdersViewModel`**
   - Read strictly from `ordersFlow`.
   - Segmented filter tabs: **Active** (`status.isActive`), **Past** (completed), **Canceled / Refunded** (`status.isCanceledOrRefunded`).
   - Order cards: `displayOrderNumber`, location name, mode badge (`iconForServiceMode`), status badge (`badgeLabel`), item count, total (`formatUsdCents`), timestamp. Empty state per tab.
   - Completed order card includes **"Reorder"** button calling `reorderValidated(items)`: show snackbar/banner with `result.message` (naming any unavailable items that were skipped) and navigate to `CartCheckout`.

2. **ZB-P1-11, ZB-P1-12, ZB-P1-13, ZB-P1-14 — Order Detail, Real QR & Cancel**
   - Tapping an order opens Order Detail (either sub-route or in-screen detail state supporting back navigation):
     - Full status timeline rendered from `buildTimelineFor(order)` (handles drive-through vs walk-up vs café branches).
     - `pickupInstructions`, `pickupPointLabel`, itemized list with customization summaries, payment summary (`paymentMethodLabel`, subtotal, discount, estimated tax, total), points earned/redeemed.
     - **Receipt Share**: button invoking Android `Intent.ACTION_SEND` (`text/plain`) with formatted receipt summary.
     - **"Order Help"** button navigating to Support with `displayOrderNumber` prefilled.
   - **ZB-P1-12 — Real QR Matrix Rendering**:
     - Replace the fake decorative `ZoeBrewTokenQrMatrix` canvas with a **real scannable QR code** encoding `order.rotatingQrToken` (use a QR encoder from `libs.versions.toml` if present; if none is in the catalog, implement a clean, standards-compliant QR Version 2–4 byte-mode generator OR notify the human reviewer BEFORE touching `libs.versions.toml` — NEVER silently modify `libs.versions.toml`).
     - Display `order.pickupCode` in large, high-contrast monospace/display typography alongside the QR.
     - Copy below QR MUST accurately reflect what the code does: `"Code refreshes when your order status updates"` (do NOT promise timed 30-second rotation).
   - **ZB-P1-13 — Cancellation**:
     - Show `"Cancel Order"` button ONLY when `order.status == OrderStatus.CONFIRMED || order.status == OrderStatus.QUEUED`.
     - On tap, confirm via dialog, call `requestCancelOrder(order.id)`. If an `IllegalStateException` is thrown, display its message verbatim. Do NOT promise automated refunds in copy.
   - **ZB-P1-14 — Debug-Only Status Simulation**:
     - Show a subtle `"Alpha: Simulated status"` disclaimer banner on active orders.
     - Any `"Simulate Next Status"` button calling `advanceOrderLifecycle(order.id)` MUST be gated behind `isDebugBuild` (injected boolean from `BuildConfig.DEBUG`) so it NEVER appears in release builds.
     - For Drive-Through active orders awaiting arrival, show `"Scan Arrival QR"` → `ZoeBrewRoute.QrScanner(QrScanPurpose.DRIVE_THROUGH_ARRIVAL, orderId)`.

3. **ZB-P1-15 — Shared QR Scanner Composable**
   - Build ONE reusable `ZoeBrewQrScannerScreen(purpose: QrScanPurpose, orderId: String?)` (in `features:orders` or `designsystem`, wired to `ZoeBrewRoute.QrScanner`).
   - Use CameraX + ML Kit Code Scanner (`playServicesCodeScanner` / CameraX preview + analyzer using the exact catalog dependencies verified in Checkpoint 0) + Accompanist Permissions.
   - Permission UX:
     - Request `CAMERA` ONLY when the user enters the scanner screen (never at cold start).
     - Provide rationale UI + denied state UI.
     - **Manual entry fallback** always accessible (enter 4-digit `pickupCode` or typed table token like `ZB-TABLE-04`).
     - Torch toggle button when camera flash is available.
   - Handle all 3 `QrScanPurpose` modes:
     - `DRIVE_THROUGH_ARRIVAL`: display safety banner **"Only scan when parked or stopped."** Scan/manual submit → `confirmArrivalViaQr(orderId, payload)` → return to Order Detail.
     - `CAFE_TABLE_TOKEN`: validate against selected location's `validTableTokens` → `selectLocationAndMode(..., tableToken)` → return with confirmation or inline invalid-token error.
     - `KIOSK_PAIRING`: scan displays parsed pairing payload and requires an **explicit "Confirm Pairing" button press** before linking (NEVER auto-submit or auto-charge).

4. **Wire into `ZoeBrewNavHost`**: Replace Orders and QrScanner placeholder routes.

### Checkpoint 5 Tests to Write
- `applications/zoebrew/features/orders/src/test/.../OrdersViewModelTest.kt` (using Turbine):
  1. Orders partition cleanly across Active, Past, and Canceled tabs.
  2. Timeline builder produces distinct drive-through vs walk-up/café steps.
  3. Cancel action is allowed only in `CONFIRMED`/`QUEUED` and surfaces verbatim exception message otherwise.
  4. `reorderValidated` forwards skipped-item message to UI state.
  5. Debug status-advance action is hidden when `isDebugBuild == false`.
- `applications/zoebrew/features/orders/src/test/.../QrScannerViewModelTest.kt`:
  1. `DRIVE_THROUGH_ARRIVAL` calls `confirmArrivalViaQr` with scanned/manual payload.
  2. `CAFE_TABLE_TOKEN` rejects invalid tokens with inline error and accepts valid tokens.
  3. `KIOSK_PAIRING` enters a confirmation-pending state and does NOT auto-submit on scan.
- `QrEncoderTest.kt`: verifies generated QR bit matrix is non-empty, square, valid QR dimension (`21 + 4*n`), and deterministic for a given `rotatingQrToken`.

### Checkpoint 5 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:features:orders:testDebugUnitTest
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
```

**GATE 5:** Output the Mandatory Checkpoint Report and STOP.

---

## CHECKPOINT 6: P1 — Rewards, Account, Academy, Support & Legal (`features:rewards`, `features:account`)

### Scope IDs
`ZB-P1-16`, `ZB-P1-17`, `ZB-P1-18`, `ZB-P1-19`, `ZB-P1-20`

### Implementation Checklist

1. **ZB-P1-16 — `RewardsScreen` & `RewardsViewModel` (`:applications:zoebrew:features:rewards`)**
   - Guest state: show Rewards overview benefits + `"Join ZoeBrew Rewards"` CTA launching Onboarding sign-in flow.
   - Member state:
     - Balance, tier, milestone progress bar from `rewardsAccountFlow` (`progressFraction`, `pointsNeededForMilestone`).
     - Offers list from `rewardOffersFlow`.
     - Catalogue list from `rewardCatalogueFlow` showing enabled/locked affordability states.
     - Points history ledger from `pointsTransactionsFlow`.
     - Explicit Alpha disclosure: `"Alpha preview: points are stored locally on this device."`
     - Expandable/navigable draft Rewards Program Terms (marked draft placeholder).

2. **ZB-P1-17 — `AccountScreen` & `AccountViewModel` (`:applications:zoebrew:features:account`)**
   - Profile header from `customerSessionFlow` (Guest with Sign In CTA vs Member with name/email).
   - Favorites list from `favoritesFlow`: tap opens `CustomizeDrink` with saved `selectedOptionsByGroup`; delete removes favorite.
   - Simulated Payment Methods section (same repository source as Cart).
   - Dietary preferences toggles (`toggleDietaryPreference`).
   - Notification preferences (`updateNotificationPreferences`): separate toggles for **Essential Order Updates** vs **Promotional Offers** + quiet hours. Turning on notifications triggers contextual `POST_NOTIFICATIONS` permission check (Android 13+).
   - Selected Location & Service Mode summary row → `Locations`.
   - Entry rows for **ZoeBrew Academy** (`ZoeBrewRoute.Academy(null)`), **Help & Support**, and **Legal & Policies**.
   - Member actions: **Sign Out** (`signOutToGuest()`) and **Delete Account** behind a confirmation dialog requiring the user to type `"DELETE"` (explaining that local Room + DataStore data will be permanently wiped) → `requestAccountDeletion()`.

3. **ZB-P1-18 — `AcademyScreen` & `AcademyViewModel` (in `:applications:zoebrew:features:account`)**
   - Accepts optional `lessonId: String?`.
   - Lesson list + Lesson detail view over `academyLessonsFlow` and progress flows.
   - Clearly separate **`heritageSummary`** ("Traditional Heritage") and **`zoebrewInterpretation`** ("The ZoeBrew Interpretation") in distinct cards/sections.
   - Display `keyTechniques`, `pairingSuggestion`, and a linked product button → `CustomizeDrink(productId)`.
   - Wire Complete and Bookmark toggles to `toggleAcademyLessonCompleted()` (and bookmark repo method if present). No video player / LMS.

4. **ZB-P1-19 & ZB-P1-20 — Support, FAQ & Legal Stubs (in `:applications:zoebrew:features:account`)**
   - Support screen/sheet:
     - Issue picker over `SupportIssueType.entries`, notes text field, optional order reference field (prefilled when launched from Order Detail `"Order Help"`), Submit → `createSupportCase()`.
     - Existing cases list from `supportCasesFlow` showing `statusLabel` and order reference.
     - Local FAQ section covering: wrong location/mode, pickup code help, drive-through lane help, duplicate-charge check.
   - Legal & Policies screen with static Alpha draft sections for: Terms of Service, Privacy Notice, Shared-Equipment Allergen Statement, Non-Alcoholic Beverage Statement, and Data Export / Account Deletion Explanation.

5. **Wire into `ZoeBrewNavHost`**: Replace Rewards, Account, Academy, Support, and Legal placeholder routes.

### Checkpoint 6 Tests to Write
- `applications/zoebrew/features/rewards/src/test/.../RewardsViewModelTest.kt`: guest vs member UI states, reward affordability calculation, history rendering.
- `applications/zoebrew/features/account/src/test/.../AccountViewModelTest.kt`: dietary toggle, notification split toggle, sign-out, account deletion confirmation guard (cannot delete without `"DELETE"` confirmation), Academy completion toggle, support case creation with prefilled order reference.

### Checkpoint 6 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:features:rewards:testDebugUnitTest :applications:zoebrew:features:account:testDebugUnitTest
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
```

**GATE 6:** Output the Mandatory Checkpoint Report and STOP.

---

## CHECKPOINT 7: P1 — Finish Existing Features (Home, Locations, Onboarding) & Contextual Permissions

### Scope IDs
`ZB-P1-21`, `ZB-P1-22`, `ZB-P1-23`, `ZB-P1-24`, `ZB-P1-25`, `ZB-P1-26`, `ZB-P1-29`

### Implementation Checklist

1. **ZB-P1-21 — Finish `HomeScreen` & `HomeViewModel`**
   - Time-aware greeting derived from `LocalTime.now().hour` (Morning `< 12`, Afternoon `12..16`, Evening `17+`) + `firstName` (or `"Good morning"` for guest). Never hardcode `"GOOD AFTERNOON, MAYA"`.
   - Explore grid iterates over **all** `MenuCategoryId` entries that have ≥1 available product (do not hardcode 6 categories or drop categories silently).
   - `quickReorderItem`: derive from the **most recent completed order's first item** (or hide the Quick Reorder card cleanly if the user has no completed orders — never hardcode `prod_golden_hour_latte`).
   - Render explicit loading skeleton and empty/error states while `productsFlow` is loading or empty, plus a non-blocking offline/fallback banner driven by `lastCdnSyncStatusFlow`.
   - Add pull-to-refresh (`PullToRefreshBox`) calling `syncCatalogFromCdn(force = true)`.
   - Show an explicit `"Select a location"` callout card when no location has been selected yet (ZB-P0-11).

2. **ZB-P1-22, ZB-P1-23, ZB-P1-24, ZB-P1-29 — Finish `LocationsScreen` & `LocationsViewModel`**
   - **ZB-P1-22**: Add `city: String` and `postalCode: String` fields (with defaults for backward JSON compatibility) to `ZoeBrewLocation` and populate them on seed locations. Delete the `"San Francisco 94123 94111 94102"` hardcoded search hack in `LocationsViewModel`; match queries against `name`, `address`, `city`, and `postalCode`.
   - **ZB-P1-22**: Fix the `"List View"` / `"List View"` ternary bug in `LocationsScreen`.
   - **ZB-P1-23**: Remove the fake drawn `Canvas` `"LIVE STATION MAP"` completely. Ship **accessible list-only** for Alpha with a `"Directions"` button launching a `geo:` / Google Maps intent using `location.coordinates`. (Do NOT ship a broken Maps Compose view without a configured Maps API key.)
   - **ZB-P1-24**: Remove hardcoded fake `distanceLabel` strings (`"0.6 mi away"`). Add a `"Near me"` button that requests `ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION` in context (add permissions to manifest now); when granted, compute real haversine distance via `FusedLocationProviderClient`; when NOT granted, **omit distance completely** (never show a fake distance).
   - **ZB-P1-29**: Gate the `"Demo Verified Table Token (ZB-TABLE-04)"` shortcut button behind `isDebugBuild` (`BuildConfig.DEBUG`) so non-debug builds require scanning or entering a verified table token.

3. **ZB-P1-25 — Contextual Runtime Permissions Audit**
   - Verify **ZERO** runtime permission dialogs appear on app cold start or during Onboarding.
   - Location permission requested ONLY on tapping `"Near me"` in Locations (manual search always works without it).
   - `POST_NOTIFICATIONS` requested ONLY after first confirmed order (prompt card) or when toggling notifications on in Account.
   - `CAMERA` requested ONLY upon entering `QrScanner` (manual code entry always works without it).
   - Every permission has rationale UI + denied-state UI.

4. **ZB-P1-26 — Finish `OnboardingScreen` & `OnboardingViewModel`**
   - Start name and email fields **empty** (remove hardcoded `"Maya Lin"` / `"maya.lin@zoebrew-member.com"`).
   - Add inline validation: non-blank name, valid email pattern (`Patterns.EMAIL_ADDRESS` or pure Kotlin regex so unit tests run on JVM without Robolectric).
   - Configure `ImeAction.Next` on Name and `ImeAction.Done` on Email triggering submit.
   - Update Alpha sign-in copy so it does NOT falsely promise cloud sync (`"Create a local Alpha profile to track rewards and favorites on this device"`).
   - Include informational permission primer copy only (no permission requests triggered).

### Checkpoint 7 Tests to Write
- `applications/zoebrew/features/home/src/test/.../HomeViewModelTest.kt`:
  1. Time-aware greeting returns Morning/Afternoon/Evening for 8:00, 14:00, 19:00 (inject `Clock` or `hourProvider: () -> Int`).
  2. First state has zero demo values (`cartCount == 0`, `pointsBalance == 0`).
  3. `quickReorderItem` uses the most recent completed order and is `null` when no completed orders exist.
  4. Explore categories include all populated categories.
  5. Pull-to-refresh invokes `syncCatalogFromCdn(force = true)` and exposes fallback status.
- `applications/zoebrew/features/locations/src/test/.../LocationsViewModelTest.kt`:
  1. Search matches `name`, `address`, `city`, and `postalCode` without hardcoded SF string.
  2. Distance is `null` when no user coordinates are available, and computes accurate miles when coordinates are provided.
  3. Café table-delivery validation accepts valid table token and rejects invalid token.
- `applications/zoebrew/features/onboarding/src/test/.../OnboardingViewModelTest.kt`:
  1. Initial name and email are empty strings.
  2. Blank name or malformed email sets inline errors and blocks sign-in.
  3. Valid name + email completes sign-in.

### Checkpoint 7 Verification Commands (MUST ALL PASS)
```bash
./gradlew :applications:zoebrew:features:home:testDebugUnitTest \
          :applications:zoebrew:features:locations:testDebugUnitTest \
          :applications:zoebrew:features:onboarding:testDebugUnitTest
./gradlew :applications:zoebrew:apps:mobile:assembleDebug
```

**GATE 7:** Output the Mandatory Checkpoint Report and STOP.

---

## CHECKPOINT 8: Full Test Suite, Compose Golden-Path UI Tests, R8 Release Check & Alpha DoD

### Scope IDs
`ZB-T-04`, `ZB-T-06`, §1.4 doc audit, §9 Alpha Definition of Done

### Implementation Checklist

1. **ZB-T-06 — Compose UI Golden-Path Tests** (`applications/zoebrew/apps/mobile/src/androidTest/` or feature UI tests)
   - Write automated Compose UI tests (`createComposeRule()` / Hilt test rule) covering:
     1. Cold-start guest browse → Onboarding → Continue as Guest → Home shows 0 cart items, 0 points, no fake orders.
     2. Location + mode selection (walk-up, drive-through, café counter + café table token validation rejecting bad token and accepting valid token).
     3. Menu search + sold-out item disabled + Customize drink (invalid modifier disables Add CTA; valid modifier enables Add CTA and updates live price).
     4. Cart checkout with double-tap protection (1 order created), reward apply/remove for member, and unavailable item blocking checkout.
     5. Order detail shows pickup code, QR matrix, timeline, cancel allowed in `CONFIRMED`, reorder skips unavailable items and surfaces message.
     6. Account deletion dialog requires `"DELETE"` confirmation and wipes local state.

2. **Release Build & R8 Sanity Check (§9)**
   - Ensure `applications/zoebrew/apps/mobile/proguard-rules.pro` preserves `@Serializable` models, Room 3 entities/DAOs, Retrofit interfaces (if any), and Hilt generated classes.
   - Run `./gradlew :applications:zoebrew:apps:mobile:assembleRelease` (or `bundleRelease`) to confirm R8 + resource shrinking succeeds without errors.

3. **Doc & Screenshot Defect Checklist (§1.4)**
   - Inspect `docs/screens/` and document in the final report which screenshots need re-capturing on a physical device (`Home.png` currently shows Onboarding; `Menu.png` currently shows Locations; add Customize/Cart/Orders/Rewards/Account captures) and note `ZoeBrew_100_Signature_Recipes.md` status.

4. **Update `scripts/verify_zoebrew.sh`**
   - Include ALL `:applications:zoebrew:*:testDebugUnitTest`, `:applications:zoebrew:apps:mobile:assembleDebug`, and `:applications:zoebrew:apps:mobile:assembleRelease`.

### Checkpoint 8 Final Verification Commands (MUST ALL PASS)
```bash
./scripts/verify_zoebrew.sh
```
(If an emulator/device is attached, also run `./gradlew :applications:zoebrew:apps:mobile:connectedDebugAndroidTest`.)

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
- [ ] Zero direct Room/DataStore calls in Composables or ViewModels
- [ ] Navigation 3 (NavDisplay) used exclusively (zero Nav2 imports)
- [ ] Zero demo cart/order/points seeded on fresh install
- [ ] Zero @Ignore/@Disabled or weakened assertions

Known Gaps / Questions for Human Reviewer:
- [list any blockers, or write "None"]

READY FOR HUMAN APPROVAL TO PROCEED TO CHECKPOINT [N+1].
```

```

### Tips for Managing a Weak AI Coder With This Prompt

* **Enforce Checkpoint 0 first:** Weak AI coders fail most often by hallucinating Gradle plugin names, package paths, or Navigation 2 syntax. Making it read files and report exact aliases in Checkpoint 0 eliminates ~80% of compile loops.
* **One checkpoint per chat turn (or fresh context per checkpoint):** Once Checkpoint `N` passes and you commit it to Git (`git commit -m "ZoeBrew Checkpoint N"`), you can even start a fresh session for Checkpoint `N+1` pointing at the committed repo + this prompt so context bloat never degrades the coder's output.
* **Check the diff for silent shortcuts:** Before approving a gate, run `git diff --stat` and grep for `@Ignore`, `TODO`, `libs.versions.toml`, and `androidx.navigation.compose` to ensure the model stayed inside the guardrails.