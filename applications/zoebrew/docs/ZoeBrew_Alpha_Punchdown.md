# ZoeBrew — Alpha Punchdown List (Production-Ready Path)

> **Scope:** Finish the existing Android code to a working, installable **alpha** — one app, three service experiences (`WALK_UP_KIOSK`, `DRIVE_THROUGH`, `CAFE_COUNTER_PICKUP` / `CAFE_DINE_IN` / `CAFE_TABLE_DELIVERY`). Keep the current architecture and build. Do not re-platform, do not add architecture layers, do not start iOS.
> **Source of truth:** `docs/ZoeBrew_Mobile_App_Full_Specification.md` (§22 MVP, §23 acceptance), `docs/Offline.md` (offline is a ground-level foundation, §2.4 — not a later phase), + the code as it exists today.
> **Offline principle (from `Offline.md`):** *Structural parity with honest degradation* — every tab, screen, category, card slot, and button keeps its exact layout position online, offline-cached, and offline-first-boot. Nothing collapses to a blank error wall; unverified media falls back to bundled artwork, missing live data renders generic placeholders, and server-dependent actions switch to a consistent grayed-out state with offline messaging. Build the state machine and grayed-out primitives **before** any feature screen (ZB-P0-13…ZB-P0-19).
> **Target devices/libs:** Latest phones only. Catalog already pins `compileSdk/targetSdk 37`, `minSdk 34` (Android 14+), AGP 9.5.3, Kotlin 2.4.20, Compose BOM 2026.09.00, Material 3 Expressive 1.5.0-alpha29, Nav3 1.2.0, Hilt 2.60.1, Room 3.0.3, DataStore 1.2.1, Coil 2.7.0, OkHttp 5.5.0 / Retrofit 3.0.0. **Do not upgrade or downgrade the catalog to finish alpha** — fill in missing modules on these versions.
> **How to use:** Work top-down. `P0` = nothing runs until done. `P1` = alpha feature-complete. `P2` = production hardening required before any external pilot. Check boxes off in place; IDs (`ZB-P0-01`…) are for tracking in issues/PRs.

---

## 1. Where the code stands today

### 1.1 Modules declared vs. on disk

`settings.gradle.kts` (repo root) includes 13 ZoeBrew projects. Only 7 exist:

| Module | On disk? | Contents today |
|---|---|---|
| `:applications:zoebrew:model` | Yes | 7 files — `MenuModels`, `OrderModels`, `LocationModels`, `ServiceMode`, `CdnModels`, `RewardsAcademyModels`, `navigation/ZoeBrewRoute` |
| `:applications:zoebrew:db` | Yes | Room 3 DB (`ZoeBrewDatabase` v1, 11 entities), single `ZoeBrewDao`, `ZoeBrewDatabaseModule` |
| `:applications:zoebrew:data` | Yes | `ZoeBrewSeedCatalog` (941 lines), CDN verifier/api, `ZoeBrewCatalogSyncRepository`, `ZoeBrewOrderingRepository`, `ZoeBrewPreferencesRepository`, `CustomizationCalculator`, `ZoeBrewNetworkModule` |
| `:applications:zoebrew:designsystem` | Yes | `ZoeBrewTheme`/`ZoeBrewPalette`, `ZoeBrewBrandComponents` (621 lines), `ZoeBrewIcons` (604 lines, hand-drawn stroke icons) |
| `:applications:zoebrew:features:onboarding` | Yes | `OnboardingScreen` + `OnboardingViewModel` |
| `:applications:zoebrew:features:home` | Yes | `HomeScreen` (623 lines) + `HomeViewModel` |
| `:applications:zoebrew:features:locations` | Yes | `LocationsScreen` (534 lines) + `LocationsViewModel` |
| `:applications:zoebrew:features:menu` | **No — directory missing** | Blocks the build |
| `:applications:zoebrew:features:cart` | **No — directory missing** | Blocks the build |
| `:applications:zoebrew:features:orders` | **No — directory missing** | Blocks the build |
| `:applications:zoebrew:features:rewards` | **No — directory missing** | Blocks the build |
| `:applications:zoebrew:features:account` | **No — directory missing** | Blocks the build |
| `:applications:zoebrew:apps:mobile` | **No — directory missing** | No launcher, no `applicationId`, nothing to install |

Verified 2026-12-23: `./gradlew :applications:zoebrew:…:compileDebugKotlin` fails at configuration time with `Configuring project ':applications:zoebrew:features:rewards' without an existing directory is not allowed.` **No ZoeBrew code compiles today**, and `:app` (ProBase) does not depend on any ZoeBrew module, so ZoeBrew is unreachable at runtime.

Total ZoeBrew source: ~6,700 lines of Kotlin. **Zero tests, zero `AndroidManifest.xml`, zero `res/` resources, zero CI** under `applications/zoebrew`.

### 1.2 What is real vs. simulated

Real and worth keeping (do not rewrite):

- Domain model is spec-faithful: unified `ServiceMode` (§2.4), 10 `MenuCategoryId`s (§6.1), full `OrderStatus` lifecycle (§13.1), modifier schema (`ModifierGroup`/`ModifierOption`), `ZoeBrewLocation.supportsEquipment()`, CDN envelope models.
- `CustomizationCalculator.evaluate()` computes price/calorie/caffeine/allergen/dietary deltas from the modifier schema.
- `ZoeBrewOrderingRepository` already implements cart quote with sold-out / service-mode / equipment-station gating, idempotency-key dedup (`getOrderByIdempotencyKey` + `checkoutMutex`), table-token validation, cancel rules, reorder revalidation, favorites, Academy progress, support cases, account-deletion wipe.
- `ZoeBrewCatalogSyncRepository` + `ZoeBrewBundleVerifier` implement a hardened signed-CDN pipeline (Ed25519 + SHA-256 verify-before-decompress, bounded Zstd, host allowlist, size caps) with seed fallback.
- Room stores catalog/cart/orders/points/favorites/Academy progress/support cases as JSON payloads; DataStore holds session, location/mode, points, payment-token selection, dietary/notification prefs, catalog version.

Offline today: **nothing from `Offline.md` exists in code** (verified by search — no `ConnectivityMonitor`, `CatalogOrigin`, `AppAvailabilityMode`, `isPlaceholder`, or preview provider in any module). The only offline-adjacent assets are Room/DataStore persistence, the seed-catalog fallback inside `syncCatalogFromCdn()`, and the palette-gradient drawing inside `ZoeBrewBeverageImage` that shows before/without a network image. There is no connectivity observation, no first-boot preview, and no grayed-out system — a fresh offline install currently has no defined UI at all. §2.4 builds this foundation first.

Simulated (alpha may keep simulating **behind the same repository calls**, production may not):

- Identity: `ZoeBrewPreferencesRepository.customerSessionFlow` hardcodes "Maya Lin / maya.lin@zoebrew-member.com" (or "Guest Explorer"); sign-in accepts any name/email with no verification.
- Payment: `ZoeBrewSeedCatalog.paymentMethods` is three fake tokens (`tok_gpay_visa_4242`…); `placeOrder()` fabricates `pay_<token>_<code>` and never talks to a provider.
- Orders: `placeOrder()` creates the order locally and `advanceOrderLifecycle()` / `confirmArrivalViaQr()` mutate it locally. There is no order API, no push, no realtime channel (spec §11.6, §14).
- Tax: `SF_TAX_RATE = 0.094118` hardcoded to reproduce one seed receipt ($10.20 → $0.96).
- Catalog content: 11 sellable products, 3 locations, 1 reward offer, 4 reward catalogue items, 8 Academy lessons — all in `ZoeBrewSeedCatalog.kt`, images hotlinked from Unsplash.
- First-launch pollution: `seedLockedIfEmpty()` seeds 2 cart items, 2 orders, 4 points transactions, and 3 Academy completions for **every** install.

### 1.3 Spec §23 MVP acceptance — current status

