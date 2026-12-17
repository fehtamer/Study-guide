package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_stats")
data class PlayerStatsEntity(
    @PrimaryKey val id: Int = 1,
    val totalXp: Int = 0,
    val currentLevel: Int = 1,
    val currentLevelXp: Int = 0,
    val coins: Int = 50,
    val streakDays: Int = 1,
    val lastActiveEpochDay: Long = 0L,
    val questsCompletedToday: Int = 0,
    val lastQuestEpochDay: Long = 0L,
    val totalFocusMinutes: Int = 0,
    val totalQuestsCompleted: Int = 0,
    val categoryCountsJson: String = "{}"
)

@Entity(tableName = "quests")
data class QuestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val difficulty: String,
    val isDailyRecurring: Boolean,
    val isCompletedToday: Boolean = false,
    val lastCompletedEpochDay: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "rewards")
data class RewardItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val costCoins: Int,
    val iconKey: String = "star",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "redemptions")
data class RedemptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rewardTitle: String,
    val costCoins: Int,
    val redeemedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseTitle: String,
    val sourceFileName: String,
    val createdAt: Long = System.currentTimeMillis(),
    val levelsJson: String,
    val unlockedLevelNumber: Int = 1,
    val completedLevelsJson: String = "[]"
)
