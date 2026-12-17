package com.example.bsstimer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bsstimer.ui.theme.*
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Strips leading decorative emoji/symbol prefixes from internal timer keys
 * while preserving the exact key string for SharedPreferences and routing.
 */
fun cleanTimerLabel(rawKey: String): String {
    val spaceIdx = rawKey.indexOf(' ')
    if (spaceIdx <= 0) return rawKey
    val prefix = rawKey.substring(0, spaceIdx)
    val hasLetterOrDigit = prefix.any { it.isLetterOrDigit() }
    return if (!hasLetterOrDigit) {
        rawKey.substring(spaceIdx + 1).trim()
    } else {
        rawKey
    }
}

fun formatCountdown(remainingSeconds: Long): String {
    val rem = remainingSeconds.coerceAtLeast(0L)
    val d = rem / 86400
    val h = (rem % 86400) / 3600
    val m = (rem % 3600) / 60
    val s = rem % 60
    return if (d > 0) {
        String.format(Locale.getDefault(), "%dd %02dh %02dm %02ds", d, h, m, s)
    } else {
        String.format(Locale.getDefault(), "%02dh %02dm %02ds", h, m, s)
    }
}

fun formatDurationShort(totalSeconds: Int): String {
    if (totalSeconds <= 0) return ""
    val days = totalSeconds / 86400
    val hours = (totalSeconds % 86400) / 3600
    val mins = (totalSeconds % 3600) / 60
    return when {
        days > 0 && hours == 0 -> "${days}d"
        days > 0 -> "${days}d ${hours}h"
        hours > 0 && mins == 0 -> "${hours}h"
        hours > 0 -> "${hours}h ${mins}m"
        else -> "${mins}m"
    }
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun PanelCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SurfaceBase,
    borderColor: Color = BorderSubtle,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun StatusBadge(
    text: String,
    textColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    dotColor: Color? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = BorderStroke(1.dp, textColor.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = text,
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TabularNumberStyle
            )
        }
    }
}

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        placeholder = if (placeholder != null) {
            { Text(placeholder, fontSize = 13.sp, color = TextMuted) }
        } else null,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        textStyle = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle).copy(
            color = TextPrimary,
            fontWeight = FontWeight.Medium
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = BorderSubtle,
            focusedContainerColor = SurfaceElevated,
            unfocusedContainerColor = SurfaceElevated,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = TextSecondary,
            cursorColor = MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = SurfaceHigher,
            disabledContentColor = TextMuted
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp)
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SecondaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    contentColor: Color = if (active) MaterialTheme.colorScheme.primary else TextPrimary
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else SurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else BorderSubtle
        )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(
                text = text,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// --- Minimalist Custom Geometric Icons (Crisp, Serious, Zero Dependency Overhead) ---

@Composable
fun HexagonBrandIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = (minOf(w, h) / 2f) * 0.88f
        val path = Path().apply {
            for (i in 0 until 6) {
                val angle = Math.toRadians((60 * i - 30).toDouble())
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(
            path = path,
            color = tint.copy(alpha = 0.16f)
        )
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 1.75.dp.toPx(), join = StrokeJoin.Round)
        )
        drawCircle(
            color = tint,
            radius = r * 0.24f,
            center = Offset(cx, cy)
        )
    }
}

enum class ModuleGlyph {
    PLANTERS,
    DISPENSERS,
    BEESMAS,
    BOSSES,
    ALERTS,
    GEAR,
    CALCULATOR,
    OPTIMIZER
}

