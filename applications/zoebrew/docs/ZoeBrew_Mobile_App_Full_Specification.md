# ZoeBrew Mobile App — Full Product & Technical Specification

**Brand:** ZoeBrew  
**Tagline:** Brewing Life.  
**Positioning:** The Modern Beverage House  
**Platforms:** Android and iOS  
**Core service modes:** Walk-up kiosk, drive-through, and café  
**Product status:** Product and engineering specification; payment provider, POS, kiosk hardware, locations, prices, legal requirements and final recipes remain implementation decisions.

---

## 1. Product vision

The ZoeBrew mobile app is the customer's digital front door to every ZoeBrew experience. A customer should be able to discover a location, browse the same menu offered at that location, customize drinks, pay, follow preparation, collect an order and earn rewards—whether the selected destination is a walk-up kiosk, a drive-through kiosk or a café.

The app is not three separate ordering apps. It is one consistent experience connected to one menu, one customer identity, one loyalty account and one order platform. The app understands the selected location and service mode, then presents the correct ordering and collection instructions.

**Customer promise:** Find something wonderful, make it yours, order it easily and collect it the way that suits you.

### 1.1 Product goals

1. Make ordering fast and understandable for first-time and returning customers.
2. Present ZoeBrew's complete beverage identity: coffee, kombucha, boba, matcha and specialty tea, smoothies, botanical and floral drinks, lemonades and sparkling refreshers, mocktails, seasonal creations, pastries and light bites.
3. Support three distinct physical experiences without fragmenting the customer journey.
4. Make customization clear, safe and accurate.
5. Give customers reliable order status and pickup instructions.
6. Encourage repeat visits through favorites, reorder, offers and loyalty.
7. Support future locations, menu growth, subscriptions, gift cards and new service formats.
8. Keep customer-facing interactions simple while enabling sophisticated central operations.

### 1.2 Non-goals for the first release

- The app does not directly control motors, pumps, valves, blenders, espresso machines, doors or other industrial equipment.
- The app is not the kiosk's equipment-control application.
- The app does not promise that every recipe can be produced at every location.
- The first release does not require social networking, public drink reviews, user-generated recipes or a marketplace.
- Alcohol ordering is out of scope. ZoeBrew launches as a non-alcoholic beverage business. Mocktails must be represented as non-alcoholic, with ingredient and supplier checks supporting that description.
- The app must not present estimated recipe nutrition as certified or laboratory-verified nutrition information.

---

## 2. The three service experiences

The service mode is a first-class part of the order. It affects availability, pickup instructions, timing, location capabilities and the customer's final confirmation.

### 2.1 Walk-up kiosk

**Typical setting:** Shopping center, airport, university, hospital, office campus, transit hub or pedestrian destination.

**Customer journey:**
1. Select a walk-up kiosk from the location list or map.
2. Review location-specific hours, menu, availability and estimated preparation time.
3. Choose order-ahead pickup in the app.
4. Select products and customize them.
5. Pay and receive an order number and pickup instructions.
6. Walk to the selected kiosk.
7. Identify the order using a rotating QR code, short pickup code or supported proximity method.
8. Collect the order from the assigned counter, pickup window or secure compartment.

**Required app functions:**
- Identify the selected location as `WALK_UP_KIOSK`.
- Show only products that the kiosk can currently make.
- Show the correct pickup point and collection instructions.
- Show preparation status and pickup status separately.
- Support a QR code or short numeric pickup code.
- Explain what to do if the customer reaches the kiosk before the order is ready.

**Optional later enhancement:** At-kiosk app pairing. The customer scans a QR displayed on the kiosk to transfer a cart from the app to the kiosk or to link an order to the kiosk session. This must be explicit and consent-based; scanning must not silently submit an order or charge a payment method.

### 2.2 Drive-through

**Typical setting:** Roadside site, retail pad, fuel-adjacent site, office district or standalone drive-through location.

**Customer journey — app order ahead:**
1. Select a drive-through location.
2. Choose `DRIVE_THROUGH` service.
3. Browse that location's available menu.
4. Customize the order and pay.
5. Receive an estimated ready window and arrival instructions.
6. Drive to the location and follow the lane signage.
7. At the ordering/arrival point, scan a location QR code or use the order code. Optional geofence arrival may be offered with permission, but must not be the only way to identify arrival.
8. The system confirms arrival and sends the order into the location's pickup sequence, according to its operating rules.
9. The app displays the pickup window/lane and order number.
10. Collect the order without leaving the vehicle.

**Customer journey — on-site order:** The customer orders from the outdoor touchscreen. The app can optionally be used to scan a pairing code, collect a digital receipt or associate loyalty points. The kiosk remains fully usable without requiring the app.

**Required app functions:**
- Clearly label the service mode as drive-through.
- Show lane instructions, entrance details and any site-specific restrictions.
- Support order code / QR identification at the arrival point.
- Clearly differentiate `PREPARING`, `READY_FOR_ARRIVAL`, `ARRIVED`, `AT_PICKUP` and `COMPLETED` where the site uses those states.
- Do not tell customers to arrive earlier than the location can accept them.
- Provide a help route for missed turns, wrong-lane arrivals, delays and order lookup.
- Never require the customer to handle the phone while driving. The app should instruct the customer to interact only when safely parked or stopped at the designated ordering/arrival point and comply with local road rules.

**Optional later enhancement:** Vehicle details such as color and make may help staff or remote support identify a vehicle, but must be optional, purpose-limited and not required for the core experience. License-plate collection should not be a default feature.

### 2.3 Café

**Typical setting:** A larger ZoeBrew beverage house, flagship café or café with seating and a staffed service area.

The app supports multiple café fulfillment choices, depending on what that particular café offers:

