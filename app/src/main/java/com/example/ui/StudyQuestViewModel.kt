package com.example.ui

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MAX_PDF_BYTES
import com.example.ai.PdfCourseGenerator
import com.example.data.BackupManager
import com.example.data.CourseEntity
import com.example.data.CourseJsonCodec
import com.example.data.GeneratedCourse
import com.example.data.PlayerRank
import com.example.data.PlayerStatsEntity
import com.example.data.QuestCategory
import com.example.data.QuestDifficulty
import com.example.data.QuestEntity
import com.example.data.RedemptionEntity
import com.example.data.RewardItemEntity
import com.example.data.RpgProgression
import com.example.data.StudyQuestDatabase
import com.example.data.StudyQuestRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import kotlin.math.max

private const val TAG = "StudyQuestVM"

enum class BottomTab(val label: String) {
    HOME("Home"),
    QUESTS("Quests"),
    PDF_LAB("PDF Lab"),
    TIMER("Timer"),
    SHOP("Shop")
}

sealed interface PdfLabUiState {
    data object Idle : PdfLabUiState
    data class Generating(val fileName: String, val receivedChars: Int) : PdfLabUiState
    data class Error(val message: String) : PdfLabUiState
}

enum class TimerMode(val label: String, val defaultMinutes: Int) {
    FOCUS("Focus", 25),
    BREAK("Break", 5),
    CUSTOM("Custom", 45)
}

data class TimerUiState(
    val mode: TimerMode = TimerMode.FOCUS,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val customMinutes: Int = 45
)

data class RpgToastEvent(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val xpDelta: Int = 0,
    val coinDelta: Int = 0,
    val isWarning: Boolean = false
)

data class LevelUpEvent(
    val newLevel: Int,
    val newRank: PlayerRank
)

class StudyQuestViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StudyQuestRepository(
        StudyQuestDatabase.getInstance(application).dao()
    )
    private val pdfGenerator = PdfCourseGenerator()

    val playerStats: StateFlow<PlayerStatsEntity> = repository.playerStatsFlow
        .map { it ?: PlayerStatsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerStatsEntity())

    val quests: StateFlow<List<QuestEntity>> = repository.questsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rewards: StateFlow<List<RewardItemEntity>> = repository.rewardsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val redemptions: StateFlow<List<RedemptionEntity>> = repository.redemptionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val courses: StateFlow<List<GeneratedCourse>> = repository.coursesFlow
        .map { entities ->
            entities.map { entity ->
                GeneratedCourse(
                    id = entity.id,
                    courseTitle = entity.courseTitle,
                    sourceFileName = entity.sourceFileName,
                    createdAt = entity.createdAt,
                    levels = CourseJsonCodec.deserializeLevels(entity.levelsJson),
                    unlockedLevelNumber = entity.unlockedLevelNumber,
                    completedLevels = CourseJsonCodec.deserializeCompletedSet(entity.completedLevelsJson)
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTab = MutableStateFlow(BottomTab.HOME)
    val selectedTab: StateFlow<BottomTab> = _selectedTab.asStateFlow()

    private val _pdfLabState = MutableStateFlow<PdfLabUiState>(PdfLabUiState.Idle)
    val pdfLabState: StateFlow<PdfLabUiState> = _pdfLabState.asStateFlow()

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private val _toastEvent = MutableStateFlow<RpgToastEvent?>(null)
    val toastEvent: StateFlow<RpgToastEvent?> = _toastEvent.asStateFlow()

    private val _levelUpEvent = MutableStateFlow<LevelUpEvent?>(null)
    val levelUpEvent: StateFlow<LevelUpEvent?> = _levelUpEvent.asStateFlow()

    private val _activeCourseId = MutableStateFlow<Long?>(null)
    val activeCourseId: StateFlow<Long?> = _activeCourseId.asStateFlow()

    private val _activeLevelNumber = MutableStateFlow<Int?>(null)
    val activeLevelNumber: StateFlow<Int?> = _activeLevelNumber.asStateFlow()

    private var timerJob: Job? = null
    private var toastClearJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectTab(tab: BottomTab) {
        _selectedTab.value = tab
    }

    fun openCourse(courseId: Long, levelNumber: Int? = null) {
        _selectedTab.value = BottomTab.PDF_LAB
        _activeCourseId.value = courseId
        _activeLevelNumber.value = levelNumber
    }

    fun openLevel(levelNumber: Int) {
        _activeLevelNumber.value = levelNumber
    }

    fun closeLevel() {
        _activeLevelNumber.value = null
    }

    fun closeCourse() {
        _activeLevelNumber.value = null
        _activeCourseId.value = null
    }

    fun dismissToast() {
        _toastEvent.value = null
    }

    fun dismissLevelUp() {
        _levelUpEvent.value = null
    }

    fun dismissPdfError() {
        _pdfLabState.value = PdfLabUiState.Idle
    }

    private fun showToast(title: String, xpDelta: Int = 0, coinDelta: Int = 0, isWarning: Boolean = false) {
        toastClearJob?.cancel()
        _toastEvent.value = RpgToastEvent(
            title = title,
            xpDelta = xpDelta,
            coinDelta = coinDelta,
            isWarning = isWarning
        )
        toastClearJob = viewModelScope.launch {
            delay(3200L)
            _toastEvent.value = null
        }
    }

    private suspend fun awardXpAndCoins(
        baseXp: Int,
        coinsEarned: Int,
        toastTitle: String,
        incrementQuestsCategory: QuestCategory? = null,
        focusMinutesToAdd: Int = 0
    ) {
        val today = LocalDate.now().toEpochDay()
        val current = repository.getOrCreateStats(today)
        val boostedXp = RpgProgression.applyMultiplier(baseXp, current.streakDays)

        var level = current.currentLevel
        var levelXp = current.currentLevelXp + boostedXp
        var leveledUp = false

        while (levelXp >= RpgProgression.xpForNextLevel(level)) {
            levelXp -= RpgProgression.xpForNextLevel(level)
            level += 1
            leveledUp = true
        }

        val updatedCounts = RpgProgression.parseCategoryCounts(current.categoryCountsJson).toMutableMap()
        if (incrementQuestsCategory != null) {
            updatedCounts[incrementQuestsCategory] = (updatedCounts[incrementQuestsCategory] ?: 0) + 1
        }

        val newQuestsToday = if (incrementQuestsCategory != null) {
            (if (current.lastQuestEpochDay < today) 0 else current.questsCompletedToday) + 1
        } else {
            if (current.lastQuestEpochDay < today) 0 else current.questsCompletedToday
        }

        val updatedStats = current.copy(
            totalXp = current.totalXp + boostedXp,
            currentLevel = level,
            currentLevelXp = levelXp,
            coins = current.coins + coinsEarned,
            lastActiveEpochDay = today,
            questsCompletedToday = newQuestsToday,
            lastQuestEpochDay = today,
            totalFocusMinutes = current.totalFocusMinutes + focusMinutesToAdd,
            totalQuestsCompleted = current.totalQuestsCompleted + if (incrementQuestsCategory != null) 1 else 0,
            categoryCountsJson = RpgProgression.serializeCategoryCounts(updatedCounts)
        )
        repository.saveStats(updatedStats)
        showToast(toastTitle, xpDelta = boostedXp, coinDelta = coinsEarned)

        if (leveledUp) {
            _levelUpEvent.value = LevelUpEvent(
                newLevel = level,
                newRank = PlayerRank.forLevel(level)
            )
        }
    }

    // --- Quest CRUD ---
    fun saveQuest(
        editingQuest: QuestEntity?,
        title: String,
        category: QuestCategory,
        difficulty: QuestDifficulty,
        isDailyRecurring: Boolean
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            if (editingQuest == null) {
                repository.addQuest(
                    QuestEntity(
                        title = trimmed,
                        category = category.name,
                        difficulty = difficulty.name,
                        isDailyRecurring = isDailyRecurring
                    )
                )
                showToast("Quest added to your log")
            } else {
                repository.updateQuest(
                    editingQuest.copy(
                        title = trimmed,
                        category = category.name,
                        difficulty = difficulty.name,
                        isDailyRecurring = isDailyRecurring
                    )
                )
                showToast("Quest updated")
            }
        }
    }

    fun toggleQuestCompletion(quest: QuestEntity) {
        viewModelScope.launch {
            val today = LocalDate.now().toEpochDay()
            if (!quest.isCompletedToday) {
                val difficulty = QuestDifficulty.fromString(quest.difficulty)
                val category = QuestCategory.fromString(quest.category)
                repository.updateQuest(
                    quest.copy(
                        isCompletedToday = true,
                        lastCompletedEpochDay = today
                    )
                )
                awardXpAndCoins(
                    baseXp = difficulty.baseXp,
                    coinsEarned = difficulty.baseCoins,
                    toastTitle = "Quest Complete!",
                    incrementQuestsCategory = category
                )
            } else {
                repository.updateQuest(
                    quest.copy(isCompletedToday = false)
                )
                showToast("Quest unmarked", isWarning = true)
            }
        }
    }

    fun deleteQuest(quest: QuestEntity) {
        viewModelScope.launch {
            repository.deleteQuest(quest.id)
            showToast("Quest removed")
        }
    }

    // --- Shop & Rewards ---
    fun addCustomReward(title: String, description: String, costCoins: Int, iconKey: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.addReward(
                RewardItemEntity(
                    title = trimmed,
                    description = description.trim().ifBlank { "Custom real-life reward" },
                    costCoins = costCoins.coerceAtLeast(5),
                    iconKey = iconKey,
                    isDefault = false
                )
            )
            showToast("Added reward: $trimmed")
        }
    }

    fun deleteReward(reward: RewardItemEntity) {
        viewModelScope.launch {
            repository.deleteReward(reward.id)
        }
    }

    fun redeemReward(reward: RewardItemEntity) {
        viewModelScope.launch {
            val current = repository.getOrCreateStats()
            if (current.coins < reward.costCoins) {
                showToast("Need ${reward.costCoins - current.coins} more Coins!", isWarning = true)
                return@launch
            }
            repository.saveStats(current.copy(coins = current.coins - reward.costCoins))
            repository.recordRedemption(
                RedemptionEntity(
                    rewardTitle = reward.title,
                    costCoins = reward.costCoins
                )
            )
            showToast("Redeemed ${reward.title}!", coinDelta = -reward.costCoins)
        }
    }

    // --- Timer ---
    fun selectTimerMode(mode: TimerMode, customMinutesOverride: Int? = null) {
        timerJob?.cancel()
        val mins = when (mode) {
            TimerMode.FOCUS -> 25
            TimerMode.BREAK -> 5
            TimerMode.CUSTOM -> (customMinutesOverride ?: _timerState.value.customMinutes).coerceIn(1, 180)
        }
        _timerState.value = TimerUiState(
            mode = mode,
            totalSeconds = mins * 60,
            remainingSeconds = mins * 60,
            isRunning = false,
            customMinutes = if (mode == TimerMode.CUSTOM) mins else _timerState.value.customMinutes
        )
    }

    fun toggleTimer() {
        val current = _timerState.value
        if (current.isRunning) {
            timerJob?.cancel()
            _timerState.value = current.copy(isRunning = false)
        } else {
            if (current.remainingSeconds <= 0) {
                resetTimer()
            }
            _timerState.value = _timerState.value.copy(isRunning = true)
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_timerState.value.isRunning && _timerState.value.remainingSeconds > 0) {
                    delay(1000L)
                    val next = _timerState.value.remainingSeconds - 1
                    _timerState.value = _timerState.value.copy(remainingSeconds = next)
                    if (next <= 0) {
                        onTimerFinished()
                        break
                    }
                }
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        val current = _timerState.value
        _timerState.value = current.copy(
            remainingSeconds = current.totalSeconds,
            isRunning = false
        )
    }

    private suspend fun onTimerFinished() {
        val completed = _timerState.value
        _timerState.value = completed.copy(isRunning = false, remainingSeconds = completed.totalSeconds)
        val minutes = max(1, completed.totalSeconds / 60)
        if (completed.mode == TimerMode.BREAK) {
            showToast("Break complete! Ready for the next quest.")
        } else {
            val xpEarned = max(15, minutes * 2)
            val coinsEarned = max(5, (minutes / 5) * 4)
            awardXpAndCoins(
                baseXp = xpEarned,
                coinsEarned = coinsEarned,
                toastTitle = "$minutes min Focus Complete!",
                focusMinutesToAdd = minutes
            )
        }
    }

    // --- PDF Lab (Gemini AI Logic) ---
    fun processPdfUri(uri: Uri, contentResolver: ContentResolver) {
        viewModelScope.launch {
            val (fileName, declaredSize) = resolveFileMetadata(uri, contentResolver)
            val safeName = fileName ?: "StudyDocument.pdf"
            _pdfLabState.value = PdfLabUiState.Generating(fileName = safeName, receivedChars = 0)
            try {
                if (declaredSize != null && declaredSize > MAX_PDF_BYTES) {
                    val sizeMb = declaredSize / (1024.0 * 1024.0)
                    _pdfLabState.value = PdfLabUiState.Error(
                        "File '$safeName' is %.1f MB, which exceeds the 20 MB limit.".format(sizeMb)
                    )
                    return@launch
                }

                val pdfBytes = withContext(Dispatchers.IO) {
                    readPdfBytesSafely(uri, contentResolver, MAX_PDF_BYTES)
                }

                Log.d(TAG, "Loaded '$safeName': ${pdfBytes.size} bytes from URI=$uri")

                val generated = pdfGenerator.generateCourseFromPdf(
                    pdfBytes = pdfBytes,
                    fileName = safeName,
                    onStreamProgress = { chars ->
                        _pdfLabState.value = PdfLabUiState.Generating(
                            fileName = safeName,
                            receivedChars = chars
                        )
                    }
                )

                val entity = CourseEntity(
                    courseTitle = generated.courseTitle,
                    sourceFileName = safeName,
                    levelsJson = CourseJsonCodec.serializeLevels(generated.levels),
                    unlockedLevelNumber = 1,
                    completedLevelsJson = "[]"
                )
                val insertedId = repository.saveCourse(entity)
                _pdfLabState.value = PdfLabUiState.Idle
                _activeCourseId.value = insertedId
                _activeLevelNumber.value = 1
                showToast("Course forged: ${generated.levels.size} Levels!")
            } catch (e: TimeoutCancellationException) {
                val detail = PdfCourseGenerator.formatDetailedAiError(e)
                Log.e(TAG, "PDF generation timed out: $detail", e)
                _pdfLabState.value = PdfLabUiState.Error(
                    "Request timed out while analyzing '$safeName'.\n$detail"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val detail = PdfCourseGenerator.formatDetailedAiError(e)
                Log.e(TAG, "PDF course generation failed for '$safeName': $detail", e)
                _pdfLabState.value = PdfLabUiState.Error(detail)
            }
        }
    }

    fun completeCourseLevel(course: GeneratedCourse, levelNumber: Int, score: Int, totalQuestions: Int) {
        viewModelScope.launch {
            val level = course.levels.firstOrNull { it.levelNumber == levelNumber } ?: return@launch
            val alreadyDone = levelNumber in course.completedLevels
            val passed = totalQuestions == 0 || (score * 100 / totalQuestions) >= 60

            if (!passed) {
                showToast("Score 60%+ to clear Level $levelNumber!", isWarning = true)
                return@launch
            }

            val updatedCompleted = course.completedLevels + levelNumber
            val maxLevel = course.levels.maxOfOrNull { it.levelNumber } ?: levelNumber
            val nextUnlocked = max(course.unlockedLevelNumber, (levelNumber + 1).coerceAtMost(maxLevel))

            repository.updateCourse(
                CourseEntity(
                    id = course.id,
                    courseTitle = course.courseTitle,
                    sourceFileName = course.sourceFileName,
                    createdAt = course.createdAt,
                    levelsJson = CourseJsonCodec.serializeLevels(course.levels),
                    unlockedLevelNumber = nextUnlocked,
                    completedLevelsJson = CourseJsonCodec.serializeCompletedSet(updatedCompleted)
                )
            )

            if (!alreadyDone) {
                awardXpAndCoins(
                    baseXp = level.xpReward,
                    coinsEarned = level.coinReward,
                    toastTitle = "Level $levelNumber Cleared!",
                    incrementQuestsCategory = QuestCategory.STUDY
                )
            } else {
                showToast("Level $levelNumber reviewed!")
            }
        }
    }

    fun deleteCourse(course: GeneratedCourse) {
        viewModelScope.launch {
            if (_activeCourseId.value == course.id) {
                closeCourse()
            }
            repository.deleteCourse(course.id)
            showToast("Course removed")
        }
    }

    // --- Backup / Restore / Reset ---
    suspend fun buildExportJson(): String = withContext(Dispatchers.IO) {
        BackupManager.exportJson(repository.getSnapshot())
    }

    fun importBackupJson(jsonText: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            try {
                val snapshot = withContext(Dispatchers.Default) {
                    BackupManager.importJson(jsonText)
                }
                repository.restoreSnapshot(snapshot)
                showToast("Backup restored successfully!")
                onResult(Result.success(Unit))
            } catch (e: Exception) {
                Log.e(TAG, "Backup import failed", e)
                onResult(Result.failure(e))
            }
        }
    }

    fun resetAllProgress() {
        viewModelScope.launch {
            timerJob?.cancel()
            _timerState.value = TimerUiState()
            closeCourse()
            repository.resetAllProgress()
            showToast("Progress reset to Level 1", isWarning = true)
        }
    }

    private fun resolveFileMetadata(uri: Uri, contentResolver: ContentResolver): Pair<String?, Long?> {
        var displayName: String? = null
        var sizeBytes: Long? = null
        runCatching {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) {
                        displayName = cursor.getString(nameIdx)
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
        }
        return (displayName ?: uri.lastPathSegment) to sizeBytes
    }

    private fun readPdfBytesSafely(
        uri: Uri,
        contentResolver: ContentResolver,
        maxBytes: Int
    ): ByteArray {
        val inputStream = contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("ContentResolver.openInputStream returned null for URI: $uri")
        return inputStream.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                    throw IllegalArgumentException(
                        "PDF size exceeds the 20 MB limit ($total bytes read)."
                    )
                }
                out.write(buffer, 0, read)
            }
            val bytes = out.toByteArray()
            if (bytes.isEmpty()) {
                throw IllegalArgumentException("Selected PDF file is empty (0 bytes).")
            }
            bytes
        }
    }
}
