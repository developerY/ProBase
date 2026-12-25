package com.zoewave.probase.zoebrew.data.catalog

import com.zoewave.probase.zoebrew.model.AcademyLesson
import com.zoewave.probase.zoebrew.model.AllergenFlag
import com.zoewave.probase.zoebrew.model.CartItem
import com.zoewave.probase.zoebrew.model.Coordinates
import com.zoewave.probase.zoebrew.model.DietaryLabel
import com.zoewave.probase.zoebrew.model.EquipmentCapability
import com.zoewave.probase.zoebrew.model.LocationOperationalStatus
import com.zoewave.probase.zoebrew.model.MenuCategoryId
import com.zoewave.probase.zoebrew.model.ModifierGroup
import com.zoewave.probase.zoebrew.model.ModifierGroupStyle
import com.zoewave.probase.zoebrew.model.ModifierOption
import com.zoewave.probase.zoebrew.model.Order
import com.zoewave.probase.zoebrew.model.OrderStatus
import com.zoewave.probase.zoebrew.model.PaymentMethodOption
import com.zoewave.probase.zoebrew.model.PointsTransaction
import com.zoewave.probase.zoebrew.model.Product
import com.zoewave.probase.zoebrew.model.RewardCatalogueItem
import com.zoewave.probase.zoebrew.model.RewardOffer
import com.zoewave.probase.zoebrew.model.ServiceCapability
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.model.ZoeBrewCatalogBundle
import com.zoewave.probase.zoebrew.model.ZoeBrewLocation

object ZoeBrewSeedCatalog {
    /** Raise when the bundled catalog changes, so phones still using it pick up the new one. */
    const val REVISION = 2

    private const val SAN_FRANCISCO_TAX_RATE = 0.094118


    const val ONBOARDING_HERO_IMAGE_URL =
        "https://images.unsplash.com/photo-1554118811-1e0d58224f24?auto=format&fit=crop&w=1000&q=80"
    const val ONBOARDING_HERO_BLURHASH = "LKO2?U%2Tw=w]~RBVZRi};RPxuwH"

    val paymentMethods: List<PaymentMethodOption> = listOf(
        PaymentMethodOption(
            tokenId = "tok_gpay_visa_4242",
            displayName = "Google Pay · Visa •••• 4242",
            subtitle = "Tokenized secure payment",
            isGooglePay = true
        ),
        PaymentMethodOption(
            tokenId = "tok_gpay_amex_1008",
            displayName = "Google Pay · Amex •••• 1008",
            subtitle = "Tokenized secure payment",
            isGooglePay = true
        ),
        PaymentMethodOption(
            tokenId = "tok_card_mc_8814",
            displayName = "Mastercard •••• 8814",
            subtitle = "Provider vault token · Personal",
            isGooglePay = false
        )
    )

    private fun standardSizeGroup(): ModifierGroup = ModifierGroup(
        groupId = "size",
        title = "Size",
        isRequired = true,
        minSelections = 1,
        maxSelections = 1,
        style = ModifierGroupStyle.CARD_GRID,
        options = listOf(
            ModifierOption(
                optionId = "size_12",
                label = "12 oz",
                subtitle = "-$0.50",
                priceDeltaCents = -50L,
                calorieDelta = -35,
                caffeineDeltaMg = -15
            ),
            ModifierOption(
                optionId = "size_16",
                label = "16 oz",
                subtitle = "Standard",
                priceDeltaCents = 0L,
                isDefault = true
            ),
            ModifierOption(
                optionId = "size_20",
                label = "20 oz",
                subtitle = "+$0.75",
                priceDeltaCents = 75L,
                calorieDelta = 45,
                caffeineDeltaMg = 25
            )
        )
    )

    private fun hotOrIcedGroup(defaultIced: Boolean = true): ModifierGroup = ModifierGroup(
        groupId = "format",
        title = "Preparation Format",
        isRequired = true,
        minSelections = 1,
        maxSelections = 1,
        style = ModifierGroupStyle.SEGMENTED_TWO,
        options = listOf(
            ModifierOption(
                optionId = "fmt_iced",
                label = "Iced",
                isDefault = defaultIced
            ),
            ModifierOption(
                optionId = "fmt_hot",
                label = "Hot",
                isDefault = !defaultIced
            )
        )
    )

    private fun milkGroup(defaultOat: Boolean = true): ModifierGroup = ModifierGroup(
        groupId = "milk",
        title = "Milk or Alternative",
        isRequired = true,
        minSelections = 1,
        maxSelections = 1,
        style = ModifierGroupStyle.CARD_GRID,
        options = listOf(
            ModifierOption(
                optionId = "milk_oat",
                label = "Oat Milk",
                subtitle = "Included",
                removesDairy = true,
                isDefault = defaultOat
            ),
            ModifierOption(
                optionId = "milk_almond",
                label = "Almond",
                subtitle = "Included",
                calorieDelta = -30,
                contributedAllergens = listOf(AllergenFlag.TREE_NUTS),
                removesDairy = true
            ),
            ModifierOption(
                optionId = "milk_whole",
                label = "Whole",
                subtitle = "Dairy",
                calorieDelta = 25,
                contributedAllergens = listOf(AllergenFlag.MILK),
                isDefault = !defaultOat
            )
        )
    )

    private fun sweetnessGroup(defaultOptionId: String = "sweet_50"): ModifierGroup = ModifierGroup(
        groupId = "sweetness",
        title = "Sweetness Level",
        isRequired = false,
        minSelections = 0,
        maxSelections = 1,
        style = ModifierGroupStyle.PILL_ROW,
        options = listOf(
            ModifierOption("sweet_0", "0%", calorieDelta = -35, isDefault = defaultOptionId == "sweet_0"),
            ModifierOption("sweet_50", "50%", calorieDelta = 0, isDefault = defaultOptionId == "sweet_50"),
            ModifierOption("sweet_75", "75%", calorieDelta = 20, isDefault = defaultOptionId == "sweet_75"),
            ModifierOption("sweet_100", "100%", calorieDelta = 40, isDefault = defaultOptionId == "sweet_100")
        )
    )