| # | Criterion (§23) | Status |
|---|---|---|
| 1 | Browse without an account | Partial — guest flow exists, but no app to run it in |
| 2 | Select location + supported service mode | Partial — Locations works; café table-token path is demo-grade |
| 3 | Correct location-specific menu + price | **No** — no Menu UI; pricing is local-only |
| 4 | Customize with valid modifier rules | **No UI** — calculator exists, `isValid` is ignored by callers |
| 5 | Backend rejects incompatible selections | **No backend** — local checks only |
| 6 | Pay via secure provider | **No** — fake tokens |
| 7 | No duplicate orders/charges on retry | Partial — local idempotency works; no payment idempotency |
| 8 | Order shown only after server confirmation | **No** — local insert is the "confirmation" |
| 9 | Accurate status from backend | **No** — local lifecycle driver |
| 10 | Walk-up pickup code/QR + instructions | Partial — code/QR token modeled; QR is a fake drawn matrix, no scanner |
| 11 | Drive-through arrival identification | Partial — `confirmArrivalViaQr` exists; no camera scanner |
| 12 | Café fulfillment choice | Partial — picker dialog exists; table QR is a "Demo Verified Table Token" button |
| 13 | Receipts + order history | **No UI** — orders persist, no Orders screen |
| 14 | Recover state after connectivity loss | Partial — Room/DataStore persist; nothing to recover *from* (no sync). Full `Offline.md` parity (3 modes, preview isolation, grayed-out writes, pickup-QR preservation) is **No** — see §2.4 |
| 15 | Sold-out / disabled modes cannot check out | Partial — `cartQuoteFlow` gates it; no checkout UI to enforce |
| 16 | Accessibility + privacy tested | **No** — untested, see §7 below |
| 17 | Support can locate order by reference | Partial — `SupportCase` model/repo exist; no UI, no backend lookup |
| 18 | No direct equipment control | Yes — app never touches equipment; keep it that way |

### 1.4 Doc/asset defects to fix while you are in there

- [ ] `docs/screens/Home.png` actually shows the **Onboarding** screen and `docs/screens/Menu.png` actually shows **Locations**. Rename/re-shoot all 8 screenshots so filename = screen; add the missing **Customize / Cart / Orders / Rewards / Account** captures once those screens exist.
- [ ] Spec references `ZoeBrew_100_Signature_Recipes.md` (§6.2) — the file is not in the repo. Either add it or record that the 100 names in §6.2 are the interim source; alpha ships a subset (see ZB-P1-27).

---

## 2. P0 — Make it build and launch (nothing else matters until this is green)

Keep the declared module graph exactly as `settings.gradle.kts` has it. Create the 6 missing directories with the same convention plugins as their siblings (`composetemplate.android.library.compose` + `composetemplate.android.hilt` for features; application plugins for the app). Copy a sibling `build.gradle.kts` and change only `namespace` + project deps.

### 2.1 Create the missing feature modules (empty-but-compiling first)

- [ ] **ZB-P0-01 (S)** Create `features/menu/`, `features/cart/`, `features/orders/`, `features/rewards/`, `features/account/` — each with `build.gradle.kts`, `src/main/AndroidManifest.xml` (empty library manifest), and one placeholder composable so the module compiles. Deps mirror `features/home`: `model`, `data`, `designsystem`, `:core:ui`, lifecycle-runtime-compose, lifecycle-viewmodel-compose.
- [ ] **ZB-P0-02 (S)** Create `apps/mobile/` as `composetemplate.android.application` + `.application.compose` + `android.hilt` + `kotlin.serialization`. `namespace` + `applicationId = "com.zoewave.probase.zoebrew"` (confirm final ID before first Play upload — it can never change), `versionCode 1`, `versionName "0.1.0-alpha"`, `minSdk`/`targetSdk` inherited from convention (34/37). Depend on all 5 existing + 5 new feature modules, `designsystem`, `data`, `db`, `model`.
- [ ] **ZB-P0-03 (S)** Green bar: `./gradlew :applications:zoebrew:apps:mobile:assembleDebug` succeeds. Add this one command to CI (or at minimum a checked-in script) so "it compiles" is never again a matter of opinion.

### 2.2 App entry, Hilt, and Nav3 host

Routes already exist in `model/navigation/ZoeBrewRoute.kt` (`Onboarding`, `Home`, `Locations`, `Menu`, `CustomizeDrink`, `CartCheckout`, `Orders`, `Rewards`, `Account`, `Academy`, `QrScanner`) and tabs in `TopLevelTab`. Build the host around them — do not invent a second route set.

- [ ] **ZB-P0-04 (M)** `ZoeBrewApplication : Application` with `@HiltAndroidApp`; `MainActivity : ComponentActivity` with `@AndroidEntryPoint`, `enableEdgeToEdge()`, `setContent { ZoeBrewTheme { ZoeBrewNavHost() } }`. Handle Android 15+ enforced edge-to-edge (transparent system bars, inset-aware layouts) — latest phones have no gesture/nav-bar fallback.
- [ ] **ZB-P0-05 (M)** `ZoeBrewNavHost` on Navigation 3 (`androidx.navigation3.runtime/ui` + `lifecycle-viewmodel-navigation3` + `material3-adaptive-navigation3`, all already in the catalog): typed back stack of `ZoeBrewRoute`, `NavDisplay` with predictive-back enabled. Start destination = `Onboarding` when `customerSessionFlow.hasCompletedOnboarding == false`, else `Home`.
- [ ] **ZB-P0-06 (M)** Bottom navigation for the 5 `TopLevelTab`s using the existing `ZoeBrewBottomNavigationBar`; per-tab back stacks (tab switch restores scroll/stack), cart badge from `cartQuoteFlow.totalItemCount`, rewards badge hidden for guests. `Menu`/`CustomizeDrink`/`CartCheckout`/`Locations`/`QrScanner` are pushed destinations, not tabs.
- [ ] **ZB-P0-07 (S)** Wire every existing callback that is currently a no-op default: Home (`onLocationSelectorClick → Locations`, `onCartClick → CartCheckout`, `onOrderNowClick/onFullMenuClick → Menu`, `onCategoryClick → Menu(initialCategory)`, `onProductClick → CustomizeDrink`, `onAcademyClick → Academy`, `onPickupClick → Orders`, `onPointsClick → Rewards`), Locations (`onBackClick`, `onScanTableQrClick → QrScanner(CAFE_TABLE_TOKEN)`), Onboarding (`onContinueAsGuest`, `onConfirmSignIn`, `onFindLocationFirst → Locations` without completing onboarding).
- [ ] **ZB-P0-08 (S)** App icon (adaptive icon: botanical mark on `DeepGreen`, monochrome layer for themed icons), splash via `core-splashscreen` (already in catalog) with `ZoeBrewPalette.CreamBackground`, `windowSplashScreenAnimatedIcon`. Remove any dependence on the ProBase `:app` launcher/theme.
- [ ] **ZB-P0-09 (S)** `apps/mobile/src/main/AndroidManifest.xml`: `INTERNET`, **`ACCESS_NETWORK_STATE` (required — `ConnectivityManager.registerDefaultNetworkCallback` in ZB-P0-13 throws `SecurityException` without it; normal/install-time permission, no runtime request)**, `POST_NOTIFICATIONS`, `ACCESS_FINE_LOCATION`/`ACCESS_COARSE_LOCATION` (only when ZB-P1-24/ZB-P1-25 land; otherwise omit until then), `CAMERA` with `android.hardware.camera required=false`. `allowBackup=false` for the ordering DB or backup rules that exclude cart/orders/payment prefs; declare data-extraction rules.

### 2.3 Unblock the data layer for a runnable alpha

- [ ] **ZB-P0-10 (S)** Gate demo seeding with **two separate flags** (never one — see ZB-P0-13): `DEMO_USER_FIXTURES` (default `false`; gates only `initialSeedCartItems()`, `initialSeedOrders()`, `initialPointsLedger()`, and the 3 pre-completed Academy lessons) and `ALLOW_ALPHA_SEED_CATALOG` (`true` for local alpha until ZB-P2-02 ships real bundles; `false` for pilot/release; gates only the `ZoeBrewSeedCatalog.buildDefaultBundle()` catalog insert + `ALPHA_LOCAL_SEED` origin). First-launch alpha state = empty cart, no orders, 0 points (guest) — anything else will read as fake data in pilot feedback. Debug builds may opt into fixtures explicitly.
- [ ] **ZB-P0-11 (S)** Fix first-run defaults that assume the demo user: `selectedLocationIdFlow` default `loc_marina_dt` and `selectedServiceModeFlow` default `DRIVE_THROUGH` are fine as *fallbacks*, but Home/Locations must render an explicit "Select a location" state when no location is chosen instead of silently ordering from Marina. `appliedRewardIdFlow` currently defaults signed-in users to `rew_200_checkout` (auto-applied $2 discount) — default to none; rewards are opt-in at checkout.
- [ ] **ZB-P0-12 (S)** `ZoeBrewDatabase`: set `exportSchema = true` with a schema location, add `fallbackToDestructiveMigration` **only** in debug, and write the first real migration test harness (even with v1 only) so v2 does not wipe pilot users' order history.

