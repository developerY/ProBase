ZoeBrew's offline experience should follow **structural parity with honest degradation**: every tab, screen, category, card slot, and button remains visible in its exact layout position whether the phone is online, offline with cached data, or offline on a brand-new install. Nothing collapses into a blank error wall; instead, unverified media falls back to bundled generic botanical artwork, missing live data renders generic placeholder content, and server-dependent actions switch to a consistent **grayed-out (disabled)** state with clear offline messaging.

---

## 1. Three-Tier Connectivity & Data State Machine

All 10 feature modules must observe one shared state from `:applications:zoebrew:data` rather than checking network status ad hoc.

* **`ConnectivityMonitor` (`:applications:zoebrew:data`):** Wraps Android `ConnectivityManager.NetworkCallback` (checking `NET_CAPABILITY_INTERNET` and `NET_CAPABILITY_VALIDATED`) and exposes `isOnlineFlow: StateFlow<Boolean>`.
* **`CatalogOrigin` (stored in DataStore alongside `catalogVersion`):** Tracks whether Room currently holds `NONE` (fresh install, never synced), `VERIFIED_CDN` (at least one signed `.kpkg` bundle has been verified and saved), or `ALPHA_LOCAL_SEED` (only when debug/alpha simulation mode is explicitly enabled).
* **`AppAvailabilityMode` (derived `StateFlow` combining `isOnlineFlow` + `CatalogOrigin`):**
* **`ONLINE_LIVE`**: Connected and verified catalog loaded. All screens, images, pricing, and transactions are fully active.
* **`OFFLINE_CACHED`**: Disconnected, but Room holds a previously verified CDN bundle (`CatalogOrigin.VERIFIED_CDN`). Real cached menu, locations, orders, pickup codes, and Academy lessons display normally with a persistent offline banner; server-authoritative write actions are grayed out.
* **`OFFLINE_FIRST_BOOT`**: Disconnected AND Room has never completed a CDN sync (`CatalogOrigin.NONE`). Every screen renders its full layout populated by an in-memory **Generic Preview Catalog** (generic placeholder titles/art, `"—"` for unverified live prices, and all transactional CTAs grayed out).


* **Critical data-isolation rule:** Never insert `OFFLINE_FIRST_BOOT` generic preview items into Room tables. Emit them purely via Kotlin `Flow.combine(...)` in `ZoeBrewCatalogSyncRepository` / `ZoeBrewOrderingRepository` tagged with `isPlaceholder: Boolean = true`. The moment the device reconnects and downloads the signed `.kpkg` bundle, real Room emissions automatically replace the placeholders with zero stale rows or orphaned cart items.



---

## 2. Generic Visuals, Placeholders & Grayed-Out UI System (`:designsystem`)

Because product photos are hosted externally and cannot load on an offline first boot, every visual slot needs a deterministic, zero-network fallback built into `:applications:zoebrew:designsystem`.

### 2.1 Four-Tier Image Resolution in `ZoeBrewBeverageImage`

Upgrade `ZoeBrewBeverageImage` (and hero/location/Academy image slots) to resolve in strict order:

1. **Coil memory/disk cache or live network URL** (active when online or previously cached).
2. **BlurHash preview** (when cached product metadata exists and the full image was not yet cached).
3. **Bundled generic category artwork** keyed by the existing `artworkPaletteKey` (`coffee_amber`, `matcha_emerald`, `boba_caramel`, `kombucha_ruby`, `botanical_rose`, `mocktail_citrus`, `seasonal_blossom`, `smoothie_tropical`, `refresher_citrus`, `pastry_golden`) — crisp, lightweight Compose vector drawables or layered botanical silhouettes on ZoeBrew palette cards that work 100% offline with zero APK bloat.
4. **Generic brand emblem fallback** (monochrome botanical mark on warm cream/sage surface) for unknown keys, store banners, or `OFFLINE_FIRST_BOOT` hero slots.



### 2.2 Standardized Grayed-Out & Offline Components

Add four reusable primitives to `:applications:zoebrew:designsystem` so every screen looks and behaves identically offline:

* **`ZoeBrewOfflineStatusBar`:** Compact, non-blocking top bar pinned beneath the app header whenever `!isOnline`:
* In `OFFLINE_CACHED`: *"Offline — showing saved menu. Reconnect to confirm prices and order."* + **"Retry"** chip.
* In `OFFLINE_FIRST_BOOT`: *"You're offline — previewing ZoeBrew. Connect to load live stores & menu."* + **"Retry"** chip.


* **`Modifier.offlineGrayedOut(isDisabled: Boolean)`:** Applies desaturated/muted color treatment (`alpha(0.45f)` for cards/containers, `MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)` for text/icons) without removing the element from layout.
* **`ZoeBrewActionButton(..., requiresNetwork: Boolean, availabilityMode: AppAvailabilityMode)`:** When offline and `requiresNetwork = true`, renders in a muted grayed-out container with an optional cloud-off icon and helper caption (`"Requires connection"`). Tapping an explained-disabled wrapper can optionally show a brief snackbar (*"Connect to the internet to place your order"*) rather than silently doing nothing.
* **Accessibility parity:** Every grayed-out control sets explicit `semantics { disabled(); stateDescription = "Unavailable offline" }` so TalkBack users understand *why* a button is inactive, keeping spec §18 accessibility compliance intact.



---

## 3. Screen-by-Screen Offline Behavior Matrix (All 11 Routes)

Every route in `ZoeBrewRoute` stays reachable through normal navigation (`ZoeBrewBottomNavigationBar` and pushed routes) in both `OFFLINE_FIRST_BOOT` and `OFFLINE_CACHED` modes.