- **Order ahead — counter pickup:** Pay in the app and collect at the designated counter.
- **Order ahead — dine-in:** Select dine-in and collect or receive the order according to the café's operating model.
- **Order at table:** Scan a table QR code, confirm the café and table, place an order and pay in the app. Table delivery is available only where the café has enabled it.
- **Order in café:** The customer may use the app to browse, build a cart and pay, or use an in-store kiosk/POS if they prefer.

**Required app functions:**
- Show available café fulfillment choices.
- If table ordering is enabled, bind the order to a valid table token issued by that café, not a user-entered table number alone.
- Clearly show whether the order is counter pickup or table delivery.
- Support café-specific menu items, pastries, limited seating services and location-specific hours.
- Allow staff-assisted exception handling through the café's staff/POS platform without exposing staff-only controls in the customer app.

### 2.4 Unified service-mode model

Use one enum across the app and backend:

- `WALK_UP_KIOSK`
- `DRIVE_THROUGH`
- `CAFE_COUNTER_PICKUP`
- `CAFE_DINE_IN`
- `CAFE_TABLE_DELIVERY` (only when enabled)

The app must not infer service mode solely from a location's name. The customer chooses or confirms the mode, and the backend validates that the location supports it.

---

## 3. User types and permissions

### 3.1 Guest customer

Can browse locations, menus, product details, recipes/Academy public content and estimated nutrition. Can build a cart. Checkout may allow guest purchase if the payment and legal design supports it; guest checkout should not block ordering unnecessarily.

### 3.2 Registered customer

Can use all guest features plus saved addresses or preferred locations where relevant, favorite products, saved customizations, order history, receipts, loyalty, gift cards, promotions and account settings.

### 3.3 Loyalty member

A registered customer enrolled in ZoeBrew Rewards. Rewards eligibility, points and redemptions are governed by backend rules. The app displays balances and transactions but must not calculate authoritative balances locally.

### 3.4 Staff and operator

Staff do not use customer-app permissions. Staff use a separate POS, kiosk support console or operations dashboard with role-based access. Do not put operational machinery controls in the customer app.

### 3.5 Administrator

Administrators manage customers, locations, menus, modifiers, pricing, promotions, recipes, availability, loyalty rules and operational configuration through protected back-office tools. Administrative functions are outside the customer app.

---

## 4. App navigation and information architecture

Recommended bottom navigation:

1. **Home** — featured beverages, current location, quick reorder, seasonal collection.
2. **Menu** — categories, products, filters and customization.
3. **Orders** — active orders, status, pickup information and history.
4. **Rewards** — points, rewards, offers and membership.
5. **Account** — profile, preferences, payment methods, settings, help and Academy.

A persistent location/service selector should be accessible from Home and the ordering flow. It must always be clear which location and fulfillment method are selected.

### 4.1 Home screen

Components:
- ZoeBrew brand mark and greeting.
- Current/selected location and service mode.
- `Order Now` primary action.
- Quick reorder card for recent/favorite orders.
- Featured category carousel.
- Seasonal signature drinks.
- New and popular items (based on actual data, not fabricated popularity claims).
- ZoeBrew Academy learning content.
- Rewards balance preview for signed-in customers.
- Location status or service interruption notice.

### 4.2 Menu screen

Category order aligned with the 100 Signature Recipes collection:
1. Creative Coffee
2. Kombucha
3. Boba Tea
4. Matcha & Specialty Green Tea
5. Smoothies
6. Botanical & Floral Drinks
7. Lemonades & Sparkling Refreshers
8. Mocktails
9. Seasonal Signature Creations
10. Premium Pastries & Light Bites

The category list is a content taxonomy. Actual products are controlled by each location's live menu and equipment capability.

### 4.3 Orders screen

Tabs or filters:
- Active
- Past orders
- Canceled / refunded (where applicable)

An active order detail must show service mode, location, pickup instructions, order number, product list, customizations, payment status, preparation status, ready status and a help action.

### 4.4 Rewards screen

Show current points, available rewards, progress to next reward, eligible redemption options, points history, expiration details where applicable, and program terms.

### 4.5 Account screen

- Profile and sign-in methods.
- Favorite products and saved customizations.
- Payment methods (tokenized references only; no raw card data).
- Notifications.
- Dietary preferences and optional allergen avoidance preferences.
- Accessibility preferences.
- Language and region.
- Privacy controls and data export/deletion routes.
- Help, FAQ and contact support.
- Academy and learning progress.
- Terms, privacy notice and legal disclosures.

---

## 5. Core customer journeys

### 5.1 First launch and onboarding

1. Show a concise ZoeBrew brand introduction.
2. Explain the app's key benefits: order ahead, customize, pay, collect and earn rewards.
3. Offer account creation or continue as guest.
4. Ask for location permission only when the customer uses nearby-location discovery. Provide manual city/postal-code search as an alternative.
5. Ask for push-notification permission in context, ideally after the first order or when explaining order updates.
6. Do not request contacts, precise location or other permissions that are not needed for a feature.

### 5.2 Find a location

Location discovery supports:
- Nearby locations, if location permission is granted.
- Search by city, postal code or address.
- Map and list views.
- Filters for walk-up, drive-through and café.
- Open/closed/service status.
- Supported service modes.
- Hours and holiday hours.
- Address, directions and contact details.
- Available menu categories.
- Estimated current preparation time when reliable.

The location page should show which services are active. An open location may have a temporarily unavailable production station; the app must communicate this accurately.

### 5.3 Product discovery

Product cards should show:
- Product name.
- Product image.
- Short sensory description.
- Category.
- Starting price or location-specific price.
- Hot/iced availability where relevant.
- Caffeine indicator where known.
- Major allergen flags when verified.
- Dietary labels only when validated.
- Availability status.

### 5.4 Product customization

The customization screen is generated from a product's modifier schema. It must not hard-code the same options for every product.