### 2.4 Offline foundation — build first, before any feature screen (`Offline.md` §1, §2, §5)

This is ground level, not polish: every P1 ViewModel and composable is written against these types from its first commit. Retrofitting `availabilityMode` into 11 finished screens costs more than the foundation itself. No new Gradle modules — model types in `:model`, monitor/provider/repository changes in `:data`, primitives in `:designsystem`, exactly as `Offline.md` §5 prescribes.

- [ ] **ZB-P0-13 (M) Shared connectivity + catalog-origin state (`:data`, `:model`).** Add `enum class AppAvailabilityMode { ONLINE_LIVE, OFFLINE_CACHED, OFFLINE_FIRST_BOOT }` and `enum class CatalogOrigin { NONE, VERIFIED_CDN, ALPHA_LOCAL_SEED }` to `:model`. Implement `ConnectivityMonitor` in `:data` over `ConnectivityManager.registerDefaultNetworkCallback` (require `NET_CAPABILITY_INTERNET` + `NET_CAPABILITY_VALIDATED`) exposed as `isOnlineFlow: StateFlow<Boolean>` via `callbackFlow` + `distinctUntilChanged()`, Hilt-provided as a singleton. Persist `CatalogOrigin` in `ZoeBrewPreferencesRepository` (new DataStore key next to `SYNCED_CATALOG_VERSION`): set `VERIFIED_CDN` only inside `persistBundleLocked()` after a verified `.kpkg` lands; set `ALPHA_LOCAL_SEED` only when `ALLOW_ALPHA_SEED_CATALOG` (ZB-P0-10) actually seeded from `ZoeBrewSeedCatalog` (release builds never claim it). **Complete mapping (no unmapped pairs):** online + (`VERIFIED_CDN` | `ALPHA_LOCAL_SEED`) → `ONLINE_LIVE`; offline + (`VERIFIED_CDN` | `ALPHA_LOCAL_SEED`) → `OFFLINE_CACHED`; `NONE` (either connectivity) → `OFFLINE_FIRST_BOOT`. Online + `NONE` is the initial-syncing state — preview layout + loading banner variant (ZB-P0-17), CTAs still gated, until the first bundle/seed flips origin; do not invent a fourth UI mode. **Alpha seeding timing:** when `ALLOW_ALPHA_SEED_CATALOG = true`, defer the seed insert until the first online moment (the ZB-P0-15 reconnect observer drives it, via the same `seedLockedIfEmpty()` path `syncCatalogFromCdn()` already calls) — so a fresh alpha install in Airplane Mode genuinely exercises `NONE → OFFLINE_FIRST_BOOT`, then hydrates to seed-live online and seed-cached offline. With the flag `false` (pilot/release) origin stays `NONE` until a verified bundle lands.
- [ ] **ZB-P0-14 (M) Placeholder isolation (`:model`, `:data`).** Add `val isPlaceholder: Boolean = false` to `Product`, `ZoeBrewLocation`, `RewardOffer`, `RewardCatalogueItem`, and `AcademyLesson` (default keeps existing Room/CDN JSON deserializing). Create `ZoeBrewOfflinePreviewProvider` in `:data`: generic items for all 10 `MenuCategoryId`s, 3 location-format cards (Walk-Up / Drive-Through / Café using the real `ServiceMode` labels), generic reward tiers/offers, and Academy primers — every item `isPlaceholder = true`, prices rendered as `"—"` by the UI (store no fake price that could render as real). In `ZoeBrewCatalogSyncRepository`, combine each catalog flow (`productsFlow`, `locationsFlow`, `rewardOffersFlow`, `rewardCatalogueFlow`, `academyLessonsFlow`) so Room rows win whenever origin != `NONE`, and preview rows emit **only** in `OFFLINE_FIRST_BOOT`. **Hard rule (`Offline.md` §1): preview items are never inserted into Room** — no DAO call may receive them; `OfflinePreviewIsolationTest` (ZB-T-09) proves tables stay at 0 rows.
- [ ] **ZB-P0-15 (M) Reconnect hydration (`:data`).** Observe `isOnlineFlow` transitions `false → true` (and cold start online) in `ZoeBrewCatalogSyncRepository` (application-scoped coroutine, not a ViewModel): trigger `syncCatalogFromCdn(force = false)` with exponential backoff; on success the Room emissions naturally replace previews with no stale rows. If the user is sitting on `CustomizeDrink(placeholderId)` when hydration lands, the feature ViewModel must pop back to `Menu` with *"Back online — live menu loaded"* (wired in ZB-P1-02) — never let a placeholder ID reach the cart.
- [ ] **ZB-P0-16 (M) Four-tier image resolution (`:designsystem`).** Upgrade `ZoeBrewBeverageImage` (and hero/location/Academy slots) to resolve in order: (1) Coil memory/disk cache or live URL, (2) BlurHash preview, (3) bundled generic category artwork keyed by `artworkPaletteKey` (all 10 keys: `coffee_amber`, `matcha_emerald`, `boba_caramel`, `kombucha_ruby`, `botanical_rose`, `mocktail_citrus`, `seasonal_blossom`, `smoothie_tropical`, `refresher_citrus`, `pastry_golden`) as lightweight Compose vectors/botanical silhouettes — formalize today's palette-gradient canvas into these drawables, zero network, negligible APK size, (4) generic brand-emblem fallback for unknown keys/heroes/storefronts. Add bundled onboarding-hero + storefront vectors. Blank URL, Coil error, or offline-uncached must land on tier 3/4, never an empty box. Configure Coil disk cache explicitly so `OFFLINE_CACHED` images genuinely survive offline (size + location decision, tested in ZB-T-10).
- [ ] **ZB-P0-17 (M) Grayed-out design system (`:designsystem`).** Build the three `Offline.md` §2.2 primitives once, used by every screen: `ZoeBrewOfflineStatusBar(availabilityMode, isOnline)` (pinned under the header; `OFFLINE_CACHED` copy *"Offline — showing saved menu. Reconnect to confirm prices and order."*, `OFFLINE_FIRST_BOOT` + offline copy *"You're offline — previewing ZoeBrew. Connect to load live stores & menu."*, **`OFFLINE_FIRST_BOOT` + online (initial sync) copy *"Loading ZoeBrew stores & menu…"* with a progress indicator — never show "You're offline" to an online user**, each offline variant with a Retry chip that re-triggers sync); `Modifier.offlineGrayedOut(isDisabled)` (`alpha 0.45f` containers, `onSurface @ 0.38f` for text/icons, element never leaves layout); `ZoeBrewOfflineActionButton(..., requiresNetwork, availabilityMode)` rendering the muted container + cloud-off affordance + *"Requires connection"* caption when offline-gated, with tap-on-wrapper snackbar (*"Connect to the internet to place your order"*) instead of silent no-op. Every gated control sets `semantics { disabled(); stateDescription = "Unavailable offline" }` (TalkBack parity, spec §18).
- [ ] **ZB-P0-18 (S) Scaffold wiring (`:apps:mobile`).** `ZoeBrewNavHost` collects `availabilityModeFlow` once and (a) renders `ZoeBrewOfflineStatusBar` in the scaffold for all tabs/pushed routes, (b) passes `availabilityMode` into each destination's `UiState` (or a `CompositionLocal` — pick one mechanism and use it everywhere; per-screen ad-hoc network checks are forbidden by `Offline.md` §1). All 11 routes (`Onboarding`, `Home`, `Locations`, `Menu`, `CustomizeDrink`, `CartCheckout`, `Orders`, `Rewards`, `Account`, `Academy`, `QrScanner`) stay reachable in both offline modes — navigation never blocks on connectivity.
- [ ] **ZB-P0-19 (M) Write guards (`:data`).** In `ZoeBrewOrderingRepository`: reject `addOrUpdateCustomizedProduct()` **and `toggleFavoriteDrink()`** when `product.isPlaceholder` (no placeholder ID may reach the cart *or* favorites tables); gate `placeOrder()`, `requestCancelOrder()`, `confirmArrivalViaQr()`, and `createSupportCase()` submit behind `isOnlineFlow.value || allowOfflineSimulation`, returning `ValidationFailed("Connect to the internet to complete this action")` if invoked offline. Single flag `ALLOW_OFFLINE_SIMULATED_ORDERING` (BuildConfig/debug, default `false` in release): alpha local-testing builds may set it `true` **and must say so in the tester runbook (ZB-R-03)**; production semantics are offline-writes-always-gated. Draft-allowed exception: support-case notes and cart edits on real cached items stay editable offline (only the server submit is gated) per the §3 matrix.

