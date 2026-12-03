package com.example.bsstimer.ui.theme

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Composable
fun BssTimerTheme(
    themeChoiceOverride: String? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }
    val themeChoice = themeChoiceOverride ?: (prefs.getString("app_theme", "macro_dark") ?: "macro_dark")

    val (primaryColor, primaryContainerColor, onPrimaryColor) = when (themeChoice) {
        "blue_hive" -> Triple(BubblePrimary, BubbleContainer, Color(0xFF07131B))
        "red_hive" -> Triple(FlamePrimary, FlameContainer, Color.White)
        "white_hive" -> Triple(HoneyPrimary, HoneyContainer, Color(0xFF140E02))
        else -> Triple(BalloonPrimary, BalloonContainer, Color.White)
    }

    val colorScheme = darkColorScheme(
        primary = primaryColor,
        onPrimary = onPrimaryColor,
        primaryContainer = primaryContainerColor,
        onPrimaryContainer = TextPrimary,
        secondary = primaryColor,
        onSecondary = onPrimaryColor,
        secondaryContainer = SurfaceElevated,
        onSecondaryContainer = TextPrimary,
        tertiary = StatusReady,
        onTertiary = Color(0xFF041C0F),
        tertiaryContainer = StatusReadyContainer,
        onTertiaryContainer = StatusReady,
        error = StatusDanger,
        onError = Color.White,
        errorContainer = StatusDangerContainer,
        onErrorContainer = StatusDanger,
        background = BgCanvas,
        onBackground = TextPrimary,
        surface = SurfaceBase,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceElevated,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = BgCanvas,
        surfaceContainerLow = SurfaceBase,
        surfaceContainer = SurfaceElevated,
        surfaceContainerHigh = SurfaceHigher,
        outline = BorderFocus,
        outlineVariant = BorderSubtle
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