    private fun craftToppingsGroup(): ModifierGroup = ModifierGroup(
        groupId = "toppings",
        title = "Toppings & Add-Ins",
        isRequired = false,
        minSelections = 0,
        maxSelections = 3,
        style = ModifierGroupStyle.ADDON_LIST,
        options = listOf(
            ModifierOption(
                optionId = "top_pearls",
                label = "Brown Sugar Tapioca Pearls",
                priceDeltaCents = 95L,
                calorieDelta = 110
            ),
            ModifierOption(
                optionId = "top_cold_foam",
                label = "Vanilla Bean Cold Foam",
                priceDeltaCents = 85L,
                calorieDelta = 65,
                contributedAllergens = listOf(AllergenFlag.MILK)
            ),
            ModifierOption(
                optionId = "top_espresso_shot",
                label = "Extra Botanical Espresso Shot",
                priceDeltaCents = 110L,
                calorieDelta = 5,
                caffeineDeltaMg = 75
            )
        )
    )

    private fun sparklingIceGroup(): ModifierGroup = ModifierGroup(
        groupId = "ice",
        title = "Ice & Garnish",
        isRequired = true,
        minSelections = 1,
        maxSelections = 1,
        style = ModifierGroupStyle.CARD_GRID,
        options = listOf(
            ModifierOption("ice_standard", "Standard Ice", subtitle = "Crisp Chill", isDefault = true),
            ModifierOption("ice_light", "Light Ice", subtitle = "More Pour"),
            ModifierOption("ice_citrus_herb", "Botanical Herb Garnish", subtitle = "+$0.35", priceDeltaCents = 35L)
        )
    )

    private fun pastryWarmingGroup(): ModifierGroup = ModifierGroup(
        groupId = "warming",
        title = "Bakery Preparation",
        isRequired = true,
        minSelections = 1,
        maxSelections = 1,
        style = ModifierGroupStyle.SEGMENTED_TWO,
        options = listOf(
            ModifierOption("warm_oven", "Warmed to Order", isDefault = true),
            ModifierOption("warm_room", "Room Temperature")
        )
    )

