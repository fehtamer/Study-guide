package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.min
import kotlin.math.roundToInt

enum class QuestCategory(val displayName: String) {
    STUDY("Study"),
    FITNESS("Fitness"),
    LANGUAGE("Language"),
    PROJECT("Project"),
    DAILY_HABIT("Daily Habit");

    companion object {
        fun fromString(value: String): QuestCategory =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true) }
                ?: STUDY
    }
}

enum class QuestDifficulty(
    val displayName: String,
    val baseXp: Int,
    val baseCoins: Int
) {
    EASY("Easy", 25, 10),
    MEDIUM("Medium", 50, 20),
    HARD("Hard", 100, 40);

    companion object {
        fun fromString(value: String): QuestDifficulty =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true) }
                ?: MEDIUM
    }
}

enum class PlayerRank(val title: String, val minLevel: Int) {
    NOVICE("Novice", 1),
    APPRENTICE("Apprentice", 3),
    SCHOLAR("Scholar", 6),
    ALCHEMIST("Alchemist", 10),
    MASTER("Master", 15);

    companion object {
        fun forLevel(level: Int): PlayerRank =
            entries.lastOrNull { level >= it.minLevel } ?: NOVICE
    }
}

object RpgProgression {
    fun xpForNextLevel(level: Int): Int = 100 + (level - 1).coerceAtLeast(0) * 50

    fun streakMultiplier(streakDays: Int): Double {
        val bonusSteps = min(streakDays.coerceAtLeast(0), 10)
        return 1.0 + bonusSteps * 0.05
    }

    fun applyMultiplier(baseXp: Int, streakDays: Int): Int =
        (baseXp * streakMultiplier(streakDays)).roundToInt()

    fun parseCategoryCounts(json: String): Map<QuestCategory, Int> {
        val map = mutableMapOf<QuestCategory, Int>()
        QuestCategory.entries.forEach { map[it] = 0 }
        if (json.isBlank()) return map
        return try {
            val obj = JSONObject(json)
            QuestCategory.entries.forEach { cat ->
                map[cat] = obj.optInt(cat.name, 0)
            }
            map
        } catch (_: Exception) {
            map
        }
    }

    fun serializeCategoryCounts(counts: Map<QuestCategory, Int>): String {
        val obj = JSONObject()
        QuestCategory.entries.forEach { cat ->
            obj.put(cat.name, counts[cat] ?: 0)
        }
        return obj.toString()
    }
}

enum class FlashcardTag(val displayName: String) {
    CONCEPT("Concept"),
    FORMULA("Formula"),
    VISUAL("Visual");

    companion object {
        fun fromString(value: String): FlashcardTag =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.displayName.equals(value, ignoreCase = true) }
                ?: CONCEPT
    }
}

data class FlashcardItem(
    val front: String,
    val back: String,
    val tag: FlashcardTag = FlashcardTag.CONCEPT
)

data class VisualBreakdown(
    val title: String,
    val visualType: String,
    val description: String,
    val keyTakeaway: String
)

data class DefinitionItem(
    val term: String,
    val meaning: String
)