Possible modifier groups:
- Size.
- Hot / iced / blended / sparkling format.
- Base beverage.
- Milk or alternative milk.
- Sweetness level.
- Ice level.
- Espresso or tea strength.
- Flavor syrup.
- Fruit additions.
- Toppings.
- Protein or add-ins (only where offered and validated).
- Garnish.
- Preparation notes (limited to safe, operationally supported options).

Each modifier group must define:
- Required or optional.
- Minimum and maximum selections.
- Allowed options.
- Price delta.
- Availability by location.
- Compatibility rules.
- Allergen contribution.
- Equipment/recipe mapping.

The backend validates the final customization. The client may help prevent invalid combinations, but it is not the authority.

### 5.5 Cart and checkout

Cart requirements:
- Multiple items and quantities.
- Edit customizations.
- Item-level special instructions only from a controlled list where possible.
- Location and fulfillment mode shown prominently.
- Price breakdown: items, modifiers, discounts, tax, tip where applicable, and total.
- Estimated readiness/pickup window.
- Stock/availability revalidation before payment.
- Clear cancellation/refund terms before placing the order.
- Idempotent checkout to prevent duplicate orders from repeated taps or network retries.

Checkout steps:
1. Confirm location and service mode.
2. Validate cart and current prices.
3. Confirm pickup method and any needed arrival instruction.
4. Apply valid rewards or promotion.
5. Select/add payment method.
6. Review final total.
7. Submit order and payment intent.
8. Show a confirmed order only after backend confirmation.

The app must not display `Order placed` merely because the customer tapped the button. It must wait for authoritative order confirmation.

### 5.6 Order tracking

Recommended customer-facing timeline:
- Order received
- Confirmed
- In preparation
- Quality/packing check
- Ready for pickup / Ready for arrival
- Collected / Completed

Optional intermediate statuses may be shown if operationally meaningful, but avoid overwhelming customers with machine-level detail.

The app should use push notifications and in-app updates. It should remain useful if notifications are disabled.

### 5.7 Reorder

Allow the customer to repeat a prior order, but always revalidate:
- Current menu availability.
- Current price.
- Current modifiers.
- Recipe or product changes.
- Location compatibility.

If an item is no longer available, show the closest category or let the customer edit the order. Never silently substitute a drink.

---

## 6. Menu and product catalogue specification

### 6.1 Category model

Use stable category IDs independent of display labels. Categories can be reordered, translated or hidden through configuration without shipping a new app version.

Suggested IDs:
- `coffee`
- `kombucha`
- `boba`
- `matcha_green_tea`
- `smoothies`
- `botanical_floral`
- `lemonades_refreshers`
- `mocktails`
- `seasonal_signatures`
- `pastries_light_bites`

### 6.2 Seed products from the 100 Signature Recipes collection

The initial content catalogue should map the recipes in `ZoeBrew_100_Signature_Recipes.md` to product records. The 100 entries are product-development prototypes, not automatically approved commercial products. Before enabling a product for sale, confirm recipe yield, ingredient specs, suppliers, nutrition, allergen information, food safety, price, production equipment, hold time and packaging.

**Creative Coffee:**
- Golden Hour Vanilla Oat Latte
- Brown Sugar Cardamom Shakerato
- Sea-Salt Maple Cold Brew
- Rose-Pistachio Mocha
- Orange-Blossom Cortado
- Coconut Cloud Cold Brew
- Midnight Cinnamon Mocha
- Lavender-Honey Latte
- Maple-Tahini Iced Latte
- Citrus Tonic Espresso

**Kombucha:**
- Ginger-Lemon Spark
- Raspberry-Hibiscus Bloom
- Mango-Chili Sunburst
- Blueberry-Sage Fizz
- Cucumber-Mint Cooler
- Peach-Jasmine Kombucha
- Pineapple-Turmeric Glow
- Blood Orange-Rosemary Spark
- Pomegranate-Rose Cooler
- Apple-Cinnamon Orchard Brew

**Boba Tea:**
- Brown Sugar Pearl Milk Tea
- Taro Coconut Cloud
- Mango-Passion Green Tea Boba
- Strawberry Matcha Boba
- Thai Tea Pearl Velvet
- Lychee-Rose Jasmine Boba
- Black Sesame Oat Milk Tea
- Honeydew Garden Milk Tea
- Yuzu-Passion Fruit Tea Boba
- Ube Vanilla Milk Tea

**Matcha & Specialty Green Tea:**
- Classic Ceremonial Matcha
- Strawberry Matcha Latte
- Yuzu Matcha Tonic
- Hojicha Brown Sugar Latte
- Jasmine-Pear Green Tea
- Genmaicha Honey Oat Latte
- Coconut Matcha Cloud
- Blueberry Matcha Cooler
- Mint-Sencha Citrus Cooler
- Vanilla Bean Matcha Frappé

**Smoothies:**
- Mango-Pineapple Passion
- Strawberry-Banana Oat
- Blueberry-Kefir Lemon
- Green Glow Pineapple-Kiwi
- Peach-Raspberry Yogurt
- Acai-Berry Garden
- Tropical Avocado-Lime
- Orange-Carrot-Ginger
- Chocolate-Peanut Butter Banana
- Cherry-Cacao Almond

**Botanical & Floral Drinks:**
- Persian Rose-Cardamom Sharbat
- Hibiscus Mint Ruby Tea
- Lavender-Lemon Honey Cooler
- Jasmine-Pear Garden Cooler
- Elderflower-Cucumber Lime
- Orange Blossom Peach Nectar
- Violet-Blueberry Lemonade
- Rosemary-Grapefruit Spritz
- Saffron-Rose Almond Cooler
- Lemon Verbena Peach Iced Tea