    fun buildDefaultBundle(): ZoeBrewCatalogBundle {
        val allCapabilitiesActive = EquipmentCapability.entries.map {
            ServiceCapability(capability = it, isActive = true)
        }

        val ferryCapabilities = EquipmentCapability.entries.map { cap ->
            if (cap == EquipmentCapability.BLENDED_SMOOTHIE) {
                ServiceCapability(
                    capability = cap,
                    isActive = false,
                    statusNote = "Blended smoothies temporarily paused for calibration."
                )
            } else {
                ServiceCapability(capability = cap, isActive = true)
            }
        }

        val locations = listOf(
            ZoeBrewLocation(
                locationId = "loc_marina_dt",
                taxRate = SAN_FRANCISCO_TAX_RATE,
                displayName = "Marina District Kiosk",
                shortSelectorName = "Marina Drive-Through",
                addressLine = "1420 Lombard St",
                distanceLabel = "0.6 mi away",
                coordinates = Coordinates(37.8012, -122.4252),
                hoursLabel = "Open 24/7",
                statusOverline = "OPEN 24/7",
                operationalStatus = LocationOperationalStatus.OPEN_24_7,
                estimatedPrepMinutes = 4,
                estimatedWindowLabel = "Est. ready in 4–6 min",
                primaryFormat = ServiceMode.DRIVE_THROUGH,
                supportedServiceModes = listOf(ServiceMode.DRIVE_THROUGH),
                capabilities = allCapabilitiesActive,
                fulfillmentBadgeSecondary = "QR Arrival & Window Pickup",
                activeMenuSummary = "Full beverage menu active: Espresso, Matcha, Boba, Smoothies, Kombucha, Mocktails.",
                stationInterruptionNotice = null,
                pickupPointByMode = mapOf(ServiceMode.DRIVE_THROUGH to "Pickup Window 1"),
                arrivalTokens = listOf("ZB-ARRIVE-MARINA"),
                pickupInstructionsByMode = mapOf(
                    ServiceMode.DRIVE_THROUGH to "Scan your QR or order code at the arrival point, then pull forward to Pickup Window 1."
                )
            ),
            ZoeBrewLocation(
                locationId = "loc_ferry_walkup",
                taxRate = SAN_FRANCISCO_TAX_RATE,
                displayName = "Ferry Terminal Walk-Up",
                shortSelectorName = "Ferry Walk-Up",
                addressLine = "Embarcadero Concourse B",
                distanceLabel = "1.8 mi away",
                coordinates = Coordinates(37.7955, -122.3937),
                hoursLabel = "Open until 10:00 PM",
                statusOverline = "OPEN UNTIL 10:00 PM",
                operationalStatus = LocationOperationalStatus.STATION_PARTIAL_OUTAGE,
                estimatedPrepMinutes = 3,
                estimatedWindowLabel = "Est. ready in 3–4 min",
                primaryFormat = ServiceMode.WALK_UP_KIOSK,
                supportedServiceModes = listOf(ServiceMode.WALK_UP_KIOSK),
                capabilities = ferryCapabilities,
                fulfillmentBadgeSecondary = "Secure Locker Pickup",
                activeMenuSummary = "Espresso, Matcha, Boba, Kombucha, Botanical & Mocktail taps active.",
                stationInterruptionNotice = "Blended smoothies temporarily paused for calibration.",
                pickupPointByMode = mapOf(ServiceMode.WALK_UP_KIOSK to "Secure Locker Bay 2"),
                pickupInstructionsByMode = mapOf(
                    ServiceMode.WALK_UP_KIOSK to "Scan your rotating QR or enter your 4-digit pickup code at Concourse B Locker Bay."
                )
            ),
            ZoeBrewLocation(
                locationId = "loc_hayes_cafe",
                taxRate = SAN_FRANCISCO_TAX_RATE,
                displayName = "Hayes Valley Beverage House",
                shortSelectorName = "Hayes Valley Café",
                addressLine = "418 Octavia St",
                distanceLabel = "2.1 mi away",
                coordinates = Coordinates(37.7764, -122.4242),
                hoursLabel = "Open · 7:00 AM – 9:00 PM",
                statusOverline = "OPEN · SEATING & PATIO",
                operationalStatus = LocationOperationalStatus.OPEN,
                estimatedPrepMinutes = 6,
                estimatedWindowLabel = "Est. ready in 5–7 min",
                primaryFormat = ServiceMode.CAFE_COUNTER_PICKUP,
                supportedServiceModes = listOf(
                    ServiceMode.CAFE_COUNTER_PICKUP,
                    ServiceMode.CAFE_DINE_IN,
                    ServiceMode.CAFE_TABLE_DELIVERY
                ),
                capabilities = allCapabilitiesActive,
                fulfillmentBadgeSecondary = "Dine-In & Table QR",
                activeMenuSummary = "Full flagship menu including warm artisan pastries, seasonal flights & patio service.",
                stationInterruptionNotice = null,
                pickupPointByMode = mapOf(
                    ServiceMode.CAFE_COUNTER_PICKUP to "Copper Hand-Off Counter",
                    ServiceMode.CAFE_DINE_IN to "Dine-In Ceramic Bar"
                ),
                pickupInstructionsByMode = mapOf(
                    ServiceMode.CAFE_COUNTER_PICKUP to "Collect at the Copper Hand-Off Counter near the garden patio.",
                    ServiceMode.CAFE_DINE_IN to "Prepared in ceramic & glassware; collect at the Dine-In Bar when alerted.",
                    ServiceMode.CAFE_TABLE_DELIVERY to "Our barista host will deliver your tray directly to your scanned table."
                ),
                validTableTokens = listOf("ZB-TABLE-04", "ZB-TABLE-08", "ZB-TABLE-12")
            )
        )

        val products = listOf(
            Product(
                productId = "prod_golden_hour_latte",
                categoryId = MenuCategoryId.COFFEE,
                name = "Golden Hour Vanilla Oat Latte",
                shortDescription = "Double espresso, Madagascar vanilla, silky oat milk.",
                longDescription = "Single-origin washed Ethiopian double espresso layered with house-steeped Madagascar vanilla bean syrup and micro-textured oat milk.",
                detailCategoryOverline = "CREATIVE COFFEE",
                badgeAttribute = "Hot / Iced",
                basePriceCents = 595L,
                imageUrl = "https://images.unsplash.com/photo-1461023058943-07fcbe16d735?auto=format&fit=crop&w=700&q=80",
                blurHash = "LJG8;e~q9F-;00M{xut74nRjM{WB",
                artworkPaletteKey = "coffee_amber",
                recipeId = "rcp_coffee_001",
                baseCalories = 165,
                baseCaffeineMg = 150,
                baseDietaryLabels = listOf(DietaryLabel.DAIRY_FREE, DietaryLabel.VEGAN, DietaryLabel.NON_ALCOHOLIC_100),
                requiredEquipment = listOf(EquipmentCapability.ESPRESSO_BAR),
                modifierGroups = listOf(
                    standardSizeGroup(),
                    hotOrIcedGroup(defaultIced = true),
                    milkGroup(defaultOat = true),
                    sweetnessGroup("sweet_50"),
                    craftToppingsGroup()
                ),
                academyLessonId = "acad_espresso_oat",
                isExploreCategoryHero = true
            ),
            Product(
                productId = "prod_ceremonial_matcha",
                categoryId = MenuCategoryId.MATCHA_GREEN_TEA,
                name = "Classic Ceremonial Matcha",
                shortDescription = "First-harvest Uji matcha whisked to order over chilled milk.",
                longDescription = "First-harvest Uji ceremonial matcha precision-whisked to order and poured over your choice of milk.",
                detailCategoryOverline = "MATCHA & SPECIALTY GREEN TEA",
                badgeAttribute = "~70 mg caffeine",
                basePriceCents = 625L,
                imageUrl = "https://images.unsplash.com/photo-1515823662972-da6a2e4d3002?auto=format&fit=crop&w=700&q=80",
                blurHash = "LKI#;b~q9F%M00RjayWB4nWBt7of",
                artworkPaletteKey = "matcha_emerald",
                recipeId = "rcp_matcha_001",
                baseCalories = 140,
                baseCaffeineMg = 70,
                baseDietaryLabels = listOf(DietaryLabel.DAIRY_FREE, DietaryLabel.VEGAN, DietaryLabel.NON_ALCOHOLIC_100),
                requiredEquipment = listOf(EquipmentCapability.MATCHA_WHISK),
                modifierGroups = listOf(
                    standardSizeGroup(),
                    hotOrIcedGroup(defaultIced = true),
                    milkGroup(defaultOat = true),
                    sweetnessGroup("sweet_50"),
                    craftToppingsGroup()
                ),
                academyLessonId = "acad_ceremonial_matcha",
                isExploreCategoryHero = true
            ),
            Product(
                productId = "prod_brown_sugar_boba",
                categoryId = MenuCategoryId.BOBA,
                name = "Brown Sugar Pearl Milk Tea",
                shortDescription = "Warm caramelized tapioca pearls, Assam black tea, cream.",
                longDescription = "Slow-braised Okinawa brown sugar tapioca pearls swirled with malty Assam estate black tea and velvety milk.",
                detailCategoryOverline = "BOBA TEA",
                badgeAttribute = "Contains Milk",
                basePriceCents = 650L,
                imageUrl = "https://images.unsplash.com/photo-1558857563-b371033873b8?auto=format&fit=crop&w=700&q=80",
                blurHash = "LJG8_5~q4n9F-;M{xut700RjM{WB",
                artworkPaletteKey = "boba_caramel",
                recipeId = "rcp_boba_001",
                baseCalories = 310,
                baseCaffeineMg = 55,
                baseAllergens = listOf(AllergenFlag.MILK),
                requiredEquipment = listOf(EquipmentCapability.BOBA_COOKER),
                modifierGroups = listOf(
                    standardSizeGroup(),
                    milkGroup(defaultOat = false),
                    sweetnessGroup("sweet_75"),
                    craftToppingsGroup()
                ),
                academyLessonId = "acad_tapioca_craft",
                isExploreCategoryHero = true
            ),
            Product(
                productId = "prod_raspberry_kombucha",
                categoryId = MenuCategoryId.KOMBUCHA,
                name = "Raspberry-Hibiscus Bloom",
                shortDescription = "Crisp small-batch fermented tea with tart berry and hibiscus.",
                longDescription = "Living small-batch sencha kombucha infused with Pacific Northwest red raspberries and ruby hibiscus petals.",
                detailCategoryOverline = "KOMBUCHA",
                badgeAttribute = "Iced Sparkling",
                basePriceCents = 575L,
                imageUrl = "https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?auto=format&fit=crop&w=700&q=80",
                blurHash = "LMI4.8~q9F-;4nM{xut700RjM{WB",
                artworkPaletteKey = "kombucha_ruby",
                recipeId = "rcp_kombucha_002",
                baseCalories = 65,
                baseCaffeineMg = 18,
                baseDietaryLabels = listOf(
                    DietaryLabel.DAIRY_FREE,
                    DietaryLabel.VEGAN,
                    DietaryLabel.GLUTEN_FREE,
                    DietaryLabel.NON_ALCOHOLIC_100
                ),
                requiredEquipment = listOf(EquipmentCapability.KOMBUCHA_TAP),
                modifierGroups = listOf(
                    standardSizeGroup(),
                    sparklingIceGroup(),
                    sweetnessGroup("sweet_0")
                ),
                academyLessonId = "acad_kombucha_ferment",
                isExploreCategoryHero = true
            ),
            Product(
                productId = "prod_persian_rose_sharbat",
                categoryId = MenuCategoryId.BOTANICAL_FLORAL,
                name = "Persian Rose-Cardamom Sharbat",
                shortDescription = "Damask rose distillate, crushed green cardamom, chilled citrus.",
                longDescription = "Inspired by classic Persian botanical sharbat: fragrant Damask rose water, freshly cracked green cardamom pods, and Meyer lemon over crushed ice.",
                detailCategoryOverline = "BOTANICAL & FLORAL",
                badgeAttribute = "Caffeine-Free",
                basePriceCents = 615L,
                imageUrl = "https://images.unsplash.com/photo-1544145945-f90425340c7e?auto=format&fit=crop&w=700&q=80",
                blurHash = "LLI5#9~q9F-;4nM{xut700RjM{WB",
                artworkPaletteKey = "botanical_rose",
                recipeId = "rcp_botanical_001",
                baseCalories = 95,
                baseCaffeineMg = 0,
                baseDietaryLabels = listOf(
                    DietaryLabel.DAIRY_FREE,
                    DietaryLabel.VEGAN,
                    DietaryLabel.CAFFEINE_FREE,
                    DietaryLabel.GLUTEN_FREE,
                    DietaryLabel.NON_ALCOHOLIC_100
                ),
                requiredEquipment = listOf(EquipmentCapability.BOTANICAL_INFUSION),
                modifierGroups = listOf(
                    standardSizeGroup(),
                    sparklingIceGroup(),
                    sweetnessGroup("sweet_50")
                ),
                academyLessonId = "acad_persian_sharbat",
                isExploreCategoryHero = true
            ),
            Product(
                productId = "prod_hibiscus_paloma_zero",
                categoryId = MenuCategoryId.MOCKTAILS,
                name = "Hibiscus Paloma Zero",
                shortDescription = "Ruby grapefruit, hibiscus infusion, lime, sparkling mineral fizz.",
                longDescription = "100% non-alcoholic botanical mocktail crafted with cold-pressed ruby red grapefruit, steeped hibiscus flower, key lime, and smoked sea-salt rim aroma.",
                detailCategoryOverline = "ZERO-PROOF MOCKTAIL",
                badgeAttribute = "100% Non-Alcoholic",
                basePriceCents = 675L,
                imageUrl = "https://images.unsplash.com/photo-1536935338788-846bb9981813?auto=format&fit=crop&w=700&q=80",
                blurHash = "LJH2.8~q4n-;00M{xut79FRjM{WB",
                artworkPaletteKey = "mocktail_citrus",
                recipeId = "rcp_mocktail_001",
                baseCalories = 85,
                baseCaffeineMg = 0,
                baseDietaryLabels = listOf(
                    DietaryLabel.DAIRY_FREE,
                    DietaryLabel.VEGAN,
                    DietaryLabel.CAFFEINE_FREE,
                    DietaryLabel.GLUTEN_FREE,
                    DietaryLabel.NON_ALCOHOLIC_100
                ),
                requiredEquipment = listOf(EquipmentCapability.ZERO_PROOF_MIXOLOGY, EquipmentCapability.SPARKLING_CARBONATOR),
                modifierGroups = listOf(
                    standardSizeGroup(),
                    sparklingIceGroup(),
                    sweetnessGroup("sweet_50")
                ),
                academyLessonId = "acad_zero_proof_balance",
                isExploreCategoryHero = true
            ),
            Product(
                productId = "prod_spring_blossom_matcha",
                categoryId = MenuCategoryId.SEASONAL_SIGNATURES,
                name = "Spring Blossom Strawberry Matcha",
                shortDescription = "Ceremonial matcha, strawberry purée, oat milk",
                longDescription = "Limited seasonal signature layering house-macerated coastal strawberry purée beneath whisked Uji ceremonial matcha and creamy oat milk.",
                detailCategoryOverline = "SEASONAL SIGNATURE CREATION",
                badgeAttribute = "Limited Edition",
                basePriceCents = 695L,
                imageUrl = "https://images.unsplash.com/photo-1563805042-7684c019e1cb?auto=format&fit=crop&w=900&q=80",
                blurHash = "LNI#.8~q9F-;4nM{xut700RjM{WB",
                artworkPaletteKey = "seasonal_blossom",
                recipeId = "rcp_seasonal_001",
                baseCalories = 185,
                baseCaffeineMg = 70,
                baseDietaryLabels = listOf(DietaryLabel.DAIRY_FREE, DietaryLabel.VEGAN, DietaryLabel.NON_ALCOHOLIC_100),
                requiredEquipment = listOf(EquipmentCapability.MATCHA_WHISK),
                modifierGroups = listOf(
                    standardSizeGroup(),
                    milkGroup(defaultOat = true),
                    sweetnessGroup("sweet_50"),
                    craftToppingsGroup()
                ),
                academyLessonId = "acad_ceremonial_matcha",
                isSeasonalFeatured = true
            ),
            Product(
                productId = "prod_mango_passion_smoothie",
                categoryId = MenuCategoryId.SMOOTHIES,
                name = "Mango-Pineapple Passion",
                shortDescription = "Alphonso mango, golden pineapple, passionfruit & coconut water.",
                longDescription = "Whole-fruit Alphonso mango, Maui gold pineapple, tart passionfruit nectar, and chilled young coconut water blended smooth.",
                detailCategoryOverline = "CRAFT SMOOTHIE",
                badgeAttribute = "Blended Fresh",
                basePriceCents = 685L,
                imageUrl = "https://images.unsplash.com/photo-1623065422902-30a2d299bbe4?auto=format&fit=crop&w=700&q=80",
                blurHash = "LPI#;b~q9F%M00RjayWB4nWBt7of",
                artworkPaletteKey = "smoothie_tropical",
                recipeId = "rcp_smoothie_001",
                baseCalories = 230,
                baseCaffeineMg = 0,
                baseDietaryLabels = listOf(
                    DietaryLabel.DAIRY_FREE,
                    DietaryLabel.VEGAN,
                    DietaryLabel.CAFFEINE_FREE,
                    DietaryLabel.GLUTEN_FREE,
                    DietaryLabel.NON_ALCOHOLIC_100
                ),
                requiredEquipment = listOf(EquipmentCapability.BLENDED_SMOOTHIE),
                modifierGroups = listOf(
                    standardSizeGroup(),
                    sweetnessGroup("sweet_0")
                ),
                academyLessonId = "acad_seasonal_pairing"
            ),
            Product(
                productId = "prod_meyer_lemon_mintade",
                categoryId = MenuCategoryId.LEMONADES_REFRESHERS,
                name = "Classic Meyer Lemon Mintade",
                shortDescription = "California Meyer lemon, garden spearmint, fine mineral sparkle.",
                longDescription = "Bright cold-pressed California Meyer lemon balanced with muddled garden spearmint leaves and crisp micro-carbonated mineral water.",
                detailCategoryOverline = "LEMONADES & SPARKLING REFRESHERS",
                badgeAttribute = "Caffeine-Free",
                basePriceCents = 545L,
                imageUrl = "https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?auto=format&fit=crop&w=700&q=80",
                blurHash = "LMI4.8~q9F-;4nM{xut700RjM{WB",
                artworkPaletteKey = "refresher_citrus",
                recipeId = "rcp_refresher_001",
                baseCalories = 90,
                baseCaffeineMg = 0,
                baseDietaryLabels = listOf(
                    DietaryLabel.DAIRY_FREE,
                    DietaryLabel.VEGAN,
                    DietaryLabel.CAFFEINE_FREE,
                    DietaryLabel.GLUTEN_FREE,
                    DietaryLabel.NON_ALCOHOLIC_100
                ),
                requiredEquipment = listOf(EquipmentCapability.SPARKLING_CARBONATOR),
                modifierGroups = listOf(
                    standardSizeGroup(),
                    sparklingIceGroup(),
                    sweetnessGroup("sweet_50")
                ),
                academyLessonId = "acad_botanical_infusion"
            ),
            Product(
                productId = "prod_orange_cardamom_croissant",
                categoryId = MenuCategoryId.PASTRIES_LIGHT_BITES,
                name = "Orange-Cardamom Butter Croissant",
                shortDescription = "Laminated cultured butter pastry glazed with Seville orange zest.",
                longDescription = "72-hour laminated pastry folded with cultured butter and freshly ground cardamom, finished with aromatic orange blossom glaze.",
                detailCategoryOverline = "PREMIUM PASTRIES & LIGHT BITES",
                badgeAttribute = "Contains Wheat & Milk",
                basePriceCents = 495L,
                imageUrl = "https://images.unsplash.com/photo-1555507036-ab1f4038808a?auto=format&fit=crop&w=700&q=80",
                blurHash = "LJG8;e~q9F-;00M{xut74nRjM{WB",
                artworkPaletteKey = "pastry_golden",
                recipeId = "rcp_pastry_001",
                baseCalories = 320,
                baseCaffeineMg = 0,
                baseAllergens = listOf(AllergenFlag.WHEAT_GLUTEN, AllergenFlag.MILK, AllergenFlag.EGG),
                baseDietaryLabels = listOf(DietaryLabel.CAFFEINE_FREE, DietaryLabel.NON_ALCOHOLIC_100),
                requiredEquipment = listOf(EquipmentCapability.PASTRY_WARMER),
                modifierGroups = listOf(pastryWarmingGroup()),
                academyLessonId = "acad_seasonal_pairing"
            ),
            Product(
                productId = "prod_sea_salt_maple_cold_brew",
                categoryId = MenuCategoryId.COFFEE,
                name = "Sea-Salt Maple Cold Brew",
                shortDescription = "18-hour slow-steeped cold brew, Vermont maple, flaky sea salt.",
                longDescription = "Velvety 18-hour cold-steeped specialty coffee topped with pure Grade-A dark maple and Pacific sea-salt oat cloud.",
                detailCategoryOverline = "CREATIVE COFFEE",
                badgeAttribute = "Iced · ~185 mg caffeine",
                basePriceCents = 610L,
                imageUrl = "https://images.unsplash.com/photo-1461023058943-07fcbe16d735?auto=format&fit=crop&w=700&q=80",
                blurHash = "LJG8;e~q9F-;00M{xut74nRjM{WB",
                artworkPaletteKey = "coffee_amber",
                recipeId = "rcp_coffee_003",
                baseCalories = 135,
                baseCaffeineMg = 185,
                baseDietaryLabels = listOf(DietaryLabel.DAIRY_FREE, DietaryLabel.VEGAN, DietaryLabel.NON_ALCOHOLIC_100),
                requiredEquipment = listOf(EquipmentCapability.ESPRESSO_BAR),
                modifierGroups = listOf(
                    standardSizeGroup(),
                    milkGroup(defaultOat = true),
                    sweetnessGroup("sweet_50"),
                    craftToppingsGroup()
                ),
                academyLessonId = "acad_espresso_oat"
            )
        )

        val rewardOffers = listOf(
            RewardOffer(
                offerId = "offer_double_pts_botanical_matcha",
                overline = "SEASONAL OFFER",
                title = "2× Points on Botanical & Matcha",
                description = "Valid at all kiosks & cafés through Sunday.",
                targetCategoryId = MenuCategoryId.MATCHA_GREEN_TEA,
                bonusMultiplier = 2
            )
        )

        val rewardCatalogue = listOf(
            RewardCatalogueItem(
                rewardId = "rew_150_upgrade",
                title = "Free Topping or Oat Milk Upgrade",
                pointsCost = 150,
                discountCents = 100L
            ),
            RewardCatalogueItem(
                rewardId = "rew_200_checkout",
                title = "ZoeBrew Rewards ($2.00 Off)",
                pointsCost = 200,
                discountCents = 200L
            ),
            RewardCatalogueItem(
                rewardId = "rew_300_off_drink",
                title = "$3.00 Off Any Handcrafted Drink",
                pointsCost = 300,
                discountCents = 300L
            ),
            RewardCatalogueItem(
                rewardId = "rew_500_free_signature",
                title = "Free Signature Beverage or Mocktail",
                pointsCost = 500,
                discountCents = 695L
            )
        )

        val academyLessons = listOf(
            AcademyLesson(
                lessonId = "acad_ceremonial_matcha",
                categoryTitle = "ZOEBREW ACADEMY · MODULE 1",
                title = "The Art of Ceremonial Matcha",
                durationLabel = "3 min craft guide · Temperature & whisking",
                subtitle = "Ceremonial Matcha Whisking & Water Temperature Craft",
                imageUrl = "https://images.unsplash.com/photo-1515823662972-da6a2e4d3002?auto=format&fit=crop&w=700&q=80",
                blurHash = "LKI#;b~q9F%M00RjayWB4nWBt7of",
                artworkPaletteKey = "matcha_emerald",
                heritageSummary = "Japanese tencha leaves in Uji are shade-grown before spring harvest to concentrate L-theanine and chlorophyll, then stone-milled into fine jade powder.",
                zoebrewInterpretation = "At ZoeBrew, we sift each portion to order and whisk at strictly 78°C (172°F) so delicate umami notes shine without bitterness over chilled oat or dairy milk.",
                keyTechniques = listOf(
                    "Maintain water between 75°C and 80°C — boiling water scorches tender amino acids.",
                    "Whisk in a brisk 'W' motion until a micro-foam jade crema forms across the surface.",
                    "Choose 50% sweetness with Oat Milk to highlight natural vegetal sweetness."
                ),
                pairingSuggestion = "Pairs beautifully with our Orange-Cardamom Butter Croissant.",
                linkedProductId = "prod_ceremonial_matcha"
            ),
            AcademyLesson(
                lessonId = "acad_espresso_oat",
                categoryTitle = "ZOEBREW ACADEMY · MODULE 2",
                title = "Espresso Extraction & Oat Emulsion",
                durationLabel = "4 min craft guide · Crema & micro-texture",
                subtitle = "Balancing bright single-origin espresso with plant-based milks",
                imageUrl = "https://images.unsplash.com/photo-1461023058943-07fcbe16d735?auto=format&fit=crop&w=700&q=80",
                blurHash = "LJG8;e~q9F-;00M{xut74nRjM{WB",
                artworkPaletteKey = "coffee_amber",
                heritageSummary = "Modern specialty espresso relies on precise 9-bar pressure and balanced mineral water to extract caramelized sugars and florals.",
                zoebrewInterpretation = "Our Golden Hour Vanilla Oat Latte pairs a washed Ethiopian double shot with Madagascar vanilla bean infusion and barista-grade oat emulsion.",
                keyTechniques = listOf(
                    "Target a 1:2.1 brew ratio over 28 seconds for syrupy body without astringency.",
                    "Aerate oat milk gently under 60°C to preserve natural maltose sweetness."
                ),
                pairingSuggestion = "Try with 50% sweetness and Vanilla Bean Cold Foam.",
                linkedProductId = "prod_golden_hour_latte"
            ),
            AcademyLesson(
                lessonId = "acad_zero_proof_balance",
                categoryTitle = "ZOEBREW ACADEMY · MODULE 3",
                title = "Zero-Proof Acid, Tannin & Fizz Architecture",
                durationLabel = "3 min craft guide · Non-alcoholic mixology",
                subtitle = "Building adult complexity without a drop of alcohol",
                imageUrl = "https://images.unsplash.com/photo-1536935338788-846bb9981813?auto=format&fit=crop&w=700&q=80",
                blurHash = "LJH2.8~q4n-;00M{xut79FRjM{WB",
                artworkPaletteKey = "mocktail_citrus",
                heritageSummary = "Great cocktail structure relies on acid, botanical bitterness, aromatic oils, and effervescence rather than ethanol.",
                zoebrewInterpretation = "ZoeBrew's 100% non-alcoholic mocktails layer hibiscus tannins, cold-pressed ruby grapefruit, and fine mineral carbonation for a crisp finish.",
                keyTechniques = listOf(
                    "Steep dried hibiscus cold to extract ruby color and brisk cranberry-like tartness.",
                    "Carbonate chilled water at 3°C for persistent champagne-fine bubbles."
                ),
                pairingSuggestion = "Order the Hibiscus Paloma Zero with Botanical Herb Garnish.",
                linkedProductId = "prod_hibiscus_paloma_zero"
            ),
            AcademyLesson(
                lessonId = "acad_persian_sharbat",
                categoryTitle = "ZOEBREW ACADEMY · MODULE 4",
                title = "Botanical Distillates & Persian Sharbat Craft",
                durationLabel = "4 min craft guide · Floral hydrosols",
                subtitle = "Historic cooling botanical cordials reimagined for modern sips",
                imageUrl = "https://images.unsplash.com/photo-1544145945-f90425340c7e?auto=format&fit=crop&w=700&q=80",
                blurHash = "LLI5#9~q9F-;4nM{xut700RjM{WB",
                artworkPaletteKey = "botanical_rose",
                heritageSummary = "Sharbat traditions across Persia and the Levant pioneered steam-distilled floral hydrosols paired with orchard citrus and spices.",
                zoebrewInterpretation = "Our Persian Rose-Cardamom Sharbat honors this heritage as a modern, lightly sweetened, caffeine-free refresher.",
                keyTechniques = listOf(
                    "Dose rose distillate by drops — floral aromatics bloom best alongside bright Meyer lemon.",
                    "Crush green cardamom pods lightly rather than grinding fine to keep the infusion crystal-clear."
                ),
                pairingSuggestion = "Enjoy chilled mid-afternoon as a zero-caffeine reset.",
                linkedProductId = "prod_persian_rose_sharbat"
            ),
            AcademyLesson(
                lessonId = "acad_kombucha_ferment",
                categoryTitle = "ZOEBREW ACADEMY · MODULE 5",
                title = "Small-Batch Tea Fermentation & Botanical Conditioning",
                durationLabel = "3 min craft guide · Living organic acids",
                subtitle = "How tea tannins transform into bright sparkling kombucha",
                imageUrl = "https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?auto=format&fit=crop&w=700&q=80",
                blurHash = "LMI4.8~q9F-;4nM{xut700RjM{WB",
                artworkPaletteKey = "kombucha_ruby",
                heritageSummary = "Fermented tea cultures convert sweet green and black tea infusions into crisp organic acids and subtle natural sparkle.",
                zoebrewInterpretation = "ZoeBrew cold-conditions small batches with whole raspberries and hibiscus, verified non-alcoholic prior to kegging.",
                keyTechniques = listOf(
                    "Blend green sencha and oolong bases for clean floral acidity.",
                    "Serve at 4°C over clear ice to keep aromatics crisp."
                ),
                pairingSuggestion = "Try Raspberry-Hibiscus Bloom at 0% added sweetness.",
                linkedProductId = "prod_raspberry_kombucha"
            ),
            AcademyLesson(
                lessonId = "acad_tapioca_craft",
                categoryTitle = "ZOEBREW ACADEMY · MODULE 6",
                title = "Warm Caramelized Tapioca & Assam Tea Steep",
                durationLabel = "3 min craft guide · 'QQ' texture mastery",
                subtitle = "Why fresh 4-hour pearl hold times matter",
                imageUrl = "https://images.unsplash.com/photo-1558857563-b371033873b8?auto=format&fit=crop&w=700&q=80",
                blurHash = "LJG8_5~q4n9F-;M{xut700RjM{WB",
                artworkPaletteKey = "boba_caramel",
                heritageSummary = "Taiwanese boba tea celebrates 'QQ' — the springy, tender bounce of freshly simmered cassava root pearls.",
                zoebrewInterpretation = "Every ZoeBrew boba station retires cooked pearls strictly after their prime hold window and folds them warm beneath chilled Assam milk tea.",
                keyTechniques = listOf(
                    "Simmer, rest covered, then braise in dark muscovado syrup.",
                    "Swirl warm pearls against cold milk tea for signature tiger-stripe marbling."
                ),
                pairingSuggestion = "Delicious with Oat Milk or Whole Dairy at 50%–75% sweetness.",
                linkedProductId = "prod_brown_sugar_boba"
            ),
            AcademyLesson(
                lessonId = "acad_botanical_infusion",
                categoryTitle = "ZOEBREW ACADEMY · MODULE 7",
                title = "Cold-Pressed Citrus & Garden Herb Extraction",
                durationLabel = "2 min craft guide · Essential oil balance",
                subtitle = "Preserving volatile mint and Meyer lemon aromatics",
                imageUrl = "https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?auto=format&fit=crop&w=700&q=80",
                blurHash = "LMI4.8~q9F-;4nM{xut700RjM{WB",
                artworkPaletteKey = "refresher_citrus",
                heritageSummary = "Citrus peel oils carry vibrant aroma while juice delivers malic and citric brightness.",
                zoebrewInterpretation = "We press whole Meyer lemons gently and clap fresh spearmint rather than shredding leaves so chlorophyll never turns bitter.",
                keyTechniques = listOf(
                    "Express herb oils gently without tearing leaf veins.",
                    "Balance tartness with mineral fizz."
                ),
                pairingSuggestion = "Refreshing alongside savory or sweet morning pastries.",
                linkedProductId = "prod_meyer_lemon_mintade"
            ),
            AcademyLesson(
                lessonId = "acad_seasonal_pairing",
                categoryTitle = "ZOEBREW ACADEMY · MODULE 8",
                title = "Beverage & Pastry Flavor Pairing Principles",
                durationLabel = "3 min craft guide · Contrast & echo",
                subtitle = "Matching roasted, floral, and sparkling notes with food",
                imageUrl = "https://images.unsplash.com/photo-1555507036-ab1f4038808a?auto=format&fit=crop&w=700&q=80",
                blurHash = "LJG8;e~q9F-;00M{xut74nRjM{WB",
                artworkPaletteKey = "pastry_golden",
                heritageSummary = "Thoughtful pairing either bridges shared aromatic compounds (like cardamom and citrus) or cuts rich butter with lively acidity.",
                zoebrewInterpretation = "Our menu tags highlight natural flavor harmonies across all 10 ZoeBrew beverage and pastry families.",
                keyTechniques = listOf(
                    "Cut laminated butter pastries with sparkling kombucha or ceremonial matcha.",
                    "Echo warm spice notes across cardamom croissants and vanilla oat espresso."
                ),
                pairingSuggestion = "Pair Orange-Cardamom Butter Croissant with Classic Ceremonial Matcha.",
                linkedProductId = "prod_orange_cardamom_croissant"
            )
        )

        return ZoeBrewCatalogBundle(
            schemaVersion = 1,
            catalogVersion = 1,
            locations = locations,
            products = products,
            rewardOffers = rewardOffers,
            rewardCatalogue = rewardCatalogue,
            academyLessons = academyLessons
        )
    }

