package com.example.nestra.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.nestra.data.repository.ThemeMode

private val NestraDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = NavyVoid,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = SubtleVioletSoft,
    onSecondary = NavyVoid,
    secondaryContainer = VioletContainer,
    onSecondaryContainer = Color(0xFFDDD6FE),
    tertiary = EmeraldAccent,
    onTertiary = NavyVoid,
    background = NavyVoid,
    onBackground = TextPrimaryDark,
    surface = NavyObsidian,
    onSurface = TextPrimaryDark,
    surfaceVariant = NavySurface,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = NavyVoid,
    surfaceContainerLow = NavyObsidian,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavySurfaceHigh,
    outline = NavyBorder,
    outlineVariant = Color(0xFF1A2542),
    error = CoralRed,
    onError = Color.White
)

private val NestraLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = EmeraldAccent,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = LightBackground,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = CoralRed,
    onError = Color.White
)

@Composable
fun NestraTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) NestraDarkColorScheme else NestraLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDark
                    isAppearanceLightNavigationBars = !useDark
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NestraTypography,
        shapes = NestraShapes,
        content = content
    )
}
