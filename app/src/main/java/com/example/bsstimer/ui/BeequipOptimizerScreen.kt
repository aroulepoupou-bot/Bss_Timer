package com.example.bsstimer.ui

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bsstimer.data.BeequipRepository
import com.example.bsstimer.model.AppliedWaxSlot
import com.example.bsstimer.model.OptimizationResult
import com.example.bsstimer.model.UserStatGoal
import com.example.bsstimer.model.WaxType
import com.example.bsstimer.optimizer.BeequipOptimizerEngine

class SlotState(
    initialWaxType: WaxType = WaxType.HARD,
    initialSucceeded: Boolean = true,
    initialIsApplied: Boolean = false,
) {
    var waxType by mutableStateOf(initialWaxType)
    var succeeded by mutableStateOf(initialSucceeded)
    var isApplied by mutableStateOf(initialIsApplied)
}

@Composable
fun BeequipOptimizerScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val beequips = remember { BeequipRepository.getBeequips(context) }

    var selectedBeequipIndex by remember { mutableIntStateOf(0) }
    val currentBeequip = beequips.getOrElse(selectedBeequipIndex) { beequips.first() }

    var potentialStr by remember { mutableStateOf("0") }
    var useGuideRules by remember(currentBeequip.id) { mutableStateOf(false) }
    var showBeequipDialog by remember { mutableStateOf(false) }

    val unwaxableBeequips = listOf("bottle_cap", "camo_bandana", "electric_candle", "pink_eraser", "thimble", "warm_scarf")
    val noGuideBeequips = listOf("beesmas_tree_hat")
    val isWorthWaxing = !unwaxableBeequips.contains(currentBeequip.id) && !noGuideBeequips.contains(currentBeequip.id)

    LaunchedEffect(isWorthWaxing) {
        if (!isWorthWaxing) {
            useGuideRules = false
        }
    }

    val waxSlots = remember(currentBeequip.id) {
        mutableStateListOf(
            SlotState(), SlotState(), SlotState(), SlotState(), SlotState()
        )
    }

    val ownedStatValues = remember(currentBeequip.id) {
        mutableStateMapOf<String, String>()
    }

    val ownedTokens = remember(currentBeequip.id) {
        mutableStateMapOf<String, Boolean>()
    }

    val statPriorities = remember(currentBeequip.id) {
        mutableStateMapOf<String, Int>().apply {
            currentBeequip.stats.forEach { stat ->
                val uniqueKey = "${stat.kind}_${stat.statName}"
                put(uniqueKey, 0)
            }
        }
    }

    val statTargetValues = remember(currentBeequip.id) {
        mutableStateMapOf<String, String>().apply {
            currentBeequip.stats.forEach { stat ->
                val uniqueKey = "${stat.kind}_${stat.statName}"
                put(uniqueKey, "")
            }
        }
    }

    var optimizationResult by remember { mutableStateOf<OptimizationResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }

    if (showBeequipDialog) {
        var searchQuery by remember { mutableStateOf("") }
        val sortedAndFiltered = remember(beequips, searchQuery) {
            beequips.asSequence().sortedBy { it.name }.filter { it.name.contains(searchQuery, ignoreCase = true) }.toList()
        }

        AlertDialog(
            onDismissRequest = { showBeequipDialog = false },
            title = { Text("Select Beequip", fontSize = 16.sp) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().height(350.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search Beequip...", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(sortedAndFiltered, key = { it.id }) { beequip ->
                            val originalIndex = beequips.indexOf(beequip)
                            val isSelected = originalIndex == selectedBeequipIndex
                            Button(
                                onClick = {
                                    selectedBeequipIndex = originalIndex
                                    optimizationResult = null
                                    errorMessage = null
                                    showBeequipDialog = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = beequip.name,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBeequipDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Text(
                text = "🐝 Beequip Optimizer (Wax Tool)",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        item(key = "step1_card") {
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Step 1: Select Beequip",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = { showBeequipDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Selected: ${currentBeequip.name} ▾",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        item(key = "guide_toggle_card") {
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (!isWorthWaxing) {
                        val noteText = if (unwaxableBeequips.contains(currentBeequip.id)) {
                            "⚠️ Guide Note: According to the community guide, this beequip is NOT worth waxing. Official Guide Rules are disabled, but you can still use custom target stats below."
                        } else {
                            "⚠️ Guide Note: This beequip is not covered by official guide rules, but you can still use custom goals below."
                        }
                        Text(
                            text = noteText,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("📘 Optimize Beequip (Guide Rules)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (isWorthWaxing) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Enable if you want to follow the official community guide meta, or keep disabled to target your own custom stats.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = useGuideRules,
                            onCheckedChange = { useGuideRules = it },
                            enabled = isWorthWaxing
                        )
                    }
                }
            }
        }

        item(key = "step2_card") {
            Card(
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Step 2: Beequip State & Chronological Wax Slots (1 to 5)",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = potentialStr,
                        onValueChange = { potentialStr = it },
                        label = { Text("Beequip Potential (0 - 5)", fontSize = 11.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Exact Applied Wax History (Slot by Slot):", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(6.dp))

                    waxSlots.forEachIndexed { index, slot ->
                        WaxSlotRow(slotNum = index + 1, slot = slot)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Current Stats & Tokens Owned on this Beequip:",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    currentBeequip.stats.forEach { stat ->
                        val isPureToken = (stat.minBaseValue == "-" && stat.maxBaseValue == "-" && stat.maxTotalValue == "-")
                        val labelType = if (stat.kind == "hive_bonus") "Hive" else if (isPureToken) "Token" else "Bee"

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${stat.statName} ($labelType) [Base: ${stat.minBaseValue}-${stat.maxBaseValue} | Max Total: ${stat.maxTotalValue}]",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )

                                if (isPureToken) {
                                    val isChecked = ownedTokens[stat.statName] ?: false
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { ownedTokens[stat.statName] = it }
                                    )
                                } else {
                                    val currentValue = ownedStatValues[stat.statName] ?: ""
                                    OutlinedTextField(
                                        value = currentValue,
                                        onValueChange = { ownedStatValues[stat.statName] = it },
                                        label = { Text("Value / %", fontSize = 10.sp) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.width(100.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!useGuideRules) {
            item(key = "step3_card") {
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Step 3: Target Goals & Exact Values",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "P1 = Indispensable, P2 = Important, P3 = Bonus. Enter exact target %/value desired.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        currentBeequip.stats.forEach { stat ->
                            val uniqueKey = "${stat.kind}_${stat.statName}"
                            val priority = statPriorities[uniqueKey] ?: 0
                            val targetVal = statTargetValues[uniqueKey] ?: ""
                            val isPureToken = stat.minBaseValue == "-" && stat.maxBaseValue == "-" && stat.maxTotalValue == "-"
                            val labelType = if (stat.kind == "hive_bonus") "Hive" else if (isPureToken) "Token" else "Bee"

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${stat.statName} ($labelType)",
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (stat.causticNeeded) {
                                            Text("⚠️ Caustic Needed", color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                                        }
                                    }

                                    if (!isPureToken) {
                                        OutlinedTextField(
                                            value = targetVal,
                                            onValueChange = { statTargetValues[uniqueKey] = it },
                                            label = { Text("Target %", fontSize = 10.sp) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.width(90.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(0 to "Off", 1 to "P1", 2 to "P2", 3 to "P3").forEach { (pLevel, label) ->
                                        val active = priority == pLevel
                                        Button(
                                            onClick = { statPriorities[uniqueKey] = pLevel },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                            modifier = Modifier.height(28.dp).padding(horizontal = 2.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                            )
                                        ) {
                                            Text(label, fontSize = 10.sp, color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (errorMessage != null) {
            item(key = "error_msg") {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        item(key = "run_button") {
            MacroButton(
                text = if (isAnalyzing) "Simulating..." else "🚀 Run Beequip Optimizer",
                onClick = {
                    if (!isAnalyzing) {
                        val goals = if (useGuideRules) {
                            listOf(UserStatGoal(currentBeequip.stats.firstOrNull()?.statName ?: "Guide", 1, false))
                        } else {
                            statPriorities.filter { it.value > 0 }.mapNotNull { entry ->
                                val statObj = currentBeequip.stats.find { "${it.kind}_${it.statName}" == entry.key }
                                statObj?.let { UserStatGoal(it.statName, entry.value, it.causticNeeded) }
                            }
                        }

                        if (!useGuideRules && goals.isEmpty()) {
                            errorMessage = "⚠️ Error: Please select at least one target stat goal (P1, P2, or P3)."
                            optimizationResult = null
                            return@MacroButton
                        }

                        errorMessage = null
                        isAnalyzing = true

                        // Bug 1 Fix: Use mapIndexedNotNull with real 1-based index (index + 1)
                        val appliedWaxes = waxSlots.mapIndexedNotNull { index, slot ->
                            if (slot.isApplied) AppliedWaxSlot(slotNumber = index + 1, waxType = slot.waxType, succeeded = slot.succeeded) else null
                        }

                        val parsedStats = ownedStatValues.mapValues { entry ->
                            entry.value.toDoubleOrNull()
                        }

                        optimizationResult = BeequipOptimizerEngine.optimize(
                            beequip = currentBeequip,
                            appliedWaxes = appliedWaxes,
                            goals = goals,
                            ownedStatValues = parsedStats,
                            ownedTokens = ownedTokens,
                            potential = potentialStr.toIntOrNull() ?: 0,
                            useGuideRules = useGuideRules
                        )
                        isAnalyzing = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (optimizationResult != null) {
            item(key = "result_card") {
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "⚠️ Disclaimer: Ensure your potential and current stat values are entered accurately. Incorrect or missing stats can affect prediction accuracy.",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "🏆 Optimization Result [Status: ${optimizationResult!!.status}]",
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        optimizationResult!!.nextRecommendedWax?.let { wax ->
                            Text(
                                text = "👉 Next Recommended: ${wax.displayName}",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        optimizationResult!!.successProbability?.let { prob ->
                            Text(
                                text = "• Success Chance: ${(prob * 100).toInt()}%",
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        optimizationResult!!.destructionRisk?.let { risk ->
                            Text(
                                text = "• Destruction Risk: ${(risk * 100).toInt()}%",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = optimizationResult!!.explanation,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        item(key = "back_button") {
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                MacroButton(
                    text = "← Back to Menu",
                    onClick = { onNavigate("menu") },
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}

@Composable
fun WaxSlotRow(
    slotNum: Int,
    slot: SlotState
) {
    var waxExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Checkbox(
                checked = slot.isApplied,
                onCheckedChange = { slot.isApplied = it }
            )
            Text("Slot $slotNum", fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }

        if (slot.isApplied) {
            Box {
                Button(
                    onClick = { waxExpanded = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(slot.waxType.name, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                }

                DropdownMenu(
                    expanded = waxExpanded,
                    onDismissRequest = { waxExpanded = false }
                ) {
                    listOf(WaxType.SOFT, WaxType.HARD, WaxType.CAUSTIC, WaxType.SWIRLED).forEach { wType ->
                        DropdownMenuItem(
                            text = { Text(wType.name, fontSize = 12.sp) },
                            onClick = {
                                slot.waxType = wType
                                waxExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = { slot.succeeded = !slot.succeeded },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (slot.succeeded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                ),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(if (slot.succeeded) "Pass ✅" else "Fail ❌", fontSize = 10.sp, color = MaterialTheme.colorScheme.onPrimary)
            }
        } else {
            Text("Empty / Not Used", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