| Screen / Route | `OFFLINE_FIRST_BOOT` (No CDN sync yet — Generic Preview) | `OFFLINE_CACHED` (Synced previously — Room Cache) | Interactive vs. Grayed Out |
| --- | --- | --- | --- |
| **Onboarding** (`Onboarding`) | Generic botanical hero illustration (bundled vector, replacing Unsplash hero). Welcome copy, Guest button, Sign-In form, and "Find a Location" all visible. | Same layout with cached hero image if available. | **Interactive:** "Continue as Guest", "Find a Location First" (browse preview). **Grayed Out:** "Sign In / Create Account" submit button (*"Connect to sign in"*). |
| **Home** (`Home`) | Full layout preserved: time-aware greeting, generic location pill (*"Connect to choose a store"*), seasonal hero card with generic matcha/botanical art, all 10 category cards with generic category artwork, Quick Reorder card (generic empty/preview state), Academy spotlight, Rewards teaser, Cart icon. | Real cached location name, real cached seasonal hero & category cards, real Quick Reorder from last completed order, cached points balance & active pickup card if an active order exists. | **Interactive:** Tap any category → Menu, tap Academy → Academy, tap Cart/Orders/Rewards tabs, pull-to-refresh (triggers retry). **Grayed Out:** Quick Reorder instant-add (if `OFFLINE_FIRST_BOOT`), live station status indicator (shows *"Status unverified offline"*). |
| **Locations** (`Locations`) | Displays 3 generic format showcase cards representing ZoeBrew's real service formats (*Walk-Up Kiosk*, *Drive-Through*, *Beverage House Café*) with generic store art, placeholder address (*"Connect to load nearby locations"*), and grayed-out mode selectors. Search bar & "Near me" visible. | Displays all cached locations, real addresses, cached hours (*"Cached hours — connect to verify"*), supported modes, and "Directions" intent button. Distance hidden unless GPS + cached coords are available. | **Interactive:** Search/filter cached list, view format details, tap "Directions" (when cached coords exist). **Grayed Out:** "Select Location" & "Scan Table QR" in `OFFLINE_FIRST_BOOT`; live open/outage status badge and "Near me" network lookup. |
| **Menu** (`Menu`) | All 10 category chips visible. Each category displays generic showcase drink cards (generic vector art per `artworkPaletteKey`, generic family names/descriptions, price shown as `"—"`, badge `"Preview offline"`). Search bar and dietary filter chips visible. | Full cached location menu with real drink names, cached images/BlurHash/generic art, cached prices labeled *"Est. — confirmed at checkout"*, cached sold-out overlays, and cached outage banner. | **Interactive:** Category switching, scrolling, tapping cards to inspect `CustomizeDrink` layout, client-side search/filter on cached items. **Grayed Out:** Sold-out items; live availability badge; dietary filters in `OFFLINE_FIRST_BOOT` (grayed out with *"Connect for verified dietary data"*). |
| **Customize Drink** (`CustomizeDrink`) | Full layout matching the Customize screen: generic beverage artwork, generic modifier group examples (Size, Hot/Iced, Milk, Sweetness, Toppings) rendered via `ModifierGroupStyle`, nutrition & allergen panel showing `"—"` with *"Connect to view verified pricing, nutrition & allergens"*, shared-equipment disclaimer visible. | Full cached product with interactive modifier selection, live `CustomizationCalculator` price/calorie/caffeine deltas (labeled *"Estimated — offline"*), recomputed allergens/dietary tags, quantity stepper, Academy link. | **Interactive (`OFFLINE_CACHED`):** Selecting modifiers, adjusting quantity, adding/editing draft cart items, tapping Academy lesson. **Grayed Out:** Sticky **"Add to Cart"** & **Favorite heart** in `OFFLINE_FIRST_BOOT` (cannot add generic preview placeholders to a real cart); online-only sync indicators. |
| **Cart & Checkout** (`CartCheckout`) | Full Cart screen layout: location/mode header (*"No store selected — offline"*), empty/preview cart card with "Browse Menu" CTA, Payment Method selector (visible, grayed out), Rewards apply section (visible, grayed out), price breakdown (`$0.00`), cancellation policy copy, and **Place Order** button. | Real Room-persisted cart line items (edit qty, remove, tap to re-customize), cached subtotal/discount/estimated tax/total, saved payment method shown as selected, reward selector visible. | **Interactive (`OFFLINE_CACHED`):** Edit quantities, remove items, tap item to re-customize, browse menu. **Grayed Out (Both offline modes in Production):** **"Place Order"** button (*"Reconnect to confirm prices & pay"*), **"Apply/Change Reward"**, **"Add/Change Payment Method"**. |
| **Orders & Order Detail** (`Orders`) | Active / Past / Canceled tabs all visible with clean empty states showing a generic muted order card silhouette (*"Your active pickup codes & receipts will appear here"*). | **Fully readable:** All cached Active, Past, and Canceled orders, **real scannable QR code & large 4-digit `pickupCode`**, `pickupInstructions`, timeline (last known state + *"Live updates paused offline"* badge), itemized receipt, and **Share Receipt** sheet. | **Interactive (`OFFLINE_CACHED`):** View pickup code/QR, switch tabs, open receipt, share receipt via Android share sheet. **Grayed Out:** **"Cancel Order"**, **"Scan Arrival QR"** submit, **"Reorder"** (or disabled until online so availability can be revalidated), live status pulse. |
| **QR Scanner** (`QrScanner`) | Camera viewfinder still opens cleanly (with generic rationale/manual entry sheet) so the feature UI is visible and testable, accompanied by an offline notice banner. | Camera viewfinder + torch + manual code field all work to read QR payloads locally. | **Interactive:** Camera preview, torch toggle, opening manual entry sheet. **Grayed Out:** Submitting **Drive-Through Arrival**, **Kiosk Pairing Confirm**, or server-verified **Table Token** (*"Connect to confirm arrival / table"*). |
| **Rewards** (`Rewards`) | Full Rewards layout: generic tier progress ring (`0 pts`), muted placeholder Offer card & 4 Catalogue reward tiers (grayed out), empty history section, Alpha/offline banner, and readable Program Terms. | Cached balance, tier progress bar, cached offers, catalogue items, and local points ledger history with *"Offline — balance updates when reconnected"* note. | **Interactive:** Viewing tier structure, reading Program Terms, scrolling history. **Grayed Out:** **"Join ZoeBrew Rewards"** sign-in CTA, **"Redeem / Apply"** buttons on catalogue rewards. |
| **Account** (`Account`) | Full Account layout: Guest profile card, Favorites section (empty), Payment Methods row (grayed out), Dietary Preferences, Notification Preferences, Location summary, Academy link, Help/FAQ link, Legal & Policies link. | Cached profile (Guest or Member), cached favorites list, dietary & notification toggles (saved locally in DataStore and synced on reconnect), Academy, Help/FAQ, Legal. | **Interactive:** Reading Legal/Policies/FAQs, opening Academy, adjusting local Dietary/Notification prefs (cached). **Grayed Out:** **"Sign In" / "Sign Out"** (if auth requires token revocation), **"Manage Payment Methods"**, **"Delete Account"** (*"Connect to delete your account"*), **"Submit Support Case"** (allow drafting notes, gray out Submit). |
| **Academy, Support & Legal** (`Academy`, Support, Legal) | **100% viewable offline:** Bundled static FAQs, Terms, Privacy Notice, Shared-Equipment Allergen & Non-Alcoholic statements, and bundled generic/preview Academy craft guides (using bundled vector art). | Full cached Academy lessons (heritage vs. ZoeBrew interpretation, techniques, pairings), bookmark/complete toggles saved locally in Room, full FAQs & Legal docs. | **Interactive:** Reading all lessons, FAQs, and legal docs; toggling lesson completion/bookmarks locally (`OFFLINE_CACHED`). **Grayed Out:** Linked drink **"Customize This Drink"** CTA if `OFFLINE_FIRST_BOOT`; **"Submit Support Case"** button (keep form editable as a local draft, gray out Submit until online).