    fun initialSeedCartItems(): List<CartItem> = listOf(
        CartItem(
            cartItemId = "cart_seed_matcha",
            productId = "prod_ceremonial_matcha",
            productName = "Classic Ceremonial Matcha",
            imageUrl = "https://images.unsplash.com/photo-1515823662972-da6a2e4d3002?auto=format&fit=crop&w=700&q=80",
            blurHash = "LKI#;b~q9F%M00RjayWB4nWBt7of",
            artworkPaletteKey = "matcha_emerald",
            quantity = 1,
            selectedOptionsByGroup = mapOf(
                "size" to listOf("size_16"),
                "format" to listOf("fmt_iced"),
                "milk" to listOf("milk_oat"),
                "sweetness" to listOf("sweet_50"),
                "toppings" to emptyList()
            ),
            customizationSummary = "16 oz · Iced · Oat Milk · 50% Sweet",
            unitPriceCents = 625L,
            estimatedCalories = 140,
            estimatedCaffeineMg = 70,
            allergenSummary = emptyList(),
            recipeReference = "rcp_matcha_001@v1"
        ),
        CartItem(
            cartItemId = "cart_seed_latte",
            productId = "prod_golden_hour_latte",
            productName = "Golden Hour Vanilla Oat Latte",
            imageUrl = "https://images.unsplash.com/photo-1461023058943-07fcbe16d735?auto=format&fit=crop&w=700&q=80",
            blurHash = "LJG8;e~q9F-;00M{xut74nRjM{WB",
            artworkPaletteKey = "coffee_amber",
            quantity = 1,
            selectedOptionsByGroup = mapOf(
                "size" to listOf("size_16"),
                "format" to listOf("fmt_iced"),
                "milk" to listOf("milk_oat"),
                "sweetness" to listOf("sweet_50"),
                "toppings" to emptyList()
            ),
            customizationSummary = "16 oz · Iced · Oat Milk · 50% Sweet",
            unitPriceCents = 595L,
            estimatedCalories = 165,
            estimatedCaffeineMg = 150,
            allergenSummary = emptyList(),
            recipeReference = "rcp_coffee_001@v1"
        )
    )

