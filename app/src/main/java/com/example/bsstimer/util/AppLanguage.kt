package com.example.bsstimer.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** Active interface language. Changing it recomposes every screen that reads [t]. */
val LocalAppLanguage = staticCompositionLocalOf { "en" }

@Composable
fun t(key: String, vararg args: Any?): String {
    return LocalizationHelper.tr(key, LocalAppLanguage.current, *args)
}
