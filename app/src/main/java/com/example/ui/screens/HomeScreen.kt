package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GeneratedCourse
import com.example.data.PlayerRank
import com.example.data.PlayerStatsEntity
import com.example.data.QuestEntity
import com.example.data.RpgProgression
import com.example.ui.components.AnimatedXpBar
import com.example.ui.components.CoinPill
import com.example.ui.components.RpgCard
import com.example.ui.components.StreakPill
import com.example.ui.theme.StudyQuestThemeExtras
import java.util.Locale

@Composable
fun HomeScreen(
    stats: PlayerStatsEntity,
    quests: List<QuestEntity>,
    latestCourse: GeneratedCourse?,
    onOpenDataModal: () -> Unit,
    onOpenCourse: (Long, Int) -> Unit,
    onGoToPdfLab: () -> Unit,
    onGoToQuests: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyQuestThemeExtras.colors
    val rank = PlayerRank.forLevel(stats.currentLevel)
    val xpTarget = RpgProgression.xpForNextLevel(stats.currentLevel)
    val multiplier = RpgProgression.streakMultiplier(stats.streakDays)
    val activeQuests = quests.filter { !it.isCompletedToday }.take(3)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Compact Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.xpContainer)
                            .border(1.5.dp, colors.xpGlow, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Player rank emblem",
                            tint = colors.xpGlow,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "StudyQuest",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${rank.title} • Lv.${stats.currentLevel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.xpGlow
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CoinPill(coins = stats.coins)
                    StreakPill(streakDays = stats.streakDays)
                    IconButton(
                        onClick = onOpenDataModal,
                        modifier = Modifier.testTag("stats_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = "Stats and backup",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Hero RPG Profile Card with Generated Sanctuary Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, colors.xpGlow.copy(alpha = 0.35f), MaterialTheme.shapes.large)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_sanctuary),
                            contentDescription = "Study sanctuary banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.background.copy(alpha = 0.15f),
                                            MaterialTheme.colorScheme.surface
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.xpContainer.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, colors.xpGlow)
                            ) {
                                Text(
                                    text = "LVL ${stats.currentLevel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.xpGlow,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = rank.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnimatedXpBar(
                            currentXp = stats.currentLevelXp,
                            targetXp = xpTarget
                        )
                        Text(
                            text = "Total Lifetime XP: ${stats.totalXp} • Next Rank at Lv.${nextRankMilestone(stats.currentLevel)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                    }
                }
            }
        }

        // Today's Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatTile(
                    icon = Icons.Filled.CheckCircle,
                    label = "Today",
                    value = "${stats.questsCompletedToday}",
                    sublabel = "Quests",
                    accentColor = colors.xpGlow,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    icon = Icons.Filled.Timer,
                    label = "Focus",
                    value = "${stats.totalFocusMinutes}m",
                    sublabel = "Logged",
                    accentColor = colors.labAccent,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    icon = Icons.Filled.Bolt,
                    label = "Streak Boost",
                    value = String.format(Locale.US, "%.2fx", multiplier),
                    sublabel = "XP Bonus",
                    accentColor = colors.coinGold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Access: Latest PDF Course
        item {
            RpgCard(borderColor = colors.labAccent.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoStories,
                            contentDescription = null,
                            tint = colors.labAccent
                        )
                        Text(
                            text = "ACTIVE PDF COURSE",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.labAccent
                        )
                    }
                    if (latestCourse != null) {
                        Text(
                            text = "${latestCourse.completedLevels.size}/${latestCourse.levels.size} cleared",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.xpGlow
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (latestCourse != null) {
                    val nextLevel = latestCourse.levels.firstOrNull {
                        it.levelNumber == latestCourse.unlockedLevelNumber
                    } ?: latestCourse.levels.firstOrNull()

                    Text(
                        text = latestCourse.courseTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    if (nextLevel != null) {
                        Text(
                            text = "Next up: Level ${nextLevel.levelNumber} — ${nextLevel.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onOpenCourse(latestCourse.id, nextLevel.levelNumber) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("resume_course_button")
                        ) {
                            Text("Continue Level ${nextLevel.levelNumber}")
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                } else {
                    Text(
                        text = "Turn any PDF into an RPG Questline",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Upload lecture slides, textbooks, or notes in PDF Lab to unlock interactive study guides and boss quizzes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onGoToPdfLab,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("home_open_pdflab_button")
                    ) {
                        Text("Open PDF Lab")
                    }
                }
            }
        }

        // Remaining Today's Quests preview
        item {
            RpgCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active Quests",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = onGoToQuests,
                        modifier = Modifier.testTag("home_view_all_quests_button")
                    ) {
                        Text("View All")
                    }
                }
                if (activeQuests.isEmpty()) {
                    Text(
                        text = "All quests completed for today! Add a new quest or run a Focus session.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.xpGlow
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeQuests.forEach { q ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = q.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = q.difficulty,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    sublabel: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val colors = StudyQuestThemeExtras.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.bodyMedium,
                color = accentColor
            )
        }
    }
}

private fun nextRankMilestone(currentLevel: Int): Int = when {
    currentLevel < 3 -> 3
    currentLevel < 6 -> 6
    currentLevel < 10 -> 10
    currentLevel < 15 -> 15
    else -> currentLevel + 5
}
