package com.zoewave.probase.zoebrew.db

import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(
    entities = [
        LocationEntity::class,
        ProductEntity::class,
        RewardOfferEntity::class,
        RewardCatalogueEntity::class,
        AcademyLessonEntity::class,
        CartItemEntity::class,
        OrderEntity::class,
        PointsTransactionEntity::class,
        FavoriteDrinkEntity::class,
        AcademyProgressEntity::class,
        SupportCaseEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ZoeBrewDatabase : RoomDatabase() {
    abstract fun zoeBrewDao(): ZoeBrewDao
}
