package com.example.bsstimer.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun MainMenuScreen(
    reductionRespawn: String,
    onRespawnChange: (String) -> Unit,
    themeChoice: String,
    onThemeChange: (String) -> Unit,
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
            "🍓 Strawberry", "🫐 Blueberry", "🍬 Treat", "🍯 Honey", "🥥 Coconut", "🧴 Glue", "🤖 Robo pass", "🐜 Ant pass", "👑 Royal jelly",
            "🍯 Beesmas feast", "🍩 Honey wreath", "🕯️ Honeyday candle", "🧢 Onett lid art", "🍰 Robo party cake", "🫖 Samovar", "🍪 Gingerbread house", "🟢 Gummy beacon", "❄️ Snow machine", "🐻 Snowbear summoner", "🧦 Stockings",
            "🦀 Coconut crab", "🐻 Tunnel bear", "🪲 King beetle", "🐥 Commando chick", "🪵 Stick", "🐌 Snail"
        )
    }

    val pinnedTimers = remember(prefs) { allKnownTimers.filter { prefs.getBoolean("pinned_$it", false) } }

    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var savedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(savedFeedback) {
        if (savedFeedback) {
            delay(1800L.milliseconds)
            savedFeedback = false
        }
    }

    LaunchedEffect(pinnedTimers.isNotEmpty(), lifecycleOwner) {
        if (pinnedTimers.isNotEmpty()) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    currentTimeMillis = System.currentTimeMillis()
                    delay(1000L.milliseconds)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Pinned Timers
        if (pinnedTimers.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(
                    text = "Pinned Timers",
                    trailing = {
                        Text(
                            text = "${pinnedTimers.size} tracked",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                )
                PanelCard(contentPadding = PaddingValues(0.dp)) {
                    pinnedTimers.forEachIndexed { index, timerName ->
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
                                        text = "READY",
                                        textColor = StatusReady,
                                        containerColor = StatusReadyContainer
                                    )
                                }
                                ChevronRightIcon(tint = TextMuted, modifier = Modifier.size(14.dp))
                            }
                        }

                        if (index < pinnedTimers.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                        }
                    }
                }
            }
        }

        // Modules Bento Grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(text = "Modules")

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BentoModuleCard(
                    title = "Planters",
                    subtitle = "Swirled & Caustic",
                    glyph = ModuleGlyph.PLANTERS,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("planter") }
                )
                BentoModuleCard(
                    title = "Dispensers",
                    subtitle = "Field cooldowns",
                    glyph = ModuleGlyph.DISPENSERS,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("dispenser") }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BentoModuleCard(
                    title = "Beesmas",
                    subtitle = "Seasonal timers",
                    glyph = ModuleGlyph.BEESMAS,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("beesmas") }
                )
                BentoModuleCard(
                    title = "Bosses",
                    subtitle = "Respawn tracking",
                    glyph = ModuleGlyph.BOSSES,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("boss") }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BentoModuleCard(
                    title = "Puff & Mondo",
                    subtitle = "Scheduled alerts",
                    glyph = ModuleGlyph.ALERTS,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("Puff/Mondo") }
                )
                BentoModuleCard(
                    title = "Gear Goals",
                    subtitle = "Craft & blender tree",
                    glyph = ModuleGlyph.GEAR,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("gear_goals") }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BentoModuleCard(
                    title = "Bond Calculator",
                    subtitle = "Level 1–25 cost",
                    glyph = ModuleGlyph.CALCULATOR,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("bond_calculator") }
                )
                BentoModuleCard(
                    title = "Beequip Optimizer",
                    subtitle = "Wax solver",
                    glyph = ModuleGlyph.OPTIMIZER,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("beequip_optimizer") }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BentoModuleCard(
                    title = "BSS AI Assistant",
                    subtitle = "Expert Q&A & Advice",
                    glyph = ModuleGlyph.OPTIMIZER,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("bss_ai_assistant") }
                )
            }
        }

        // Configuration Section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(text = "Configuration")

            PanelCard {
                Text(
                    text = "Boss Respawn Reduction",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Applied automatically to Coconut Crab, Tunnel Bear, King Beetle, Commando Chick, and Snail.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppTextField(
                        value = reductionRespawn,
                        onValueChange = onRespawnChange,
                        label = "Reduction (%)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryActionButton(
                        text = if (savedFeedback) "Saved" else "Save",
                        containerColor = if (savedFeedback) StatusReady else MaterialTheme.colorScheme.primary,
                        contentColor = if (savedFeedback) Color(0xFF041C0F) else MaterialTheme.colorScheme.onPrimary,
                        onClick = {
                            prefs.edit { putString("reduction_respawn", reductionRespawn) }
                            savedFeedback = true
                        },
                        modifier = Modifier.width(88.dp)
                    )
                }
            }

            PanelCard {
                Text(
                    text = "Hive Accent",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Select interface accent color.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeOptionTile(
                        label = "Balloon",
                        swatch = BalloonPrimary,
                        selected = themeChoice == "macro_dark",
                        modifier = Modifier.weight(1f),
                        onClick = { onThemeChange("macro_dark") }
                    )
                    ThemeOptionTile(
                        label = "Bubble",
                        swatch = BubblePrimary,
                        selected = themeChoice == "blue_hive",
                        modifier = Modifier.weight(1f),
                        onClick = { onThemeChange("blue_hive") }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeOptionTile(
                        label = "Flame",
                        swatch = FlamePrimary,
                        selected = themeChoice == "red_hive",
                        modifier = Modifier.weight(1f),
                        onClick = { onThemeChange("red_hive") }
                    )
                    ThemeOptionTile(
                        label = "Honey",
                        swatch = HoneyPrimary,
                        selected = themeChoice == "white_hive",
                        modifier = Modifier.weight(1f),
                        onClick = { onThemeChange("white_hive") }
                    )
                }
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
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceBase,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ModuleIcon(
                        glyph = glyph,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ThemeOptionTile(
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
        SectionLabel(text = "Wax Rotations")

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BentoModuleCard(
                title = "Swirled",
                subtitle = "10 field rotations",
                glyph = ModuleGlyph.PLANTERS,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("swirled") }
            )
            BentoModuleCard(
                title = "Caustic",
                subtitle = "8 field rotations",
                glyph = ModuleGlyph.OPTIMIZER,
                modifier = Modifier.weight(1f),
                onClick = { onNavigate("caustic") }
            )
        }

        SectionLabel(text = "Endgame Planters")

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
        sectionTitle = "Field Rotations",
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
        sectionTitle = "Field Rotations",
        items = items,
        onNavigate = onNavigate
    )
}

@Composable
fun DispenserMenuScreen(onNavigate: (String) -> Unit) {
    val items = remember {
        listOf(
            "🍓 Strawberry", "🫐 Blueberry", "🍬 Treat", "🍯 Honey",
            "🥥 Coconut", "🧴 Glue", "🤖 Robo pass", "🐜 Ant pass", "👑 Royal jelly"
        )
    }
    TimerCategoryListScreen(
        sectionTitle = "Dispensers",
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
        sectionTitle = "Seasonal Cooldowns",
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
        sectionTitle = "Mob & Boss Cooldowns",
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
                        text = "${items.size} items",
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