@Composable
fun ModuleIcon(
    glyph: ModuleGlyph,
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.65.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (glyph) {
            ModuleGlyph.PLANTERS -> {
                // Sprout / leaf geometry
                drawLine(tint, Offset(w * 0.5f, h * 0.85f), Offset(w * 0.5f, h * 0.35f), stroke.width, StrokeCap.Round)
                val leafLeft = Path().apply {
                    moveTo(w * 0.5f, h * 0.55f)
                    cubicTo(w * 0.2f, h * 0.55f, w * 0.18f, h * 0.24f, w * 0.48f, h * 0.32f)
                }
                val leafRight = Path().apply {
                    moveTo(w * 0.5f, h * 0.45f)
                    cubicTo(w * 0.8f, h * 0.45f, w * 0.82f, h * 0.16f, w * 0.52f, h * 0.25f)
                }
                drawPath(leafLeft, tint, style = stroke)
                drawPath(leafRight, tint, style = stroke)
                drawLine(tint, Offset(w * 0.28f, h * 0.85f), Offset(w * 0.72f, h * 0.85f), stroke.width, StrokeCap.Round)
            }
            ModuleGlyph.DISPENSERS -> {
                // Box / dispenser module
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.22f),
                    size = Size(w * 0.64f, h * 0.62f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = stroke
                )
                drawLine(tint, Offset(w * 0.18f, h * 0.45f), Offset(w * 0.82f, h * 0.45f), stroke.width)
                drawLine(tint, Offset(w * 0.42f, h * 0.62f), Offset(w * 0.58f, h * 0.62f), stroke.width, StrokeCap.Round)
            }
            ModuleGlyph.BEESMAS -> {
                // Snowflake / star crystal
                val cx = w * 0.5f
                val cy = h * 0.5f
                val r = w * 0.36f
                for (i in 0 until 3) {
                    val angle = Math.toRadians((i * 60).toDouble())
                    val dx = (r * cos(angle)).toFloat()
                    val dy = (r * sin(angle)).toFloat()
                    drawLine(tint, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), stroke.width, StrokeCap.Round)
                }
            }
            ModuleGlyph.BOSSES -> {
                // Crossed target / shield crest
                val shield = Path().apply {
                    moveTo(w * 0.5f, h * 0.14f)
                    lineTo(w * 0.82f, h * 0.26f)
                    lineTo(w * 0.78f, h * 0.6f)
                    lineTo(w * 0.5f, h * 0.86f)
                    lineTo(w * 0.22f, h * 0.6f)
                    lineTo(w * 0.18f, h * 0.26f)
                    close()
                }
                drawPath(shield, tint, style = stroke)
                drawLine(tint, Offset(w * 0.5f, h * 0.34f), Offset(w * 0.5f, h * 0.64f), stroke.width, StrokeCap.Round)
            }
            ModuleGlyph.ALERTS -> {
                // Bell / pulse
                val bell = Path().apply {
                    moveTo(w * 0.26f, h * 0.68f)
                    lineTo(w * 0.26f, h * 0.44f)
                    cubicTo(w * 0.26f, h * 0.22f, w * 0.74f, h * 0.22f, w * 0.74f, h * 0.44f)
                    lineTo(w * 0.74f, h * 0.68f)
                    lineTo(w * 0.84f, h * 0.74f)
                    lineTo(w * 0.16f, h * 0.74f)
                    close()
                }
                drawPath(bell, tint, style = stroke)
                drawLine(tint, Offset(w * 0.43f, h * 0.85f), Offset(w * 0.57f, h * 0.85f), stroke.width, StrokeCap.Round)
            }
            ModuleGlyph.GEAR -> {
                // Precision sliders / layers
                drawLine(tint, Offset(w * 0.2f, h * 0.32f), Offset(w * 0.8f, h * 0.32f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.2f, h * 0.52f), Offset(w * 0.8f, h * 0.52f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.2f, h * 0.72f), Offset(w * 0.8f, h * 0.72f), stroke.width, StrokeCap.Round)
                drawCircle(SurfaceBase, 2.8.dp.toPx(), Offset(w * 0.38f, h * 0.32f))
                drawCircle(tint, 2.8.dp.toPx(), Offset(w * 0.38f, h * 0.32f), style = stroke)
                drawCircle(SurfaceBase, 2.8.dp.toPx(), Offset(w * 0.64f, h * 0.52f))
                drawCircle(tint, 2.8.dp.toPx(), Offset(w * 0.64f, h * 0.52f), style = stroke)
                drawCircle(SurfaceBase, 2.8.dp.toPx(), Offset(w * 0.44f, h * 0.72f))
                drawCircle(tint, 2.8.dp.toPx(), Offset(w * 0.44f, h * 0.72f), style = stroke)
            }
            ModuleGlyph.CALCULATOR -> {
                // Grid matrix
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.2f, h * 0.16f),
                    size = Size(w * 0.6f, h * 0.68f),
                    cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
                    style = stroke
                )
                drawLine(tint, Offset(w * 0.32f, h * 0.34f), Offset(w * 0.68f, h * 0.34f), stroke.width, StrokeCap.Round)
                drawCircle(tint, 1.3.dp.toPx(), Offset(w * 0.36f, h * 0.54f))
                drawCircle(tint, 1.3.dp.toPx(), Offset(w * 0.5f, h * 0.54f))
                drawCircle(tint, 1.3.dp.toPx(), Offset(w * 0.64f, h * 0.54f))
                drawCircle(tint, 1.3.dp.toPx(), Offset(w * 0.36f, h * 0.7f))
                drawCircle(tint, 1.3.dp.toPx(), Offset(w * 0.5f, h * 0.7f))
                drawCircle(tint, 1.3.dp.toPx(), Offset(w * 0.64f, h * 0.7f))
            }
            ModuleGlyph.OPTIMIZER -> {
                // Hexagon prism (Beequip optimizer)
                val cx = w / 2f
                val cy = h / 2f
                val r = w * 0.36f
                val path = Path().apply {
                    for (i in 0 until 6) {
                        val angle = Math.toRadians((60 * i - 30).toDouble())
                        val x = cx + (r * cos(angle)).toFloat()
                        val y = cy + (r * sin(angle)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(path, tint, style = stroke)
                drawCircle(tint, 2.dp.toPx(), Offset(cx, cy))
            }
        }
    }
}