    fun initialSeedOrders(nowMs: Long = 1_766_535_000_000L): List<Order> = listOf(
        Order(
            orderId = "ord_zb_4829",
            displayOrderNumber = "#ZB-4829",
            pickupCode = "4829",
            rotatingQrToken = "ZB-DEMO-QR-0001", // ggignore
            idempotencyKey = "seed_idem_4829",
            locationId = "loc_marina_dt",
            locationName = "Marina District Kiosk",
            locationAddress = "1420 Lombard St",
            serviceMode = ServiceMode.DRIVE_THROUGH,
            items = initialSeedCartItems(),
            subtotalCents = 1220L,
            discountCents = 200L,
            taxCents = 96L,
            totalPaidCents = 1116L,
            pointsEarned = 55,
            pointsRedeemed = 200,
            paymentMethodLabel = "Google Pay · Visa •••• 4242",
            paymentReference = "pay_tok_982144",
            orderStatus = OrderStatus.READY_FOR_ARRIVAL,
            pickupPointLabel = "Pickup Window 1",
            pickupInstructions = "Scan QR at kiosk arrival point",
            createdAtEpochMs = nowMs - 300_000L,
            updatedAtEpochMs = nowMs - 60_000L
        ),
        Order(
            orderId = "ord_zb_4712",
            displayOrderNumber = "#ZB-4712",
            pickupCode = "4712",
            rotatingQrToken = "ZB-DEMO-QR-0002", // ggignore
            idempotencyKey = "seed_idem_4712",
            locationId = "loc_ferry_walkup",
            locationName = "Ferry Terminal Walk-Up",
            locationAddress = "Embarcadero Concourse B",
            serviceMode = ServiceMode.WALK_UP_KIOSK,
            items = listOf(initialSeedCartItems()[1].copy(unitPriceCents = 625L)),
            subtotalCents = 625L,
            discountCents = 0L,
            taxCents = 54L,
            totalPaidCents = 679L,
            pointsEarned = 48,
            pointsRedeemed = 0,
            paymentMethodLabel = "Google Pay · Visa •••• 4242",
            paymentReference = "pay_tok_971022",
            orderStatus = OrderStatus.COMPLETED,
            pickupPointLabel = "Secure Locker Bay 3",
            pickupInstructions = "Collected from Concourse B Locker Bay 3",
            createdAtEpochMs = nowMs - 86_400_000L * 2,
            updatedAtEpochMs = nowMs - 86_400_000L * 2 + 240_000L
        )
    )

    fun initialPointsLedger(nowMs: Long = 1_766_535_000_000L): List<PointsTransaction> = listOf(
        PointsTransaction(
            transactionId = "pt_4829",
            title = "Marina Drive-Through (#ZB-4829)",
            pointsDelta = 55,
            timestampLabel = "Today · 4:12 PM",
            epochMs = nowMs - 60_000L
        ),
        PointsTransaction(
            transactionId = "pt_4712",
            title = "Ferry Terminal Walk-Up (#ZB-4712)",
            pointsDelta = 48,
            timestampLabel = "2 days ago",
            epochMs = nowMs - 86_400_000L * 2
        ),
        PointsTransaction(
            transactionId = "pt_4608",
            title = "Hayes Valley Beverage House (#ZB-4608)",
            pointsDelta = 117,
            timestampLabel = "Last week · 2× Botanical Bonus",
            epochMs = nowMs - 86_400_000L * 6
        ),
        PointsTransaction(
            transactionId = "pt_welcome",
            title = "ZoeBrew Botanical Member Welcome",
            pointsDelta = 200,
            timestampLabel = "Member Enrollment",
            epochMs = nowMs - 86_400_000L * 14
        )
    )
}
