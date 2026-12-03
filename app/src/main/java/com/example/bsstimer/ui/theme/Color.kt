package com.example.bsstimer.ui.theme

import androidx.compose.ui.graphics.Color

// Core Obsidian / Slate Neutrals
val BgCanvas = Color(0xFF0B0C0F)
val SurfaceBase = Color(0xFF13151A)
val SurfaceElevated = Color(0xFF1A1D24)
val SurfaceHigher = Color(0xFF222630)
val BorderSubtle = Color(0xFF262A34)
val BorderFocus = Color(0xFF3A4152)

val TextPrimary = Color(0xFFF3F4F6)
val TextSecondary = Color(0xFF9CA3AF)
val TextMuted = Color(0xFF6B7280)

// Semantic Status Colors
val StatusReady = Color(0xFF22C55E)
val StatusReadyContainer = Color(0xFF10281B)
val StatusWarning = Color(0xFFF59E0B)
val StatusWarningContainer = Color(0xFF2A2010)
val StatusDanger = Color(0xFFEF4444)
val StatusDangerContainer = Color(0xFF2D1418)

// Theme Accents (Balloon / Bubble / Flame / Honey)
val BalloonPrimary = Color(0xFF5B8DEF)
val BalloonContainer = Color(0xFF182540)

val BubblePrimary = Color(0xFF38BDF8)
val BubbleContainer = Color(0xFF0F293A)

val FlamePrimary = Color(0xFFF43F5E)
val FlameContainer = Color(0xFF35141E)

val HoneyPrimary = Color(0xFFF59E0B)
val HoneyContainer = Color(0xFF30220D)

// Brand / External
val DiscordBlurple = Color(0xFF5865F2)

// Legacy aliases kept for compatibility if referenced elsewhere
val MacroDarkBackground = BgCanvas
val MacroSurface = SurfaceBase
val MacroSurfaceVariant = SurfaceElevated
val MacroPrimaryBlue = BalloonPrimary
val MacroRed = StatusDanger
val MacroGreen = StatusReady
val MacroAccent = BalloonPrimary
val MacroTextWhite = TextPrimary
val MacroTextGray = TextSecondary
val BlueHivePrimary = BubblePrimary
val RedHivePrimary = FlamePrimary
val WhiteHivePrimary = HoneyPrimary
