package com.example.bsstimer.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.bsstimer.data.BeequipRepository
import com.example.bsstimer.model.AppliedWaxSlot
import com.example.bsstimer.model.OptimizationResult
import com.example.bsstimer.model.OptimizationStatus
import com.example.bsstimer.model.UserStatGoal
import com.example.bsstimer.model.WaxType
import com.example.bsstimer.optimizer.BeequipOptimizerEngine
import com.example.bsstimer.ui.components.*
import com.example.bsstimer.ui.theme.*
import java.util.Locale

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
fun BeequipOptimizerScreen(
    onNavigate: (String) -> Unit,
    highlightedTutorialStep: Int? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wax_glow")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wax_pulse"
    )

    val context = LocalContext.current
    val beequips = remember { BeequipRepository.getBeequips(context) }

    var selectedBeequipIndex by remember { mutableIntStateOf(0) }
    val currentBeequip = beequips.getOrElse(selectedBeequipIndex) { beequips.first() }

    var potential by remember { mutableIntStateOf(0) }
    var useGuideRules by remember(currentBeequip.id) { mutableStateOf(false) }
    var strategyChoice by remember(currentBeequip.id) { mutableStateOf<String?>(null) }
    var thumbtackPreference by remember(currentBeequip.id) { mutableStateOf<String?>(null) }
    var showBeequipDialog by remember { mutableStateOf(false) }
    var showBeequipValueDialog by remember { mutableStateOf(false) }

    val unwaxableBeequips = remember {
        setOf("bottle_cap", "camo_bandana", "electric_candle", "pink_eraser", "thimble", "warm_scarf")
    }
    val noGuideBeequips = remember {
        setOf("beesmas_tree_hat", "lump_of_coal")
    }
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
                put("${stat.kind}_${stat.statName}", 0)
            }
        }
    }

    val statTargetValues = remember(currentBeequip.id) {
        mutableStateMapOf<String, String>().apply {
            currentBeequip.stats.forEach { stat ->
                put("${stat.kind}_${stat.statName}", "")
            }
        }
    }

    var optimizationResult by remember { mutableStateOf<OptimizationResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }

    LaunchedEffect(
        currentBeequip.id,
        potential,
        useGuideRules,
        strategyChoice,
        thumbtackPreference,
        waxSlots.toList(),
        waxSlots.map { listOf(it.isApplied, it.waxType, it.succeeded) },
        ownedStatValues.toMap(),
        ownedTokens.toMap()
    ) {
        val goals = if (useGuideRules) {
            listOf(UserStatGoal(currentBeequip.stats.firstOrNull()?.statName ?: "Guide", 1, false))
        } else {
            statPriorities.filter { it.value > 0 }.mapNotNull { entry ->
                val statObj = currentBeequip.stats.find { "${it.kind}_${it.statName}" == entry.key }
                val targetVal = statTargetValues[entry.key]?.replace(',', '.')?.toDoubleOrNull()
                statObj?.let { UserStatGoal(it.statName, entry.value, it.causticNeeded, targetVal, it.kind) }
            }
        }

        if (useGuideRules || goals.isNotEmpty()) {
            val appliedWaxes = waxSlots.mapIndexedNotNull { index, slot ->
                if (slot.isApplied) AppliedWaxSlot(slotNumber = index + 1, waxType = slot.waxType, succeeded = slot.succeeded) else null
            }

            val parsedStats = buildMap<String, Double?> {
                currentBeequip.stats.forEach { stat ->
                    val uniqueKey = "${stat.kind}_${stat.statName}"
                    val parsed = ownedStatValues[uniqueKey]?.replace(',', '.')?.toDoubleOrNull()
                    if (parsed != null) {
                        put(uniqueKey, parsed)
                    }
                }
            }

            if (useGuideRules && currentBeequip.id == "reindeer_antlers" && strategyChoice == null) {
                optimizationResult = null
                errorMessage = "Please select your Reindeer Antlers strategy ('Capacity Hive Bonus' or 'Going for Baby Love')."
            } else if (useGuideRules && currentBeequip.id == "thumbtack") {
                val rba = parsedStats["hive_bonus_%Red Bee Attack"]
                if (rba != null && rba >= 3.0 && thumbtackPreference == null) {
                    optimizationResult = null
                    errorMessage = "Please select your Thumbtack preference ('Go for Caustic' or 'Play Safe / Hard Wax all 5 times')."
                } else {
                    errorMessage = null
                    optimizationResult = BeequipOptimizerEngine.optimize(
                        beequip = currentBeequip,
                        appliedWaxes = appliedWaxes,
                        goals = goals,
                        ownedStatValues = parsedStats,
                        ownedTokens = ownedTokens,
                        potential = potential,
                        useGuideRules = useGuideRules,
                        strategyChoice = strategyChoice,
                        thumbtackPreference = thumbtackPreference
                    )
                }
            } else {
                errorMessage = null
                optimizationResult = BeequipOptimizerEngine.optimize(
                    beequip = currentBeequip,
                    appliedWaxes = appliedWaxes,
                    goals = goals,
                    ownedStatValues = parsedStats,
                    ownedTokens = ownedTokens,
                    potential = potential,
                    useGuideRules = useGuideRules,
                    strategyChoice = strategyChoice,
                    thumbtackPreference = thumbtackPreference
                )
            }
        }
    }

    if (showBeequipDialog) {
        var searchQuery by remember { mutableStateOf("") }
        val sortedAndFiltered = remember(beequips, searchQuery) {
            beequips.asSequence()
                .sortedBy { it.name }
                .filter { it.name.contains(searchQuery, ignoreCase = true) }
                .toList()
        }

        Dialog(onDismissRequest = { showBeequipDialog = false }) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceBase,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Select Beequip",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        TextButton(onClick = { showBeequipDialog = false }) {
                            Text("Close", fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    AppTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = "Search by name",
                        leadingIcon = { SearchIcon(tint = TextMuted, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(sortedAndFiltered, key = { it.id }) { beequip ->
                            val originalIndex = beequips.indexOf(beequip)
                            val isSelected = originalIndex == selectedBeequipIndex
                            val isExcluded = unwaxableBeequips.contains(beequip.id)
                            val isNoGuide = noGuideBeequips.contains(beequip.id)

                            Surface(
                                onClick = {
                                    selectedBeequipIndex = originalIndex
                                    optimizationResult = null
                                    errorMessage = null
                                    showBeequipDialog = false
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else SurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else BorderSubtle
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = beequip.name,
                                        color = TextPrimary,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 13.5.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isExcluded) {
                                        StatusBadge(
                                            text = "No Wax",
                                            textColor = TextMuted,
                                            containerColor = SurfaceHigher
                                        )
                                    } else if (isNoGuide) {
                                        StatusBadge(
                                            text = "Custom",
                                            textColor = StatusWarning,
                                            containerColor = StatusWarningContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBeequipValueDialog) {
        BeequipValueDialog(
            beequipName = currentBeequip.name,
            onDismiss = { showBeequipValueDialog = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Beequip Selection & Mode
        item(key = "step1_card") {
            val isStep10 = highlightedTutorialStep == 10
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(text = "1 · Target Beequip")

                Box {
                    PanelCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isStep10) 3.5.dp else 0.dp,
                                color = if (isStep10) MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentBeequip.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${currentBeequip.stats.size} possible stats",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            SecondaryActionButton(
                                text = "Change",
                                onClick = { showBeequipDialog = true },
                                modifier = Modifier.height(38.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        SecondaryActionButton(
                            text = "View Trade Value",
                            onClick = { showBeequipValueDialog = true },
                            modifier = Modifier.fillMaxWidth().height(38.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                        Spacer(modifier = Modifier.height(14.dp))

                        if (!isWorthWaxing) {
                            val noteText = if (unwaxableBeequips.contains(currentBeequip.id)) {
                                "Community guide marks this beequip as not worth waxing. Guide rules are disabled; custom stat targeting remains available."
                            } else {
                                "No official guide rules exist for this beequip. Use custom stat goals below."
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StatusWarningContainer,
                                border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = noteText,
                                    color = StatusWarning,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Official Guide Rules",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isWorthWaxing) TextPrimary else TextMuted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Follow community meta wax paths automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = useGuideRules,
                                onCheckedChange = { useGuideRules = it },
                                enabled = isWorthWaxing
                            )
                        }
                    }

                    if (isStep10) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-8).dp, y = (-10).dp)
                        ) {
                            Text(
                                text = "🎯 STEP 10: TARGET BEEQUIP & RULES",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Potential & Wax History
        item(key = "step2_wax_history") {
            val isStep11 = highlightedTutorialStep == 11
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(text = "2 · Potential & Wax History")

                Box {
                    PanelCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isStep11) 3.5.dp else 0.dp,
                                color = if (isStep11) MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                    ) {
                        Text(
                            text = "Beequip Potential",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (0..5).forEach { level ->
                                val selected = potential == level
                                Surface(
                                    onClick = { potential = level },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else SurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else BorderSubtle
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$level",
                                            style = TabularNumberStyle.copy(
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) MaterialTheme.colorScheme.primary else TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Applied Wax Slots (1 to 5)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Enable slots in chronological order from 1 to 5.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        waxSlots.forEachIndexed { index, slot ->
                            WaxSlotRow(slotNum = index + 1, slot = slot)
                            if (index < waxSlots.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = BorderSubtle.copy(alpha = 0.7f))
                            }
                        }
                    }

                    if (isStep11) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-8).dp, y = (-10).dp)
                        ) {
                            Text(
                                text = "🎯 STEP 11: POTENTIAL & HISTORY",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Current Owned Stats & Tokens
        item(key = "step2_owned_stats") {
            val isStep12 = highlightedTutorialStep == 12
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(text = "3 · Current Stats & Tokens")

                Box {
                    PanelCard(
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isStep12) 3.5.dp else 0.dp,
                                color = if (isStep12) MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                    ) {
                        currentBeequip.stats.forEachIndexed { index, stat ->
                            val isPureToken = (stat.minBaseValue == "-" && stat.maxBaseValue == "-" && stat.maxTotalValue == "-")
                            val labelType = if (stat.kind == "hive_bonus") "Hive" else if (isPureToken) "Token" else "Bee"

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = stat.statName,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        StatusBadge(
                                            text = labelType,
                                            textColor = if (stat.kind == "hive_bonus") MaterialTheme.colorScheme.primary else TextSecondary,
                                            containerColor = SurfaceElevated
                                        )
                                    }
                                    if (!isPureToken) {
                                        Text(
                                            text = "Base ${stat.minBaseValue}–${stat.maxBaseValue} · Max ${stat.maxTotalValue}",
                                            style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle).copy(fontSize = 11.sp),
                                            color = TextMuted
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                if (isPureToken) {
                                    val isChecked = ownedTokens[stat.statName] ?: false
                                    Switch(
                                        checked = isChecked,
                                        onCheckedChange = { ownedTokens[stat.statName] = it }
                                    )
                                } else {
                                    val uniqueKey = "${stat.kind}_${stat.statName}"
                                    val currentValue = ownedStatValues[uniqueKey] ?: ""
                                    AppTextField(
                                        value = currentValue,
                                        onValueChange = { ownedStatValues[uniqueKey] = it },
                                        label = "Current",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.width(100.dp)
                                    )
                                }
                            }

                            if (index < currentBeequip.stats.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                            }
                        }
                    }

                    if (isStep12) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-8).dp, y = (-10).dp)
                        ) {
                            Text(
                                text = "🎯 STEP 12: CURRENT STATS & TOKENS",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Custom Target Goals
        if (!useGuideRules) {
            item(key = "step3_card") {
                val isStep13 = highlightedTutorialStep == 13
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel(
                        text = "4 · Target Stat Priorities",
                        trailing = {
                            Text(
                                text = "P1 Core · P2 High · P3 Bonus",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = TextMuted
                            )
                        }
                    )

                    Box {
                        PanelCard(
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (isStep13) 3.5.dp else 0.dp,
                                    color = if (isStep13) MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            currentBeequip.stats.forEachIndexed { index, stat ->
                                val uniqueKey = "${stat.kind}_${stat.statName}"
                                val priority = statPriorities[uniqueKey] ?: 0
                                val targetVal = statTargetValues[uniqueKey] ?: ""
                                val isPureToken = stat.minBaseValue == "-" && stat.maxBaseValue == "-" && stat.maxTotalValue == "-"
                                val labelType = if (stat.kind == "hive_bonus") "Hive" else if (isPureToken) "Token" else "Bee"

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = stat.statName,
                                                color = TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                StatusBadge(
                                                    text = labelType,
                                                    textColor = TextSecondary,
                                                    containerColor = SurfaceElevated
                                                )
                                                if (stat.causticNeeded) {
                                                    StatusBadge(
                                                        text = "Caustic Req.",
                                                        textColor = StatusWarning,
                                                        containerColor = StatusWarningContainer
                                                    )
                                                }
                                            }
                                        }

                                        if (!isPureToken) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            AppTextField(
                                                value = targetVal,
                                                onValueChange = { statTargetValues[uniqueKey] = it },
                                                label = "Target %",
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.width(96.dp)
                                            )
                                        }
                                    }

                                    // 4-way Segmented Priority Selector
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val levels = listOf(
                                            0 to "Off",
                                            1 to "P1",
                                            2 to "P2",
                                            3 to "P3"
                                        )
                                        levels.forEach { (pLevel, label) ->
                                            val active = priority == pLevel
                                            val (activeBg, activeText, activeBorder) = when (pLevel) {
                                                1 -> Triple(StatusDangerContainer, StatusDanger, StatusDanger.copy(alpha = 0.55f))
                                                2 -> Triple(StatusWarningContainer, StatusWarning, StatusWarning.copy(alpha = 0.55f))
                                                3 -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                                                else -> Triple(SurfaceHigher, TextPrimary, BorderFocus)
                                            }

                                            Surface(
                                                onClick = { statPriorities[uniqueKey] = pLevel },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(32.dp),
                                                shape = RoundedCornerShape(7.dp),
                                                color = if (active) activeBg else SurfaceElevated,
                                                border = BorderStroke(1.dp, if (active) activeBorder else BorderSubtle)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = label,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = if (active) activeText else TextMuted
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (index < currentBeequip.stats.lastIndex) {
                                    HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                                }
                            }
                        }

                        if (isStep13) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-8).dp, y = (-10).dp)
                            ) {
                                Text(
                                    text = "🎯 STEP 13: STAT PRIORITIES & GOALS",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (errorMessage != null) {
            item(key = "error_msg") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StatusDangerContainer,
                    border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage!!,
                        color = StatusDanger,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        if (useGuideRules && currentBeequip.id == "reindeer_antlers") {
            item(key = "reindeer_strategy_card") {
                PanelCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "SELECT REINDEER ANTLERS STRATEGY",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = strategyChoice == "capacity",
                            onClick = { strategyChoice = "capacity" },
                            label = { Text("Capacity Hive Bonus", fontSize = 11.5.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = strategyChoice == "baby_love",
                            onClick = { strategyChoice = "baby_love" },
                            label = { Text("Going for Baby Love", fontSize = 11.5.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (useGuideRules && currentBeequip.id == "thumbtack") {
            item(key = "thumbtack_preference_card") {
                PanelCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "SELECT THUMBTACK PREFERENCE (3+ RBA)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = thumbtackPreference == "caustic",
                            onClick = { thumbtackPreference = "caustic" },
                            label = { Text("Go for Caustic", fontSize = 11.5.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = thumbtackPreference == "safe",
                            onClick = { thumbtackPreference = "safe" },
                            label = { Text("Play Safe (Hard x5)", fontSize = 11.5.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item(key = "run_button") {
            PrimaryActionButton(
                text = if (isAnalyzing) "Simulating..." else "Run Optimizer",
                onClick = {
                    if (!isAnalyzing) {
                        val goals = if (useGuideRules) {
                            listOf(UserStatGoal(currentBeequip.stats.firstOrNull()?.statName ?: "Guide", 1, false))
                        } else {
                            statPriorities.filter { it.value > 0 }.mapNotNull { entry ->
                                val statObj = currentBeequip.stats.find { "${it.kind}_${it.statName}" == entry.key }
                                val targetVal = statTargetValues[entry.key]?.replace(',', '.')?.toDoubleOrNull()
                                statObj?.let { UserStatGoal(it.statName, entry.value, it.causticNeeded, targetVal, it.kind) }
                            }
                        }

                        if (!useGuideRules && goals.isEmpty()) {
                            errorMessage = "Select at least one target stat priority (P1, P2, or P3) before running."
                            optimizationResult = null
                            return@PrimaryActionButton
                        }

                        val appliedWaxes = waxSlots.mapIndexedNotNull { index, slot ->
                            if (slot.isApplied) AppliedWaxSlot(slotNumber = index + 1, waxType = slot.waxType, succeeded = slot.succeeded) else null
                        }

                        val parsedStats = buildMap<String, Double?> {
                            currentBeequip.stats.forEach { stat ->
                                val uniqueKey = "${stat.kind}_${stat.statName}"
                                val parsed = ownedStatValues[uniqueKey]?.replace(',', '.')?.toDoubleOrNull()
                                if (parsed != null) {
                                    put(uniqueKey, parsed)
                                }
                            }
                        }

                        if (useGuideRules && currentBeequip.id == "reindeer_antlers" && strategyChoice == null) {
                            errorMessage = "Please select your Reindeer Antlers strategy ('Capacity Hive Bonus' or 'Going for Baby Love') before running."
                            optimizationResult = null
                            isAnalyzing = false
                            return@PrimaryActionButton
                        }

                        if (useGuideRules && currentBeequip.id == "thumbtack") {
                            val rba = parsedStats["hive_bonus_%Red Bee Attack"]
                            if (rba != null && rba >= 3.0 && thumbtackPreference == null) {
                                errorMessage = "Please select your Thumbtack preference ('Go for Caustic' or 'Play Safe / Hard Wax all 5 times') before running."
                                optimizationResult = null
                                isAnalyzing = false
                                return@PrimaryActionButton
                            }
                        }

                        errorMessage = null
                        isAnalyzing = true

                        optimizationResult = BeequipOptimizerEngine.optimize(
                            beequip = currentBeequip,
                            appliedWaxes = appliedWaxes,
                            goals = goals,
                            ownedStatValues = parsedStats,
                            ownedTokens = ownedTokens,
                            potential = potential,
                            useGuideRules = useGuideRules,
                            strategyChoice = strategyChoice,
                            thumbtackPreference = thumbtackPreference
                        )
                        isAnalyzing = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (optimizationResult != null) {
            item(key = "result_card") {
                OptimizationResultPanel(result = optimizationResult!!)
            }
        }
    }
}

@Composable
private fun OptimizationResultPanel(result: OptimizationResult) {
    val statusBadgeColors = when (result.status) {
        OptimizationStatus.VERIFIED -> Triple(StatusReady, StatusReadyContainer, "VERIFIED")
        OptimizationStatus.UNVERIFIED -> Triple(StatusWarning, StatusWarningContainer, "UNVERIFIED")
        OptimizationStatus.EXCLUDED -> Triple(TextSecondary, SurfaceElevated, "EXCLUDED")
        OptimizationStatus.DESTROYED -> Triple(StatusDanger, StatusDangerContainer, "DESTROYED")
        OptimizationStatus.MAX_SLOTS_REACHED -> Triple(TextSecondary, SurfaceElevated, "MAX SLOTS")
        OptimizationStatus.INVALID_HISTORY -> Triple(StatusDanger, StatusDangerContainer, "INVALID")
    }

    PanelCard(
        borderColor = if (result.nextRecommendedWax != null) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        } else {
            statusBadgeColors.first.copy(alpha = 0.45f)
        },
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RECOMMENDATION",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            StatusBadge(
                text = statusBadgeColors.third,
                textColor = statusBadgeColors.first,
                containerColor = statusBadgeColors.second,
                dotColor = statusBadgeColors.first
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        result.nextRecommendedWax?.let { wax ->
            Text(
                text = "${wax.name} WAX",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = wax.displayName,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        } ?: run {
            Text(
                text = "No Wax Recommended",
                style = MaterialTheme.typography.headlineSmall,
                color = statusBadgeColors.first
            )
        }

        if (result.successProbability != null || result.destructionRisk != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                result.successProbability?.let { prob ->
                    MetricReadoutBox(
                        label = "Success Rate",
                        value = "${(prob * 100).toInt()}%",
                        valueColor = StatusReady,
                        modifier = Modifier.weight(1f)
                    )
                }
                result.destructionRisk?.let { risk ->
                    MetricReadoutBox(
                        label = "Destruction Risk",
                        value = "${(risk * 100).toInt()}%",
                        valueColor = if (risk > 0.0) StatusDanger else TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
        Spacer(modifier = Modifier.height(12.dp))

        if (result.isDebugWorthy) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = StatusWarningContainer,
                border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "⭐ DEBUG WORTHY",
                        fontWeight = FontWeight.Bold,
                        color = StatusWarning,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Debug Wax is an extremely rare resource. Reaching a Debug Worthy threshold does not mean you should automatically use it. Consider saving it for a more valuable Beequip.",
                        fontSize = 12.sp,
                        color = TextPrimary
                    )
                    result.debugThresholdInfo?.let { info ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = info,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        if (result.nextRecommendedWax == WaxType.CAUSTIC && result.explanation.contains("Reindeer Antlers")) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = StatusDangerContainer,
                border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "⚠️ CAUSTIC WAX RISK WARNING",
                        fontWeight = FontWeight.Bold,
                        color = StatusDanger,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Caustic Wax has a 75% destruction risk. If it fails, this Beequip is permanently destroyed. Multiple attempts on new copies may be required, and the worst-case process can be very long.",
                        fontSize = 12.sp,
                        color = TextPrimary
                    )
                }
            }
        }

        if (result.proposeTurpentine) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "🧪 TURPENTINE RECOMMENDED",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No remaining waxing path improves these stats. Consider using Turpentine to clear applied waxes and reset this Beequip's base stats.",
                        fontSize = 12.sp,
                        color = TextPrimary
                    )
                }
            }
        }

        Text(
            text = result.explanation,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun MetricReadoutBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(9.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = TextMuted
            )
            Text(
                text = value,
                style = TabularNumberStyle.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = valueColor
            )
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
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .clickable { slot.isApplied = !slot.isApplied }
        ) {
            Checkbox(
                checked = slot.isApplied,
                onCheckedChange = { slot.isApplied = it }
            )
            Text(
                text = "Slot $slotNum",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (slot.isApplied) TextPrimary else TextSecondary
            )
        }

        if (slot.isApplied) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    Surface(
                        onClick = { waxExpanded = true },
                        shape = RoundedCornerShape(7.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = slot.waxType.name.lowercase(Locale.getDefault())
                                    .replaceFirstChar { it.uppercase() },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            ChevronDownIcon(tint = TextSecondary, modifier = Modifier.size(12.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = waxExpanded,
                        onDismissRequest = { waxExpanded = false }
                    ) {
                        listOf(WaxType.SOFT, WaxType.HARD, WaxType.CAUSTIC, WaxType.SWIRLED).forEach { wType ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = wType.name.lowercase(Locale.getDefault())
                                            .replaceFirstChar { it.uppercase() },
                                        fontSize = 13.sp
                                    )
                                },
                                onClick = {
                                    slot.waxType = wType
                                    waxExpanded = false
                                }
                            )
                        }
                    }
                }

                Surface(
                    onClick = { slot.succeeded = !slot.succeeded },
                    shape = RoundedCornerShape(7.dp),
                    color = if (slot.succeeded) StatusReadyContainer else StatusDangerContainer,
                    border = BorderStroke(
                        1.dp,
                        if (slot.succeeded) StatusReady.copy(alpha = 0.45f) else StatusDanger.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.height(32.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = if (slot.succeeded) "Pass" else "Fail",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (slot.succeeded) StatusReady else StatusDanger
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Unused",
                fontSize = 12.sp,
                color = TextMuted
            )
        }
    }
}