**Lemonades & Sparkling Refreshers:**
- Classic Meyer Lemon Mintade
- Strawberry-Basil Lemonade
- Mango-Lime Fizz
- Cucumber-Elderflower Sparkler
- Blood Orange-Rosemary Soda
- Pineapple-Jalapeño Limeade
- Blackberry-Sage Lemon Fizz
- Yuzu-Honey Citrus Soda
- Watermelon-Lime Salt Cooler
- Peach-Ginger Sparkling Tea

**Mocktails:**
- Hibiscus Paloma Zero
- Cucumber-Mint Garden Spritz
- Tropical Passion Mojito Zero
- Velvet Espresso Nightcap Zero
- Ginger-Pear Mule Zero
- Rose-Lychee Royale Zero
- Blood Orange Bitter-Style Spritz
- Pineapple-Sage Colada Zero
- Blackberry-Lavender Sour Zero
- Pomegranate-Spice Celebration Punch

**Seasonal Signature Creations:**
- Spring Blossom Strawberry Matcha
- Spring Lemon-Verbena Cold Brew
- Summer Peach-Hibiscus Sparkler
- Summer Mango-Chili Boba
- Summer Watermelon-Cucumber Spritz
- Autumn Maple-Pumpkin Chai Latte
- Autumn Spiced Pear Cold Brew
- Winter Orange-Clove Mocha
- Winter Pomegranate-Rose Kombucha
- New-Year Yuzu-Citrus Celebration

**Premium Pastries & Light Bites:**
- Orange-Cardamom Butter Croissant
- Pistachio-Rose Morning Bun
- Lemon Olive-Oil Loaf
- Blueberry-Lemon Cream Scone
- Maple-Pecan Kouign-Amann Bite
- Matcha White-Chocolate Cookie
- Almond-Raspberry Financier
- Feta-Spinach Hand Pie
- Tomato-Mozzarella Pesto Croissant
- Dark-Chocolate Sea-Salt Cookie

### 6.3 Product record

Each sellable product should include:
- `productId`
- `categoryId`
- `name` and localized names
- `shortDescription` and long description
- Image assets and alt text
- Recipe reference and recipe version
- Available formats and sizes
- Modifier group references
- Base price and currency
- Location availability rules
- Service-mode availability
- Required equipment capabilities
- Ingredient list and ingredient versions
- Allergen declarations and cross-contact notes
- Caffeine estimate or range, where substantiated
- Nutrition data status (`ESTIMATE`, `VALIDATED`, `NOT_AVAILABLE`)
- Dietary labels with validation metadata
- Seasonal start/end dates
- Active/hidden/sold-out status
- Sort order and featured flag

### 6.4 Recipe vs. menu product

Keep the operational recipe separate from the customer-facing product.

A menu product may have several recipe variants—for example, iced and hot, small and large, or a location-specific equipment variant. The product is what the customer orders; the versioned recipe tells the production system how to make it.

Recipe versions must be immutable after an order references them. An update creates a new version so order history remains accurate.

---

## 7. Nutrition, ingredients and allergen experience

### 7.1 Nutrition presentation

Where available, show:
- Calories per selected size.
- Sugar/carbohydrate information where validated.
- Protein and fat where validated.
- Caffeine estimate or range where measured or supplier-supported.
- Portion/serving size.

Do not display prototype estimates as certified facts. The current recipe collection explicitly labels its nutrition as estimated. For the app, mark unvalidated values as `Estimated` or keep them off the customer-facing nutrition panel until reviewed.

### 7.2 Allergen information

Show relevant allergen information on product details and at checkout. Common ingredients that need careful handling include milk, tree nuts, peanuts, sesame, soy, wheat/gluten, egg and other supplier-specific allergens.

Customer-selected allergen avoidance preferences may help highlight products, but the app must not promise that a product is allergen-free unless the business can verify the complete supply chain and cross-contact controls. Include a clear statement that customers with severe allergies should contact the location before ordering.

### 7.3 Dietary filters

Filters such as dairy-free, vegan, gluten-free or caffeine-free may only be enabled after ingredient and preparation checks. A modifier can change dietary status, so the product details must update after customization.

---

## 8. ZoeBrew Academy integration

The ZoeBrew brand includes an educational destination for beverage craft. The mobile app should make the Academy discoverable without making it mandatory for ordering.

### 8.1 Academy features

- Browse beverage categories and learning modules.
- Essential techniques and equipment guides.
- Step-by-step tutorials.
- Flavor and ingredient education.
- Pairing suggestions.
- Troubleshooting and practice exercises.
- Recipe-specific learning pages.
- Saved lessons and learning progress.

### 8.2 Recipe-to-Academy connection

Every eligible menu product can link to an Academy page explaining:
- Beverage background and inspiration.
- Main ingredients and flavor structure.
- Technique used to prepare it.
- How to customize it.
- Suggested pairings.
- Relevant craft skills.

Educational content must distinguish established history from modern ZoeBrew interpretations. Do not invent origins or claim that a modern signature recipe is a historic drink.

### 8.3 Scope control

For the first release, Academy can be a curated content area with progress bookmarks. Do not build a complex learning-management system until customer interest is validated.

---

## 9. Rewards, promotions and customer retention

### 9.1 ZoeBrew Rewards

Core features:
- Join/leave program.
- Points balance.
- Earn rules.
- Reward catalogue.
- Redeem reward at checkout.
- Transaction history.
- Promotion eligibility.
- Expiration and program terms.

The server is authoritative for all point balances and redemptions.

### 9.2 Promotions

Support:
- New-customer offer.
- Seasonal offers.
- Category offers.
- Location-specific promotions.
- Time-window offers.
- Bundle offers.
- Birthday offer if the customer opts to provide the required information.
- Referral program as a later release.

Promotion rules must be validated server-side. The app should show the conditions before applying a discount.

### 9.3 Gift cards

A later release may support digital gift cards, balance lookup, purchase and redemption. Gift-card systems must use secure server-side balances and transaction records.

---

## 10. Notifications and communication

