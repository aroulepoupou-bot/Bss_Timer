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

    val multiplier = (1.0 - (bondBonus / 100.0)).coerceAtLeast(0.01)
    val singleHoneyCost = (baseCostSum * multiplier).toLong()
    val totalHiveCost = singleHoneyCost * hiveSlots

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "🍬 Bee Bond & Level Range Calculator",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Settings Card with From / To Level selector
        Card(
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "⚙️ Calculator Settings (Official BSS Table)",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = currentLevelStr,
                        onValueChange = { currentLevelStr = it },
                        label = { Text("From Level (1-25)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                    OutlinedTextField(
                        value = targetLevelStr,
                        onValueChange = { targetLevelStr = it },
                        label = { Text("To Level (1-25)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = hiveSlotsStr,
                        onValueChange = { hiveSlotsStr = it },
                        label = { Text("Hive Slots") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                    OutlinedTextField(
                        value = bondBonusStr,
                        onValueChange = { bondBonusStr = it },
                        label = { Text("Bond Bonus %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Results Card
        Card(
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "📊 Official BSS Cost Results",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "🐝 Single Bee (Level $currentLevel ➔ Level $targetLevel):",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp
                )
                Text(
                    text = "• Honey Cost: ${formatHoney(singleHoneyCost)}",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surface)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Hive Total ($hiveSlots unlocked slots):",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp
                )
                Text(
                    text = "• Total Hive Honey Cost: ${formatHoney(totalHiveCost)}",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Box(modifier = Modifier.fillMaxWidth()) {
            MacroButton(
                text = "← Back to Menu",
                onClick = { onNavigate("menu") },
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    }
}
