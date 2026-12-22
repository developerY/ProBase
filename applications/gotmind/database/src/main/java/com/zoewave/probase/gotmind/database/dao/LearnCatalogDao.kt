package com.zoewave.probase.gotmind.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import com.zoewave.probase.gotmind.database.LearnCrosswordEntity
import com.zoewave.probase.gotmind.database.LearnDailyWordEntity
import com.zoewave.probase.gotmind.database.LearnLessonEntity
import com.zoewave.probase.gotmind.database.LearnPathEntity
import com.zoewave.probase.gotmind.database.LearnSubjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LearnCatalogDao {
    @Query("SELECT * FROM learn_subjects ORDER BY sortOrder ASC, id ASC")
    fun observeSubjects(): Flow<List<LearnSubjectEntity>>

    @Query("SELECT * FROM learn_paths ORDER BY sortOrder ASC, id ASC")
    fun observePaths(): Flow<List<LearnPathEntity>>

    @Query("SELECT * FROM learn_lessons ORDER BY sortOrder ASC, id ASC")
    fun observeLessons(): Flow<List<LearnLessonEntity>>

    @Query("SELECT * FROM learn_daily_words ORDER BY publishDate ASC, id ASC")
    fun observeDailyWords(): Flow<List<LearnDailyWordEntity>>

    @Query("SELECT * FROM learn_crosswords ORDER BY publishDate ASC, id ASC")
    fun observeCrosswords(): Flow<List<LearnCrosswordEntity>>

    @Query("SELECT COUNT(*) FROM learn_lessons")
    suspend fun countLessons(): Int

    @Query("DELETE FROM learn_subjects")
    suspend fun clearSubjects()

    @Query("DELETE FROM learn_paths")
    suspend fun clearPaths()

    @Query("DELETE FROM learn_lessons")
    suspend fun clearLessons()

    @Query("DELETE FROM learn_daily_words")
    suspend fun clearDailyWords()

    @Query("DELETE FROM learn_crosswords")
    suspend fun clearCrosswords()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<LearnSubjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaths(paths: List<LearnPathEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<LearnLessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyWords(dailyWords: List<LearnDailyWordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrosswords(crosswords: List<LearnCrosswordEntity>)

    @Transaction
    suspend fun replaceAllCatalog(
        subjects: List<LearnSubjectEntity>,
        paths: List<LearnPathEntity>,
        lessons: List<LearnLessonEntity>,
        dailyWords: List<LearnDailyWordEntity>,
        crosswords: List<LearnCrosswordEntity>
    ) {
        clearSubjects()
        clearPaths()
        clearLessons()
        clearDailyWords()
        clearCrosswords()
        insertSubjects(subjects)
        insertPaths(paths)
        insertLessons(lessons)
        insertDailyWords(dailyWords)
        insertCrosswords(crosswords)
    }
}