@Composable
fun BackArrowIcon(
    tint: Color = TextPrimary,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(tint, Offset(w * 0.78f, h * 0.5f), Offset(w * 0.24f, h * 0.5f), stroke.width, StrokeCap.Round)
        val chevron = Path().apply {
            moveTo(w * 0.48f, h * 0.25f)
            lineTo(w * 0.22f, h * 0.5f)
            lineTo(w * 0.48f, h * 0.75f)
        }
        drawPath(chevron, tint, style = stroke)
    }
}

@Composable
fun ChevronRightIcon(
    tint: Color = TextMuted,
    modifier: Modifier = Modifier.size(16.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.36f, h * 0.24f)
            lineTo(w * 0.64f, h * 0.5f)
            lineTo(w * 0.36f, h * 0.76f)
        }
        drawPath(path, tint, style = stroke)
    }
}

@Composable
fun ChevronDownIcon(
    tint: Color = TextSecondary,
    modifier: Modifier = Modifier.size(16.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.38f)
            lineTo(w * 0.5f, h * 0.64f)
            lineTo(w * 0.76f, h * 0.38f)
        }
        drawPath(path, tint, style = stroke)
    }
}

@Composable
fun StarIcon(
    filled: Boolean,
    tint: Color,
    modifier: Modifier = Modifier.size(16.dp)
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outer = size.minDimension * 0.42f
        val inner = outer * 0.46f
        val path = Path().apply {
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outer else inner
                val angle = Math.toRadians((i * 36 - 90).toDouble())
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        if (filled) {
            drawPath(path, tint)
        } else {
            drawPath(path, tint, style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}

@Composable
fun SearchIcon(
    tint: Color = TextMuted,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(
            color = tint,
            radius = w * 0.27f,
            center = Offset(w * 0.44f, h * 0.44f),
            style = stroke
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.64f, h * 0.64f),
            end = Offset(w * 0.84f, h * 0.84f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun SettingsIcon(
    tint: Color = TextPrimary,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cx = w / 2f
        val cy = h / 2f
        // Draw outer gear circle / teeth representation
        drawCircle(
            color = tint,
            radius = w * 0.22f,
            center = Offset(cx, cy),
            style = stroke
        )
        for (i in 0 until 6) {
            val angle = Math.toRadians((i * 60).toDouble())
            val x1 = cx + (w * 0.28f * cos(angle)).toFloat()
            val y1 = cy + (h * 0.28f * sin(angle)).toFloat()
            val x2 = cx + (w * 0.42f * cos(angle)).toFloat()
            val y2 = cy + (h * 0.42f * sin(angle)).toFloat()
            drawLine(tint, Offset(x1, y1), Offset(x2, y2), stroke.width + 0.4.dp.toPx(), StrokeCap.Round)
        }
    }
}