**P0 done when:** a debug APK installs on a current Pixel/Galaxy (API 34–37), cold-starts to Onboarding or Home, all 5 tabs navigate, and no seed orders/cart/points appear — **and** a fresh install in Airplane Mode renders every route with generic artwork + offline banner + grayed-out transaction CTAs (ZB-T-10 crawl), then hydrates to the live menu on reconnect without a restart.

---

## 3. P1 — Alpha feature-complete (the ordering loop, end to end)

Alpha backend strategy (keeps the current architecture, defers the real backend without rewriting UI): ViewModels keep calling `ZoeBrewCatalogSyncRepository`, `ZoeBrewOrderingRepository`, and `ZoeBrewPreferencesRepository` exactly as Home/Locations do today. For alpha those repositories stay local (Room + signed-CDN catalog + seed fallback). Every P1 item below must go through those calls — **no new direct Room/DataStore access from composables or ViewModels** — so swapping the repository internals for the §14 APIs later touches `data/` only. Items that *require* a server before a public pilot are split out to §5 (P2) and flagged **[needs backend]**.
**Offline contract for every P1 screen:** `UiState` carries `availabilityMode: AppAvailabilityMode` from ZB-P0-18; the screen renders the full layout in all three modes (structural parity), uses `ZoeBrewBeverageImage` tiers + `offlineGrayedOut`/`ZoeBrewOfflineActionButton` for gating, and never checks connectivity itself. The per-route interactive-vs.-grayed detail is normative in §3.9 — build to it, not to taste.

### 3.1 Menu + Customize (`features:menu`) — spec §4.2, §5.3, §5.4, §6, §7

The design reference is `docs/screens/Customize.png` (matcha customize sheet) — build to it.

- [ ] **ZB-P1-01 (L)** `MenuScreen(initialCategory)` + `MenuViewModel`: category chip row for all 10 `MenuCategoryId`s (sorted by `sortOrder`), product grid/list from `productsFlow` filtered by selected location + `ServiceMode` (`supportedServiceModes`, `supportsEquipment()`, `isSoldOut`) — **except in `OFFLINE_FIRST_BOOT`: bypass location/service-mode/equipment filtering entirely (and never hide a chip for 0 filtered products) so all 10 placeholder categories render; there is no real selected location yet and filtering would blank the Menu**. Each card: image (`ZoeBrewBeverageImage`), name, `shortDescription`, starting price (`basePriceCents` via `formatUsdCents`), `badgeAttribute`, caffeine/allergen flags, sold-out overlay that disables tap. Empty state per category; station-outage banner from `stationInterruptionNotice` (reuse Home pattern).
- [ ] **ZB-P1-02 (L)** `CustomizeDrinkScreen(productId, editingCartItemId?)` + ViewModel: render `product.modifierGroups` generically by `ModifierGroupStyle` (`CARD_GRID`, `SEGMENTED_TWO`, `PILL_ROW`, `ADDON_LIST`) — never hardcode groups per product. Live price/calorie/caffeine from `CustomizationCalculator.evaluate()` on every selection change; sticky "Add to Cart — $X.XX" bar (as in the reference); quantity stepper; favorite heart wired to `toggleFavoriteDrink()`; Academy link when `academyLessonId != null` → `Academy(lessonId)`.
- [ ] **ZB-P1-03 (M)** Enforce validity before add-to-cart: `evaluate().isValid == false` (required group under `minSelections`) disables the CTA and annotates the offending group. Fix `CustomizationCalculator` silently truncating over-`maxSelections` with `.take(...)` — over-max must surface as invalid, not be silently dropped. `addOrUpdateCustomizedProduct()` must reject invalid evaluations instead of persisting them.
- [ ] **ZB-P1-04 (M)** Nutrition/allergen panel (spec §7): show `estimatedCalories`/`estimatedCaffeineMg` labeled **"Estimated"** while `nutritionStatus == ESTIMATE` (never present estimates as certified); allergen chips from `evaluated.allergens`; dietary chips recomputed after customization; persistent severe-allergy disclaimer ("prepared on shared equipment… contact the location"). Dietary-preference highlighting from `dietaryPreferencesFlow` (highlight, never filter out silently).
- [ ] **ZB-P1-05 (S)** Search + dietary/caffeine filters on Menu (text search over name/description; toggles for caffeine-free / dairy-free / vegan / gluten-free using `baseDietaryLabels` re-evaluated per customization where feasible). Keep filters client-side over `productsFlow` for alpha.

### 3.2 Cart + Checkout (`features:cart`) — spec §5.5

- [ ] **ZB-P1-06 (L)** `CartCheckoutScreen` + ViewModel over `cartQuoteFlow`: line items (image, name, `customizationSummary`, qty stepper → `updateCartItemQuantity`, swipe/button remove → `deleteCartItem`, tap → `CustomizeDrink(editingCartItemId)`), prominent location + `serviceMode` header with "Change" → Locations, price breakdown (subtotal, reward discount, estimated tax, total via `formatUsdCents`), `unavailableItemReasons` rendered per-item with the item blocked from checkout, empty-cart state with "Browse Menu" CTA.
- [ ] **ZB-P1-07 (M)** Checkout action: generate **one** idempotency key per checkout attempt (UUID, held in ViewModel state across retries of the same attempt; new key only for a new cart revision), call `placeOrder(idempotencyKey)`, handle `Confirmed` (navigate to Orders detail, show `displayOrderNumber`) vs. `ValidationFailed(reason)` (inline error, cart preserved). Disable the button while in flight; double-tap must return the deduplicated order (`wasDeduplicated`), never a second charge/order. Show cancellation/refund terms text before submit (spec §5.5) — copy is a business decision (ZB-D-04), placeholder text must be flagged as such in UI review.
- [ ] **ZB-P1-08 (M)** Payment-method selector over `ZoeBrewSeedCatalog.paymentMethods` + `selectedPaymentMethodFlow`/`selectPaymentMethod()` — clearly a **simulated** selector for alpha (see §5 for the real provider). Guest checkout allowed (spec §3.1/§24 open question ZB-D-02): do not force sign-in at checkout; signed-in users see points earn estimate (`totalCents / 20`, matching `placeOrder`), guests see "Join to earn".
- [ ] **ZB-P1-09 (S)** Reward application at checkout: list `rewardCatalogueFlow` items the balance can afford, apply via `setAppliedRewardId()`, reflect in `cartQuoteFlow.rewardDiscountCents/redeemedPoints/appliedRewardTitle`, allow removal. Never auto-apply (fixes ZB-P0-11 at the UI layer too).

### 3.3 Orders + pickup/arrival (`features:orders`) — spec §4.3, §5.6, §13

- [ ] **ZB-P1-10 (L)** `OrdersScreen` + ViewModel over `ordersFlow`: Active / Past / Canceled-refunded filters (`OrderStatus.isActive`, `isCanceledOrRefunded`), order cards (number, location, mode badge via `iconForServiceMode`, status badge `badgeLabel`, item count, total, time). Empty states per tab. Reorder button per completed order → `reorderValidated(items)` with its `message` surfaced (unavailable items named, never silently substituted, spec §5.7) → navigate to Cart.
- [ ] **ZB-P1-11 (L)** Order detail: full timeline from `buildTimelineFor(order)` (drive-through vs. standard already branched), `pickupInstructions`, `pickupPointLabel`, item list with customization summaries, payment summary (`paymentMethodLabel`, subtotal/discount/tax/total), points earned/redeemed, receipt view (same data, print/share via Android share sheet). "Order Help" → support case prefilled with `displayOrderNumber` (ZB-P1-19).
- [ ] **ZB-P1-12 (M)** Pickup identity: render `pickupCode` (large type) and a **real** QR encoding `rotatingQrToken` — replace the decorative `ZoeBrewTokenQrMatrix` canvas with ZXing (or ML Kit) bit-matrix rendering. Token rotation/expiry copy must match what `advanceOrderLifecycle`/`confirmArrivalViaQr` actually do (token rotates on status change); do not promise timed rotation that the code does not perform.
- [ ] **ZB-P1-13 (M)** Cancel: expose `requestCancelOrder()` only in `CONFIRMED`/`QUEUED`; surface its `IllegalStateException` message verbatim once brewing starts. No refund promises in copy (spec §20) — refunds are **[needs backend]** (ZB-P2-06).
- [ ] **ZB-P1-14 (M)** Alpha status driver: for alpha (no backend), order progression stays local. Keep `advanceOrderLifecycle()` **out of production UI** — gate any "simulate progress" affordance behind debug builds. Alpha testers must be told statuses are simulated; the Orders UI itself must read only `ordersFlow` so the real event source drops in later.

