package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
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
import com.example.data.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = ObsidianInk,
    onPrimary = AlabasterBg,
    primaryContainer = TravertineSurfaceVariant,
    onPrimaryContainer = ObsidianInk,
    secondary = AgedBronze,
    onSecondary = Color.White,
    secondaryContainer = AgedBronzeContainer,
    onSecondaryContainer = EspressoTaupe,
    tertiary = EspressoTaupe,
    onTertiary = AlabasterBg,
    background = AlabasterBg,
    onBackground = ObsidianInk,
    surface = TravertineSurface,
    onSurface = ObsidianInk,
    surfaceVariant = TravertineSurfaceVariant,
    onSurfaceVariant = MutedStoneText,
    outline = StoneOutline,
    outlineVariant = StoneOutlineVariant,
    error = OxbloodError,
    onError = Color.White,
    surfaceContainerLowest = TravertineSurface,
    surfaceContainerLow = Color(0xFFECECE9),
    surfaceContainer = Color(0xFFE5E5E1),
    surfaceContainerHigh = Color(0xFFDDDDD8),
    surfaceContainerHighest = Color(0xFFD5D5CF)
)

private val DarkColorScheme = darkColorScheme(
    primary = ChampagneBone,
    onPrimary = ObsidianBg,
    primaryContainer = ChampagneContainer,
    onPrimaryContainer = ChampagneBone,
    secondary = MutedBrass,
    onSecondary = ObsidianBg,
    secondaryContainer = Color(0xFF261C17),
    onSecondaryContainer = ChampagneBone,
    tertiary = SmokedTaupe,
    onTertiary = IvoryText,
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = CharcoalSurface,
    onSurface = IvoryText,
    surfaceVariant = CharcoalSurfaceVariant,
    onSurfaceVariant = MutedNoirText,
    outline = NoirOutline,
    outlineVariant = NoirOutlineVariant,
    error = OxbloodErrorDark,
    onError = ObsidianBg,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = Color(0xFF111316),
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = Color(0xFF1B1E23),
    surfaceContainerHighest = Color(0xFF24282F)
)

val AurevoShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun AurevoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AurevoTypography,
        shapes = AurevoShapes,
        content = content
    )
}
