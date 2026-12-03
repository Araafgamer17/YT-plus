package com.araafgamer17.yt.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class AppThemeMode(val label: String) {
    WHITE_MODE("White Mode"),
    BLACK_MODE("Black Mode"),
    DARK_MODE("Dark Gray")
}

private val WhiteModeColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5E5),
    onPrimaryContainer = Color(0xFF660000),
    secondary = EmeraldOffline,
    onSecondary = Color.White,
    secondaryContainer = EmeraldOfflineContainerLight,
    onSecondaryContainer = Color(0xFF0A3D20),
    tertiary = AmberBackground,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF3CD),
    onTertiaryContainer = Color(0xFF533100),
    background = WhiteBackground,
    onBackground = WhiteInkHigh,
    surface = WhiteSurface,
    onSurface = WhiteInkHigh,
    surfaceVariant = WhiteSurfaceVariant,
    onSurfaceVariant = WhiteInkMedium,
    surfaceContainerLowest = WhiteBackground,
    surfaceContainerLow = WhiteSurface,
    surfaceContainer = WhiteSurfaceVariant,
    surfaceContainerHigh = WhiteSurfaceHigh,
    surfaceContainerHighest = Color(0xFFDDDDDD),
    outline = WhiteOutline,
    outlineVariant = WhiteOutlineVariant,
    error = ErrorCrimson,
    onError = Color.White
)

private val BlackModeColorScheme = darkColorScheme(
    primary = Color(0xFFE53935),
    onPrimary = CrimsonOnPrimary,
    primaryContainer = CrimsonPrimaryContainer,
    onPrimaryContainer = CrimsonOnPrimaryContainer,
    secondary = EmeraldOfflineDark,
    onSecondary = Color(0xFF002114),
    secondaryContainer = EmeraldOfflineContainerDark,
    onSecondaryContainer = Color(0xFFB5F9DC),
    tertiary = AmberBackgroundDark,
    onTertiary = Color(0xFF281900),
    tertiaryContainer = AmberBackgroundContainerDark,
    onTertiaryContainer = Color(0xFFFFDEA6),
    background = BlackBackground,
    onBackground = InkHigh,
    surface = BlackSurface,
    onSurface = InkHigh,
    surfaceVariant = BlackSurfaceVariant,
    onSurfaceVariant = InkMedium,
    surfaceContainerLowest = BlackBackground,
    surfaceContainerLow = BlackSurface,
    surfaceContainer = BlackSurfaceVariant,
    surfaceContainerHigh = BlackSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2B2B2B),
    outline = BlackOutline,
    outlineVariant = BlackOutlineVariant,
    error = Color(0xFFFF5C72),
    onError = Color.White,
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFD9DF)
)

private val DarkGrayColorScheme = BlackModeColorScheme.copy(
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF363636)
)

// Completely square 0.dp shapes everywhere for a simple, handmade classic Android look
val YtPlusShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp)
)

@Composable
fun YtPlusTheme(
    themeMode: AppThemeMode = AppThemeMode.WHITE_MODE,
    content: @Composable () -> Unit
) {
    val isDark = themeMode != AppThemeMode.WHITE_MODE
    val colorScheme = when (themeMode) {
        AppThemeMode.WHITE_MODE -> WhiteModeColorScheme
        AppThemeMode.BLACK_MODE -> BlackModeColorScheme
        AppThemeMode.DARK_MODE -> DarkGrayColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = YtPlusTypography,
        shapes = YtPlusShapes,
        content = content
    )
}
