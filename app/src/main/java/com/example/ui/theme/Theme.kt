package com.example.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

@Immutable
data class ElevateExtendedColors(
    val canvas: Color,
    val surfaceElevated: Color,
    val surfaceHigh: Color,
    val outlineSubtle: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val completed: Color,
    val highProgress: Color,
    val moderateProgress: Color,
    val lowProgress: Color,
    val modified: Color,
    val skipped: Color,
    val emptyCell: Color,
    val isDark: Boolean
)

private val LightExtendedColors = ElevateExtendedColors(
    canvas = LinenCanvas,
    surfaceElevated = CreamSurfaceElevated,
    surfaceHigh = SandSurfaceHigh,
    outlineSubtle = StoneOutlineSubtle,
    textMuted = LightOnSurfaceMuted,
    textSubtle = LightOnSurfaceSubtle,
    completed = StatusCompleted,
    highProgress = StatusHigh,
    moderateProgress = StatusModerate,
    lowProgress = StatusLow,
    modified = StatusModified,
    skipped = StatusSkippedLight,
    emptyCell = StatusEmptyLight,
    isDark = false
)

private val DarkExtendedColors = ElevateExtendedColors(
    canvas = EspressoCanvas,
    surfaceElevated = EspressoSurfaceElevated,
    surfaceHigh = EspressoSurfaceHigh,
    outlineSubtle = EspressoOutlineSubtle,
    textMuted = DarkOnSurfaceMuted,
    textSubtle = DarkOnSurfaceSubtle,
    completed = Color(0xFF7CA482),
    highProgress = Color(0xFF9AC09E),
    moderateProgress = Color(0xFFD6AC68),
    lowProgress = Color(0xFFD08372),
    modified = Color(0xFF8AA2B3),
    skipped = StatusSkippedDark,
    emptyCell = StatusEmptyDark,
    isDark = true
)

val LocalElevateColors = staticCompositionLocalOf { LightExtendedColors }
val LocalReducedMotion = staticCompositionLocalOf { false }

private val ElevateLightColorScheme = lightColorScheme(
    primary = SagePrimary,
    onPrimary = IvorySurface,
    primaryContainer = SagePrimaryContainer,
    onPrimaryContainer = Color(0xFF233627),
    secondary = EspressoSecondary,
    onSecondary = IvorySurface,
    secondaryContainer = EspressoContainer,
    onSecondaryContainer = Color(0xFF3E2A1C),
    tertiary = ClayTertiary,
    onTertiary = IvorySurface,
    tertiaryContainer = ClayContainer,
    onTertiaryContainer = Color(0xFF4D2F1E),
    background = LinenCanvas,
    onBackground = LightOnSurface,
    surface = IvorySurface,
    onSurface = LightOnSurface,
    surfaceVariant = CreamSurfaceElevated,
    onSurfaceVariant = LightOnSurfaceMuted,
    surfaceContainerLowest = IvorySurface,
    surfaceContainerLow = Color(0xFFFAF6F0),
    surfaceContainer = CreamSurfaceElevated,
    surfaceContainerHigh = SandSurfaceHigh,
    surfaceContainerHighest = Color(0xFFD9CFBE),
    outline = StoneOutline,
    outlineVariant = StoneOutlineSubtle,
    error = StatusError,
    onError = Color.White
)

private val ElevateDarkColorScheme = darkColorScheme(
    primary = SagePrimaryDark,
    onPrimary = Color(0xFF162419),
    primaryContainer = SageContainerDark,
    onPrimaryContainer = Color(0xFFD5E8D6),
    secondary = SandSecondaryDark,
    onSecondary = Color(0xFF2A1D13),
    secondaryContainer = SandContainerDark,
    onSecondaryContainer = Color(0xFFF0DFCE),
    tertiary = ClayTertiaryDark,
    onTertiary = Color(0xFF2D190E),
    tertiaryContainer = ClayContainerDark,
    onTertiaryContainer = Color(0xFFF5D8C7),
    background = EspressoCanvas,
    onBackground = DarkOnSurface,
    surface = EspressoSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = EspressoSurfaceElevated,
    onSurfaceVariant = DarkOnSurfaceMuted,
    surfaceContainerLowest = EspressoCanvas,
    surfaceContainerLow = EspressoSurface,
    surfaceContainer = EspressoSurfaceElevated,
    surfaceContainerHigh = EspressoSurfaceHigh,
    surfaceContainerHighest = Color(0xFF443931),
    outline = EspressoOutline,
    outlineVariant = EspressoOutlineSubtle,
    error = Color(0xFFE07D70),
    onError = Color(0xFF2D0E0A)
)

val ElevateShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ElevateTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val context = LocalContext.current
    val reducedMotion = try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    } catch (_: Exception) {
        false
    }

    val colorScheme = if (useDark) ElevateDarkColorScheme else ElevateLightColorScheme
    val extendedColors = if (useDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalElevateColors provides extendedColors,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ElevateTypography,
            shapes = ElevateShapes,
            content = content
        )
    }
}

object ElevateThemeTokens {
    val colors: ElevateExtendedColors
        @Composable get() = LocalElevateColors.current
    val reducedMotion: Boolean
        @Composable get() = LocalReducedMotion.current
}
