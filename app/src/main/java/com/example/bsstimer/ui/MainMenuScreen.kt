package com.example.bsstimer.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun MainMenuScreen(
    reductionRespawn: String,
    onRespawnChange: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }

    val allKnownTimers = listOf(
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

    val pinnedTimers = remember(prefs) { allKnownTimers.filter { prefs.getBoolean("pinned_$it", false) } }

    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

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

    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text(
            text = "Dashboard / Control Panel",
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Pinned Timers Section
        if (pinnedTimers.isNotEmpty()) {
            Text(
                text = "⭐ Pinned Timers",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            pinnedTimers.forEach { timerName ->
                val finTimer = prefs.getLong("fin_$timerName", 0L)
                val isRunning = finTimer > currentTimeMillis
                val remainingText = if (isRunning) {
                    val rem = (finTimer - currentTimeMillis) / 1000L
                    val j = rem / 86400
                    val h = (rem % 86400) / 3600
                    val m = (rem % 3600) / 60
                    val s = rem % 60
                    String.format(Locale.getDefault(), "%02dd %02dh %02dm %02ds", j, h, m, s)
                } else {
                    "Ready"
                }

                Card(
                    shape = RoundedCornerShape(6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clickable { onNavigate(timerName) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(timerName, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        Text(remainingText, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Grid / Row Navigation Buttons styled like Macro blocks
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroDashboardButton("🌾 Planters", modifier = Modifier.weight(1f)) { onNavigate("planter") }
            MacroDashboardButton("🎁 Dispensers", modifier = Modifier.weight(1f)) { onNavigate("dispenser") }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroDashboardButton("🎄 Beesmas", modifier = Modifier.weight(1f)) { onNavigate("beesmas") }
            MacroDashboardButton("⚔️ Bosses", modifier = Modifier.weight(1f)) { onNavigate("boss") }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroDashboardButton("⏱️ Puff / Mondo", modifier = Modifier.weight(1f)) { onNavigate("Puff/Mondo") }
            MacroDashboardButton("🛠️ Gear Goals", modifier = Modifier.weight(1f)) { onNavigate("gear_goals") }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroDashboardButton("🍬 Bond Calculator", modifier = Modifier.weight(1f)) { onNavigate("bond_calculator") }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Settings Card for Respawn Reduction
        Card(
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "⚙️ Boss Respawn Reduction",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = reductionRespawn,
                        onValueChange = onRespawnChange,
                        label = { Text("Reduction (%)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                    MacroButton(
                        text = "Save",
                        onClick = {
                            val prefs = context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE)
                            prefs.edit { putString("reduction_respawn", reductionRespawn) }
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Theme Selector Card
        Card(
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "🎨 App Theme / Hive Color",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeButton("Balloon Theme", "macro_dark", modifier = Modifier.weight(1f), onThemeSelected = {
                        val prefs = context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE)
                        prefs.edit { putString("app_theme", it) }
                        (context as? ComponentActivity)?.recreate()
                    })
                    ThemeButton("Bubble Theme", "blue_hive", modifier = Modifier.weight(1f), onThemeSelected = {
                        val prefs = context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE)
                        prefs.edit { putString("app_theme", it) }
                        (context as? ComponentActivity)?.recreate()
                    })
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeButton("Flame Theme", "red_hive", modifier = Modifier.weight(1f), onThemeSelected = {
                        val prefs = context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE)
                        prefs.edit { putString("app_theme", it) }
                        (context as? ComponentActivity)?.recreate()
                    })
                    ThemeButton("Honey Theme", "white_hive", modifier = Modifier.weight(1f), onThemeSelected = {
                        val prefs = context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE)
                        prefs.edit { putString("app_theme", it) }
                        (context as? ComponentActivity)?.recreate()
                    })
                }
            }
        }
    }
}

@Composable
fun ThemeButton(text: String, themeKey: String, modifier: Modifier = Modifier, onThemeSelected: (String) -> Unit) {
    Button(
        onClick = { onThemeSelected(themeKey) },
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        contentPadding = PaddingValues(4.dp)
    ) {
        Text(text, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun PlanterMenuScreen(onNavigate: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Planters Configuration", color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroDashboardButton("🌱 Swirled Planters", modifier = Modifier.weight(1f)) { onNavigate("swirled") }
            MacroDashboardButton("🧪 Caustic Planters", modifier = Modifier.weight(1f)) { onNavigate("caustic") }
        }
    }
}

@Composable
fun SwirledMenuScreen(onNavigate: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Swirled Planters", color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))
        val items = listOf(
            "🥥 Plastic in coconut", "🌵 Candy in cactus", "🌻 Red clay in sunflower",
            "🕷️ Blue clay in spider", "🎃 Tacky in pumpking", "🍓 Pesticide in strawberry",
            "💧 Heat treated in blue flower", "🍄 Hydroponic in mushroom", "🌾 Petal in straw",
            "🌲 Red clay in pine tree"
        )
        items.forEach { item ->
            MacroMenuButton(text = item) { onNavigate(item) }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
fun CausticMenuScreen(onNavigate: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Caustic Planters", color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))
        val items = listOf(
            "🌹 Plastic in rose", "⛰️ Candy in mountain", "🍀 Blue clay in clover",
            "☘️ Red clay in clover", "🎋 Tacky in bamboo", "🥥 Heat treated in coconut",
            "🥥 Hydroponic in coconut", "🌼 Petal in dandelion"
        )
        items.forEach { item ->
            MacroMenuButton(text = item) { onNavigate(item) }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
fun DispenserMenuScreen(onNavigate: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Dispensers", color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))
        val items = listOf(
            "🍓 Strawberry", "🫐 Blueberry", "🍬 Treat", "🍯 Honey",
            "🥥 Coconut", "🧴 Glue", "🤖 Robo pass", "🐜 Ant pass", "👑 Royal jelly"
        )
        items.forEach { item ->
            MacroMenuButton(text = item) { onNavigate(item) }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
fun BeesmasMenuScreen(onNavigate: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Beesmas Items", color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))
        val items = listOf(
            "🍯 Beesmas feast", "🍩 Honey wreath", "🕯️ Honeyday candle", "🧢 Onett lid art",
            "🍰 Robo party cake", "🫖 Samovar", "🍪 Gingerbread house", "🟢 Gummy beacon",
            "❄️ Snow machine", "🐻 Snowbear summoner", "🧦 Stockings"
        )
        items.forEach { item ->
            MacroMenuButton(text = item) { onNavigate(item) }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
fun BossMenuScreen(onNavigate: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Bosses & Monsters", color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))
        val items = listOf(
            "🦀 Coconut crab", "🐻 Tunnel bear", "🪲 King beetle",
            "🐥 Commando chick", "🪵 Stick", "🐌 Snail"
        )
        items.forEach { item ->
            MacroMenuButton(text = item) { onNavigate(item) }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
fun MacroDashboardButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Text(text, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
fun MacroMenuButton(text: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun MacroButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Text(text, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}
