package com.zoewave.probase.gotmind.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.zoewave.probase.gotmind.database.dao.CalmDao
import com.zoewave.probase.gotmind.database.dao.LearnCatalogDao
import com.zoewave.probase.gotmind.database.dao.MemBloxScoreDao
import com.zoewave.probase.gotmind.database.dao.MindWaveScoreDao
import com.zoewave.probase.gotmind.database.dao.ScoreDao

@Database(
    entities = [
        ScoreEntity::class,
        MemBloxScoreEntity::class,
        MindWaveScoreEntity::class,
        SavedSoundMixEntity::class,
        FavoriteExerciseEntity::class,
        SessionRecordEntity::class,
        LearnSubjectEntity::class,
        LearnPathEntity::class,
        LearnLessonEntity::class,
        LearnDailyWordEntity::class,
        LearnCrosswordEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class GotMindDatabase : RoomDatabase() {
    abstract fun scoreDao(): ScoreDao
    abstract fun membloxScoreDao(): MemBloxScoreDao
    abstract fun mindwaveScoreDao(): MindWaveScoreDao
    abstract fun calmDao(): CalmDao
    abstract fun learnCatalogDao(): LearnCatalogDao
}
