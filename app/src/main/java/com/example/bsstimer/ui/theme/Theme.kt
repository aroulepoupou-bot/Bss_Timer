package com.example.bsstimer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val MacroDarkColorScheme = darkColorScheme(
    primary = MacroPrimaryBlue,
    secondary = MacroAccent,
    tertiary = MacroGreen,
    background = MacroDarkBackground,
    surface = MacroSurface,
    surfaceVariant = MacroSurfaceVariant,
    onPrimary = MacroTextWhite,
    onSecondary = MacroTextWhite,
    onBackground = MacroTextWhite,
    onSurface = MacroTextWhite,
    onSurfaceVariant = MacroTextGray
)

@Composable
fun BssTimerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MacroDarkColorScheme,
        typography = Typography,
        content = content
    )
}