|

---

## 4. Safety Guardrails: What Must NEVER Be Faked Offline

Even though every screen stays visible and visually complete, enforce four strict honesty rules so customers are never misled:

1. **Never show real-looking prices or allergen certifications on `OFFLINE_FIRST_BOOT` preview items.** Use `"—"` for prices/calories/caffeine and label generic cards clearly as `"Offline preview"` so a customer cannot screenshot an outdated price or rely on unverified allergen tags.


2. **Never allow adding `isPlaceholder = true` items to the cart.** Guard both `CustomizeDrinkViewModel` and `ZoeBrewOrderingRepository.addOrUpdateCustomizedProduct()` so preview items cannot enter Room's cart table.
3. **Never confirm an order or claim a cancellation/refund while offline (in Production).** Keep `Place Order`, `Cancel Order`, and `Confirm Arrival` disabled when `!isOnline` (with an explicit `ALLOW_OFFLINE_SIMULATED_ORDERING` debug/alpha flag if you still want local alpha testing without a backend).


4. **Never hide an active paid order's pickup code or QR.** Even if offline for hours, `OrdersScreen` must render the last persisted `pickupCode`, `rotatingQrToken` QR matrix, and `pickupInstructions` at full contrast (never grayed out!) so customers can still collect drinks they already paid for.



---

## 5. Architecture & Implementation Plan (Fits Existing 13-Module Graph)

No new Gradle modules or architecture layers are required.

### Step 1: Model & Data Layer (`:model`, `:data`)

* Add `enum class AppAvailabilityMode { ONLINE_LIVE, OFFLINE_CACHED, OFFLINE_FIRST_BOOT }` and an `isPlaceholder: Boolean = false` flag on `Product`, `ZoeBrewLocation`, `RewardOffer`, and `RewardCatalogueItem` (defaulting to `false` so existing JSON deserialization never breaks).
* Implement `ConnectivityMonitor` in `:data` using `ConnectivityManager.registerDefaultNetworkCallback` with `callbackFlow` + `distinctUntilChanged()`.
* Create `ZoeBrewOfflinePreviewProvider` in `:data` returning lightweight generic placeholder lists for all 10 `MenuCategoryId`s, 3 generic location format cards (Walk-Up, Drive-Through, Café), generic reward tier cards, and bundled Academy craft primers — all marked `isPlaceholder = true`.
* Update `ZoeBrewCatalogSyncRepository`:
* Expose `availabilityModeFlow: StateFlow<AppAvailabilityMode>`.
* In `productsFlow`, `locationsFlow`, `rewardOffersFlow`, `rewardCatalogueFlow`, and `academyLessonsFlow`: emit real Room rows whenever `CatalogOrigin != NONE`; emit `ZoeBrewOfflinePreviewProvider` rows ONLY when `CatalogOrigin == NONE && !isOnline`.
* Add an automatic reconnect observer: when `isOnlineFlow` transitions `false -> true`, trigger `syncCatalogFromCdn(force = false)` (with backoff) so placeholders automatically hydrate into real verified CDN data without restarting the app.


