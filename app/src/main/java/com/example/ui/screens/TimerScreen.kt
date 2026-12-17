package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlayerStatsEntity
import com.example.ui.TimerMode
import com.example.ui.TimerUiState
import com.example.ui.components.RpgCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StudyQuestThemeExtras
import java.util.Locale
import kotlin.math.max

@Composable
fun TimerScreen(
    timerState: TimerUiState,
    stats: PlayerStatsEntity,
    onSelectMode: (TimerMode, Int?) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyQuestThemeExtras.colors
    var customDialogOpen by remember { mutableStateOf(false) }

    val progress = if (timerState.totalSeconds > 0) {
        timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat()
    } else 0f

    val minutes = timerState.remainingSeconds / 60
    val seconds = timerState.remainingSeconds % 60
    val timeText = String.format(Locale.US, "%02d:%02d", minutes, seconds)

    val ringColor = if (timerState.mode == TimerMode.BREAK) colors.labAccent else colors.xpGlow
    val ringTrack = MaterialTheme.colorScheme.surface
    val sessionMinutes = max(1, timerState.totalSeconds / 60)
    val previewXp = if (timerState.mode == TimerMode.BREAK) 0 else max(15, sessionMinutes * 2)
    val previewCoins = if (timerState.mode == TimerMode.BREAK) 0 else max(5, (sessionMinutes / 5) * 4)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Focus Altar",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Complete focus sessions to earn bonus XP & Coins",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            }
        }

        // Mode Presets
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = timerState.mode == TimerMode.FOCUS,
                    onClick = { onSelectMode(TimerMode.FOCUS, null) },
                    label = { Text("25m Focus") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.xpContainer,
                        selectedLabelColor = colors.xpGlow
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("timer_preset_focus")
                )
                FilterChip(
                    selected = timerState.mode == TimerMode.BREAK,
                    onClick = { onSelectMode(TimerMode.BREAK, null) },
                    label = { Text("5m Break") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.labContainer,
                        selectedLabelColor = colors.labAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("timer_preset_break")
                )
                FilterChip(
                    selected = timerState.mode == TimerMode.CUSTOM,
                    onClick = { customDialogOpen = true },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${timerState.customMinutes}m")
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.coinContainer,
                        selectedLabelColor = colors.coinGold
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("timer_preset_custom")
                )
            }
        }

        // Circular Canvas Countdown Ring
        item {
            Box(
                modifier = Modifier.size(250.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 16.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(
                        (size.width - diameter) / 2f,
                        (size.height - diameter) / 2f
                    )
                    val arcSize = Size(diameter, diameter)

                    // Track circle
                    drawArc(
                        color = ringTrack,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    // Active glowing arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(ringColor.copy(alpha = 0.65f), ringColor)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * progress.coerceIn(0f, 1f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = timerState.mode.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ringColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = timeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 46.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("timer_countdown_text")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (timerState.isRunning) "In session..." else "Ready",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                }
            }
        }

        // Start / Pause / Reset Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onToggleTimer,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (timerState.mode == TimerMode.BREAK) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        contentColor = if (timerState.mode == TimerMode.BREAK) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("timer_start_pause_button")
                ) {
                    Icon(
                        imageVector = if (timerState.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (timerState.isRunning) "Pause" else "Start Session",
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onResetTimer,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("timer_reset_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reset timer")
                    Spacer(Modifier.width(6.dp))
                    Text("Reset")
                }
            }
        }

        // Reward & Total Focus Card
        item {
            RpgCard {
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
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = colors.labAccent
                        )
                        Column {
                            Text(
                                text = "Session Reward",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (previewXp > 0) "+$previewXp XP • +$previewCoins Coins" else "Rest & recharge",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (previewXp > 0) colors.xpGlow else colors.textMuted
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${stats.totalFocusMinutes} min",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.coinGold
                        )
                        Text(
                            text = "Total Logged",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }
            }
        }
    }

    if (customDialogOpen) {
        CustomDurationDialog(
            initialMinutes = timerState.customMinutes,
            onDismiss = { customDialogOpen = false },
            onConfirm = { mins ->
                onSelectMode(TimerMode.CUSTOM, mins)
                customDialogOpen = false
            }
        )
    }
}

@Composable
private fun CustomDurationDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var input by remember { mutableStateOf(initialMinutes.toString()) }
    val parsed = input.toIntOrNull()?.coerceIn(1, 180)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Focus Duration") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { value -> input = value.filter { it.isDigit() } },
                label = { Text("Minutes (1 – 180)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_minutes_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { if (parsed != null) onConfirm(parsed) },
                enabled = parsed != null,
                modifier = Modifier.testTag("confirm_custom_minutes_button")
            ) {
                Text("Set Timer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
