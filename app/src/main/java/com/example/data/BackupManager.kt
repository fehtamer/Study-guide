package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class BackupSnapshot(
    val stats: PlayerStatsEntity?,
    val quests: List<QuestEntity>,
    val rewards: List<RewardItemEntity>,
    val redemptions: List<RedemptionEntity>,
    val courses: List<CourseEntity>
)

object BackupManager {
    fun exportJson(snapshot: BackupSnapshot): String {
        val root = JSONObject()
        root.put("app", "StudyQuest")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        snapshot.stats?.let { s ->
            val statsObj = JSONObject()
            statsObj.put("totalXp", s.totalXp)
            statsObj.put("currentLevel", s.currentLevel)
            statsObj.put("currentLevelXp", s.currentLevelXp)
            statsObj.put("coins", s.coins)
            statsObj.put("streakDays", s.streakDays)
            statsObj.put("lastActiveEpochDay", s.lastActiveEpochDay)
            statsObj.put("questsCompletedToday", s.questsCompletedToday)
            statsObj.put("lastQuestEpochDay", s.lastQuestEpochDay)
            statsObj.put("totalFocusMinutes", s.totalFocusMinutes)
            statsObj.put("totalQuestsCompleted", s.totalQuestsCompleted)
            statsObj.put("categoryCountsJson", s.categoryCountsJson)
            root.put("playerStats", statsObj)
        }

        val questsArr = JSONArray()
        snapshot.quests.forEach { q ->
            questsArr.put(
                JSONObject()
                    .put("title", q.title)
                    .put("category", q.category)
                    .put("difficulty", q.difficulty)
                    .put("isDailyRecurring", q.isDailyRecurring)
                    .put("isCompletedToday", q.isCompletedToday)
                    .put("lastCompletedEpochDay", q.lastCompletedEpochDay)
                    .put("createdAt", q.createdAt)
            )
        }
        root.put("quests", questsArr)

        val rewardsArr = JSONArray()
        snapshot.rewards.forEach { r ->
            rewardsArr.put(
                JSONObject()
                    .put("title", r.title)
                    .put("description", r.description)
                    .put("costCoins", r.costCoins)
                    .put("iconKey", r.iconKey)
                    .put("isDefault", r.isDefault)
                    .put("createdAt", r.createdAt)
            )
        }
        root.put("rewards", rewardsArr)

        val redemptionsArr = JSONArray()
        snapshot.redemptions.forEach { rd ->
            redemptionsArr.put(
                JSONObject()
                    .put("rewardTitle", rd.rewardTitle)
                    .put("costCoins", rd.costCoins)
                    .put("redeemedAt", rd.redeemedAt)
            )
        }
        root.put("redemptions", redemptionsArr)

        val coursesArr = JSONArray()
        snapshot.courses.forEach { c ->
            coursesArr.put(
                JSONObject()
                    .put("courseTitle", c.courseTitle)
                    .put("sourceFileName", c.sourceFileName)
                    .put("createdAt", c.createdAt)
                    .put("levelsJson", c.levelsJson)
                    .put("unlockedLevelNumber", c.unlockedLevelNumber)
                    .put("completedLevelsJson", c.completedLevelsJson)
            )
        }
        root.put("courses", coursesArr)

        return root.toString(2)
    }

    fun importJson(jsonText: String): BackupSnapshot {
        val root = JSONObject(jsonText)
        require(root.optString("app") == "StudyQuest") { "Invalid StudyQuest backup file." }

        val statsObj = root.optJSONObject("playerStats")
        val stats = statsObj?.let { s ->
            PlayerStatsEntity(
                id = 1,
                totalXp = s.optInt("totalXp", 0),
                currentLevel = s.optInt("currentLevel", 1).coerceAtLeast(1),
                currentLevelXp = s.optInt("currentLevelXp", 0).coerceAtLeast(0),
                coins = s.optInt("coins", 50).coerceAtLeast(0),
                streakDays = s.optInt("streakDays", 1).coerceAtLeast(1),
                lastActiveEpochDay = s.optLong("lastActiveEpochDay", 0L),
                questsCompletedToday = s.optInt("questsCompletedToday", 0),
                lastQuestEpochDay = s.optLong("lastQuestEpochDay", 0L),
                totalFocusMinutes = s.optInt("totalFocusMinutes", 0),
                totalQuestsCompleted = s.optInt("totalQuestsCompleted", 0),
                categoryCountsJson = s.optString("categoryCountsJson", "{}")
            )
        }

        val questsArr = root.optJSONArray("quests") ?: JSONArray()
        val quests = (0 until questsArr.length()).map { i ->
            val q = questsArr.getJSONObject(i)
            QuestEntity(
                title = q.getString("title"),
                category = q.optString("category", QuestCategory.STUDY.name),
                difficulty = q.optString("difficulty", QuestDifficulty.MEDIUM.name),
                isDailyRecurring = q.optBoolean("isDailyRecurring", true),
                isCompletedToday = q.optBoolean("isCompletedToday", false),
                lastCompletedEpochDay = q.optLong("lastCompletedEpochDay", 0L),
                createdAt = q.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val rewardsArr = root.optJSONArray("rewards") ?: JSONArray()
        val rewards = (0 until rewardsArr.length()).map { i ->
            val r = rewardsArr.getJSONObject(i)
            RewardItemEntity(
                title = r.getString("title"),
                description = r.optString("description", ""),
                costCoins = r.optInt("costCoins", 25).coerceAtLeast(1),
                iconKey = r.optString("iconKey", "star"),
                isDefault = r.optBoolean("isDefault", false),
                createdAt = r.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val redemptionsArr = root.optJSONArray("redemptions") ?: JSONArray()
        val redemptions = (0 until redemptionsArr.length()).map { i ->
            val rd = redemptionsArr.getJSONObject(i)
            RedemptionEntity(
                rewardTitle = rd.getString("rewardTitle"),
                costCoins = rd.optInt("costCoins", 0),
                redeemedAt = rd.optLong("redeemedAt", System.currentTimeMillis())
            )
        }

        val coursesArr = root.optJSONArray("courses") ?: JSONArray()
        val courses = (0 until coursesArr.length()).map { i ->
            val c = coursesArr.getJSONObject(i)
            CourseEntity(
                courseTitle = c.getString("courseTitle"),
                sourceFileName = c.optString("sourceFileName", "Imported.pdf"),
                createdAt = c.optLong("createdAt", System.currentTimeMillis()),
                levelsJson = c.getString("levelsJson"),
                unlockedLevelNumber = c.optInt("unlockedLevelNumber", 1).coerceAtLeast(1),
                completedLevelsJson = c.optString("completedLevelsJson", "[]")
            )
        }

        return BackupSnapshot(
            stats = stats,
            quests = quests,
            rewards = rewards,
            redemptions = redemptions,
            courses = courses
        )
    }
}
