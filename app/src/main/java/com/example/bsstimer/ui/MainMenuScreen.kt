package com.example.bsstimer.ui

import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.bsstimer.ui.components.*
import com.example.bsstimer.ui.theme.*
import com.example.bsstimer.util.t
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun MainMenuScreen(
    reductionRespawn: String,
    onRespawnChange: (String) -> Unit,
    themeChoice: String,
    onThemeChange: (String) -> Unit,
    highlightedTutorialStep: Int? = null,
    profileNames: List<String> = listOf("Main"),
    activeProfile: String = "Main",
    onProfileSelected: (String) -> Unit = {},
    onNavigate: (String) -> Unit
) {
    val localContext = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { localContext.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }

    val allKnownTimers = remember {
        listOf(
            "🥥 Plastic in coconut", "🌵 Candy in cactus", "🌻 Red clay in sunflower", "🕷️ Blue clay in spider",
            "🎃 Tacky in pumpking", "🍓 Pesticide in strawberry", "💧 Heat treated in blue flower",
            "🍄 Hydroponic in mushroom", "🌾 Petal in straw", "🌲 Red clay in pine tree",
            "🌹 Plastic in rose", "⛰️ Candy in mountain", "🍀 Blue clay in clover", "☘️ Red clay in clover",
            "🎋 Tacky in bamboo", "🥥 Heat treated in coconut", "🥥 Hydroponic in coconut", "🌼 Petal in dandelion",
            "🔥 Heat-Treated Planter", "💧 Hydroponic Planter", "🌸 Petal Planter", "🏆 Planter Of Plenty",
            "🎲 Tacky Planter (Mountain Top)", "🎲 Heat-Treated Planter (Mushroom)", "🎲 Hydroponic Planter (Blue Flower)",
            "🔴 Heat-Treated (Mushroom → Strawberry → Rose → Pepper)", "🔵 Hydroponic (Blue Flower → Bamboo → Pine Tree → Stump)",
            "🧴 Candy Planter (Stump x3)", "🥤 Planter of Plenty (Bamboo)", "🥤 Plastic Planter (any field)",
            "🫐 Pesticide Planter (Stump → Mountain Top → Coconut)",
            "🍓 Strawberry", "🫐 Blueberry", "🍬 Treat", "🍯 Honey", "🥥 Coconut", "🧴 Glue", "🤖 Robo pass", "🐜 Ant pass", "👑 Royal jelly", "☄️ Meteor", "🌩️ Honey storm",
            "🍯 Beesmas feast", "🍩 Honey wreath", "🕯️ Honeyday candle", "🧢 O                         nett lid art", "🍰 Robo party cake", "🫖 Samovar", "🍪 Gingerbread house", "🟢 Gummy beacon", "❄️ Snow machine", "🐻 Snowbear summoner", "🧦 Stockings",
            "🦀 Coconut crab", "🐻 Tunnel bear", "🪲 King beetle", "🐥 Commando chick", "🪵 Stick", "🐌 Snail"
        )
    }

    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var pinnedTimers by remember {
        mutableStateOf(allKnownTimers.filter { prefs.getBoolean("pinned_$it", false) })
    }
    var savedFeedback by remember { mutableStateOf(false) }

    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key != null && key.startsWith("pinned_")) {
                pinnedTimers = allKnownTimers.filter { prefs.getBoolean("pinned_$it", false) }
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    LaunchedEffect(savedFeedback) {
        if (savedFeedback) {
            delay(1800L.milliseconds)
            savedFeedback = false
        }
    }

    val scrollState = rememberScrollState()

    LaunchedEffect(pinnedTimers.size) {
        if (pinnedTimers.isEmpty() && scrollState.value > 0) {
            scrollState.scrollTo(0)
        }
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                currentTimeMillis = System.currentTimeMillis()
                delay(1000L.milliseconds)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (profileNames.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                profileNames.forEach { profile ->
                    FilterChip(selected = profile == activeProfile, onClick = { onProfileSelected(profile) }, label = { Text(profile) })
                }
            }
        }
        // Pinned Timers Section
        val isPinnedHighlighted = highlightedTutorialStep == 3
        val displayPinnedTimers = if (pinnedTimers.isNotEmpty()) pinnedTimers else if (isPinnedHighlighted) listOf("🍓 Strawberry", "🥥 Coconut") else emptyList()

        val pulseAlpha = if (isPinnedHighlighted) {
            val infiniteTransition = rememberInfiniteTransition(label = "pinned_glow")
            infiniteTransition.animateFloat(
                initialValue = 0.5f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "pinned_pulse"
            ).value
        } else {
            1f
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel(
                text = t("pinned timers"),
                trailing = {
                    Text(
                        text = t("tracked_count", pinnedTimers.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            )
            Box {
                PanelCard(
                    contentPadding = PaddingValues(if (displayPinnedTimers.isEmpty()) 14.dp else 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isPinnedHighlighted) 3.5.dp else 0.dp,
                            color = if (isPinnedHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                ) {
                    if (displayPinnedTimers.isNotEmpty()) {
                        displayPinnedTimers.forEachIndexed { index, timerName ->
                            val finTimer = prefs.getLong("fin_$timerName", 0L)
                            val isRunning = finTimer > currentTimeMillis

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigate(timerName) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (isRunning) MaterialTheme.colorScheme.primary else StatusReady)
                                    )
                                    Text(
                                        text = cleanTimerLabel(timerName),
                                        color = TextPrimary,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isRunning) {
                                        val rem = (finTimer - currentTimeMillis) / 1000L
                                        Text(
                                            text = formatCountdown(rem),
                                            color = MaterialTheme.colorScheme.primary,
                                            style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle).copy(
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    } else {
                                        StatusBadge(
                                            text = t("ready"),
                                            textColor = StatusReady,
                                            containerColor = StatusReadyContainer
                                        )
                                    }
                                    ChevronRightIcon(tint = TextMuted, modifier = Modifier.size(14.dp))
                                }
                            }

                            if (index < displayPinnedTimers.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(text = "📌", fontSize = 15.sp)
                            Text(
                                text = t("no_pinned_timers_hint"),
                                color = TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (isPinnedHighlighted) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-8).dp, y = (-10).dp)
                    ) {
                        Text(
                            text = "🎯 CLICK HERE",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Modules Bento Grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(text = t("modules"))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BentoModuleCard(
                    title = t("planters"),
                    subtitle = t("planters_sub"),
                    glyph = ModuleGlyph.PLANTERS,
                    isHighlighted = highlightedTutorialStep == 4,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("planter") }
                )
                BentoModuleCard(
                    title = t("dispensers"),
                    subtitle = t("dispensers_sub"),
                    glyph = ModuleGlyph.DISPENSERS,
                    isHighlighted = highlightedTutorialStep == 5,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("dispenser") }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BentoModuleCard(
                    title = t("beesmas"),
                    subtitle = t("beesmas_sub"),
                    glyph = ModuleGlyph.BEESMAS,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("beesmas") }
                )
                BentoModuleCard(
                    title = t("bosses"),
                    subtitle = t("bosses_sub"),
                    glyph = ModuleGlyph.BOSSES,
                    isHighlighted = highlightedTutorialStep == 6,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("boss") }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BentoModuleCard(
                    title = t("puff & mondo"),
                    subtitle = t("puff_sub"),
                    glyph = ModuleGlyph.ALERTS,
                    isHighlighted = highlightedTutorialStep == 7,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("Puff/Mondo") }
                )
                BentoModuleCard(
                    title = t("gear goals"),
                    subtitle = t("gear_sub"),
                    glyph = ModuleGlyph.GEAR,
                    isHighlighted = highlightedTutorialStep == 8,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("gear_goals") }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BentoModuleCard(
                    title = t("bond calculator"),
                    subtitle = t("bond_sub"),
                    glyph = ModuleGlyph.CALCULATOR,
                    isHighlighted = highlightedTutorialStep == 9,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("bond_calculator") }
                )
                BentoModuleCard(
                    title = t("beequip optimizer"),
                    subtitle = t("beequip_sub"),
                    glyph = ModuleGlyph.OPTIMIZER,
                    isHighlighted = highlightedTutorialStep in 10..13,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("beequip_optimizer") }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BentoModuleCard(
                    title = t(" dumb bss ai assistant"),
                    subtitle = "GO MAKE U BEESMAS QUEST AND FARM UR SSA NIGGA",
                    glyph = ModuleGlyph.OPTIMIZER,
                    enabled = true,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("bss_ai_assistant") }
                )
            }
        }
    }
}