### 3.4 QR scanner (shared) — spec §2.1–2.3, §15.4

One scanner composable, three purposes (`QrScanPurpose.DRIVE_THROUGH_ARRIVAL`, `KIOSK_PAIRING`, `CAFE_TABLE_TOKEN`). Host it in `features:orders` and reuse from Locations, or as a small shared composable in `designsystem` — pick one, do not build two scanners.

- [ ] **ZB-P1-15 (L)** CameraX + ML Kit code-scanner (both already in the version catalog: `cameraX 1.6.2`, `playServicesCodeScanner 16.1.0`) with Accompanist permissions flow: rationale UI, denied state with manual code entry fallback (4-digit `pickupCode` / typed table token), torch toggle. Drive-through: scan → `confirmArrivalViaQr(orderId, payload)`. Café: scan → validate against `location.validTableTokens` → `selectLocationAndMode(..., tableToken)`. Kiosk pairing: scan links the order only (explicit confirm step; never auto-submit/auto-charge, spec §2.1). Safety copy: "Only scan when parked/stopped" for drive-through (spec §2.2).

### 3.5 Rewards (`features:rewards`) — spec §9 (alpha = local ledger)

- [ ] **ZB-P1-16 (M)** `RewardsScreen` + ViewModel: balance/tier/progress from `rewardsAccountFlow` (`progressFraction`, `pointsNeededForMilestone`), offers from `rewardOffersFlow`, catalogue from `rewardCatalogueFlow` with affordability states, history from `pointsTransactionsFlow`. Guest state = join CTA → Onboarding sign-in sheet. Copy must state points are managed on the device for alpha; authoritative server balances are **[needs backend]** (ZB-P2-05). Include program-terms placeholder (ZB-D-03).

### 3.6 Account + Academy + Support (`features:account`) — spec §4.5, §8, §20

- [ ] **ZB-P1-17 (L)** `AccountScreen` + ViewModel: profile from `customerSessionFlow` (guest vs. member states), favorites from `favoritesFlow` (tap → Customize with saved `selectedOptionsByGroup`; delete), payment methods (simulated selector, same source as ZB-P1-08), dietary preferences (`toggleDietaryPreference`), notification preferences (`updateNotificationPreferences` — essential vs. promotional split, quiet hours), location/mode summary, Academy entry, Help entry, sign-out (`signOutToGuest`), and **Delete Account** → `requestAccountDeletion()` behind a typed/confirm dialog that explains Room + DataStore wipe.
- [ ] **ZB-P1-18 (M)** `AcademyScreen(lessonId?)` + ViewModel over `academyLessonsFlow` + progress flows: lesson list, detail (`heritageSummary` vs. `zoebrewInterpretation` kept distinct, spec §8.2; `keyTechniques`, `pairingSuggestion`, linked product → Customize), complete/bookmark toggles → `toggleAcademyLessonCompleted()`. No video/LMS for alpha (spec §8.3).
- [ ] **ZB-P1-19 (M)** Support: issue picker over `SupportIssueType.entries`, notes field, optional order link → `createSupportCase()`; case list from `supportCasesFlow` with `statusLabel`. Contextual entry from order detail (ZB-P1-11). FAQ/static help page (wrong location/mode, pickup code help, lane help, duplicate-charge check — spec §20 list) as local content for alpha.
- [ ] **ZB-P1-20 (S)** Legal/settings stubs that must exist before any external tester: Terms, Privacy Notice, allergen statement, non-alcoholic statement, data-export/deletion explanation. Static text is fine for alpha; final copy is ZB-D-06.

### 3.7 Finish the three existing features

- [ ] **ZB-P1-21 (S) Home:** time-aware greeting (currently hardcoded "GOOD AFTERNOON, MAYA" — derive from local time + `firstName`); explore grid covers all categories with products (today only 6 of 10 are even attempted, and cards silently vanish when a category has no hero product); `quickReorderItem` heuristic (`prod_golden_hour_latte` or first item ever ordered) → most-recent completed order's first item; loading/empty states while `productsFlow` is empty (today the screen just omits sections); pull-to-refresh → `syncCatalogFromCdn(force = true)` with `lastCdnSyncStatusFlow` surfaced.
- [ ] **ZB-P1-22 (S) Locations:** fix the search hack — `LocationsViewModel` matches any query against the literal string `"San Francisco 94123 94111 94102"`; replace with real fields (add `city`/`postalCode` to `ZoeBrewLocation` + seed + bundle schema, or match address/name only and drop the fake postal behavior). Fix the `"List View"`/`"List View"` ternary bug in `LocationsScreen` (map toggle label never changes). Open/closed must derive from `hoursLabel`/`operationalStatus` + location `timezone`, not static strings, before pilot (alpha may keep labels if flagged).
- [ ] **ZB-P1-23 (M) Locations map:** replace the fake `Canvas` "LIVE STATION MAP" with Maps Compose (`mapsCompose 9.0.0` + `playServicesMaps 20.0.0`, in catalog) **or** remove the map toggle for alpha and ship list-only with a text alternative (spec §18 requires an accessible text alternative either way). If Maps ships: API key via secrets plugin (in catalog), markers from `coordinates`, "Directions" intent to Google Maps. Do not ship the drawn-lines canvas as a "live map".
- [ ] **ZB-P1-24 (S) Locations distance:** `distanceLabel` is hardcoded per seed location ("0.6 mi away"). With location permission (ZB-P1-25) compute from `coordinates` via Fused Location (`playServicesLocation 21.4.0`); without permission show no distance (never a fake one).
- [ ] **ZB-P1-25 (M) Permissions in context (spec §5.1):** location only when the user taps "Near me"/opens Locations discovery, with manual search always available; notifications only after first order or from Account toggles (Android 13+ `POST_NOTIFICATIONS` runtime request); camera only from scanner entry. Each with rationale + denied-state UI. No permission request at cold start.
- [ ] **ZB-P1-26 (S) Onboarding:** name/email fields must start empty (today prefilled "Maya Lin / maya.lin@zoebrew-member.com"), basic validation (non-blank name, email shape) with inline errors, keyboard/done handling, and sign-in copy that does not promise sync that does not exist ("Sync your rewards…" — reword for alpha or implement **[needs backend]** auth, ZB-P2-04). Add permission primers as content only (no actual requests, per ZB-P1-25).

### 3.8 Catalog content for a credible alpha menu

- [ ] **ZB-P1-27 (M)** Grow the seed/bundle from 11 products to a pilot menu: at minimum 2–3 sellable products per category × 10 categories (20–30 SKUs), each with correct `requiredEquipment`, `supportedServiceModes`, modifier groups appropriate to the family (pastries get warming only; refreshers get ice/garnish; etc.), and `isSoldOut` exercised on at least one SKU for testing. The full 100 (§6.2) is a content-operations task, not an alpha blocker — but with a real catalog (`origin != NONE`) a category with zero products must hide its chip, not show an empty shelf (in `OFFLINE_FIRST_BOOT` all 10 chips always show with preview cards, per ZB-P1-01/ZB-P1-31).
- [ ] **ZB-P1-28 (M)** Replace Unsplash hotlinks for any pilot-facing build: owned/licensed product photography (or licensed stock with commercial rights) hosted on the ZoeBrew CDN, real BlurHash values computed from the actual images (current hashes are copy-pasted across unrelated drinks), alt text per product (spec §6.3). Keep Unsplash only in debug fixtures if at all.
- [ ] **ZB-P1-29 (S)** Seed locations: keep the 3 SF fixtures for development, but pilot location data (real name/address/hours/timezone/capabilities/table tokens) must arrive via the signed bundle (ZB-P2-02), not a code edit. Remove the "Demo Verified Table Token (ZB-TABLE-04)" shortcut button from `LocationsScreen` for non-debug builds — table delivery must come from a scanned/validated token.

### 3.9 Screen-by-screen offline matrix (normative — `Offline.md` §3, §4)

Every P1 screen above is incomplete until its two offline columns below work. "Grayed" always means `offlineGrayedOut` + disabled semantics (ZB-P0-17) with the element still in layout — never hidden, never a blank/error wall.

