# ZoeBrew: Production Punchdown

What has to be done before ZoeBrew can ship to real customers, based on the code at `77cf539b1` (branch `ZoeBrew`, 2026-12-25) plus the section 1 and 2 work.

- **Order:** work top to bottom. Sections 1–3 make the app usable, 4–6 make it safe to take money, 7–9 make it shippable.
- **Relation to the alpha list:** `ZoeBrew_Alpha_Punchdown.md` has the detailed design for many items. Its IDs are quoted in brackets, e.g. [ZB-P1-06]. None of its boxes have been ticked, although a good part of P0 is done, so don't use it for status.

## Where it stands

| Check | Result |
|---|---|
| Debug build | Passes |
| Unit tests | All 93 pass, but several are stubs |
| UI / end-to-end tests | 3 tests, all just `assertTrue(true)` |
| Release bundle (R8 + shrinking) | Builds with sections 1–3 included; **unsigned**, never run on a device |
| Ordering a drink in the app | Works end to end as a demo for pickup, drive-through and table orders. All three checked on an emulator, drive-through also on a Pixel 9a |
| Backend (accounts, orders, payments) | None. Orders, points and payments are simulated on the device |
| Catalog CDN | Neither configured hostname resolves in DNS |

What is in good shape: module structure, Hilt/Room/DataStore setup, the signed-catalog verifier, customization pricing logic, and most ViewModels.

---

## 1. Fix first (done 2026-12-25)

- [x] **Restore the build.** Import in `OrdersViewModel.kt` moved below the `package` line.
- [x] **Fix the 2 failing tests.** New `:applications:zoebrew:testing` module provides `MainDispatcherRule`, used by every ViewModel test.
- [x] **Remove the demo customer.** New users are guests with 0 points, no reward and no preset dietary tags. New members also start at 0 points.
- [x] **Save the onboarding result.** Guest and sign-in choices are stored; onboarding closes only once they are.
- [x] **Start from saved state.** The splash screen holds until `hasCompletedOnboarding` loads.
- [x] **Set the catalog origin.** Set after seeding and after a verified download, repaired for older installs, and kept when an account is wiped. [ZB-P0-13]

## 2. Connect the screens (done 2026-12-25, two checks open)

- [x] **Menu, Cart, Orders, Rewards and Account** use live data.
- [x] **Placeholder routes replaced** with real Customize, Academy, scanner, order detail, support and legal screens.
- [x] **Onboarding:** "Find a Location First" opens the store list and shows the chosen store.
- [x] **Home:** category, product and Academy taps.
- [x] **Locations:** search, service-mode choice, "Order Here", table codes, current store marked.
- [x] **Menu:** search, category chips and dietary filters. [ZB-P1-01, 05]
- [x] **Customize:** quantity, default options, and editing an item already in the cart. [ZB-P1-02, 03]
- [x] **Cart:** quantity, remove, rewards, payment choice, unavailable-item reasons, errors, then the confirmed order. [ZB-P1-06 to 09]
- [x] **Orders:** detail with timeline, pickup code, a QR that decodes, cancel, reorder, and a canceled list. [ZB-P1-10 to 13]
- [x] **Account:** sign-out, data deletion, favorites, dietary and notification settings, support and legal. [ZB-P1-17, 19, 20]
- [x] **Rewards:** offers, catalogue, points history and sign-in. [ZB-P1-16]
- [x] **QR scanner:** uses the Google Play services scanner, which needs no camera permission, so `CAMERA` was removed. Codes can also be typed. [ZB-P1-15]
- [x] **Navigation survives** rotation and process death.
- [ ] **Scan a printed code with a phone.** The scanner opens on a Pixel 9a, but only typed codes have been tried end to end.
- [ ] **Kiosk pairing:** the `KIOSK_PAIRING` scan purpose exists but nothing opens it. Build it or remove it.

Still placeholder behind these screens: payment is a demo, notification settings do nothing yet, support requests stay on the phone, and the legal text is a draft.

## 3. Fix the ordering logic

