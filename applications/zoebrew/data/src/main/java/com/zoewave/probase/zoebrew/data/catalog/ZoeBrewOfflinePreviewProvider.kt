package com.zoewave.probase.zoebrew.data.catalog

import com.zoewave.probase.zoebrew.model.*

object ZoeBrewOfflinePreviewProvider {
    val previewProducts: List<Product> = MenuCategoryId.entries.mapIndexed { index, category ->
        Product(
            productId = "preview_prod_${category.name.lowercase()}",
            categoryId = category,
            name = "${category.id.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }} Preview",
            shortDescription = "Connect to view live menu items",
            longDescription = "Offline preview placeholder item.",
            detailCategoryOverline = category.id.replace('_', ' ').uppercase(),
            badgeAttribute = "Preview",
            basePriceCents = 0L,
            imageUrl = "",
            blurHash = "",
            artworkPaletteKey = when (category) {
                MenuCategoryId.COFFEE -> "coffee_amber"
                MenuCategoryId.MATCHA_GREEN_TEA -> "matcha_emerald"
                MenuCategoryId.BOBA -> "boba_caramel"
                MenuCategoryId.KOMBUCHA -> "kombucha_ruby"
                MenuCategoryId.BOTANICAL_FLORAL -> "botanical_rose"
                MenuCategoryId.MOCKTAILS -> "mocktail_citrus"
                MenuCategoryId.SMOOTHIES -> "smoothie_tropical"
                MenuCategoryId.LEMONADES_REFRESHERS -> "refresher_citrus"
                MenuCategoryId.SEASONAL_SIGNATURES -> "seasonal_blossom"
                MenuCategoryId.PASTRIES_LIGHT_BITES -> "pastry_golden"
            },
            recipeId = "preview_rec_$index",
            baseCalories = 0,
            baseCaffeineMg = 0,
            isPlaceholder = true
        )
    }

    val previewLocations: List<ZoeBrewLocation> = listOf(
        ZoeBrewLocation(
            locationId = "preview_loc_kiosk",
            displayName = "Walk-Up Kiosk (Preview)",
            shortSelectorName = "Kiosk",
            addressLine = "Connect to find nearest store",
            distanceLabel = "— mi",
            coordinates = Coordinates(37.7749, -122.4194),
            hoursLabel = "Hours unavailable offline",
            statusOverline = "Preview Mode",
            operationalStatus = LocationOperationalStatus.OPEN,
            estimatedPrepMinutes = 0,
            estimatedWindowLabel = "—",
            primaryFormat = ServiceMode.WALK_UP_KIOSK,
            supportedServiceModes = listOf(ServiceMode.WALK_UP_KIOSK),
            capabilities = emptyList(),
            fulfillmentBadgeSecondary = "Walk-Up",
            activeMenuSummary = "Preview Menu",
            pickupInstructionsByMode = emptyMap(),
            isPlaceholder = true
        ),
        ZoeBrewLocation(
            locationId = "preview_loc_dt",
            displayName = "Drive-Through (Preview)",
            shortSelectorName = "Drive-Thru",
            addressLine = "Connect to find nearest store",
            distanceLabel = "— mi",
            coordinates = Coordinates(37.7749, -122.4194),
            hoursLabel = "Hours unavailable offline",
            statusOverline = "Preview Mode",
            operationalStatus = LocationOperationalStatus.OPEN,
            estimatedPrepMinutes = 0,
            estimatedWindowLabel = "—",
            primaryFormat = ServiceMode.DRIVE_THROUGH,
            supportedServiceModes = listOf(ServiceMode.DRIVE_THROUGH),
            capabilities = emptyList(),
            fulfillmentBadgeSecondary = "Drive-Thru",
            activeMenuSummary = "Preview Menu",
            pickupInstructionsByMode = emptyMap(),
            isPlaceholder = true
        ),
        ZoeBrewLocation(
            locationId = "preview_loc_cafe",
            displayName = "Flagship Café (Preview)",
            shortSelectorName = "Café",
            addressLine = "Connect to find nearest store",
            distanceLabel = "— mi",
            coordinates = Coordinates(37.7749, -122.4194),
            hoursLabel = "Hours unavailable offline",
            statusOverline = "Preview Mode",
            operationalStatus = LocationOperationalStatus.OPEN,
            estimatedPrepMinutes = 0,
            estimatedWindowLabel = "—",
            primaryFormat = ServiceMode.CAFE_DINE_IN,
            supportedServiceModes = listOf(ServiceMode.CAFE_DINE_IN, ServiceMode.CAFE_COUNTER_PICKUP, ServiceMode.CAFE_TABLE_DELIVERY),
            capabilities = emptyList(),
            fulfillmentBadgeSecondary = "Café",
            activeMenuSummary = "Preview Menu",
            pickupInstructionsByMode = emptyMap(),
            isPlaceholder = true
        )
    )

    val previewRewardOffers: List<RewardOffer> = emptyList()
    val previewRewardCatalogue: List<RewardCatalogueItem> = emptyList()
    val previewAcademyLessons: List<AcademyLesson> = emptyList()
}