- [ ] **ZB-P1-30 (M) Onboarding / Home / Locations.** Onboarding: bundled hero (no Unsplash), Guest + Find-a-Location interactive in both offline modes, Sign-In submit grayed (*"Connect to sign in"*) in **both offline modes** (consistent with Account gating in ZB-P1-33; auth always needs network in production semantics). Home: full layout in preview (generic location pill *"Connect to choose a store"*, 10 generic category cards, preview Quick Reorder/Academy/Rewards slots); in `OFFLINE_CACHED` real cached location/hero/reorder/points + active-order pickup card; Quick-Reorder instant-add and live station status (*"Status unverified offline"*) gated offline; category/Academy/tab taps and pull-to-refresh-retry stay interactive. Locations: 3 generic format cards + grayed selectors/search visible in preview; cached list with *"Cached hours — connect to verify"*, Directions (cached coords) interactive in cached mode; Select-Location, Scan-Table-QR, live open/outage badge, and Near-me lookup gated as per `Offline.md` §3.
- [ ] **ZB-P1-31 (M) Menu / CustomizeDrink.** Menu: 10 chips always visible; preview shows generic family cards (`"—"` price, *"Preview offline"* badge, generic art) with dietary filters grayed (*"Connect for verified dietary data"*); cached shows real menu with *"Est. — confirmed at checkout"* pricing, sold-out overlays, outage banner; search/filter/category/tap-to-inspect interactive on cached data. Customize: full modifier layout in preview with `"—"` nutrition (*"Connect to view verified pricing, nutrition & allergens"*, disclaimer still visible); cached fully interactive via `CustomizationCalculator` (*"Estimated — offline"* labels); **Add to Cart + Favorite grayed in `OFFLINE_FIRST_BOOT`** and doubly guarded in the repository (ZB-P0-19); placeholder hydration pop-back per ZB-P0-15.
- [ ] **ZB-P1-32 (M) CartCheckout / Orders / QrScanner.** Cart: full layout in preview (header *"No store selected — offline"*, empty/preview card, grayed payment/rewards/`$0.00` breakdown/policy/**Place Order**); cached cart fully editable (qty/remove/re-customize/browse) with **Place Order, Apply/Change Reward, Add/Change Payment grayed in both offline modes** (production; alpha only via `ALLOW_OFFLINE_SIMULATED_ORDERING`). Orders: tabs + muted silhouette empty states in preview; **cached orders fully readable — pickup code + real QR + instructions at full contrast, never grayed** (`Offline.md` §4 rule 4), timeline with *"Live updates paused offline"*, receipt + Share interactive; Cancel, Scan-Arrival submit, Reorder, live pulse gated offline. Scanner: viewfinder/torch/manual entry open offline with banner; arrival/pairing/table-token submits gated (*"Connect to confirm arrival / table"*).
- [ ] **ZB-P1-33 (M) Rewards / Account / Academy-Support-Legal.** Rewards: generic `0 pts` ring + grayed offer/catalogue + terms readable in preview; cached balance/offers/ledger with *"Offline — balance updates when reconnected"*; Join/Redeem/Apply gated offline. Account: full layout in preview (guest card, empty favorites, grayed payment row, prefs, summaries, links); cached profile/favorites + Dietary/Notification toggles editable locally (DataStore now, sync on reconnect); Sign-In/Out, Manage Payment, Delete Account (*"Connect to delete your account"*), Support Submit gated (drafts stay editable). Academy/Support/Legal: **100% readable offline** (bundled FAQs/Terms/Privacy/allergen/non-alcoholic statements + preview primers; cached lessons with local complete/bookmark in Room); linked-drink Customize CTA gated in preview, Support Submit gated with draft preserved.
- [ ] **ZB-P1-34 (S) Honesty guardrails as acceptance gates (`Offline.md` §4).** (1) No real-looking price/calorie/caffeine/allergen certification on any `isPlaceholder` item — `"—"` + *"Offline preview"* only. (2) No placeholder ever enters the cart (UI grayed + repository reject). (3) No offline order-confirm/cancel/refund claim in production builds (repository gate + grayed CTAs; alpha simulation only behind the ZB-P0-19 flag, disclosed in ZB-R-03). (4) Paid pickup identity (code, QR, instructions) never grayed, dimmed, or hidden offline. Any screen violating a rule fails review even if it "looks right" online.

**P1 done when:** on a physical latest-generation phone, a guest can cold-start, pick each of the 3 seed locations + a valid mode, browse its filtered menu, customize (valid + invalid cases), cart multiple items, apply/remove a reward (member), check out with a simulated payment, see the confirmed order with code + real QR, track it, reorder it, cancel an eligible order, scan café/drive-through QR flows (or manual fallback), and use Rewards/Account/Academy/Support — with zero demo seed data — **and** the same phone in Airplane Mode passes the §3.9 matrix in both `OFFLINE_FIRST_BOOT` (fresh install) and `OFFLINE_CACHED` (post-sync) states, including the pickup-QR preservation check.

---

## 4. P1.5 — Correctness fixes in existing data code (do with P1, not after)

These are bugs in code that already exists. Each is small; together they decide whether pilot feedback is trustworthy.

- [ ] **ZB-FIX-01 (S)** Order numbers collide: `placeOrder()` derives `pickupCode`/order number from `(nowMs % 8999) + 1000` — two orders in the same millisecond window (or 9k orders) collide, and codes are guessable (spec §15.2/§15.4 require unguessable guest lookup). Use a server-style unique `displayOrderNumber` (or UUID-derived) + a separately generated pickup code; keep the 4-digit UX only if codes are rate-limited and paired with the order reference.
- [ ] **ZB-FIX-02 (S)** `ZoeBrewSecurityConstants.TRUSTED_CDN_HOSTS` adds `images.unsplash.com` to the CDN client's allowlist — the hardened OkHttp interceptor therefore trusts a third-party image host for catalog traffic. Remove it; Coil image loading must use its own client, never the catalog CDN client.
- [ ] **ZB-FIX-03 (S)** Tax is a hardcoded San Francisco constant (`SF_TAX_RATE`) with the seed receipt baked into the comment. Move the rate onto `ZoeBrewLocation` (or the catalog bundle) so a second pilot location does not silently charge SF tax; label it "Estimated tax" until the backend is authoritative (spec §11.3).
- [ ] **ZB-FIX-04 (S)** Points math is local and divergent: earn is `totalCents/20` with a hidden `coerceAtLeast(15)` floor in `placeOrder()`, balances live in DataStore while history lives in Room with no reconciliation. Document the alpha rule in one place (`RewardsAccount` + earn/redeem), remove the hidden floor or surface it in UI copy, and add a consistency test (balance change == sum of ledger deltas for the order).
- [ ] **ZB-FIX-05 (S)** Silent JSON drops: every repository maps Room rows with `runCatching { decode }.getOrNull()` + `mapNotNull` — a schema drift or corrupt row silently deletes products/orders. Log/count decode failures (and surface a catalog "needs refresh" state) instead of vanishing items; add a DAO-level test with a corrupt payload row.
- [ ] **ZB-FIX-06 (S)** `HomeViewModel` holds `cartCount` default `2` and `HomeUiState` defaults that flash demo values before flows emit. Defaults must be empty/zero — first frame of alpha must not show "420 pts / 2 items / Marina" for a fresh install.
- [ ] **ZB-FIX-07 (S)** No error/loading states anywhere: `syncCatalogFromCdn()` outcomes (`SyncedFromCdn`/`UpToDate`/`CachedFallback`) are computed but `HomeViewModel` discards them. Superseded in mechanism by the offline foundation: surface `availabilityModeFlow` + last-sync reason through `ZoeBrewOfflineStatusBar` (ZB-P0-17/18) and per-screen cached-data labels (§3.9) per spec §16 + `Offline.md`. Retry with backoff on safe GETs; checkout retry reuses the same idempotency key (ZB-P1-07). Do not ship a second, ad-hoc "offline banner" — the scaffold bar is the only one.

## 5. P2 — Production hardening (required before any public pilot; alpha may simulate)

### 5.1 Backend + APIs **[needs backend]** — spec §11.3, §14

The spec's logical services (identity, locations, menu/pricing, cart validation, orders, payments, rewards, notifications, content, support) may ship as one modular monolith. The app-side work is to swap repository internals — UI does not change.

- [ ] **ZB-P2-01 (L)** Define the §14 contracts as Retrofit/Ktor interfaces in `data/` (auth, locations, menu, carts, orders, payments, rewards, academy, support) with structured error bodies + correlation IDs. Add the missing API OkHttp client in `ZoeBrewNetworkModule` (today it only builds the CDN client): auth interceptor, `HttpLoggingInterceptor` debug-only, timeouts, no redirect surprises. Keep `ZoeBrewJson` as the single serializer config.
- [ ] **ZB-P2-02 (L)** Catalog: publish real signed `.kpkg` bundles to `zoebrew-catalog-cdn.pages.dev` (then `cdn.zoebrew.com`), with the pinned key `zoebrew-catalog-prod-01` held in a proper signing pipeline (private key never in repo/app). Key-rotation procedure + `key_id` rollover test. Add WorkManager periodic sync (Work 2.12.0 in catalog) + on-launch stale check **on top of** the ZB-P0-15 reconnect observer (WorkManager handles background freshness; the observer handles in-session hydration — both call the same `syncCatalogFromCdn`); seed catalog remains the alpha-simulation bootstrap only, and `CatalogOrigin` transitions (`NONE → VERIFIED_CDN`) are covered by ZB-T-09.
- [ ] **ZB-P2-03 (L)** Orders: `POST /orders` idempotent create, `GET /orders/{id}` polling + push/SSE status (spec §11.6: unique event IDs, out-of-order events must not regress displayed state). Replace `advanceOrderLifecycle()`/`confirmArrivalViaQr()` local mutation with server state; `POST /orders/{id}/arrival` + `/pickup-confirmation` token-protected; `POST /orders/{id}/cancel-request`. Local Room becomes a cache of server orders — which is exactly what makes `OFFLINE_CACHED` order reading + pickup-QR preservation (ZB-P1-32) work unchanged; the ZB-P0-19 online gates stay in force against the real endpoints.
- [ ] **ZB-P2-04 (L)** Identity: real provider (e.g., Firebase Auth / OIDC — Firebase BOM 34.19.0 in catalog) with secure token storage (Android Keystore via `security-crypto` + Tink, both in catalog — not plain DataStore), refresh rotation/revocation, verified email/phone, guest→member merge (cart, favorites, points). Rate-limit login/recovery/pickup-code endpoints server-side.
- [ ] **ZB-P2-05 (M)** Rewards server-authoritative: balances/redemptions from `GET /rewards/*`; client displays only. Earn/redeem rules, expiry, and promo eligibility (spec §9.2) validated server-side; checkout quotes via `POST /rewards/redemptions/quote`.
- [ ] **ZB-P2-06 (M)** Cancellation/refund/tip implemented against the payment provider (spec §5.5, §20): refund status surfaced on order detail; app never promises a refund before provider confirmation.
- [ ] **ZB-P2-07 (M)** Price/tax authority: checkout revalidates cart against live menu/prices/tax (`POST /carts/{id}/validate`); any drift shows a review-and-confirm diff instead of silently charging. Client `SF_TAX_RATE` math is deleted at this point.
- [ ] **ZB-P2-08 (M)** Support backend: cases submitted with order reference, support lookup by order number without cross-customer leakage (spec §23.17), receipts re-issuable server-side.

### 5.2 Payments **[needs provider decision ZB-D-01]** — spec §15.1

- [ ] **ZB-P2-09 (L)** Integrate the chosen provider's mobile SDK (Stripe `23.21.0` + Google Pay `playServicesWallet 20.0.0`/`composePayButton` are already in the catalog; pick one primary). Backend creates/verifies PaymentIntents; app handles only provider UI + tokens. Support authorize/capture, declined/pending/canceled/timeout, saved-method tokens. **Never** store/log PAN/CVV; PCI scope assessment with provider/acquirer is a launch gate, not paperwork after launch.
- [ ] **ZB-P2-10 (M)** Webhook-driven reconciliation (server): payment status vs. order status divergence shows "Payment received — confirming your order" instead of a false "Order placed" (spec §5.5: never show confirmed before backend confirmation). Sandbox end-to-end tests for success/decline/duplicate-submit/3DS where applicable.

### 5.3 Notifications + realtime — spec §10, §11.6

- [ ] **ZB-P2-11 (M)** FCM push for confirmed / ready / arrival / canceled-delayed / refund / rewards-earned, honoring `NotificationPreferences` (essential vs. marketing split, quiet hours), no sensitive details on lock screen, dedup by backend event ID. In-app polling/SSE fallback while Orders is open; app must remain fully useful with notifications denied. Deep link from notification → order detail.

### 5.4 Security + privacy — spec §15

- [ ] **ZB-P2-12 (M)** QR/pickup hardening: opaque short-lived rotating tokens (server-issued, single-use where practical), replay + brute-force tests, PIN attempt rate limiting, kiosk/backend confirms eligibility before any locker release. The app never sends equipment commands (keep §23.18 true).
- [ ] **ZB-P2-13 (M)** Release-build hygiene: R8 + resource shrinking on (root `gradle.properties` already sets `isMinifyForRelease`/`isShrinkResources`), keep rules for kotlinx-serialization, Room 3, Retrofit, Stripe; no debug logging of tokens/orders in release; dependency vulnerability scan; secrets via secrets plugin, never in `local.properties` committed or in `BuildConfig`.
- [ ] **ZB-P2-14 (M)** Privacy: Play Data Safety section, privacy policy URL, account deletion in-app (Play requirement) wired to server deletion/export workflows, analytics with privacy-safe IDs only (no payment/precise-location/health data, spec §17), location data minimization + retention policy.

### 5.5 Design system + accessibility + localization — spec §18, §19

- [ ] **ZB-P2-15 (M)** Dark theme: `ZoeBrewTheme` is light-only (`lightColorScheme`, fixed `ZoeBrewPalette`). Add dark scheme (or an explicit, tested product decision to ship light-only for pilot — latest Android versions + OLED phones make dark mode an expectation, not a nicety). Verify category colors + status colors meet contrast in both; never encode order state by color alone.
- [ ] **ZB-P2-16 (M)** Accessibility pass (TalkBack labels/focus order, 48dp targets, dynamic type without clipping — several screens use fixed sizes/serif display type, font scale 1.3–2.0 must be tested), reduced-motion respect, map text alternative. Run Accessibility Scanner + manual TalkBack walk of the P1 golden path.
- [ ] **ZB-P2-17 (S)** Typography/assets: bundle brand fonts (today `FontFamily.Serif`/`SansSerif` system fallbacks — rendering differs per OEM) and approved wordmark/emblem vector assets with clear-space rules (spec §19). All strings externalized to resources for localization; currency/time formatted per location timezone/currency (spec §18) — no hardcoded `$`/SF strings in composables.
- [ ] **ZB-P2-18 (S)** Shared state components in `designsystem`: loading skeleton, empty, error-with-retry, sold-out, and outage banner — one implementation consumed by Home/Menu/Cart/Orders (today each screen improvises or omits them).

### 5.6 Latest-phone platform compliance

- [ ] **ZB-P2-19 (M)** Android 15/16 behaviors: enforced edge-to-edge (ZB-P0-04), predictive back everywhere (no custom back handlers that swallow it), 16 KB page-size compatibility (Play requirement for native libs — verify Zstd/Tink/CameraX `.so` alignment), per-app language, notification runtime permission, photo/camera permission minimization.
- [ ] **ZB-P2-20 (M)** Large screens: foldables/tablets via Material 3 Adaptive (already a Nav3 dep) — Menu/Customize and Cart as list-detail panes; test on Pixel Fold-class + Galaxy Z Fold-class layouts and with multi-window. Phone portrait remains the golden path.
- [ ] **ZB-P2-21 (S)** Performance: Baseline Profiles + startup tracing, Coil disk/memory cache sizing for menu imagery, Room query sanity (payload-JSON design means no SQL filtering by category — measure Menu filtering cost at 100 SKUs; if it janks, add indexed columns without changing the public repository API). App size budget + Play App Signing AAB (no APK distribution for pilot).

---

## 6. Testing + release punchdown (zero tests exist today)

### 6.1 Unit tests (JUnit 5 + Turbine + MockK already in the catalog; `composetemplate.test` already applied to `data`)

- [ ] **ZB-T-01 (M)** `CustomizationCalculator`: default selections, required-group validity, min/max enforcement (incl. the ZB-P1-03 over-max fix), price/calorie/caffeine deltas, allergen add/remove (oat milk removes dairy, almond adds tree nuts), dietary recomputation.
- [ ] **ZB-T-02 (M)** `ZoeBrewOrderingRepository`: cart quote gating (sold-out, wrong mode, station outage), tax/discount math, idempotent `placeOrder` (same key twice → one order, `wasDeduplicated`), empty/unavailable validation failures, table-token rejection, cancel state rules, reorder skipping unavailable items, points ledger consistency (ZB-FIX-04).
- [ ] **ZB-T-03 (M)** `ZoeBrewBundleVerifier` + `ZoeBrewCatalogSyncRepository`: valid manifest/package round-trip, tampered signature/SHA/size/schema rejections, decompression-bomb bound, untrusted-host rejection, CDN failover order, `UpToDate` vs. `SyncedFromCdn` vs. `CachedFallback`, seed-on-empty. (`MockWebServer` is already a `data` test dep — use it; signing fixtures need a test keypair, never the production key.)
- [ ] **ZB-T-04 (S)** ViewModels: Home (greeting, explore, quick-reorder), Locations (filter/search/café validation), Menu/Customize (validity gating), Cart (idempotency key reuse), Orders (timeline branching per mode/status). Turbine on `StateFlow`s.
- [ ] **ZB-T-05 (S)** Room: DAO round-trips, `replaceCatalog` atomicity, corrupt-payload behavior (ZB-FIX-05), migration test from ZB-P0-12.
- [ ] **ZB-T-09 (M) Offline foundation unit tests (`:data`, from `Offline.md` §6.1):** `AppAvailabilityModeTest` (all transitions: `OFFLINE_FIRST_BOOT` → sync → `ONLINE_LIVE` → drop → `OFFLINE_CACHED`, incl. online+`NONE` syncing state); `OfflinePreviewIsolationTest` (preview emits non-empty generic categories/products/locations/rewards/lessons while every Room table stays at 0 rows; verified sync replaces all placeholders with no orphans); `OfflineWriteGuardTest` (`isPlaceholder` cart-add **and favorite** rejected; `placeOrder`/`requestCancelOrder`/`confirmArrivalViaQr`/support submit rejected offline with `allowOfflineSimulation = false`, allowed through the same calls when the debug flag is on).

### 6.2 UI / device tests

- [ ] **ZB-T-06 (M)** Compose UI tests for the §21.3 golden paths: guest browse, member sign-in, walk-up order, drive-through arrival, café counter + table-QR, customize each product family, multi-item cart, reward apply, simulated payment failure, sold-out handling, order tracking, reorder, account deletion.
- [ ] **ZB-T-07 (M)** Device matrix (latest phones only, per brief): current Pixel + current Galaxy (API 35–37), one foldable, font scale 2.0, dark mode (after ZB-P2-15), TalkBack pass. Emulator for CI breadth; the golden path must also pass on a physical device before pilot.
- [ ] **ZB-T-08 (S)** Contract tests once APIs exist (§21.2): auth failures, duplicate/idempotent submits, price drift, unavailable product, out-of-order status events. Until then, repository fakes encode the same cases.
- [ ] **ZB-T-10 (M) Offline Compose UI tests (`:apps:mobile`, from `Offline.md` §6.2):** *First-Boot Crawl* — force `OFFLINE_FIRST_BOOT`, visit all 5 tabs + `Onboarding`/`Locations`/`Menu`/`CustomizeDrink`/`CartCheckout`/`Orders`/`Rewards`/`Account`/`Academy`/`QrScanner`; assert zero crashes/blank screens, generic artwork rendered, scaffold offline banner visible, transactional buttons `assertIsNotEnabled()` with offline semantics. *Cached Active-Order Preservation* — seed verified catalog + 1 active order, flip to `OFFLINE_CACHED`, relaunch, assert `pickupCode` + QR render at full visibility while Place Order/Cancel are disabled. Plus Coil-cache check: images viewed online still render after process death offline.
- [ ] **ZB-T-11 (S) Physical Airplane-Mode drill (release gate, `Offline.md` §6.3):** fresh install, Airplane Mode ON → walk every screen/tab (generic art, grayed CTAs, banner) → Airplane Mode OFF → banner dismisses + live menu hydrates with no restart → place an order → Airplane Mode ON → pickup QR + cached menu/orders still usable. Run on the ZB-T-07 Pixel + Galaxy before alpha sign-off; record the run in ZB-R-03.

### 6.3 Release

- [ ] **ZB-R-01 (S)** Signing: Play App Signing + upload keystore outside the repo, `release` build type with R8/shrink (ZB-P2-13), AAB output, version bump procedure. No release signing config committed with passwords.
- [ ] **ZB-R-02 (S)** Play Console: internal → closed testing track, Data Safety (ZB-P2-14), content rating, target-API + 16 KB attestations, pre-launch report triage. Crash/analytics provider wired (Firebase Crashlytics in catalog; privacy-safe events per §17 — funnel + fulfillment timings, no PII/payment/location precision).
- [ ] **ZB-R-03 (S)** Pilot runbook: known-simulated behaviors list (alpha: local orders/points/payment), how testers advance/report, support lookup by order number, rollback (halt bundle publishing; app falls back to cached catalog by design).

## 7. Decisions that block P2 (spec §24) — alpha defaults in brackets

Decide before writing the P2 item; alpha proceeds on the bracketed default without blocking P0/P1.

- [ ] **ZB-D-01** Payment provider. [Alpha: simulated selector; P2 default: Stripe + Google Pay — both SDKs already in the catalog.]
- [ ] **ZB-D-02** Guest checkout allowed? [Alpha: yes, per spec §3.1 leaning.] Affects checkout forcing functions + guest order lookup design.
- [ ] **ZB-D-03** Rewards earn/redeem/expiry rules + program terms. [Alpha: current local rule — earn `total/20`, catalogue 150/200/300/500 — flagged as placeholder in terms copy.]
- [ ] **ZB-D-04** Cancellation/refund/tip policy + ready-window/arrival rules. [Alpha: cancel only pre-preparation; no tips; copy marked draft.]
- [ ] **ZB-D-05** Pilot locations (≥1 per format, spec §22) + real hours/timezones/menus/prices + POS/kiosk/locker vendors. [Alpha: 3 SF seed fixtures.] POS adapter and kiosk edge integration (spec §11.4/§11.5) are separate workstreams — the app only needs their status events.
- [ ] **ZB-D-06** Legal: launch country/languages/currencies, privacy/terms, nutrition/allergen sign-off (spec §7: estimates stay labeled until validated), non-alcoholic verification for mocktails/kombucha. No product ships with `VALIDATED` nutrition until this is signed.
- [ ] **ZB-D-07** Maps + push + analytics providers. [Defaults already in catalog: Google Maps, FCM, Firebase.] Confirm or swap before ZB-P1-23/ZB-P2-11.

## 8. Recommended order of work

1. **P0** (§2) — modules, app, Nav3 host, seed gating, **then the offline foundation (ZB-P0-13…19) before any feature UI**. End state: installable shell that already renders correctly in Airplane Mode on a fresh install.
2. **FIX batch** (§4) alongside **Menu/Customize + Cart** (ZB-P1-01…09) built directly on `availabilityMode` + §3.9. End state: a guest can build and "order" a cart locally (online, or offline only via the disclosed simulation flag).
3. **Orders + QR + Scanner** (ZB-P1-10…15, ZB-P1-32). End state: full pickup/arrival loop, incl. offline pickup-QR preservation.
4. **Rewards + Account/Academy/Support** (ZB-P1-16…20, ZB-P1-33) + existing-feature finish (ZB-P1-21…29) + unit tests ZB-T-01…05 + ZB-T-09 as each ViewModel lands. End state: **alpha**.
5. **P2** in dependency order: identity + orders API → payments → notifications → catalog publishing → accessibility/dark/localization → device/release gates (ZB-T-06…08, ZB-T-10/11, ZB-R-01…03). End state: **pilot-ready**.

Explicitly deferred (spec §22 later releases — do not build in alpha): gift cards, subscriptions/passes, referrals, scheduled/group/catering orders, social/reviews/UGC, admin tooling in-app, direct equipment control (never), iOS app (separate program on the same API contracts).

## 9. Alpha definition of done

- [ ] `./gradlew :applications:zoebrew:apps:mobile:assembleDebug` + `test` green; release AAB builds with R8.
- [ ] All ZB-P0 + ZB-P1 + ZB-FIX boxes checked (including the §2.4 offline foundation and §3.9 matrix); P2 boxes either checked or explicitly waived with the simulation disclosed to testers.
- [ ] Golden path (ZB-T-06 list) passes on a current Pixel and a current Galaxy; no demo data on fresh installs; double-tap checkout, sold-out swap, station outage, offline relaunch, and wrong-table-token cases demonstrated.
- [ ] Offline gates pass: ZB-T-09 unit tests + ZB-T-10 UI crawl/preservation + ZB-T-11 physical Airplane-Mode drill, with placeholder isolation (0 Room rows) and the four `Offline.md` §4 honesty rules verified.
- [ ] `docs/screens/` screenshots match the shipped UI (filenames corrected per §1.4).




