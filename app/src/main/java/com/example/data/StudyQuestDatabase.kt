package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import java.time.LocalDate

@Database(
    entities = [
        PlayerStatsEntity::class,
        QuestEntity::class,
        RewardItemEntity::class,
        RedemptionEntity::class,
        CourseEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class StudyQuestDatabase : RoomDatabase() {
    abstract fun dao(): StudyQuestDao

    companion object {
        @Volatile
        private var INSTANCE: StudyQuestDatabase? = null

        fun getInstance(context: Context): StudyQuestDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudyQuestDatabase::class.java,
                    "studyquest.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class StudyQuestRepository(private val dao: StudyQuestDao) {
    val playerStatsFlow = dao.observePlayerStats()
    val questsFlow = dao.observeQuests()
    val rewardsFlow = dao.observeRewards()
    val redemptionsFlow = dao.observeRedemptions()
    val coursesFlow = dao.observeCourses()

    suspend fun ensureSeeded(todayEpochDay: Long = LocalDate.now().toEpochDay()) {
        val existingStats = dao.getPlayerStats()
        if (existingStats == null) {
            dao.upsertPlayerStats(
                PlayerStatsEntity(
                    id = 1,
                    totalXp = 0,
                    currentLevel = 1,
                    currentLevelXp = 0,
                    coins = 50,
                    streakDays = 1,
                    lastActiveEpochDay = todayEpochDay,
                    questsCompletedToday = 0,
                    lastQuestEpochDay = todayEpochDay,
                    totalFocusMinutes = 0,
                    totalQuestsCompleted = 0,
                    categoryCountsJson = RpgProgression.serializeCategoryCounts(emptyMap())
                )
            )
        } else {
            // Check daily reset & streak continuity
            dao.resetStaleDailyQuests(todayEpochDay)
            val daysSinceActive = todayEpochDay - existingStats.lastActiveEpochDay
            val updatedStreak = when {
                existingStats.lastActiveEpochDay == 0L -> 1
                daysSinceActive == 0L -> existingStats.streakDays
                daysSinceActive == 1L -> existingStats.streakDays + 1
                else -> 1
            }
            val resetDailyCount = if (existingStats.lastQuestEpochDay < todayEpochDay) 0 else existingStats.questsCompletedToday
            if (updatedStreak != existingStats.streakDays ||
                existingStats.lastActiveEpochDay != todayEpochDay ||
                resetDailyCount != existingStats.questsCompletedToday
            ) {
                dao.upsertPlayerStats(
                    existingStats.copy(
                        streakDays = updatedStreak,
                        lastActiveEpochDay = todayEpochDay,
                        questsCompletedToday = resetDailyCount,
                        lastQuestEpochDay = todayEpochDay
                    )
                )
            }
        }

        if (dao.getAllQuests().isEmpty()) {
            dao.insertQuests(starterQuests())
        }
        if (dao.getAllRewards().isEmpty()) {
            dao.insertRewards(starterRewards())
        }
    }

    suspend fun getOrCreateStats(todayEpochDay: Long = LocalDate.now().toEpochDay()): PlayerStatsEntity {
        ensureSeeded(todayEpochDay)
        return dao.getPlayerStats()!!
    }

    suspend fun saveStats(stats: PlayerStatsEntity) = dao.upsertPlayerStats(stats)

    suspend fun addQuest(quest: QuestEntity) = dao.insertQuest(quest)
    suspend fun updateQuest(quest: QuestEntity) = dao.updateQuest(quest)
    suspend fun deleteQuest(id: Long) = dao.deleteQuestById(id)

    suspend fun addReward(reward: RewardItemEntity) = dao.insertReward(reward)
    suspend fun deleteReward(id: Long) = dao.deleteRewardById(id)
    suspend fun recordRedemption(redemption: RedemptionEntity) = dao.insertRedemption(redemption)

    suspend fun saveCourse(course: CourseEntity): Long = dao.insertCourse(course)
    suspend fun updateCourse(course: CourseEntity) = dao.updateCourse(course)
    suspend fun deleteCourse(id: Long) = dao.deleteCourseById(id)

    suspend fun getSnapshot() = BackupSnapshot(
        stats = dao.getPlayerStats(),
        quests = dao.getAllQuests(),
        rewards = dao.getAllRewards(),
        redemptions = dao.getAllRedemptions(),
        courses = dao.getAllCourses()
    )

    suspend fun restoreSnapshot(snapshot: BackupSnapshot) {
        dao.clearAllTablesData()
        snapshot.stats?.let { dao.upsertPlayerStats(it.copy(id = 1)) }
        if (snapshot.quests.isNotEmpty()) dao.insertQuests(snapshot.quests)
        if (snapshot.rewards.isNotEmpty()) dao.insertRewards(snapshot.rewards)
        if (snapshot.redemptions.isNotEmpty()) dao.insertRedemptions(snapshot.redemptions)
        if (snapshot.courses.isNotEmpty()) {
            snapshot.courses.forEach { dao.insertCourse(it) }
        }
        ensureSeeded()
    }

    suspend fun resetAllProgress(todayEpochDay: Long = LocalDate.now().toEpochDay()) {
        dao.clearAllTablesData()
        dao.upsertPlayerStats(
            PlayerStatsEntity(
                id = 1,
                totalXp = 0,
                currentLevel = 1,
                currentLevelXp = 0,
                coins = 50,
                streakDays = 1,
                lastActiveEpochDay = todayEpochDay,
                questsCompletedToday = 0,
                lastQuestEpochDay = todayEpochDay,
                totalFocusMinutes = 0,
                totalQuestsCompleted = 0,
                categoryCountsJson = RpgProgression.serializeCategoryCounts(emptyMap())
            )
        )
        dao.insertQuests(starterQuests())
        dao.insertRewards(starterRewards())
    }

    companion object {
        fun starterQuests(): List<QuestEntity> {
            val now = System.currentTimeMillis()
            return listOf(
                QuestEntity(
                    title = "Review lecture notes & summarize key concepts",
                    category = QuestCategory.STUDY.name,
                    difficulty = QuestDifficulty.MEDIUM.name,
                    isDailyRecurring = true,
                    createdAt = now - 5000
                ),
                QuestEntity(
                    title = "20-minute mobility & core workout",
                    category = QuestCategory.FITNESS.name,
                    difficulty = QuestDifficulty.EASY.name,
                    isDailyRecurring = true,
                    createdAt = now - 4000
                ),
                QuestEntity(
                    title = "Practice 15 flashcards in target language",
                    category = QuestCategory.LANGUAGE.name,
                    difficulty = QuestDifficulty.EASY.name,
                    isDailyRecurring = true,
                    createdAt = now - 3000
                ),
                QuestEntity(
                    title = "Ship one milestone on portfolio project",
                    category = QuestCategory.PROJECT.name,
                    difficulty = QuestDifficulty.HARD.name,
                    isDailyRecurring = false,
                    createdAt = now - 2000
                ),
                QuestEntity(
                    title = "Clear desk & plan tomorrow's top 3 goals",
                    category = QuestCategory.DAILY_HABIT.name,
                    difficulty = QuestDifficulty.EASY.name,
                    isDailyRecurring = true,
                    createdAt = now - 1000
                )
            )
        }

        fun starterRewards(): List<RewardItemEntity> {
            val now = System.currentTimeMillis()
            return listOf(
                RewardItemEntity(
                    title = "Coffee Break",
                    description = "Treat yourself to a favorite café drink or snack.",
                    costCoins = 25,
                    iconKey = "coffee",
                    isDefault = true,
                    createdAt = now - 4000
                ),
                RewardItemEntity(
                    title = "Watch an Episode",
                    description = "Guilt-free stream of one episode from your watchlist.",
                    costCoins = 40,
                    iconKey = "tv",
                    isDefault = true,
                    createdAt = now - 3000
                ),
                RewardItemEntity(
                    title = "1 Hour Gaming",
                    description = "Uninterrupted boss battle or co-op session.",
                    costCoins = 75,
                    iconKey = "gamepad",
                    isDefault = true,
                    createdAt = now - 2000
                ),
                RewardItemEntity(
                    title = "Skip a Minor Chore",
                    description = "Defer one non-urgent errand without guilt.",
                    costCoins = 100,
                    iconKey = "ticket",
                    isDefault = true,
                    createdAt = now - 1000
                )
            )
        }
    }
}