Notification types:
- Order confirmed.
- Preparation started (optional if reliable).
- Order ready.
- Pickup instructions or arrival reminder.
- Order canceled or delayed.
- Refund status.
- Reward earned.
- Reward available.
- Opted-in promotional message.

Requirements:
- Customers control marketing notifications separately from essential order updates.
- Notifications must not expose sensitive order/payment details on a locked screen.
- Push delivery is not guaranteed; all order status remains available in the app.
- Avoid duplicate notifications caused by repeated backend events.
- Use quiet hours for nonessential marketing notifications.

---

## 11. Technical architecture

### 11.1 Recommended platform strategy

Build a first-class native Android app and a native iOS app using the same backend contracts and business rules.

**Android:** Kotlin, Jetpack Compose, Material 3, Navigation 3, Clean Architecture with feature modules and MVVM, Hilt dependency injection, Coroutines/Flow, Kotlin Serialization, Ktor client, Room for local persistence, DataStore for preferences, Coil for images, and structured unit/UI testing.

**iOS:** Swift and SwiftUI with equivalent feature boundaries and shared API contracts. A shared Kotlin Multiplatform domain/data layer can be evaluated if it reduces duplicated business logic without compromising native payment, navigation, accessibility or platform integrations. Do not force shared UI purely for code reuse.

Use dependency versions from a version catalog and select stable compatible releases at implementation kickoff. Do not hard-code this specification to an unverified future library version.

### 11.2 Suggested Android modules

- `app` — application setup and root navigation.
- `core:designsystem` — ZoeBrew theme, components and tokens.
- `core:network` — API client, auth interceptors, serialization and error mapping.
- `core:database` — Room database and migrations.
- `core:datastore` — preferences and user settings.
- `core:model` — shared domain models.
- `core:analytics` — privacy-aware analytics abstraction.
- `core:payments` — payment-provider integration boundary.
- `core:location` — location permission and discovery.
- `core:notifications` — push notification handling.
- `feature:onboarding`
- `feature:home`
- `feature:locations`
- `feature:menu`
- `feature:productdetails`
- `feature:cart`
- `feature:checkout`
- `feature:orders`
- `feature:rewards`
- `feature:academy`
- `feature:account`
- `feature:support`

Use domain use cases for business operations. UI ViewModels expose immutable UI state via `StateFlow`; composables render state and emit user actions. Avoid business logic in composables and avoid blocking database/network operations on the main thread.

### 11.3 Backend services

The mobile app should communicate with a secure backend. Suggested logical services (they may initially be deployed as a modular monolith):

1. Identity and customer profile.
2. Location and service capability.
3. Menu/catalogue and pricing.
4. Cart and order validation.
5. Order management and status events.
6. Payment orchestration.
7. Rewards and promotions.
8. Recipe and production ticket service.
9. Notifications.
10. Content/Academy.
11. Support and customer service.
12. Audit and operational reporting.

The backend is authoritative for product availability, prices, tax, discounts, loyalty balances, payment status and order state.

### 11.4 Kiosk and drive-through integration

The mobile app must not connect directly to the kiosk's machinery. The order platform sends production tickets to the local kiosk edge controller through a secured integration layer.

The flow is:

`Mobile App / Kiosk UI / POS → API Gateway → Order Service → Payment Service → Production Orchestrator → Location Edge Controller → Beverage Equipment`

Status events flow back through the backend to the app and the location's customer-facing displays.

### 11.5 Café POS integration

For staffed café locations, integrate with the selected POS through a defined adapter. The integration must support menu availability, order injection, payment status where supported, fulfillment status, refunds/voids where authorized and reconciliation. Do not assume that every POS supports every workflow; verify the selected provider's APIs and commercial terms.

### 11.6 Realtime updates

Use push notifications plus an in-app realtime channel (WebSocket or server-sent events) where supported. The client must recover by fetching the latest order state when reconnecting.

All events require unique IDs, timestamps and order/version references. Duplicate or out-of-order events must not regress the displayed order state.

---

## 12. Core domain model

### 12.1 Location

Fields:
- `locationId`
- `displayName`
- `address`
- `coordinates` (only as needed for map/directions)
- `timezone`
- `businessHours`
- `holidayHours`
- `serviceModes[]`
- `serviceStatus`
- `capabilities[]`
- `menuVersion`
- `pickupInstructions`
- `contactDetails`
- `accessibilityDetails`

### 12.2 Service capability

Examples:
- Walk-up ordering enabled.
- Drive-through ordering enabled.
- Café counter pickup enabled.
- Dine-in enabled.
- Table delivery enabled.
- QR pickup enabled.
- Secure locker pickup enabled.
- Supports hot coffee.
- Supports boba.
- Supports blended smoothies.
- Supports mocktails.

The capability record should identify the service mode and the relevant equipment or process. Never rely only on a generic `isOpen` boolean.

### 12.3 Product

Fields:
- `productId`
- `categoryId`
- `name`
- `description`
- `imageAssets[]`
- `recipeId`
- `recipeVersion`
- `modifierGroups[]`
- `nutritionProfileId`
- `allergenProfileId`
- `priceRules`
- `availabilityRules`
- `serviceModeRules`
- `equipmentRequirements[]`
- `status`

### 12.4 Cart

Fields:
- `cartId`
- `customerId` or guest session identifier
- `locationId`
- `serviceMode`
- `items[]`
- `currency`
- `subtotal`
- `discounts[]`
- `taxes[]`
- `total`
- `pricingVersion`
- `updatedAt`

### 12.5 Cart item

Fields:
- `cartItemId`
- `productId`
- `quantity`
- `selectedSize`
- `selectedModifiers[]`
- `specialInstructions` (only controlled/supported text if allowed)
- `unitPrice`
- `lineTotal`
- `recipeReference`
- `allergenSummary`

### 12.6 Order