* Update `ZoeBrewOrderingRepository`:
* Reject `addOrUpdateCustomizedProduct` if `product.isPlaceholder == true`.
* Gate `placeOrder`, `requestCancelOrder`, `confirmArrivalViaQr`, and `createSupportCase` behind `isOnlineFlow.value || allowOfflineSimulation` (returns `ValidationFailed("Connect to the internet to complete this action")` if somehow invoked offline).



### Step 2: Design System (`:designsystem`)

* Add bundled offline vector drawables for all 10 `artworkPaletteKey` values plus 1 generic onboarding hero and 1 generic storefront card.
* Upgrade `ZoeBrewBeverageImage` to fall back cleanly to those local vectors whenever `imageUrl` is blank, uncached offline, or Coil returns an error.
* Build `ZoeBrewOfflineStatusBar`, `Modifier.offlineGrayedOut`, and `ZoeBrewOfflineActionButton`.

### Step 3: Feature ViewModels & Screens (`:features:*`, `:apps:mobile`)

* Expose `availabilityMode: AppAvailabilityMode` in every screen's `UiState` (or provide a shared `CompositionLocal` / top-level scaffold banner inside `ZoeBrewNavHost` so `ZoeBrewOfflineStatusBar` appears consistently across all tabs with zero duplicated layout code).
* Wire every transactional CTA (`Place Order`, `Add to Cart` on placeholders, `Cancel Order`, `Redeem`, `Sign In`, `Submit Support`, `Delete Account`) to disable and apply `offlineGrayedOut` based on `availabilityMode`.
* On reconnection while viewing a placeholder `CustomizeDrink` screen, pop cleanly back to `Menu` with a snackbar (*"Back online — live menu loaded"*) so the user never tries to customize a stale placeholder ID.

---

## 6. Verification & Test Checklist

Add these tests alongside your existing unit and Compose UI suites (`ZB-T-01`..`ZB-T-06`):

1. **Unit Tests (`:data`):**
* `AppAvailabilityModeTest`: verifies all 3 transitions (`OFFLINE_FIRST_BOOT` → `ONLINE_LIVE` on reconnect sync → `OFFLINE_CACHED` when going offline again).
* `OfflinePreviewIsolationTest`: proves `OFFLINE_FIRST_BOOT` emits non-empty generic categories/products/locations while Room tables remain 100% empty (`0` rows inserted), and that real CDN sync cleanly replaces all placeholders.
* `OfflineWriteGuardTest`: proves `addOrUpdateCustomizedProduct` rejects `isPlaceholder = true` items, and `placeOrder` / `requestCancelOrder` / `confirmArrivalViaQr` reject offline calls when `allowOfflineSimulation = false`.


2. **Compose UI Tests (`:apps:mobile`):**
* **Offline First-Boot Full-App Crawl:** Force `OFFLINE_FIRST_BOOT`, visit all 5 bottom tabs + pushed screens (`Onboarding`, `Home`, `Locations`, `Menu`, `CustomizeDrink`, `CartCheckout`, `Orders`, `Rewards`, `Account`, `Academy`, `QrScanner`). Assert zero crashes, zero blank screens, generic artwork rendered, offline banner visible, and transactional buttons report `assertIsNotEnabled()`.
* **Offline Cached Active-Order Preservation:** Seed a verified catalog + 1 active order, flip to `OFFLINE_CACHED`, relaunch, and assert `pickupCode` and QR matrix render at full visibility while `Place Order` and `Cancel Order` are disabled.


3. **Physical Device Airplane Mode Drill:**
* Fresh install with Airplane Mode ON → walk every screen and tab → verify generic images and grayed-out buttons → disable Airplane Mode → verify automatic banner dismissal and live menu hydration without restarting the app → place an order → re-enable Airplane Mode → verify pickup QR and cached menu stay usable.



Would you like me to turn this offline plan into an additional **Checkpoint** to append directly to the AI Coder master prompt (with exact test cases and `test_zoebrew_e2e.sh` checks)?