data class StudyGuide(
    val summary: String,
    val keyPoints: List<String>,
    val definitions: List<DefinitionItem>
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class CourseLevel(
    val levelNumber: Int,
    val title: String,
    val difficulty: QuestDifficulty,
    val xpReward: Int,
    val coinReward: Int,
    val studyGuide: StudyGuide,
    val visualBreakdowns: List<VisualBreakdown> = emptyList(),
    val flashcards: List<FlashcardItem> = emptyList(),
    val quiz: List<QuizQuestion>
)

data class GeneratedCourse(
    val id: Long = 0,
    val courseTitle: String,
    val sourceFileName: String,
    val createdAt: Long,
    val levels: List<CourseLevel>,
    val unlockedLevelNumber: Int = 1,
    val completedLevels: Set<Int> = emptySet()
)

object CourseJsonCodec {
    private val CODE_FENCE_OPEN_REGEX = Regex("^\\s*```(?:json)?\\s*", RegexOption.IGNORE_CASE)
    private val CODE_FENCE_CLOSE_REGEX = Regex("\\s*```\\s*$")

    fun stripMarkdownCodeFences(rawText: String): String {
        var cleaned = rawText.trim()
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceFirst(CODE_FENCE_OPEN_REGEX, "")
            cleaned = cleaned.replaceFirst(CODE_FENCE_CLOSE_REGEX, "")
            cleaned = cleaned.trim()
        }
        val firstBrace = cleaned.indexOf('{')
        val lastBrace = cleaned.lastIndexOf('}')
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            cleaned = cleaned.substring(firstBrace, lastBrace + 1)
        }
        return cleaned
    }

    fun parseCoursePayload(rawJson: String): Pair<String, List<CourseLevel>> {
        val cleanedJson = stripMarkdownCodeFences(rawJson)
        val root = try {
            JSONObject(cleanedJson)
        } catch (e: Exception) {
            val preview = cleanedJson.take(120).replace("\n", " ")
            throw IllegalStateException(
                "JSON parse error (${cleanedJson.length} chars): ${e.message}. Preview: $preview",
                e
            )
        }
        val courseTitle = root.optString("courseTitle", "Untitled Study Tome").ifBlank { "Untitled Study Tome" }
        val levelsArray = root.getJSONArray("levels")
        val levels = (0 until levelsArray.length()).map { idx ->
            val obj = levelsArray.getJSONObject(idx)
            val guideObj = obj.getJSONObject("studyGuide")
            val keyPointsArray = guideObj.optJSONArray("keyPoints") ?: JSONArray()
            val keyPoints = (0 until keyPointsArray.length()).map { k -> keyPointsArray.getString(k) }

            val defsArray = guideObj.optJSONArray("definitions") ?: JSONArray()
            val definitions = (0 until defsArray.length()).map { d ->
                val defObj = defsArray.getJSONObject(d)
                DefinitionItem(
                    term = defObj.optString("term", ""),
                    meaning = defObj.optString("meaning", "")
                )
            }

            val visualsArray = obj.optJSONArray("visualBreakdowns") ?: JSONArray()
            val visualBreakdowns = (0 until visualsArray.length()).map { v ->
                val vObj = visualsArray.getJSONObject(v)
                VisualBreakdown(
                    title = vObj.optString("title", "Visual Analysis"),
                    visualType = vObj.optString("visualType", "Diagram"),
                    description = vObj.optString("description", ""),
                    keyTakeaway = vObj.optString("keyTakeaway", "")
                )
            }

            val cardsArray = obj.optJSONArray("flashcards") ?: JSONArray()
            val flashcards = (0 until cardsArray.length()).map { c ->
                val cObj = cardsArray.getJSONObject(c)
                FlashcardItem(
                    front = cObj.optString("front", ""),
                    back = cObj.optString("back", ""),
                    tag = FlashcardTag.fromString(cObj.optString("tag", "Concept"))
                )
            }

            val quizArray = obj.optJSONArray("quiz") ?: JSONArray()
            val quiz = (0 until quizArray.length()).map { q ->
                val qObj = quizArray.getJSONObject(q)
                val optsArray = qObj.optJSONArray("options") ?: JSONArray()
                val options = (0 until optsArray.length()).map { o -> optsArray.getString(o) }
                QuizQuestion(
                    question = qObj.optString("question", ""),
                    options = options,
                    correctIndex = qObj.optInt("correctIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0)),
                    explanation = qObj.optString("explanation", "")
                )
            }

            CourseLevel(
                levelNumber = obj.optInt("levelNumber", idx + 1),
                title = obj.optString("title", "Level ${idx + 1}"),
                difficulty = QuestDifficulty.fromString(obj.optString("difficulty", "Medium")),
                xpReward = obj.optInt("xpReward", 50).coerceAtLeast(10),
                coinReward = obj.optInt("coinReward", 20).coerceAtLeast(5),
                studyGuide = StudyGuide(
                    summary = guideObj.optString("summary", ""),
                    keyPoints = keyPoints,
                    definitions = definitions
                ),
                visualBreakdowns = visualBreakdowns,
                flashcards = flashcards,
                quiz = quiz
            )
        }.sortedBy { it.levelNumber }
        return courseTitle to levels
    }

    fun serializeLevels(levels: List<CourseLevel>): String {
        val arr = JSONArray()
        levels.forEach { lvl ->
            val obj = JSONObject()
            obj.put("levelNumber", lvl.levelNumber)
            obj.put("title", lvl.title)
            obj.put("difficulty", lvl.difficulty.displayName)
            obj.put("xpReward", lvl.xpReward)
            obj.put("coinReward", lvl.coinReward)

            val guideObj = JSONObject()
            guideObj.put("summary", lvl.studyGuide.summary)
            guideObj.put("keyPoints", JSONArray(lvl.studyGuide.keyPoints))
            val defsArr = JSONArray()
            lvl.studyGuide.definitions.forEach { def ->
                defsArr.put(JSONObject().put("term", def.term).put("meaning", def.meaning))
            }
            guideObj.put("definitions", defsArr)
            obj.put("studyGuide", guideObj)

            val visualsArr = JSONArray()
            lvl.visualBreakdowns.forEach { v ->
                visualsArr.put(
                    JSONObject()
                        .put("title", v.title)
                        .put("visualType", v.visualType)
                        .put("description", v.description)
                        .put("keyTakeaway", v.keyTakeaway)
                )
            }
            obj.put("visualBreakdowns", visualsArr)

            val cardsArr = JSONArray()
            lvl.flashcards.forEach { c ->
                cardsArr.put(
                    JSONObject()
                        .put("front", c.front)
                        .put("back", c.back)
                        .put("tag", c.tag.displayName)
                )
            }
            obj.put("flashcards", cardsArr)

            val quizArr = JSONArray()
            lvl.quiz.forEach { q ->
                val qObj = JSONObject()
                qObj.put("question", q.question)
                qObj.put("options", JSONArray(q.options))
                qObj.put("correctIndex", q.correctIndex)
                qObj.put("explanation", q.explanation)
                quizArr.put(qObj)
            }
            obj.put("quiz", quizArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun deserializeLevels(levelsJson: String): List<CourseLevel> {
        return try {
            val wrapped = JSONObject().put("courseTitle", "Course").put("levels", JSONArray(levelsJson))
            parseCoursePayload(wrapped.toString()).second
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeCompletedSet(completed: Set<Int>): String = JSONArray(completed.toList()).toString()

    fun deserializeCompletedSet(json: String): Set<Int> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { arr.getInt(it) }.toSet()
        } catch (_: Exception) {
            emptySet()
        }
    }
}