Fields:
- `orderId`
- `displayOrderNumber`
- `customerId` or guest reference
- `locationId`
- `serviceMode`
- `fulfillmentMethod`
- `items[]`
- `paymentReference`
- `paymentStatus`
- `orderStatus`
- `productionStatus`
- `pickupCodeReference`
- `pickupInstructions`
- `estimatedReadyAt`
- `createdAt`
- `updatedAt`
- `cancellationPolicy`

### 12.7 Recipe and production ticket

Recipe fields:
- `recipeId`
- `recipeVersion`
- `ingredients[]`
- `quantities` with units and conversion metadata
- `preparationSteps[]`
- `equipmentRequirements[]`
- `temperatureParameters`
- `holdTimeRules`
- `cleaningRequirements`
- `allergenProfile`
- `yield`

Production ticket fields:
- `ticketId`
- `orderId`
- `orderItemId`
- `locationId`
- `recipeId`
- `recipeVersion`
- `stationId`
- `status`
- `priority`
- `createdAt`
- `startedAt`
- `completedAt`
- `qualityCheckResult`

### 12.8 Customer

Fields:
- `customerId`
- `identityProviderReference`
- `displayName`
- `email` (verified status)
- `phone` (verified status, if collected)
- `communicationPreferences`
- `savedPreferences`
- `loyaltyAccountReference`
- `createdAt`
- `privacySettings`

Do not store payment card numbers or security codes in the customer profile.

---

## 13. Order lifecycle and state machine

### 13.1 Order states

Suggested canonical states:
- `DRAFT`
- `VALIDATING`
- `AWAITING_PAYMENT`
- `PAYMENT_AUTHORIZED`
- `CONFIRMED`
- `QUEUED`
- `IN_PREPARATION`
- `QUALITY_CHECK`
- `READY_FOR_PICKUP`
- `READY_FOR_ARRIVAL` (drive-through order-ahead where used)
- `ARRIVAL_CONFIRMED`
- `AT_PICKUP_POINT`
- `COMPLETED`
- `CANCEL_REQUESTED`
- `CANCELED`
- `PAYMENT_FAILED`
- `REFUND_PENDING`
- `REFUNDED`
- `EXCEPTION`

Not every format uses every state. The backend defines valid transitions for each service mode.

### 13.2 State rules

- A draft is not an order and cannot be prepared.
- Payment must be authorized or otherwise accepted under the chosen payment flow before paid production begins.
- Only the backend can confirm an order.
- Production tasks may run in parallel.
- An order is not ready until all required items are complete and pass required checks.
- A drive-through order may be held at `READY_FOR_ARRIVAL` until the customer reaches the designated arrival point.
- A café dine-in order may move to `READY_FOR_TABLE` or equivalent if table delivery is enabled.
- Completed orders cannot be silently reopened. Corrections require an explicit support or refund workflow.
- Every transition is audited with timestamp and actor/source.

### 13.3 Duplicate prevention

Every checkout request uses an idempotency key. Repeated button taps, timeouts or network retries must not create duplicate orders or duplicate charges. The backend returns the original result for a repeated idempotency key.

---

## 14. API surface (logical contract)

Exact routes and payload schemas are finalized with the backend team. The mobile app needs equivalent capabilities to these examples:

### Identity
- `POST /auth/session`
- `POST /auth/refresh`
- `POST /auth/logout`
- `GET /me`
- `PATCH /me/preferences`

### Locations
- `GET /locations?near=...&serviceMode=...`
- `GET /locations/{locationId}`
- `GET /locations/{locationId}/capabilities`
- `GET /locations/{locationId}/status`

### Menu
- `GET /locations/{locationId}/menu`
- `GET /products/{productId}`
- `GET /products/{productId}/availability?locationId=...`
- `GET /products/{productId}/modifiers?locationId=...`

### Cart and order
- `POST /carts`
- `PUT /carts/{cartId}`
- `POST /carts/{cartId}/validate`
- `POST /orders` (idempotent)
- `GET /orders/{orderId}`
- `GET /orders?cursor=...`
- `POST /orders/{orderId}/cancel-request`
- `POST /orders/{orderId}/arrival` (drive-through, token-protected)
- `POST /orders/{orderId}/pickup-confirmation` (where required)

### Payments
- `POST /payments/intent`
- `POST /payments/confirm`
- `GET /payments/{paymentReference}`
- `POST /payments/{paymentReference}/refund-request` (authorized workflows only)

### Rewards
- `GET /rewards/account`
- `GET /rewards/catalogue`
- `GET /rewards/transactions`
- `POST /rewards/redemptions/quote`

### Content and Academy
- `GET /academy/categories`
- `GET /academy/lessons`
- `GET /academy/lessons/{lessonId}`
- `POST /academy/progress`

### Support
- `POST /support/cases`
- `GET /support/cases/{caseId}`

All APIs require authentication/authorization appropriate to the operation, transport encryption, server-side validation, structured error responses and request correlation IDs. Payment-provider webhooks are validated server-side and are never trusted from the mobile client.

---

## 15. Payments and security requirements

### 15.1 Payment architecture

Use a reputable payment service provider and its supported mobile SDK or hosted payment components. The backend creates and verifies payment intents. The app receives only the data needed to complete the provider's secure payment flow.

Requirements:
- Never store raw card number, CVV or magnetic-stripe data.
- Do not log payment secrets or full payment credentials.
- Use provider tokens/references for saved payment methods.
- Validate payment events through signed webhooks.
- Support payment authorization/capture or the provider's appropriate flow.
- Handle declined, pending, canceled, timed-out and refunded transactions.
- Reconcile order and payment state server-side.
- Complete a PCI scope assessment with the selected payment provider/acquirer and qualified payment/security partners. App design alone does not establish compliance.

### 15.2 Account security

