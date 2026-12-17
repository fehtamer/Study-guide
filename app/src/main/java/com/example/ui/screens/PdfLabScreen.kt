package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CourseLevel
import com.example.data.FlashcardItem
import com.example.data.FlashcardTag
import com.example.data.GeneratedCourse
import com.example.data.VisualBreakdown
import com.example.ui.PdfLabUiState
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.RpgCard
import com.example.ui.theme.StudyQuestThemeExtras

@Composable
fun PdfLabScreen(
    courses: List<GeneratedCourse>,
    pdfLabState: PdfLabUiState,
    activeCourseId: Long?,
    activeLevelNumber: Int?,
    onProcessPdf: (android.net.Uri, android.content.ContentResolver) -> Unit,
    onDismissError: () -> Unit,
    onOpenCourse: (Long) -> Unit,
    onOpenLevel: (Int) -> Unit,
    onCloseLevel: () -> Unit,
    onCloseCourse: () -> Unit,
    onCompleteLevel: (GeneratedCourse, Int, Int, Int) -> Unit,
    onDeleteCourse: (GeneratedCourse) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCourse = courses.firstOrNull { it.id == activeCourseId }
    val activeLevel = activeCourse?.levels?.firstOrNull { it.levelNumber == activeLevelNumber }

    when {
        activeCourse != null && activeLevel != null -> {
            LevelStudyQuizView(
                course = activeCourse,
                level = activeLevel,
                isAlreadyCompleted = activeLevel.levelNumber in activeCourse.completedLevels,
                onBack = onCloseLevel,
                onClaimRewards = { score, total ->
                    onCompleteLevel(activeCourse, activeLevel.levelNumber, score, total)
                    onCloseLevel()
                },
                modifier = modifier
            )
        }

        activeCourse != null -> {
            CourseDetailView(
                course = activeCourse,
                onBack = onCloseCourse,
                onSelectLevel = onOpenLevel,
                modifier = modifier
            )
        }

        else -> {
            PdfLabHomeView(
                courses = courses,
                pdfLabState = pdfLabState,
                onProcessPdf = onProcessPdf,
                onDismissError = onDismissError,
                onOpenCourse = onOpenCourse,
                onDeleteCourse = onDeleteCourse,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun PdfLabHomeView(
    courses: List<GeneratedCourse>,
    pdfLabState: PdfLabUiState,
    onProcessPdf: (android.net.Uri, android.content.ContentResolver) -> Unit,
    onDismissError: () -> Unit,
    onOpenCourse: (Long) -> Unit,
    onDeleteCourse: (GeneratedCourse) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyQuestThemeExtras.colors
    val context = LocalContext.current
    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onProcessPdf(uri, context.contentResolver)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "PDF Alchemy Lab",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Transmute textbooks, slides & notes into 3–5 RPG levels",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            }
        }

        // Upload Tome Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, colors.labAccent.copy(alpha = 0.45f), MaterialTheme.shapes.large)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_pdf_alchemist),
                            contentDescription = "PDF Alchemist laboratory",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.1f),
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                )
                        )
                    }
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = colors.labAccent
                            )
                            Text(
                                text = "Gemini Multimodal Course Forge",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Visually reads PDF pages, graphs, spectra, molecules & notes up to 20 MB to build Study Guides, Visual Analyses, Interactive Flashcards & Quizzes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                        Button(
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            enabled = pdfLabState !is PdfLabUiState.Generating,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("upload_pdf_button")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Select PDF Document (.pdf)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Generating / Streaming status
        if (pdfLabState is PdfLabUiState.Generating) {
            item {
                RpgCard(borderColor = colors.labAccent) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = colors.labAccent,
                            strokeWidth = 2.5.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Analyzing \"${pdfLabState.fileName}\"...",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (pdfLabState.receivedChars > 0) {
                                    "Forging study levels (${pdfLabState.receivedChars} chars streamed)"
                                } else {
                                    "Reading PDF pages, diagrams & tables..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.labAccent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = colors.labAccent,
                        trackColor = MaterialTheme.colorScheme.background
                    )
                }
            }
        }

        // Error Card
        if (pdfLabState is PdfLabUiState.Error) {
            item {
                RpgCard(
                    borderColor = colors.danger,
                    backgroundColor = colors.dangerContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Generation error",
                            tint = colors.danger
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Could not generate course",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.danger
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            androidx.compose.foundation.text.selection.SelectionContainer {
                                Text(
                                    text = pdfLabState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("pdf_lab_error_text")
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onDismissError,
                        modifier = Modifier
                            .align(Alignment.End)
                            .height(48.dp)
                    ) {
                        Text("Dismiss")
                    }
                }
            }
        }

        // Saved Courses Header
        item {
            Text(
                text = "Generated Courses (${courses.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (courses.isEmpty()) {
            item {
                RpgCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(32.dp)
                        )
                        Column {
                            Text(
                                text = "No PDF courses forged yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Select any PDF above to generate a progressive RPG study campaign.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }
        } else {
            items(courses, key = { it.id }) { course ->
                val cleared = course.completedLevels.size
                val total = course.levels.size.coerceAtLeast(1)
                RpgCard(
                    onClick = { onOpenCourse(course.id) },
                    borderColor = colors.labAccent.copy(alpha = 0.35f),
                    modifier = Modifier.testTag("course_card_${course.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = course.courseTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${course.sourceFileName} • $cleared/$total Levels cleared",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onDeleteCourse(course) },
                            modifier = Modifier.testTag("delete_course_${course.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete course",
                                tint = colors.danger
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { cleared.toFloat() / total.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = colors.xpGlow,
                        trackColor = MaterialTheme.colorScheme.background
                    )
                }
            }
        }
    }
}

@Composable
private fun CourseDetailView(
    course: GeneratedCourse,
    onBack: () -> Unit,
    onSelectLevel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = StudyQuestThemeExtras.colors

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("back_from_course_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to PDF Lab"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.courseTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${course.completedLevels.size} of ${course.levels.size} Levels Mastered",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.xpGlow
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(course.levels, key = { it.levelNumber }) { level ->
                val isCompleted = level.levelNumber in course.completedLevels
                val isUnlocked = level.levelNumber <= course.unlockedLevelNumber || isCompleted
                RpgCard(
                    onClick = if (isUnlocked) {
                        { onSelectLevel(level.levelNumber) }
                    } else null,
                    borderColor = when {
                        isCompleted -> colors.xpGlow.copy(alpha = 0.55f)
                        isUnlocked -> colors.labAccent.copy(alpha = 0.6f)
                        else -> MaterialTheme.colorScheme.outline
                    },
                    modifier = Modifier
                        .alpha(if (isUnlocked) 1f else 0.55f)
                        .testTag("course_level_card_${level.levelNumber}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCompleted -> colors.xpContainer
                                        isUnlocked -> colors.labContainer
                                        else -> MaterialTheme.colorScheme.background
                                    }
                                )
                                .border(
                                    1.5.dp,
                                    when {
                                        isCompleted -> colors.xpGlow
                                        isUnlocked -> colors.labAccent
                                        else -> MaterialTheme.colorScheme.outline
                                    },
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    isCompleted -> Icons.Filled.CheckCircle
                                    isUnlocked -> Icons.Filled.PlayArrow
                                    else -> Icons.Filled.Lock
                                },
                                contentDescription = null,
                                tint = when {
                                    isCompleted -> colors.xpGlow
                                    isUnlocked -> colors.labAccent
                                    else -> colors.textMuted
                                }
                            )
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Level ${level.levelNumber}: ${level.title}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DifficultyBadge(difficulty = level.difficulty)
                                Text(
                                    text = "+${level.xpReward} XP • +${level.coinReward} C",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.coinGold
                                )
                            }
                            Text(
                                text = "${level.flashcards.size} Cards • ${level.visualBreakdowns.size} Visuals • ${level.quiz.size} Quiz Qs",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelStudyQuizView(
    course: GeneratedCourse,
    level: CourseLevel,
    isAlreadyCompleted: Boolean,
    onBack: () -> Unit,
    onClaimRewards: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val colors = StudyQuestThemeExtras.colors
    // 0 = Guide, 1 = Visuals, 2 = Flashcards, 3 = Quiz
    var activeSection by remember(level.levelNumber) { mutableIntStateOf(0) }
    val selectedAnswers = remember(level.levelNumber) { mutableStateMapOf<Int, Int>() }
    var quizSubmitted by remember(level.levelNumber) { mutableStateOf(false) }

    val totalQuestions = level.quiz.size
    val correctCount = level.quiz.indices.count { idx ->
        selectedAnswers[idx] == level.quiz[idx].correctIndex
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("back_from_level_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to course levels"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Level ${level.levelNumber}: ${level.title}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${course.courseTitle} • +${level.xpReward} XP",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.xpGlow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 4-tab mode bar: Guide, Visuals, Cards, Quiz
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeSection == 0,
                onClick = { activeSection = 0 },
                leadingIcon = {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                label = { Text("Guide") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.labContainer,
                    selectedLabelColor = colors.labAccent,
                    selectedLeadingIconColor = colors.labAccent
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("tab_study_guide")
            )
            FilterChip(
                selected = activeSection == 1,
                onClick = { activeSection = 1 },
                leadingIcon = {
                    Icon(Icons.Filled.ShowChart, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                label = { Text("Visuals (${level.visualBreakdowns.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.xpContainer,
                    selectedLabelColor = colors.xpGlow,
                    selectedLeadingIconColor = colors.xpGlow
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("tab_visual_analysis")
            )
            FilterChip(
                selected = activeSection == 2,
                onClick = { activeSection = 2 },
                leadingIcon = {
                    Icon(Icons.Filled.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                label = { Text("Cards (${level.flashcards.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.coinContainer,
                    selectedLabelColor = colors.coinGold,
                    selectedLeadingIconColor = colors.coinGold
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("tab_flashcards")
            )
            FilterChip(
                selected = activeSection == 3,
                onClick = { activeSection = 3 },
                leadingIcon = {
                    Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                label = { Text("Quiz ($totalQuestions)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = colors.xpGlow,
                    selectedLeadingIconColor = colors.xpGlow
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("tab_mastery_quiz")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (activeSection) {
            0 -> StudyGuideTab(
                level = level,
                onGoToVisuals = { activeSection = 1 },
                onGoToFlashcards = { activeSection = 2 },
                onGoToQuiz = { activeSection = 3 }
            )

            1 -> VisualBreakdownsTab(
                visualBreakdowns = level.visualBreakdowns,
                onGoToFlashcards = { activeSection = 2 }
            )

            2 -> FlashcardsDeckTab(
                levelNumber = level.levelNumber,
                flashcards = level.flashcards,
                onGoToQuiz = { activeSection = 3 }
            )

            else -> MasteryQuizTab(
                level = level,
                isAlreadyCompleted = isAlreadyCompleted,
                selectedAnswers = selectedAnswers,
                quizSubmitted = quizSubmitted,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                onSelectAnswer = { qIdx, optIdx -> selectedAnswers[qIdx] = optIdx },
                onSubmitQuiz = { quizSubmitted = true },
                onRetryQuiz = {
                    selectedAnswers.clear()
                    quizSubmitted = false
                },
                onClaimRewards = { onClaimRewards(correctCount, totalQuestions) }
            )
        }
    }
}

@Composable
private fun StudyGuideTab(
    level: CourseLevel,
    onGoToVisuals: () -> Unit,
    onGoToFlashcards: () -> Unit,
    onGoToQuiz: () -> Unit
) {
    val colors = StudyQuestThemeExtras.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            RpgCard {
                Text(
                    text = "Section Summary",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.labAccent
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = level.studyGuide.summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (level.studyGuide.keyPoints.isNotEmpty()) {
            item {
                RpgCard {
                    Text(
                        text = "Key Points",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.xpGlow
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        level.studyGuide.keyPoints.forEach { point ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.xpGlow
                                )
                                Text(
                                    text = point,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        if (level.studyGuide.definitions.isNotEmpty()) {
            item {
                RpgCard {
                    Text(
                        text = "Key Definitions",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.coinGold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        level.studyGuide.definitions.forEach { def ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = def.term,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.coinGold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = def.meaning,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (level.visualBreakdowns.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onGoToVisuals,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Visuals (${level.visualBreakdowns.size})")
                    }
                }
                if (level.flashcards.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onGoToFlashcards,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Flashcards (${level.flashcards.size})")
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onGoToQuiz,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Start Mastery Quiz", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun VisualBreakdownsTab(
    visualBreakdowns: List<VisualBreakdown>,
    onGoToFlashcards: () -> Unit
) {
    val colors = StudyQuestThemeExtras.colors
    if (visualBreakdowns.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.ShowChart,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No visual diagrams extracted for this level",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Upload a PDF with charts, molecules, spectra, or diagrams to generate visual breakdowns.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("visual_breakdowns_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(visualBreakdowns.size) { index ->
            val item = visualBreakdowns[index]
            val (icon, accent) = visualStyleForType(item.visualType)
            RpgCard(borderColor = accent.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = item.visualType,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = item.visualType.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (item.keyTakeaway.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "KEY INSIGHT",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.keyTakeaway,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onGoToFlashcards,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Drill Interactive Flashcards", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun visualStyleForType(visualType: String): Pair<ImageVector, Color> {
    val colors = StudyQuestThemeExtras.colors
    return when (visualType.lowercase()) {
        "graph" -> Icons.Filled.ShowChart to colors.xpGlow
        "molecule" -> Icons.Filled.Science to colors.languageColor
        "spectrum" -> Icons.Filled.GraphicEq to colors.projectColor
        "reaction" -> Icons.Filled.SwapHoriz to colors.coinGold
        "table" -> Icons.Filled.TableChart to colors.labAccent
        else -> Icons.Filled.AccountTree to colors.labAccent
    }
}

@Composable
private fun FlashcardsDeckTab(
    levelNumber: Int,
    flashcards: List<FlashcardItem>,
    onGoToQuiz: () -> Unit
) {
    val colors = StudyQuestThemeExtras.colors
    if (flashcards.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.Style,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No flashcards in this level",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Generate a new PDF course to unlock active-recall flashcard decks.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val deckOrder = remember(levelNumber, flashcards) {
        mutableStateListOf<Int>().apply { addAll(flashcards.indices) }
    }
    var currentPos by remember(levelNumber) { mutableIntStateOf(0) }
    var isFlipped by remember(levelNumber) { mutableStateOf(false) }
    val masteredIndices = remember(levelNumber) { mutableStateMapOf<Int, Boolean>() }

    val safePos = currentPos.coerceIn(0, (deckOrder.size - 1).coerceAtLeast(0))
    val cardIdx = deckOrder[safePos]
    val card = flashcards[cardIdx]
    val isMastered = masteredIndices[cardIdx] == true

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "flashcardFlip"
    )
    val density = LocalDensity.current.density
    val tagAccent = when (card.tag) {
        FlashcardTag.CONCEPT -> colors.labAccent
        FlashcardTag.FORMULA -> colors.coinGold
        FlashcardTag.VISUAL -> colors.xpGlow
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("flashcards_deck_view"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Card ${safePos + 1} of ${deckOrder.size}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${masteredIndices.count { it.value }} mastered",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.xpGlow
                    )
                }
                OutlinedButton(
                    onClick = {
                        deckOrder.shuffle()
                        currentPos = 0
                        isFlipped = false
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("shuffle_flashcards_button")
                ) {
                    Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Shuffle")
                }
            }
        }

        // Progress strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                deckOrder.forEachIndexed { pos, originalIdx ->
                    val done = masteredIndices[originalIdx] == true
                    val active = pos == safePos
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    done -> colors.xpGlow
                                    active -> colors.coinGold
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                    )
                }
            }
        }

        // Flippable 3D Flashcard
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp)
                    .graphicsLayer {
                        rotationY = rotation
                        cameraDistance = 12f * density
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        if (rotation <= 90f) MaterialTheme.colorScheme.surface
                        else colors.cardElevated
                    )
                    .border(
                        width = 1.5.dp,
                        color = if (isMastered) colors.xpGlow else tagAccent.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .clickable { isFlipped = !isFlipped }
                    .padding(24.dp)
                    .testTag("interactive_flashcard"),
                contentAlignment = Alignment.Center
            ) {
                if (rotation <= 90f) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = tagAccent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, tagAccent.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = card.tag.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tagAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flip,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "FRONT • TAP TO FLIP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = card.front,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { rotationY = 180f },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ANSWER / MECHANISM",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.xpGlow
                            )
                            Text(
                                text = "TAP TO FLIP BACK",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = card.back,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }

        // Prev / Mastered / Next Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        currentPos = if (safePos > 0) safePos - 1 else deckOrder.size - 1
                        isFlipped = false
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("flashcard_prev_button")
                ) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous card")
                    Text("Prev")
                }

                Button(
                    onClick = {
                        masteredIndices[cardIdx] = !isMastered
                        if (!isMastered && safePos < deckOrder.size - 1) {
                            currentPos = safePos + 1
                            isFlipped = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMastered) colors.xpContainer else MaterialTheme.colorScheme.primary,
                        contentColor = if (isMastered) colors.xpGlow else MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("flashcard_mastered_button")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isMastered) "Mastered" else "Got It!", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        currentPos = (safePos + 1) % deckOrder.size
                        isFlipped = false
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("flashcard_next_button")
                ) {
                    Text("Next")
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next card")
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onGoToQuiz,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Proceed to Mastery Quiz")
            }
        }
    }
}

@Composable
private fun MasteryQuizTab(
    level: CourseLevel,
    isAlreadyCompleted: Boolean,
    selectedAnswers: Map<Int, Int>,
    quizSubmitted: Boolean,
    totalQuestions: Int,
    correctCount: Int,
    onSelectAnswer: (Int, Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onRetryQuiz: () -> Unit,
    onClaimRewards: () -> Unit
) {
    val colors = StudyQuestThemeExtras.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(level.quiz.size) { qIdx ->
            val q = level.quiz[qIdx]
            val chosen = selectedAnswers[qIdx]
            RpgCard {
                Text(
                    text = "Question ${qIdx + 1} of $totalQuestions",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.labAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = q.question,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    q.options.forEachIndexed { optIdx, optionText ->
                        val isSelected = chosen == optIdx
                        val isCorrect = optIdx == q.correctIndex
                        val borderTint = when {
                            quizSubmitted && isCorrect -> colors.xpGlow
                            quizSubmitted && isSelected && !isCorrect -> colors.danger
                            isSelected -> colors.labAccent
                            else -> MaterialTheme.colorScheme.outline
                        }
                        val bgTint = when {
                            quizSubmitted && isCorrect -> colors.xpContainer.copy(alpha = 0.65f)
                            quizSubmitted && isSelected && !isCorrect -> colors.dangerContainer.copy(alpha = 0.65f)
                            isSelected -> colors.labContainer.copy(alpha = 0.7f)
                            else -> MaterialTheme.colorScheme.background.copy(alpha = 0.65f)
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bgTint,
                            border = BorderStroke(1.dp, borderTint),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !quizSubmitted) {
                                    onSelectAnswer(qIdx, optIdx)
                                }
                        ) {
                            Text(
                                text = optionText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                if (quizSubmitted) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = q.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        item {
            if (!quizSubmitted) {
                Button(
                    onClick = onSubmitQuiz,
                    enabled = selectedAnswers.size == totalQuestions || totalQuestions == 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_quiz_button")
                ) {
                    Text("Check Answers", fontWeight = FontWeight.Bold)
                }
            } else {
                val passed = totalQuestions == 0 || (correctCount * 100 / totalQuestions) >= 60
                RpgCard(
                    borderColor = if (passed) colors.xpGlow else colors.danger
                ) {
                    Text(
                        text = "Score: $correctCount / $totalQuestions",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (passed) colors.xpGlow else colors.danger
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (passed) {
                            if (isAlreadyCompleted) "Level already mastered! Great review."
                            else "Passed! Claim +${level.xpReward} XP and +${level.coinReward} Coins."
                        } else {
                            "Score at least 60% to clear this level and unlock the next stage."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (passed) {
                        Button(
                            onClick = onClaimRewards,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("claim_level_rewards_button")
                        ) {
                            Text(
                                if (isAlreadyCompleted) "Finish Review" else "Claim Rewards & Continue",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onRetryQuiz,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Retry Quiz")
                        }
                    }
                }
            }
        }
    }
}
