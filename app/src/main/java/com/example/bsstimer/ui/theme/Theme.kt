package com.example.bsstimer.ui.theme

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
fun BssTimerTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }
    val themeChoice = prefs.getString("app_theme", "macro_dark") ?: "macro_dark"

    val primaryColor = when (themeChoice) {
        "blue_hive" -> BlueHivePrimary
        "red_hive" -> RedHivePrimary
        "white_hive" -> WhiteHivePrimary
        else -> MacroPrimaryBlue
    }

    val colorScheme = darkColorScheme(
        primary = primaryColor,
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