- Use a trusted identity provider or secure authentication implementation.
- Support secure token storage using platform-protected storage.
- Rotate and revoke refresh tokens.
- Rate-limit login, verification, pickup-code and account recovery endpoints.
- Protect guest order lookup with sufficiently unguessable codes and additional verification where appropriate.
- Use least-privilege access for all backend services.

### 15.3 Data protection

- TLS for all network traffic.
- Encrypt sensitive server-side data at rest.
- Minimize data collection.
- Apply retention policies to order, location and customer records.
- Provide account deletion and data-request workflows where required.
- Avoid sending personal or payment data to analytics platforms.
- Use privacy-safe analytics identifiers.
- Do not collect precise location unless needed for a customer-requested feature and permission is granted.

### 15.4 QR and pickup security

- QR payloads should contain opaque, short-lived references, not customer data or payment credentials.
- Rotate pickup tokens where practical.
- Prevent replay and brute-force attempts.
- Rate-limit PIN attempts.
- Require the kiosk/backend to confirm the order is eligible for pickup before opening a locker or releasing an order.
- Do not let the app itself issue an unlock command directly to physical equipment.

---

## 16. Offline, latency and resilience

The customer app should degrade gracefully when connectivity is poor.

### App behavior
- Cache public menu content and product images for browsing, clearly marking cached data as potentially stale.
- Revalidate price, stock, modifiers and location status before checkout.
- Persist an in-progress cart locally for recovery.
- Never treat a locally saved cart as a confirmed order.
- Retry safe GET requests with backoff.
- Use idempotency for checkout and other retryable mutations.
- Show clear network and service errors with a retry path.
- Recover order status by fetching the current backend state after reconnecting.

### Kiosk behavior

The kiosk edge platform may support a limited offline operating mode, but it is separate from mobile-app offline behavior. It must use synchronized, approved recipes and menu data, local safety checks and the payment provider's permitted offline payment arrangements. If a safe or financially valid transaction cannot be guaranteed, suspend new orders rather than accepting orders that cannot be fulfilled.

---

## 17. Analytics and product measurement

Measure the customer experience without collecting unnecessary personal data.

### Acquisition and activation
- App installs.
- Onboarding completion.
- First location selection.
- First menu view.
- First completed order.

### Ordering funnel
- Product view to add-to-cart rate.
- Customization abandonment.
- Cart abandonment.
- Checkout conversion.
- Payment failure rate.
- Duplicate-order prevention events.

### Fulfillment
- Order confirmation time.
- Preparation duration.
- Ready-to-pickup duration.
- Customer arrival-to-handoff time where captured.
- Order accuracy/support cases.
- Cancellations and refunds.

### Retention
- Repeat order rate.
- Reorder usage.
- Favorite usage.
- Rewards participation.
- 30/60/90-day retention.

### Menu performance
- Sales by category and product.
- Modifier selection frequency.
- Contribution margin (from finance/operations systems).
- Sold-out events.
- Waste and remake rates (from operations systems).

Analytics events must not include raw payment credentials, sensitive health details or unnecessary precise location.

---

## 18. Accessibility and localization

The app must be usable by a broad customer base.

Requirements:
- Screen-reader labels and logical focus order.
- Dynamic text sizing.
- Sufficient color contrast.
- Do not communicate order state through color alone.
- Touch targets appropriate for mobile use.
- Clear language and short instructions.
- Reduced-motion support.
- Accessible maps and a text-based location alternative.
- Captions/transcripts for Academy video content.
- Language-ready architecture from the beginning.
- Currency and tax display based on location rules.
- Time display based on the selected location's timezone.

---

## 19. Design system and visual direction

The app should express ZoeBrew's balance of beauty and craftsmanship.

### Brand character
- Premium, welcoming and contemporary.
- Botanical and coastal influence.
- Colorful but not childish.
- Unisex and inclusive.
- Clear, efficient ordering.

### Suggested palette
- Deep botanical green as a primary brand color.
- Warm ivory / cream for surfaces.
- Copper / muted rose-gold as an accent.
- Sage, coral, lavender and citrus as supporting category colors.
- High-contrast text colors for accessibility.

### UI principles
- Product photography is important, but never at the expense of speed.
- Use large, clear product cards and readable customization screens.
- Keep checkout focused and short.
- Keep the selected location and service mode visible.
- Show price changes immediately when modifiers are selected.
- Use loading, empty, sold-out, delayed and error states consistently.
- Avoid placing promotional content above critical order-status information.

### Brand assets
Use the approved ZoeBrew wordmark, flower/cup emblem and favicon. Maintain clear-space, minimum-size and contrast rules. Do not stretch or recolor logo assets arbitrarily.

---

## 20. Customer support and exception journeys

The app must provide clear support for:
- Payment succeeded but order confirmation is delayed.
- Order appears twice.
- Order is late.
- One item is missing.
- Wrong customization.
- Customer selected the wrong location.
- Customer chose the wrong service mode.
- Pickup code does not work.
- Customer cannot find the drive-through entrance.
- Café table QR is invalid or expired.
- Item becomes unavailable after cart creation.
- Kiosk is closed or a service station becomes unavailable.

Support functions:
- Help center and FAQs.
- Contextual help from an order.
- Case creation with order reference.
- Receipt access.
- Refund status view.
- Phone/chat contact options where ZoeBrew provides them.

The app must not promise automatic refunds before the backend/payment provider confirms the result.

---

## 21. Testing and quality assurance

### 21.1 Unit tests

Test:
- Cart calculations and price changes.
- Modifier constraints.
- Location/service-mode eligibility.
- Product availability rendering.
- Order-state mapping.
- Reorder revalidation.
- Rewards display and redemption quoting.
- Nutrition/allergen display rules.
- Timezone and opening-hours behavior.
- Error and retry handling.

### 21.2 API contract tests

