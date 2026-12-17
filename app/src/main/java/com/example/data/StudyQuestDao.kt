package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyQuestDao {
    @Query("SELECT * FROM player_stats WHERE id = 1")
    fun observePlayerStats(): Flow<PlayerStatsEntity?>

    @Query("SELECT * FROM player_stats WHERE id = 1")
    suspend fun getPlayerStats(): PlayerStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayerStats(stats: PlayerStatsEntity)

    @Query("SELECT * FROM quests ORDER BY isCompletedToday ASC, createdAt DESC")
    fun observeQuests(): Flow<List<QuestEntity>>

    @Query("SELECT * FROM quests")
    suspend fun getAllQuests(): List<QuestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuest(quest: QuestEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuests(quests: List<QuestEntity>)

    @Update
    suspend fun updateQuest(quest: QuestEntity)

    @Query("DELETE FROM quests WHERE id = :id")
    suspend fun deleteQuestById(id: Long)

    @Query("UPDATE quests SET isCompletedToday = 0 WHERE isDailyRecurring = 1 AND lastCompletedEpochDay < :todayEpochDay AND isCompletedToday = 1")
    suspend fun resetStaleDailyQuests(todayEpochDay: Long)

    @Query("SELECT * FROM rewards ORDER BY costCoins ASC, createdAt ASC")
    fun observeRewards(): Flow<List<RewardItemEntity>>

    @Query("SELECT * FROM rewards")
    suspend fun getAllRewards(): List<RewardItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReward(reward: RewardItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRewards(rewards: List<RewardItemEntity>)

    @Query("DELETE FROM rewards WHERE id = :id")
    suspend fun deleteRewardById(id: Long)

    @Query("SELECT * FROM redemptions ORDER BY redeemedAt DESC")
    fun observeRedemptions(): Flow<List<RedemptionEntity>>

    @Query("SELECT * FROM redemptions ORDER BY redeemedAt DESC")
    suspend fun getAllRedemptions(): List<RedemptionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRedemption(redemption: RedemptionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRedemptions(redemptions: List<RedemptionEntity>)

    @Query("SELECT * FROM courses ORDER BY createdAt DESC")
    fun observeCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses ORDER BY createdAt DESC")
    suspend fun getAllCourses(): List<CourseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourse(course: CourseEntity): Long

    @Update
    suspend fun updateCourse(course: CourseEntity)

    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun deleteCourseById(id: Long)

    @Query("DELETE FROM quests")
    suspend fun clearQuests()

    @Query("DELETE FROM rewards")
    suspend fun clearRewards()

    @Query("DELETE FROM redemptions")
    suspend fun clearRedemptions()

    @Query("DELETE FROM courses")
    suspend fun clearCourses()

    @Transaction
    suspend fun clearAllTablesData() {
        clearQuests()
        clearRewards()
        clearRedemptions()
        clearCourses()
    }
}