- [x] **Format money properly.** Every price uses `formatUsdCents`: always two decimals, whatever the phone's language.
- [x] **Re-price the cart.** Quotes use current menu prices. Changed items show old and new price, and checkout waits until the customer accepts. Items whose chosen options left the menu must be edited. [ZB-P2-07]
- [x] **Validate arrival scans.** Only an order that is ready for arrival can be checked in, using its store's arrival code or its own pickup code.
- [x] **Return points on cancel.** Redeemed points come back and earned ones are reversed. Drive-through orders now start as confirmed, so they can be canceled until preparation starts.
- [x] **Make order placement atomic.** The order, its points and the emptied cart are one database transaction, as is canceling. The balance is now the sum of the points history.
- [x] **Block writes for offline preview items.** The repository refuses them for cart, favorites and store selection. [ZB-P0-19]
- [x] **Remove hardcoded store fallbacks.** Tax rate, pickup points and arrival codes come from the store. With no store chosen, or no tax rate, checkout is blocked.
- [x] **Show loading, error and retry states.** One status bar covers loading, offline, failed updates and unreadable data. Retry restores a damaged bundled menu. [ZB-FIX-07]

Before launch, the published catalog must include `taxRate`, `pickupPointByMode` and `arrivalTokens` for each store. A store without `taxRate` can't take orders. The bundled values, including the arrival code `ZB-ARRIVE-MARINA`, are placeholders.

## 4. Backend

- [ ] **Agree the API contract** for accounts, stores, menu, orders, rewards and support. [ZB-P2-01]
- [ ] **Accounts:** real sign-in with secure token storage. Today any name and email "signs in", and after sign-out the guest still sees that member's orders and favorites until someone else signs in. [ZB-P2-04]
- [ ] **Orders:** the server creates orders idempotently and owns their status; the app receives updates by push or polling. Remove `advanceOrderLifecycle` from the release app. [ZB-P2-03]
- [ ] **Store integration:** orders must reach the store's POS/kitchen, and staff must be able to accept, pause and complete them.
- [ ] **Server-owned values:** price, tax, points, stock and pickup codes. The app only displays them. [ZB-P2-05, 07]
- [ ] **Pickup and table codes:** issued and checked by the server. Valid table tokens currently ship inside the app's catalog. [ZB-P2-12]
- [ ] **Catalog CDN:** set up DNS for `zoebrew-catalog-cdn.pages.dev` and `cdn.zoebrew.com`, publish a signed catalog, confirm who holds the private signing key, and add a second trusted key for rotation. [ZB-P2-02]
- [ ] **Remote controls:** minimum app version, and a switch to stop ordering app-wide or per store.

## 5. Payments

- [ ] **Choose a provider.** Stripe and Google Pay libraries are already in the version catalog. [ZB-D-01]
- [ ] **Integrate it.** The three payment methods shown are hardcoded fakes, and `paymentReference` is made up on the device. [ZB-P2-09]
- [ ] **Handle the hard cases:** declines, 3-D Secure, timeouts, double taps, and paid-but-no-order. [ZB-P2-10]
- [ ] **Refunds, cancellations and receipts**, with a written policy. [ZB-P2-06, ZB-D-04]
- [ ] **Confirm tax rules** per store and product with an accountant.

## 6. Security, privacy and legal

- [ ] **Fix the backup exclusions.** The rules name `zoebrew.db` and `zoebrew_prefs.xml`; the real files are `zoebrew_mobile.db` and the `zoebrew_user_preferences` DataStore. Orders and profile data can still be copied in a device transfer.
- [ ] **Account deletion** in the app and on the web, reaching the server. Google Play requires both for apps with accounts. [ZB-P2-14]
- [ ] **Privacy policy, terms and rewards terms.** The in-app page is linked but holds unreviewed draft text.
- [ ] **Allergen, nutrition and caffeine data** signed off by someone accountable; keep the "Estimated" label until then. [ZB-D-06]
- [ ] **Replace hotlinked Unsplash photos** with licensed images on your own hosting. [ZB-P1-28]
- [ ] **Trim permissions.** The merged manifest also has `FOREGROUND_SERVICE`, `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK` and `READ_GSERVICES`. Find the source and remove what isn't needed. `POST_NOTIFICATIONS` has no feature behind it yet.
- [ ] **Security review** of sign-in, checkout and pickup before launch.

