package com.zoewave.probase.zoebrew.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ZoeBrewDao {

    // --- Catalog ---
    @Query("SELECT COUNT(*) FROM zoebrew_products")
    suspend fun getProductCount(): Int

    @Query("SELECT * FROM zoebrew_locations ORDER BY sortIndex ASC")
    fun observeLocations(): Flow<List<LocationEntity>>

    @Query("SELECT * FROM zoebrew_locations ORDER BY sortIndex ASC")
    suspend fun getLocationsSnapshot(): List<LocationEntity>

    @Query("SELECT * FROM zoebrew_products ORDER BY sortIndex ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM zoebrew_products ORDER BY sortIndex ASC")
    suspend fun getProductsSnapshot(): List<ProductEntity>

    @Query("SELECT * FROM zoebrew_reward_offers ORDER BY sortIndex ASC")
    fun observeRewardOffers(): Flow<List<RewardOfferEntity>>

    @Query("SELECT * FROM zoebrew_reward_catalogue ORDER BY pointsCost ASC")
    fun observeRewardCatalogue(): Flow<List<RewardCatalogueEntity>>

    @Query("SELECT * FROM zoebrew_reward_catalogue ORDER BY pointsCost ASC")
    suspend fun getRewardCatalogueSnapshot(): List<RewardCatalogueEntity>

    @Query("SELECT * FROM zoebrew_academy_lessons ORDER BY sortIndex ASC")
    fun observeAcademyLessons(): Flow<List<AcademyLessonEntity>>

    @Query("DELETE FROM zoebrew_locations")
    suspend fun clearLocations()

    @Query("DELETE FROM zoebrew_products")
    suspend fun clearProducts()

    @Query("DELETE FROM zoebrew_reward_offers")
    suspend fun clearRewardOffers()

    @Query("DELETE FROM zoebrew_reward_catalogue")
    suspend fun clearRewardCatalogue()

    @Query("DELETE FROM zoebrew_academy_lessons")
    suspend fun clearAcademyLessons()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocations(items: List<LocationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(items: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRewardOffers(items: List<RewardOfferEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRewardCatalogue(items: List<RewardCatalogueEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAcademyLessons(items: List<AcademyLessonEntity>)

    @Transaction
    suspend fun replaceCatalog(
        locations: List<LocationEntity>,
        products: List<ProductEntity>,
        offers: List<RewardOfferEntity>,
        rewards: List<RewardCatalogueEntity>,
        lessons: List<AcademyLessonEntity>
    ) {
        clearLocations()
        clearProducts()
        clearRewardOffers()
        clearRewardCatalogue()
        clearAcademyLessons()
        insertLocations(locations)
        insertProducts(products)
        insertRewardOffers(offers)
        insertRewardCatalogue(rewards)
        insertAcademyLessons(lessons)
    }

    // --- Cart ---
    @Query("SELECT * FROM zoebrew_cart_items ORDER BY addedAtEpochMs ASC")
    fun observeCartItems(): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM zoebrew_cart_items ORDER BY addedAtEpochMs ASC")
    suspend fun getCartItemsSnapshot(): List<CartItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItem(item: CartItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItems(items: List<CartItemEntity>)

    @Query("DELETE FROM zoebrew_cart_items WHERE cartItemId = :cartItemId")
    suspend fun deleteCartItem(cartItemId: String)

    @Query("DELETE FROM zoebrew_cart_items")
    suspend fun clearCart()

    // --- Orders (with Idempotency lookup) ---
    @Query("SELECT * FROM zoebrew_orders ORDER BY createdAtEpochMs DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM zoebrew_orders WHERE orderId = :orderId LIMIT 1")
    suspend fun getOrderById(orderId: String): OrderEntity?

    @Query("SELECT * FROM zoebrew_orders WHERE idempotencyKey = :idempotencyKey LIMIT 1")
    suspend fun getOrderByIdempotencyKey(idempotencyKey: String): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: OrderEntity)

    /** Saves an order with its points entries, so neither can exist without the other. */
    @Transaction
    suspend fun saveOrderWithPoints(order: OrderEntity, points: List<PointsTransactionEntity>) {
        upsertOrder(order)
        insertPointsTransactions(points)
    }

    /** As [saveOrderWithPoints], and empties the cart the order was made from. */
    @Transaction
    suspend fun placeOrder(order: OrderEntity, points: List<PointsTransactionEntity>) {
        saveOrderWithPoints(order, points)
        clearCart()
    }

    // --- Points Ledger ---
    @Query("SELECT * FROM zoebrew_points_transactions ORDER BY epochMs DESC")
    fun observePointsTransactions(): Flow<List<PointsTransactionEntity>>

    @Query("SELECT COUNT(*) FROM zoebrew_points_transactions")
    suspend fun getPointsTransactionCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPointsTransaction(item: PointsTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPointsTransactions(items: List<PointsTransactionEntity>)

    // --- Favorites ---
    @Query("SELECT * FROM zoebrew_favorites ORDER BY savedAtEpochMs DESC")
    fun observeFavorites(): Flow<List<FavoriteDrinkEntity>>

    @Query("SELECT * FROM zoebrew_favorites WHERE productId = :productId LIMIT 1")
    suspend fun getFavoriteByProductId(productId: String): FavoriteDrinkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(item: FavoriteDrinkEntity)

    @Query("DELETE FROM zoebrew_favorites WHERE productId = :productId")
    suspend fun deleteFavoriteByProductId(productId: String)

    // --- Academy Progress ---
    @Query("SELECT * FROM zoebrew_academy_progress")
    fun observeAcademyProgress(): Flow<List<AcademyProgressEntity>>

    @Query("SELECT COUNT(*) FROM zoebrew_academy_progress")
    suspend fun getAcademyProgressCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAcademyProgress(item: AcademyProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAcademyProgressList(items: List<AcademyProgressEntity>)

    // --- Support Cases ---
    @Query("SELECT * FROM zoebrew_support_cases ORDER BY createdAtEpochMs DESC")
    fun observeSupportCases(): Flow<List<SupportCaseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupportCase(item: SupportCaseEntity)

    // --- Privacy Account Deletion Wipe ---
    @Transaction
    suspend fun clearPersonalAccountData() {
        clearCart()
        clearOrders()
        clearPointsTransactions()
        clearFavorites()
        clearAcademyProgress()
        clearSupportCases()
    }

    @Query("DELETE FROM zoebrew_orders")
    suspend fun clearOrders()

    @Query("DELETE FROM zoebrew_points_transactions")
    suspend fun clearPointsTransactions()

    @Query("DELETE FROM zoebrew_favorites")
    suspend fun clearFavorites()

    @Query("DELETE FROM zoebrew_academy_progress")
    suspend fun clearAcademyProgress()

    @Query("DELETE FROM zoebrew_support_cases")
    suspend fun clearSupportCases()
}