@Composable
private fun BentoModuleCard(
    title: String,
    subtitle: String,
    glyph: ModuleGlyph,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isHighlighted: Boolean = false,
    onClick: () -> Unit
) {
    val pulseAlpha: Float
    val scaleAnim: Float

    if (isHighlighted) {
        val infiniteTransition = rememberInfiniteTransition(label = "bento_glow")
        pulseAlpha = infiniteTransition.animateFloat(
            initialValue = 0.5f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bento_pulse"
        ).value
        scaleAnim = infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bento_scale"
        ).value
    } else {
        pulseAlpha = 1f
        scaleAnim = 1f
    }

    Box(modifier = modifier) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .scale(if (isHighlighted) scaleAnim else 1f),
            shape = RoundedCornerShape(12.dp),
            color = if (isHighlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else (if (enabled) SurfaceBase else SurfaceBase.copy(alpha = 0.4f)),
            border = BorderStroke(
                width = if (isHighlighted) 3.5.dp else 1.dp,
                color = if (isHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha) else (if (enabled) BorderSubtle else BorderSubtle.copy(alpha = 0.2f))
            ),
            shadowElevation = if (isHighlighted) 16.dp else 0.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isHighlighted || enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ModuleIcon(
                            glyph = glyph,
                            tint = if (enabled) MaterialTheme.colorScheme.primary else TextSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        color = if (enabled) TextPrimary else TextSecondary.copy(alpha = 0.5f),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = if (enabled) TextSecondary else TextSecondary.copy(alpha = 0.4f),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (isHighlighted) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-8).dp)
            ) {
                Text(
                    text = "🎯 CLICK HERE",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun ThemeOptionTile(
    label: String,
    swatch: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(9.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else SurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else BorderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(swatch)
            )
            Text(
                text = label,
                color = if (selected) TextPrimary else TextSecondary,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun PlanterMenuScreen(onNavigate: (String) -> Unit) {
    val endgamePlanters = remember {
        listOf(
            "🔥 Heat-Treated Planter",
            "💧 Hydroponic Planter",
            "🌸 Petal Planter",
            "🏆 Planter Of Plenty"
        )
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                currentTimeMillis = System.currentTimeMillis()
                delay(1000L.milliseconds)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionLabel(text = t("wax rotations"))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BentoModuleCard(
                title = t("swirled"),
                subtitle = t("planters_sub"),
                glyph = ModuleGlyph.PLANTERS,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("swirled") }
            )
            BentoModuleCard(
                title = t("caustic"),
                subtitle = t("planters_sub"),
                glyph = ModuleGlyph.OPTIMIZER,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("caustic") }
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BentoModuleCard(
                title = t("misc"),
                subtitle = t("planter_misc_sub"),
                glyph = ModuleGlyph.PLANTERS,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("planter_misc") }
            )
        }

        SectionLabel(text = t("endgame planters"))

        PanelCard(contentPadding = PaddingValues(0.dp)) {
            endgamePlanters.forEachIndexed { index, item ->
                TimerCategoryRow(
                    rawKey = item,
                    prefs = prefs,
                    currentTimeMillis = currentTimeMillis,
                    onClick = { onNavigate(item) }
                )
                if (index < endgamePlanters.lastIndex) {
                    HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                }
            }
        }
    }
}

@Composable
fun SwirledMenuScreen(onNavigate: (String) -> Unit) {
    val items = remember {
        listOf(
            "🥥 Plastic in coconut", "🌵 Candy in cactus", "🌻 Red clay in sunflower",
            "🕷️ Blue clay in spider", "🎃 Tacky in pumpking", "🍓 Pesticide in strawberry",
            "💧 Heat treated in blue flower", "🍄 Hydroponic in mushroom", "🌾 Petal in straw",
            "🌲 Red clay in pine tree"
        )
    }
    TimerCategoryListScreen(
        sectionTitle = t("field rotations"),
        items = items,
        onNavigate = onNavigate
    )
}

@Composable
fun CausticMenuScreen(onNavigate: (String) -> Unit) {
    val items = remember {
        listOf(
            "🌹 Plastic in rose", "⛰️ Candy in mountain", "🍀 Blue clay in clover",
            "☘️ Red clay in clover", "🎋 Tacky in bamboo", "🥥 Heat treated in coconut",
            "🥥 Hydroponic in coconut", "🌼 Petal in dandelion"
        )
    }
    TimerCategoryListScreen(
        sectionTitle = t("field rotations"),
        items = items,
        onNavigate = onNavigate
    )
}

@Composable
fun PlanterMiscMenuScreen(onNavigate: (String) -> Unit) {
    val items = remember {
        listOf(
            "🎲 Tacky Planter (Mountain Top)",
            "🎲 Heat-Treated Planter (Mushroom)",
            "🎲 Hydroponic Planter (Blue Flower)",
            "🔴 Heat-Treated (Mushroom → Strawberry → Rose → Pepper)",
            "🔵 Hydroponic (Blue Flower → Bamboo → Pine Tree → Stump)",
            "🧴 Candy Planter (Stump x3)",
            "🥤 Planter of Plenty (Bamboo)",
            "🥤 Plastic Planter (any field)",
            "🫐 Pesticide Planter (Stump → Mountain Top → Coconut)"
        )
    }
    TimerCategoryListScreen(
        sectionTitle = t("misc"),
        items = items,
        onNavigate = onNavigate
    )
}

@Composable
fun DispenserMenuScreen(onNavigate: (String) -> Unit) {
    val items = remember {
        listOf(
            "🍓 Strawberry", "🫐 Blueberry", "🍬 Treat", "🍯 Honey",
            "🥥 Coconut", "🧴 Glue", "🤖 Robo pass", "🐜 Ant pass", "👑 Royal jelly",
            "☄️ Meteor", "🌩️ Honey storm"
        )
    }
    TimerCategoryListScreen(
        sectionTitle = t("dispensers"),
        items = items,
        onNavigate = onNavigate
    )
}

@Composable
fun BeesmasMenuScreen(onNavigate: (String) -> Unit) {
    val items = remember {
        listOf(
            "🍯 Beesmas feast", "🍩 Honey wreath", "🕯️ Honeyday candle", "🧢 Onett lid art",
            "🍰 Robo party cake", "🫖 Samovar", "🍪 Gingerbread house", "🟢 Gummy beacon",
            "❄️ Snow machine", "🐻 Snowbear summoner", "🧦 Stockings"
        )
    }
    TimerCategoryListScreen(
        sectionTitle = t("seasonal cooldowns"),
        items = items,
        onNavigate = onNavigate
    )
}

@Composable
fun BossMenuScreen(onNavigate: (String) -> Unit) {
    val items = remember {
        listOf(
            "🦀 Coconut crab", "🐻 Tunnel bear", "🪲 King beetle",
            "🐥 Commando chick", "🪵 Stick", "🐌 Snail"
        )
    }
    TimerCategoryListScreen(
        sectionTitle = t("mob & boss cooldowns"),
        items = items,
        onNavigate = onNavigate
    )
}

@Composable
fun TimerCategoryListScreen(
    sectionTitle: String,
    items: List<String>,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                currentTimeMillis = System.currentTimeMillis()
                delay(1000L.milliseconds)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp)
    ) {
        item(key = "section_header") {
            SectionLabel(
                text = sectionTitle,
                trailing = {
                    Text(
                        text = t("items_count", items.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        item(key = "list_top_border") {
            HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
        }

        itemsIndexed(items, key = { _, item -> item }) { _, item ->
            Surface(
                color = SurfaceBase,
                modifier = Modifier.fillMaxWidth()
            ) {
                TimerCategoryRow(
                    rawKey = item,
                    prefs = prefs,
                    currentTimeMillis = currentTimeMillis,
                    onClick = { onNavigate(item) }
                )
            }
            HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
        }
    }
}

@Composable
private fun TimerCategoryRow(
    rawKey: String,
    prefs: android.content.SharedPreferences,
    currentTimeMillis: Long,
    onClick: () -> Unit
) {
    val finTimer = prefs.getLong("fin_$rawKey", 0L)
    val isRunning = finTimer > currentTimeMillis
    val isPinned = prefs.getBoolean("pinned_$rawKey", false)
    val baseDuration = remember(rawKey) { getTimerDetails(rawKey).first }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isRunning) MaterialTheme.colorScheme.primary else BorderFocus)
            )
            Text(
                text = cleanTimerLabel(rawKey),
                color = TextPrimary,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isPinned) {
                StarIcon(
                    filled = true,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isRunning) {
                val rem = (finTimer - currentTimeMillis) / 1000L
                Text(
                    text = formatCountdown(rem),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle).copy(
                        fontWeight = FontWeight.SemiBold
                    )
                )
            } else {
                Text(
                    text = formatDurationShort(baseDuration),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle)
                )
            }
            ChevronRightIcon(tint = TextMuted, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
fun MacroButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    PrimaryActionButton(text = text, onClick = onClick, modifier = modifier)
}