## 7. Quality

- [ ] **Replace stub tests with real ones,** starting with the riskiest code:
  - [ ] `ZoeBrewBundleVerifier`: tampered signature, wrong hash, oversized file (now a stub) [ZB-T-03]
  - [ ] Catalog sync, including fallback when offline (now a stub) [ZB-T-03]
  - [ ] `placeOrder`: sold out and wrong service mode (duplicate submit, price changes, rewards, cancel and arrival are now tested) [ZB-T-02]
  - [x] Preview-item protection: now tested in `ZoeBrewOrderingRepositoryTest` [ZB-T-09]
  - [ ] Room queries against a real database [ZB-T-05]
- [ ] **Real end-to-end tests:** guest order, member order, drive-through, table QR, offline first launch. [ZB-T-06, 10]
- [ ] **Accessibility:** TalkBack labels, 48dp targets, contrast, 200% font size. [ZB-P2-16]
- [ ] **Move UI text to string resources.** There is no `strings.xml` in the app; everything is hardcoded.
- [ ] **Dark theme,** or a recorded decision to ship light only. [ZB-P2-15]
- [ ] **Large screens, foldables and predictive back.** [ZB-P2-19, 20]
- [ ] **Performance:** baseline profile, plus startup and scrolling checks on a mid-range phone. [ZB-P2-21]
- [ ] **Airplane-mode walkthrough** on a physical device. [ZB-T-11]

## 8. Operations

- [ ] **CI:** the repo has no `.github` workflows. Run build, unit tests and lint on every PR, and block merging on failure.
- [ ] **Crash reporting:** apply the existing Firebase convention plugin and upload R8 mapping files. Send `DataCorruptionMonitor` reports there instead of `printStackTrace()`.
- [ ] **Analytics** for the order funnel, with consent where required.
- [ ] **Push notifications** for order ready, delayed and canceled, respecting user settings. [ZB-P2-11]
- [ ] **Alerts** for failed payments, stuck orders and catalog sync failures, with a named person on call.
- [ ] **Support process:** cases currently stay on the phone and reach nobody. [ZB-P2-08]

## 9. Release

- [ ] **Signing:** add a release signing config (AshBike's is a good model, but fail the build rather than fall back to debug keys) and enroll in Play App Signing. [ZB-R-01]
- [ ] **Test the minified build** on a device. The keep rules have only been proven to compile.
- [ ] **Production configuration:** separate dev/staging/production settings. `ALLOW_ALPHA_SEED_CATALOG`, `DEMO_USER_FIXTURES` and `ALLOW_OFFLINE_SIMULATED_ORDERING` are defined but never read, so the seed catalog ships in every build.
- [ ] **Real menu and stores** in place of the San Francisco sample data. [ZB-P1-27, 29]
- [ ] **Database migrations:** release builds have no destructive fallback, so from the first public release every schema change needs a tested migration.
- [ ] **Versioning:** replace `0.1.0-alpha` / code 1 and automate version codes.
- [ ] **Play Console:** listing, screenshots, Data Safety form, content rating, 16 KB page-size check. [ZB-R-02]
- [ ] **Staged rollout:** internal, closed test, one pilot store, then a percentage rollout with a written stop/rollback plan. [ZB-R-03]

---

## Decisions needed from you

These block work above and can't be settled in code.

- [ ] Payment provider [ZB-D-01]
- [ ] Is guest checkout allowed? [ZB-D-02]
- [ ] Rewards earning, redemption and expiry rules [ZB-D-03]
- [ ] Cancellation, refund and tip policy [ZB-D-04]
- [ ] Pilot store(s) and their POS system [ZB-D-05]
- [ ] Backend: build, or buy an ordering platform?

## Ready to ship when

- [ ] Sections 1–6 are complete; anything open in 7–9 has a written waiver and an owner.
- [ ] CI is green and the signed, minified build passes the end-to-end tests on a Pixel and a Galaxy.
- [ ] A real customer order has been paid for, made, picked up and refunded at the pilot store.
- [ ] A fresh install contains no demo people, points, cards, orders or stores.
