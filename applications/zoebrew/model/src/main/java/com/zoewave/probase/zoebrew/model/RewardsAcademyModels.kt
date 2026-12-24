package com.zoewave.probase.zoebrew.model

import kotlinx.serialization.Serializable

@Serializable
data class RewardsAccount(
    val pointsBalance: Int,
    val tierTitle: String,
    val nextMilestonePoints: Int,
    val nextMilestoneRewardTitle: String
) {
    val pointsNeededForMilestone: Int
        get() = (nextMilestonePoints - pointsBalance).coerceAtLeast(0)

    val progressFraction: Float
        get() = if (nextMilestonePoints <= 0) 0f else (pointsBalance.toFloat() / nextMilestonePoints.toFloat()).coerceIn(0f, 1f)
}

@Serializable
data class RewardOffer(
    val offerId: String,
    val overline: String,
    val title: String,
    val description: String,
    val targetCategoryId: MenuCategoryId? = null,
    val bonusMultiplier: Int = 2
)

@Serializable
data class RewardCatalogueItem(
    val rewardId: String,
    val title: String,
    val pointsCost: Int,
    val isPlaceholder: Boolean = false,
    val discountCents: Long
)

@Serializable
data class PointsTransaction(
    val transactionId: String,
    val title: String,
    val pointsDelta: Int,
    val timestampLabel: String,
    val epochMs: Long
)

@Serializable
data class AcademyLesson(
    val lessonId: String,
    val categoryTitle: String,
    val title: String,
    val durationLabel: String,
    val subtitle: String,
    val imageUrl: String,
    val blurHash: String,
    val artworkPaletteKey: String,
    val heritageSummary: String,
    val zoebrewInterpretation: String,
    val keyTechniques: List<String>,
    val pairingSuggestion: String,
    val linkedProductId: String? = null
)

@Serializable
enum class DietaryPreferenceTag(val displayLabel: String) {
    DAIRY_FREE_HIGHLIGHT("Dairy-Free Highlight"),
    TREE_NUT_AVOIDANCE("Tree Nut Avoidance"),
    VEGAN_HIGHLIGHT("Vegan Highlight"),
    CAFFEINE_FREE_HIGHLIGHT("Caffeine-Free Highlight"),
    GLUTEN_FREE_HIGHLIGHT("Gluten-Free Highlight")
}

@Serializable
data class CustomerSession(
    val isGuest: Boolean,
    val customerId: String,
    val displayName: String,
    val firstName: String,
    val initials: String,
    val email: String,
    val hasCompletedOnboarding: Boolean
)

@Serializable
data class NotificationPreferences(
    val essentialOrderUpdates: Boolean = true,
    val arrivalAndPickupReminders: Boolean = true,
    val promotionalOffersOptIn: Boolean = false,
    val quietHoursEnabled: Boolean = true,
    val quietHoursWindow: String = "9:00 PM – 8:00 AM"
)

@Serializable
enum class SupportIssueType(val label: String) {
    DELAYED_ORDER("Order confirmation or prep is delayed"),
    WRONG_LOCATION_OR_MODE("Selected wrong location or service mode"),
    PICKUP_CODE_OR_QR("Pickup code or arrival QR issue"),
    MISSING_OR_WRONG_ITEM("Missing item or wrong customization"),
    DRIVE_THROUGH_LANE_HELP("Cannot find drive-through arrival lane"),
    DUPLICATE_CHARGE_CHECK("Duplicate order or payment check")
}

@Serializable
data class SupportCase(
    val caseId: String,
    val orderNumber: String?,
    val issueType: SupportIssueType,
    val notes: String,
    val statusLabel: String,
    val createdAtEpochMs: Long
)

@Serializable
data class FavoriteDrinkPreset(
    val favoriteId: String,
    val productId: String,
    val productName: String,
    val customizationSummary: String,
    val selectedOptionsByGroup: Map<String, List<String>>,
    val unitPriceCents: Long
)
