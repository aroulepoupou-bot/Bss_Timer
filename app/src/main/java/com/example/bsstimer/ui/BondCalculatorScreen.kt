package com.example.bsstimer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bsstimer.model.formatHoney
import com.example.bsstimer.ui.components.AppTextField
import com.example.bsstimer.ui.components.PanelCard
import com.example.bsstimer.ui.components.SectionLabel
import com.example.bsstimer.ui.theme.*

data class BssLevelStep(
    val level: Int,
    val bondRequired: String,
    val baseCost: Long
)

val completeBssTable = listOf(
    BssLevelStep(1, "0", 0L),
    BssLevelStep(2, "10", 10_000L),
    BssLevelStep(3, "40", 40_000L),
    BssLevelStep(4, "200", 200_000L),
    BssLevelStep(5, "750", 750_000L),
    BssLevelStep(6, "4,000", 4_000_000L),
    BssLevelStep(7, "15,000", 15_000_000L),
    BssLevelStep(8, "60,000", 60_000_000L),
    BssLevelStep(9, "270,000", 270_000_000L),
    BssLevelStep(10, "450,000", 450_000_000L),
    BssLevelStep(11, "1,200,000", 1_200_000_000L),
    BssLevelStep(12, "2,000,000", 2_000_000_000L),
    BssLevelStep(13, "4,000,000", 4_000_000_000L),
    BssLevelStep(14, "7,000,000", 7_000_000_000L),
    BssLevelStep(15, "15,000,000", 15_000_000_000L),
    BssLevelStep(16, "120,000,000", 120_000_000_000L),
    BssLevelStep(17, "450,000,000", 450_000_000_000L),
    BssLevelStep(18, "1,900,000,000", 1_900_000_000_000L),
    BssLevelStep(19, "7,500,000,000", 7_500_000_000_000L),
    BssLevelStep(20, "15,000,000,000", 15_000_000_000_000L),
    BssLevelStep(21, "475,000,000,000", 475_000_000_000_000L),
    BssLevelStep(22, "4,500,000,000,000", 4_500_000_000_000_000L),
    BssLevelStep(23, "95,000,000,000,000", 95_000_000_000_000_000L),
    BssLevelStep(24, "900,000,000,000,000", 900_000_000_000_000_000L),
    BssLevelStep(25, "9,000,000,000,000,000", 9_000_000_000_000_000_000L)
)

@Composable
fun BondCalculatorScreen(onNavigate: (String) -> Unit) {
    var currentLevelStr by remember { mutableStateOf("7") }
    var targetLevelStr by remember { mutableStateOf("8") }
    var hiveSlotsStr by remember { mutableStateOf("50") }
    var bondBonusStr by remember { mutableStateOf("30") }

    val currentLevel = currentLevelStr.toIntOrNull()?.coerceIn(1, 25) ?: 7
    val targetLevel = targetLevelStr.toIntOrNull()?.coerceIn(1, 25) ?: 8
    val hiveSlots = hiveSlotsStr.toIntOrNull()?.coerceIn(1, 50) ?: 50
    val bondBonus = bondBonusStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 30.0

    var baseCostSum = 0L
    if (targetLevel > currentLevel) {
        for (lvl in (currentLevel + 1)..targetLevel) {
            val step = completeBssTable.find { it.level == lvl }
            if (step != null) {
                baseCostSum += step.baseCost
            }
        }
    }

    // Bond From Treats increases the bond earned per treat, so the honey cost
    // scales by the reciprocal of the bond multiplier (e.g. +30% => / 1.30).
    val bondMultiplier = 1.0 + (bondBonus / 100.0)
    val singleHoneyCost = (baseCostSum / bondMultiplier).toLong()
    val totalHiveCost = singleHoneyCost * hiveSlots
    val levelDelta = (targetLevel - currentLevel).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        SectionLabel(text = "Parameters")

        PanelCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppTextField(
                    value = currentLevelStr,
                    onValueChange = { currentLevelStr = it },
                    label = "From Level (1–25)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                AppTextField(
                    value = targetLevelStr,
                    onValueChange = { targetLevelStr = it },
                    label = "To Level (1–25)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppTextField(
                    value = hiveSlotsStr,
                    onValueChange = { hiveSlotsStr = it },
                    label = "Hive Slots",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                AppTextField(
                    value = bondBonusStr,
                    onValueChange = { bondBonusStr = it },
                    label = "Bond Bonus (%)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        SectionLabel(
            text = "Estimated Cost",
            trailing = {
                Text(
                    text = "Lv $currentLevel → Lv $targetLevel (+$levelDelta)",
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
                    color = TextMuted
                )
            }
        )

        PanelCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CostMetricTile(
                    label = "Single Bee",
                    value = formatHoney(singleHoneyCost),
                    subtext = "1 slot",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                CostMetricTile(
                    label = "Full Hive",
                    value = formatHoney(totalHiveCost),
                    subtext = "$hiveSlots slots",
                    accent = StatusWarning,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Base Cost (0% Bond)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "${formatHoney(baseCostSum)} / bee",
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle).copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bond From Treats Bonus",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "+${bondBonus.toInt()}%",
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle).copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = StatusReady
                )
            }
        }
    }
}

@Composable
private fun CostMetricTile(
    label: String,
    value: String,
    subtext: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = SurfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Text(
                text = value,
                style = TabularNumberStyle.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp
                ),
                color = accent
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = TextMuted
            )
        }
    }
}
