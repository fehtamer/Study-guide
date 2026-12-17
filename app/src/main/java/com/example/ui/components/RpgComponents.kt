package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.QuestCategory
import com.example.data.QuestDifficulty
import com.example.ui.LevelUpEvent
import com.example.ui.RpgToastEvent
import com.example.ui.theme.StudyQuestThemeExtras

@Composable
fun RpgCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .background(backgroundColor)
        .border(1.dp, borderColor, MaterialTheme.shapes.large)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    Column(
        modifier = cardModifier.padding(16.dp),
        content = content
    )
}

@Composable
fun AnimatedXpBar(
    currentXp: Int,
    targetXp: Int,
    modifier: Modifier = Modifier
) {
    val colors = StudyQuestThemeExtras.colors
    val targetFraction = if (targetXp > 0) (currentXp.toFloat() / targetXp.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "xpBarFraction"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "XP PROGRESS",
                style = MaterialTheme.typography.labelSmall,
                color = colors.xpGlow
            )
            Text(
                text = "$currentXp / $targetXp XP",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction.coerceAtLeast(0.02f))
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                colors.xpGlow
                            )
                        )
                    )
            )
        }
    }
}

@Composable
fun CoinPill(
    coins: Int,
    modifier: Modifier = Modifier
) {
    val colors = StudyQuestThemeExtras.colors
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colors.coinContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, colors.coinGold.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.MonetizationOn,
                contentDescription = "Coins",
                tint = colors.coinGold,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = coins.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.coinGold,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StreakPill(
    streakDays: Int,
    modifier: Modifier = Modifier
) {
    val colors = StudyQuestThemeExtras.colors
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colors.coinContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, colors.streakFlame.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = "Daily streak",
                tint = colors.streakFlame,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "${streakDays}d",
                style = MaterialTheme.typography.labelMedium,
                color = colors.coinGold,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DifficultyBadge(
    difficulty: QuestDifficulty,
    modifier: Modifier = Modifier
) {
    val colors = StudyQuestThemeExtras.colors
    val (bg, fg) = when (difficulty) {
        QuestDifficulty.EASY -> colors.xpContainer to colors.xpGlow
        QuestDifficulty.MEDIUM -> colors.coinContainer to colors.coinGold
        QuestDifficulty.HARD -> colors.dangerContainer to colors.danger
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Text(
            text = difficulty.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun categoryAccentColor(category: QuestCategory): Color {
    val colors = StudyQuestThemeExtras.colors
    return when (category) {
        QuestCategory.STUDY -> colors.studyColor
        QuestCategory.FITNESS -> colors.fitnessColor
        QuestCategory.LANGUAGE -> colors.languageColor
        QuestCategory.PROJECT -> colors.projectColor
        QuestCategory.DAILY_HABIT -> colors.habitColor
    }
}

@Composable
fun CategoryBadge(
    category: QuestCategory,
    modifier: Modifier = Modifier
) {
    val accent = categoryAccentColor(category)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Text(
            text = category.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun CelebratoryToastBanner(
    event: RpgToastEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyQuestThemeExtras.colors
    AnimatedVisibility(
        visible = event != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        event?.let { toast ->
            val borderTint = if (toast.isWarning) colors.danger else colors.xpGlow
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, borderTint.copy(alpha = 0.7f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clickable(onClick = onDismiss)
                    .testTag("celebratory_toast")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (toast.isWarning) Icons.Filled.Star else Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = borderTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = toast.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (toast.xpDelta != 0) {
                        Text(
                            text = "+${toast.xpDelta} XP",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.xpGlow,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (toast.coinDelta != 0) {
                        val prefix = if (toast.coinDelta > 0) "+" else ""
                        Text(
                            text = "$prefix${toast.coinDelta} C",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.coinGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LevelUpModal(
    event: LevelUpEvent?,
    onDismiss: () -> Unit
) {
    if (event == null) return
    val colors = StudyQuestThemeExtras.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, colors.coinGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("level_up_modal")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(colors.coinGold.copy(alpha = 0.35f), colors.coinContainer)
                            )
                        )
                        .border(2.dp, colors.coinGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = "Level up crest",
                        tint = colors.coinGold,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "LEVEL UP!",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.coinGold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Level ${event.newLevel}",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Rank: ${event.newRank.title}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.xpGlow
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Your study discipline unlocked new mastery tiers. Keep your daily streak burning!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("level_up_continue_button")
                ) {
                    Text("Continue Questing", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
