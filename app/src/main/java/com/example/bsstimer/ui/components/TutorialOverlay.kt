package com.example.bsstimer.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bsstimer.ui.theme.*
import com.example.bsstimer.util.t

@Composable
fun TutorialSpotlightOverlay(
    step: Int,
    totalSteps: Int = 13,
    appLanguage: String,
    onLanguageChange: (String) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSkip: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tutorial_glow")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Docked at the bottom with pointer arrow pointing up towards the highlighted feature
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Glowing pointer arrow pointing up to the highlighted tool/element
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                    .graphicsLayer {
                        rotationZ = 45f
                    }
            )

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceBase,
                border = BorderStroke(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha),
                            MaterialTheme.colorScheme.tertiary.copy(alpha = pulseAlpha * 0.8f)
                        )
                    )
                ),
                shadowElevation = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Row: Step counter badge, Progress dots & Skip button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = t("tutorial_step_counter", step, totalSteps),
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        // Mini progress dots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(totalSteps.coerceAtMost(14)) { index ->
                                val active = (index + 1) == step
                                Box(
                                    modifier = Modifier
                                        .size(if (active) 8.dp else 5.dp)
                                        .background(
                                            color = if (active) MaterialTheme.colorScheme.primary else TextMuted.copy(alpha = 0.4f),
                                            shape = CircleShape
                                        )
                                )
                            }
                        }

                        TextButton(
                            onClick = onSkip,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = t("tutorial_skip"),
                                color = TextMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Animated Step Title & Body Content
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(200)) + slideInHorizontally { it / 4 }) togetherWith
                                    (fadeOut(animationSpec = tween(150)) + slideOutHorizontally { -it / 4 })
                        },
                        label = "tutorial_step_animation"
                    ) { currentStep ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = t("tut_title_$currentStep"),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                ),
                                color = TextPrimary
                            )

                            HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                            // Step 1: Language Picker inside Tutorial with Target Highlight
                            if (currentStep == 1) {
                                val langPulseAlpha by infiniteTransition.animateFloat(
                                    initialValue = 0.5f,
                                    targetValue = 1f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(600, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "lang_pulse"
                                )

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    border = BorderStroke(
                                        width = 2.5.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = langPulseAlpha)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = t("language_title"),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = "🎯 CHOOSE YOUR LANGUAGE",
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf("en" to "EN 🇬🇧", "fr" to "FR 🇫🇷", "es" to "ES 🇪🇸").forEach { (code, label) ->
                                                FilterChip(
                                                    selected = appLanguage == code,
                                                    onClick = {
                                                        onLanguageChange(code)
                                                        onNext()
                                                    },
                                                    label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf("de" to "DE 🇩🇪", "zh" to "ZH 🇨🇳", "pt" to "PT 🇵🇹").forEach { (code, label) ->
                                                FilterChip(
                                                    selected = appLanguage == code,
                                                    onClick = {
                                                        onLanguageChange(code)
                                                        onNext()
                                                    },
                                                    label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = t("tut_body_$currentStep"),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    lineHeight = 21.sp,
                                    fontSize = 13.5.sp
                                ),
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Navigation Controls: Previous / Next
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (step > 1) {
                            SecondaryActionButton(
                                text = t("tutorial_prev"),
                                onClick = onPrev,
                                modifier = Modifier.height(38.dp)
                            )
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        PrimaryActionButton(
                            text = if (step < totalSteps) t("tutorial_next") else t("tutorial_finish"),
                            onClick = onNext,
                            modifier = Modifier.height(38.dp)
                        )
                    }
                }
            }
        }
    }
}
