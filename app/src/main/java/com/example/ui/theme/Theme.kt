package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class StudyQuestExtendedColors(
    val xpGlow: Color = Emerald400,
    val xpContainer: Color = Emerald950,
    val coinGold: Color = Amber400,
    val coinContainer: Color = Amber950,
    val labAccent: Color = Indigo400,
    val labContainer: Color = Indigo950,
    val streakFlame: Color = Amber500,
    val danger: Color = Rose400,
    val dangerContainer: Color = Rose950,
    val cardElevated: Color = Slate750,
    val cardBorder: Color = Slate700,
    val textMuted: Color = Slate400,
    val studyColor: Color = Indigo400,
    val fitnessColor: Color = Emerald400,
    val languageColor: Color = Cyan400,
    val projectColor: Color = Violet400,
    val habitColor: Color = Amber400
)

val LocalStudyQuestColors = staticCompositionLocalOf { StudyQuestExtendedColors() }

private val StudyQuestDarkScheme = darkColorScheme(
    primary = Emerald500,
    onPrimary = Slate950,
    primaryContainer = Emerald950,
    onPrimaryContainer = Emerald400,
    secondary = Amber500,
    onSecondary = Slate950,
    secondaryContainer = Amber950,
    onSecondaryContainer = Amber400,
    tertiary = Indigo500,
    onTertiary = Slate100,
    tertiaryContainer = Indigo950,
    onTertiaryContainer = Indigo400,
    background = Slate900,
    onBackground = Slate100,
    surface = Slate800,
    onSurface = Slate100,
    surfaceVariant = Slate750,
    onSurfaceVariant = Slate300,
    outline = Slate700,
    outlineVariant = Slate600,
    error = Rose500,
    onError = Slate100,
    errorContainer = Rose950,
    onErrorContainer = Rose400
)

val StudyQuestShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StudyQuestTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalStudyQuestColors provides StudyQuestExtendedColors()) {
        MaterialTheme(
            colorScheme = StudyQuestDarkScheme,
            typography = StudyQuestTypography,
            shapes = StudyQuestShapes,
            content = content
        )
    }
}

object StudyQuestThemeExtras {
    val colors: StudyQuestExtendedColors
        @Composable
        get() = LocalStudyQuestColors.current
}
