package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackupManager
import com.example.data.BackupSnapshot
import com.example.data.CourseJsonCodec
import com.example.data.PlayerRank
import com.example.data.PlayerStatsEntity
import com.example.data.QuestCategory
import com.example.data.QuestDifficulty
import com.example.data.QuestEntity
import com.example.data.RpgProgression
import com.example.data.StudyQuestRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app_name is StudyQuest`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("StudyQuest", appName)
    }

    @Test
    fun `rpg progression rank and streak multiplier work accurately`() {
        assertEquals(PlayerRank.NOVICE, PlayerRank.forLevel(1))
        assertEquals(PlayerRank.APPRENTICE, PlayerRank.forLevel(3))
        assertEquals(PlayerRank.SCHOLAR, PlayerRank.forLevel(6))
        assertEquals(PlayerRank.ALCHEMIST, PlayerRank.forLevel(10))
        assertEquals(PlayerRank.MASTER, PlayerRank.forLevel(15))

        assertEquals(100, RpgProgression.xpForNextLevel(1))
        assertEquals(150, RpgProgression.xpForNextLevel(2))
        assertEquals(1.25, RpgProgression.streakMultiplier(5), 0.001)
        assertEquals(1.50, RpgProgression.streakMultiplier(20), 0.001)
        assertEquals(150, RpgProgression.applyMultiplier(100, 10))
    }

    @Test
    fun `course json codec parses structured gemini output cleanly`() {
        val sampleJson = """
            {
              "courseTitle": "Quantum Mechanics Basics",
              "levels": [
                {
                  "levelNumber": 1,
                  "title": "Wave-Particle Duality",
                  "difficulty": "Easy",
                  "xpReward": 25,
                  "coinReward": 10,
                  "studyGuide": {
                    "summary": "Light and matter exhibit both wave and particle properties.",
                    "keyPoints": ["de Broglie wavelength", "Double-slit interference"],
                    "definitions": [{"term": "Photon", "meaning": "A discrete packet of electromagnetic energy."}]
                  },
                  "quiz": [
                    {
                      "question": "Which experiment demonstrates wave interference of electrons?",
                      "options": ["Double-slit", "Millikan oil drop", "Rutherford scattering", "Stern-Gerlach"],
                      "correctIndex": 0,
                      "explanation": "Electrons produce an interference pattern through two slits."
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val (title, levels) = CourseJsonCodec.parseCoursePayload(sampleJson)
        assertEquals("Quantum Mechanics Basics", title)
        assertEquals(1, levels.size)
        assertEquals(QuestDifficulty.EASY, levels.first().difficulty)
        assertEquals("Photon", levels.first().studyGuide.definitions.first().term)
        assertEquals(0, levels.first().quiz.first().correctIndex)

        val serialized = CourseJsonCodec.serializeLevels(levels)
        val roundTripped = CourseJsonCodec.deserializeLevels(serialized)
        assertEquals(levels, roundTripped)
    }

    @Test
    fun `backup manager exports and imports snapshot faithfully`() {
        val snapshot = BackupSnapshot(
            stats = PlayerStatsEntity(
                totalXp = 420,
                currentLevel = 4,
                currentLevelXp = 20,
                coins = 115,
                streakDays = 6,
                totalFocusMinutes = 75
            ),
            quests = listOf(
                QuestEntity(
                    title = "Solve 10 calculus integrals",
                    category = QuestCategory.STUDY.name,
                    difficulty = QuestDifficulty.HARD.name,
                    isDailyRecurring = false
                )
            ),
            rewards = StudyQuestRepository.starterRewards(),
            redemptions = emptyList(),
            courses = emptyList()
        )

        val json = BackupManager.exportJson(snapshot)
        assertTrue(json.contains("StudyQuest"))
        val restored = BackupManager.importJson(json)
        assertEquals(4, restored.stats?.currentLevel)
        assertEquals(115, restored.stats?.coins)
        assertEquals(1, restored.quests.size)
        assertEquals("Solve 10 calculus integrals", restored.quests.first().title)
        assertEquals(4, restored.rewards.size)
    }

    @Test
    fun `course json codec strips markdown code fences before parsing`() {
        val fenced = """
            ```json
            {
              "courseTitle": "Electrochemistry",
              "levels": [
                {
                  "levelNumber": 1,
                  "title": "Redox Foundations",
                  "difficulty": "Easy",
                  "xpReward": 25,
                  "coinReward": 10,
                  "studyGuide": {
                    "summary": "Oxidation involves loss of electrons.",
                    "keyPoints": ["OIL RIG"],
                    "definitions": [{"term": "Anode", "meaning": "Electrode where oxidation occurs."}]
                  },
                  "quiz": [
                    {
                      "question": "Where does oxidation occur?",
                      "options": ["Anode", "Cathode", "Salt bridge", "Electrolyte"],
                      "correctIndex": 0,
                      "explanation": "Oxidation occurs at the anode."
                    }
                  ]
                }
              ]
            }
            ```
        """.trimIndent()

        val (title, levels) = CourseJsonCodec.parseCoursePayload(fenced)
        assertEquals("Electrochemistry", title)
        assertEquals(1, levels.size)
    }

    @Test
    fun `detailed ai error formatter exposes wrapped cause and http code`() {
        val rootCause = IllegalStateException("App attestation failed with HTTP 403")
        val wrapped = RuntimeException("Something unexpected happened.", rootCause)
        val formatted = com.example.ai.PdfCourseGenerator.formatDetailedAiError(wrapped)
        assertTrue(formatted.contains("HTTP 403"))
        assertTrue(formatted.contains("IllegalStateException"))
        assertTrue(formatted.contains("App attestation failed"))
        assertTrue(formatted.contains("AppCheck"))
    }

    @Test
    fun `detailed ai error formatter reports finishReason for CourseParseException`() {
        val parseEx = com.example.ai.CourseParseException(
            message = "JSON parse error",
            finishReason = "MAX_TOKENS",
            finishMessage = "Reached token limit"
        )
        val formatted = com.example.ai.PdfCourseGenerator.formatDetailedAiError(parseEx)
        assertTrue(formatted.contains("FinishReason: MAX_TOKENS"))
        assertTrue(formatted.contains("Reached token limit"))
    }

    @Test
    fun `course json codec parses and serializes flashcards and visual breakdowns`() {
        val raw = """
            {
              "courseTitle": "Organic Chemistry Visuals",
              "levels": [
                {
                  "levelNumber": 1,
                  "title": "Orbital Hybridization",
                  "difficulty": "Medium",
                  "xpReward": 50,
                  "coinReward": 20,
                  "studyGuide": {
                    "summary": "Carbon mixes s and p orbitals.",
                    "keyPoints": ["sp3 is tetrahedral 109.5 deg"],
                    "definitions": [{"term": "Sigma bond", "meaning": "Head-on orbital overlap."}]
                  },
                  "visualBreakdowns": [
                    {
                      "title": "Methane Tetrahedral Geometry",
                      "visualType": "Molecule",
                      "description": "Four sp3 hybrid lobes pointing at 109.5 degrees.",
                      "keyTakeaway": "Minimizes electron pair repulsion in 3D space."
                    }
                  ],
                  "flashcards": [
                    {
                      "front": "Bond angle of sp3 carbon?",
                      "back": "109.5 degrees (tetrahedral)",
                      "tag": "Visual"
                    },
                    {
                      "front": "Hybridization formula from steric number?",
                      "back": "Steric number = sigma bonds + lone pairs",
                      "tag": "Formula"
                    }
                  ],
                  "quiz": [
                    {
                      "question": "What geometry corresponds to sp3?",
                      "options": ["Tetrahedral", "Linear", "Trigonal planar", "Octahedral"],
                      "correctIndex": 0,
                      "explanation": "Four sp3 orbitals adopt a tetrahedral shape."
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val (_, levels) = CourseJsonCodec.parseCoursePayload(raw)
        assertEquals(1, levels.size)
        val lvl = levels.first()
        assertEquals(1, lvl.visualBreakdowns.size)
        assertEquals("Molecule", lvl.visualBreakdowns.first().visualType)
        assertEquals(2, lvl.flashcards.size)
        assertEquals(com.example.data.FlashcardTag.VISUAL, lvl.flashcards.first().tag)
        assertEquals(com.example.data.FlashcardTag.FORMULA, lvl.flashcards[1].tag)

        val serialized = CourseJsonCodec.serializeLevels(levels)
        val restored = CourseJsonCodec.deserializeLevels(serialized)
        assertEquals(levels, restored)
    }
}
