package com.zoewave.probase.zoebrew.db

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "zoebrew_locations")
data class LocationEntity(
    @PrimaryKey val locationId: String,
    val sortIndex: Int,
    val payloadJson: String
)

@Entity(tableName = "zoebrew_products")
data class ProductEntity(
    @PrimaryKey val productId: String,
    val categoryId: String,
    val sortIndex: Int,
    val payloadJson: String
)

@Entity(tableName = "zoebrew_reward_offers")
data class RewardOfferEntity(
    @PrimaryKey val offerId: String,
    val sortIndex: Int,
    val payloadJson: String
)

@Entity(tableName = "zoebrew_reward_catalogue")
data class RewardCatalogueEntity(
    @PrimaryKey val rewardId: String,
    val pointsCost: Int,
    val payloadJson: String
)

@Entity(tableName = "zoebrew_academy_lessons")
data class AcademyLessonEntity(
    @PrimaryKey val lessonId: String,
    val sortIndex: Int,
    val payloadJson: String
)

@Entity(tableName = "zoebrew_cart_items")
data class CartItemEntity(
    @PrimaryKey val cartItemId: String,
    val addedAtEpochMs: Long,
    val payloadJson: String
)

@Entity(tableName = "zoebrew_orders")
data class OrderEntity(
    @PrimaryKey val orderId: String,
    val idempotencyKey: String,
    val createdAtEpochMs: Long,
    val statusName: String,
    val payloadJson: String
)

@Entity(tableName = "zoebrew_points_transactions")
data class PointsTransactionEntity(
    @PrimaryKey val transactionId: String,
    val epochMs: Long,
    val payloadJson: String
)

@Entity(tableName = "zoebrew_favorites")
data class FavoriteDrinkEntity(
    @PrimaryKey val favoriteId: String,
    val productId: String,
    val savedAtEpochMs: Long,
    val payloadJson: String
)

@Entity(tableName = "zoebrew_academy_progress")
data class AcademyProgressEntity(
    @PrimaryKey val lessonId: String,
    val isCompleted: Boolean,
    val isBookmarked: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "zoebrew_support_cases")
data class SupportCaseEntity(
    @PrimaryKey val caseId: String,
    val createdAtEpochMs: Long,
    val payloadJson: String
)
