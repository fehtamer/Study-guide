package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.BottomTab
import com.example.ui.StudyQuestViewModel
import com.example.ui.components.CelebratoryToastBanner
import com.example.ui.components.DataManagementModal
import com.example.ui.components.LevelUpModal
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PdfLabScreen
import com.example.ui.screens.QuestsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.StudyQuestTheme
import com.example.ui.theme.StudyQuestThemeExtras

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            StudyQuestTheme {
                StudyQuestRoot()
            }
        }
    }
}

@Composable
fun StudyQuestRoot(
    viewModel: StudyQuestViewModel = viewModel()
) {
    val stats by viewModel.playerStats.collectAsStateWithLifecycle()
    val quests by viewModel.quests.collectAsStateWithLifecycle()
    val rewards by viewModel.rewards.collectAsStateWithLifecycle()
    val redemptions by viewModel.redemptions.collectAsStateWithLifecycle()
    val courses by viewModel.courses.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val pdfLabState by viewModel.pdfLabState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val toastEvent by viewModel.toastEvent.collectAsStateWithLifecycle()
    val levelUpEvent by viewModel.levelUpEvent.collectAsStateWithLifecycle()
    val activeCourseId by viewModel.activeCourseId.collectAsStateWithLifecycle()
    val activeLevelNumber by viewModel.activeLevelNumber.collectAsStateWithLifecycle()

    var dataModalOpen by remember { mutableStateOf(false) }
    val colors = StudyQuestThemeExtras.colors

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 640.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        BottomTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.xpGlow,
                                    selectedTextColor = colors.xpGlow,
                                    indicatorColor = colors.xpContainer,
                                    unselectedIconColor = colors.textMuted,
                                    unselectedTextColor = colors.textMuted
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        BottomTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.xpGlow,
                                    selectedTextColor = colors.xpGlow,
                                    indicatorColor = colors.xpContainer,
                                    unselectedIconColor = colors.textMuted,
                                    unselectedTextColor = colors.textMuted
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)

                    when (selectedTab) {
                        BottomTab.HOME -> HomeScreen(
                            stats = stats,
                            quests = quests,
                            latestCourse = courses.firstOrNull(),
                            onOpenDataModal = { dataModalOpen = true },
                            onOpenCourse = { courseId, lvl -> viewModel.openCourse(courseId, lvl) },
                            onGoToPdfLab = { viewModel.selectTab(BottomTab.PDF_LAB) },
                            onGoToQuests = { viewModel.selectTab(BottomTab.QUESTS) },
                            modifier = contentModifier
                        )

                        BottomTab.QUESTS -> QuestsScreen(
                            quests = quests,
                            onToggleQuest = viewModel::toggleQuestCompletion,
                            onSaveQuest = viewModel::saveQuest,
                            onDeleteQuest = viewModel::deleteQuest,
                            modifier = contentModifier
                        )

                        BottomTab.PDF_LAB -> PdfLabScreen(
                            courses = courses,
                            pdfLabState = pdfLabState,
                            activeCourseId = activeCourseId,
                            activeLevelNumber = activeLevelNumber,
                            onProcessPdf = viewModel::processPdfUri,
                            onDismissError = viewModel::dismissPdfError,
                            onOpenCourse = { id -> viewModel.openCourse(id) },
                            onOpenLevel = viewModel::openLevel,
                            onCloseLevel = viewModel::closeLevel,
                            onCloseCourse = viewModel::closeCourse,
                            onCompleteLevel = viewModel::completeCourseLevel,
                            onDeleteCourse = viewModel::deleteCourse,
                            modifier = contentModifier
                        )

                        BottomTab.TIMER -> TimerScreen(
                            timerState = timerState,
                            stats = stats,
                            onSelectMode = viewModel::selectTimerMode,
                            onToggleTimer = viewModel::toggleTimer,
                            onResetTimer = viewModel::resetTimer,
                            modifier = contentModifier
                        )

                        BottomTab.SHOP -> ShopScreen(
                            stats = stats,
                            rewards = rewards,
                            redemptions = redemptions,
                            onRedeemReward = viewModel::redeemReward,
                            onAddReward = viewModel::addCustomReward,
                            onDeleteReward = viewModel::deleteReward,
                            modifier = contentModifier
                        )
                    }

                    CelebratoryToastBanner(
                        event = toastEvent,
                        onDismiss = viewModel::dismissToast,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }
        }
    }

    LevelUpModal(
        event = levelUpEvent,
        onDismiss = viewModel::dismissLevelUp
    )

    if (dataModalOpen) {
        DataManagementModal(
            stats = stats,
            onExportJson = viewModel::buildExportJson,
            onImportJson = viewModel::importBackupJson,
            onResetProgress = viewModel::resetAllProgress,
            onDismiss = { dataModalOpen = false }
        )
    }
}

private fun tabIcon(tab: BottomTab, selected: Boolean) = when (tab) {
    BottomTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    BottomTab.QUESTS -> if (selected) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle
    BottomTab.PDF_LAB -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    BottomTab.TIMER -> if (selected) Icons.Filled.Timer else Icons.Outlined.Timer
    BottomTab.SHOP -> if (selected) Icons.Filled.Storefront else Icons.Outlined.Storefront
}