Test valid and invalid payloads, authorization, version changes, duplicate requests, idempotency, unavailable products, price changes, payment status and event ordering.

### 21.3 UI tests

Test key user flows on different screen sizes and accessibility settings:
- Guest browse.
- Sign-up/sign-in.
- Select walk-up kiosk and place an order.
- Select drive-through and complete arrival.
- Select café counter pickup.
- Scan a valid café table QR.
- Customize each product family.
- Add multiple items.
- Apply a reward.
- Handle payment failure.
- Handle a sold-out item.
- Follow active order status.
- Reorder a prior purchase.
- Complete account deletion request.

### 21.4 End-to-end location tests

Test the mobile app together with the actual backend, kiosk UI, POS adapter, payment provider sandbox and representative production equipment. Simulate network outages, equipment downtime, low inventory, sensor failures and delayed orders.

### 21.5 Security tests

Include authorization testing, token leakage checks, QR replay tests, rate-limit testing, payment-flow review, dependency scanning, secure storage review and backend penetration testing by qualified personnel before launch.

---

## 22. Release plan

### MVP — Unified Ordering

- Android and iOS apps.
- Guest and registered browsing.
- Location discovery.
- Service-mode selection.
- Dynamic menu and product pages.
- Product customization.
- Cart and checkout.
- Secure payment-provider integration.
- Order history.
- Order status and pickup instructions.
- Push notifications.
- Basic profile and support.

Support at least one pilot location for each service format as the business becomes operational. The backend must support all three formats from the start, even if the first physical pilot opens with only one.

### Release 1.1 — Retention

- Rewards.
- Favorites.
- One-tap reorder.
- Promotions.
- Digital receipts.
- Improved menu personalization.

### Release 1.2 — Café experience

- Table QR ordering.
- Dine-in/counter-pickup choice.
- Café-specific menu and hours.
- POS integration and staff exception handling.

### Release 1.3 — Advanced ZoeBrew experience

- Gift cards.
- Academy progress.
- Subscription or beverage pass experiments.
- Personalized recommendations with clear controls.
- Multi-location offers.

### Later releases

- Family/group ordering.
- Scheduled orders where operations support them.
- Referral program.
- Catering/large orders.
- Enhanced accessibility and additional languages.

---

## 23. MVP acceptance criteria

The first production release is not complete until the following are true:

1. A customer can browse without creating an account.
2. A customer can select a location and one of its supported service modes.
3. The app displays the correct location-specific menu and price.
4. A customer can customize a product using valid modifier rules.
5. The backend rejects incompatible or unavailable selections.
6. A customer can pay through the selected secure payment provider.
7. Repeated checkout attempts cannot create duplicate orders or charges.
8. The app displays an order only after server confirmation.
9. The app shows an accurate order status retrieved from the backend.
10. A walk-up customer can retrieve a pickup code/QR and see pickup instructions.
11. A drive-through customer can identify the order at the correct location and receive arrival/pickup instructions.
12. A café customer can choose an enabled fulfillment method.
13. The customer can view receipts and order history.
14. The app recovers order state after temporary connectivity loss.
15. Sold-out products and disabled service modes cannot be checked out.
16. Accessibility and privacy requirements are tested.
17. Support can locate an order using the order reference without exposing another customer's information.
18. The app does not send direct equipment-control commands.

---

## 24. Decisions required before implementation

These items need business or vendor decisions; the architecture should remain configurable until they are made.

### Business decisions
- Launch country and initial market.
- First pilot location and format.
- Whether café table delivery is included at launch.
- Guest checkout policy.
- Loyalty earn/redeem rules.
- Cancellation and refund policy.
- Tip policy, if any.
- Order scheduling and arrival window rules.
- Languages and currencies.

### Vendor decisions
- Payment provider.
- POS provider for staffed cafés.
- Kiosk hardware and operating system.
- Drive-through arrival/pickup hardware.
- QR/scanner and locker provider.
- Push-notification provider.
- Maps/location provider.
- Analytics and crash reporting providers.

### Operational decisions
- Actual launch menu at each location.
- Final recipes and version numbers.
- Ingredient supplier and allergen data.
- Final nutrition values and caffeine measurements.
- Equipment capability mapping.
- Production time estimates.
- Hold times and pickup deadlines.
- Restocking and cleaning schedules.

---

## 25. Recommended implementation principles

1. **One platform, three service experiences.** Do not create separate mobile apps for walk-up, drive-through and café.
2. **Backend authority.** Prices, availability, orders, payments, rewards and recipe versions are validated by the backend.
3. **Configurable locations.** Each location declares its supported service modes, products, equipment and pickup behavior.
4. **Separate product from recipe.** A menu product is customer-facing; a versioned recipe is production-facing.
5. **No direct app-to-machine control.** The app submits orders. The secure location platform orchestrates machinery.
6. **Design for failure.** Connectivity loss, equipment faults and inventory shortages are normal scenarios to handle explicitly.
7. **Privacy by default.** Collect only the customer data required to deliver the requested experience.
8. **Prove the pilot.** Validate speed, accuracy, product quality, customer satisfaction and location economics before scaling.
9. **Keep the interface simple.** The platform can be sophisticated; the customer's ordering journey should not be.
10. **Build for expansion.** New locations, categories, recipe versions and service formats should be added through configuration wherever possible.

---

# Final Product Definition

## ZoeBrew Mobile App

**One app. Every ZoeBrew experience.**

Customers can order ahead for a walk-up kiosk, stay in their car at a drive-through, or enjoy a café experience with counter pickup or table ordering where supported.

The app connects customers to the full ZoeBrew menu, secure payments, live order status, pickup, rewards and beverage education.

Behind the scenes, one shared platform coordinates locations, pricing, recipes, kiosk production, café POS integration and customer relationships.

**ZoeBrew — Brewing Life.**

*Beautifully crafted beverages. Intelligently connected experiences.*
