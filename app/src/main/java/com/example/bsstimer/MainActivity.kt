package com.example.bsstimer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.net.toUri
import com.example.bsstimer.ui.theme.BssTimerTheme
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BssTimerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainApp()
                }
            }
        }
    }
}

@Composable
fun MainApp() {
    var menu by remember { mutableStateOf("menu") }
    var reductionRespawn by remember { mutableStateOf("0") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Macro Header Bar
        MacroHeader(currentMenu = menu, onNavigate = { menu = it })
        Spacer(modifier = Modifier.height(16.dp))

        when (menu) {
            "menu" -> MainMenuScreen(
                reductionRespawn = reductionRespawn,
                onRespawnChange = { reductionRespawn = it },
                onNavigate = { menu = it }
            )
            "planter" -> PlanterMenuScreen(onNavigate = { menu = it })
            "swirled" -> SwirledMenuScreen(onNavigate = { menu = it })
            "caustic" -> CausticMenuScreen(onNavigate = { menu = it })
            "dispenser" -> DispenserMenuScreen(onNavigate = { menu = it })
            "beesmas" -> BeesmasMenuScreen(onNavigate = { menu = it })
            "boss" -> BossMenuScreen(onNavigate = { menu = it })
            "Puff/Mondo" -> PuffMondoScreen(onNavigate = { menu = it })
            else -> TimerOrFallbackScreen(menu, onNavigate = { menu = it })
        }
    }
}

@Composable
fun MacroHeader(currentMenu: String, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "⚡ BSS Assistant",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, "https://discord.gg/ghnAqsp4hj".toUri())
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            println("Erreur ouverture Discord : ${e.message}")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF5865F2)),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Discord", color = androidx.compose.ui.graphics.Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                if (currentMenu != "menu") {
                    Button(
                        onClick = { onNavigate("menu") },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Home", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun TimerOrFallbackScreen(menu: String, onNavigate: (String) -> Unit) {
    val (duration, backTarget) = getTimerDetails(menu)

    if (duration > 0) {
        TimerScreen(title = menu, duration = duration, backTarget = backTarget, onNavigate = onNavigate)
    } else {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Section: $menu",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(20.dp))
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

fun getTimerDetails(menu: String): Pair<Int, String> {
    return when (menu) {
        // Swirled Planters
        "🥥 Plastic in coconut", "🌵 Candy in cactus", "🌻 Red clay in sunflower", "🕷️ Blue clay in spider",
        "🎃 Tacky in pumpking", "🍓 Pesticide in strawberry", "💧 Heat treated in blue flower",
        "🍄 Hydroponic in mushroom", "🌾 Petal in straw" -> Pair(3110400, "swirled")

        // Caustic Planters
        "🌹 Plastic in rose", "⛰️ Candy in mountain", "🍀 Blue clay in clover", "☘️ Red clay in clover",
        "🎋 Tacky in bamboo", "🥥 Heat treated in coconut", "🥥 Hydroponic in coconut",
        "🌼 Petal in dandelion" -> Pair(3110400, "caustic")

        // Dispenser
        "🍓 Strawberry", "🫐 Blueberry", "🥥 Coconut" -> Pair(14400, "dispenser")
        "🍬 Treat", "🍯 Honey" -> Pair(3600, "dispenser")
        "🧴 Glue", "🤖 Robo pass", "👑 Royal jelly" -> Pair(79200, "dispenser")
        "🐜 Ant pass" -> Pair(7200, "dispenser")

        // Beesmas
        "🍯 Beesmas feast" -> Pair(5400, "beesmas")
        "🍩 Honey wreath" -> Pair(1800, "beesmas")
        "🕯️ Honeyday candle" -> Pair(14400, "beesmas")
        "🧢 Onett lid art", "🟢 Gummy beacon" -> Pair(28800, "beesmas")
        "🍰 Robo party cake" -> Pair(10800, "beesmas")
        "🫖 Samovar" -> Pair(21600, "beesmas")
        "🍪 Gingerbread house", "❄️ Snow machine" -> Pair(7200, "beesmas")
        "🐻 Snowbear summoner" -> Pair(5400, "beesmas")
        "🧦 Stockings" -> Pair(3600, "beesmas")

        // Bosses
        "🦀 Coconut crab" -> Pair(129600, "boss")
        "🐻 Tunnel bear" -> Pair(172800, "boss")
        "🪲 King beetle" -> Pair(86400, "boss")
        "🐥 Commando chick" -> Pair(1800, "boss")
        "🪵 Stick" -> Pair(129600, "boss")
        "🐌 Snail" -> Pair(345600, "boss")

        else -> Pair(0, "menu")
    }
}

@Composable
fun MainMenuScreen(
    reductionRespawn: String,
    onRespawnChange: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Dashboard / Control Panel",
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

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
    }
}

@Composable
fun PlanterMenuScreen(onNavigate: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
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
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Swirled Planters", color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))
        val items = listOf(
            "🥥 Plastic in coconut", "🌵 Candy in cactus", "🌻 Red clay in sunflower",
            "🕷️ Blue clay in spider", "🎃 Tacky in pumpking", "🍓 Pesticide in strawberry",
            "💧 Heat treated in blue flower", "🍄 Hydroponic in mushroom", "🌾 Petal in straw"
        )
        items.forEach { item ->
            MacroMenuButton(text = item) { onNavigate(item) }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
fun CausticMenuScreen(onNavigate: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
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
    Column(modifier = Modifier.fillMaxWidth()) {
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
    Column(modifier = Modifier.fillMaxWidth()) {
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
    Column(modifier = Modifier.fillMaxWidth()) {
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
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                modifier = Modifier.align(Alignment.CenterStart)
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

@Composable
fun TimerScreen(title: String, duration: Int, backTarget: String, onNavigate: (String) -> Unit) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Timer • $title",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            TimerItem(title, duration)
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                MacroButton(
                    text = "← Back",
                    onClick = { onNavigate(backTarget) },
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}

@Composable
fun TimerItem(nom: String, duree: Int) {
    val context = LocalContext.current

    val prefs = remember { context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }
    val finSauvegardee = prefs.getLong("fin_$nom", 0L)

    var finTimer by remember { mutableLongStateOf(finSauvegardee) }
    var estLance by remember { mutableStateOf(finSauvegardee > System.currentTimeMillis()) }
    var message by remember { mutableStateOf("$nom ready") }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(estLance) {
        if (estLance) {
            while (System.currentTimeMillis() < finTimer) {
                val secondesRestantes = (finTimer - System.currentTimeMillis()) / 1000L
                val j = secondesRestantes / 86400
                val h = (secondesRestantes % 86400) / 3600
                val m = (secondesRestantes % 3600) / 60
                val s = secondesRestantes % 60

                message = String.format(Locale.getDefault(), "%02dd %02dh %02dm %02ds", j, h, m, s)
                delay(1000L.milliseconds)
            }
            estLance = false
            message = "Finished!"
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Card(
            shape = RoundedCornerShape(6.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.padding(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                        if (!alarmManager.canScheduleExactAlarms()) {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = "package:${context.packageName}".toUri()
                            }
                            context.startActivity(intent)
                            return@Button
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }

                    val reduction = (prefs.getString("reduction_respawn", "0") ?: "0").toIntOrNull() ?: 0

                    val adjustedDuration = when {
                        nom.contains("King beetle") || nom.contains("Coconut crab") || nom.contains("Tunnel bear") || nom.contains("Snail") || nom.contains("Commando chick") -> {
                            (duree * (100 - reduction)) / 100
                        }
                        nom.contains("Stick") -> {
                            duree // Fixe : aucune réduction applicable
                        }
                        else -> duree
                    }

                    val tempsFin = System.currentTimeMillis() + (adjustedDuration * 1000L)
                    prefs.edit { putLong("fin_$nom", tempsFin) }

                    finTimer = tempsFin
                    estLance = true

                    val intent = Intent(context, AlarmReceiver::class.java).apply {
                        putExtra("NOM_TIMER", nom)
                    }
                    val pendingIntent = PendingIntent.getBroadcast(
                        context,
                        nom.hashCode(),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    try {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            finTimer,
                            pendingIntent
                        )
                    } catch (e: SecurityException) {
                        println("ERREUR ALARME : ${e.message}")
                    }
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Start Timer", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    estLance = false
                    finTimer = 0L
                    prefs.edit { remove("fin_$nom") }
                    message = "$nom ready"

                    val intent = Intent(context, AlarmReceiver::class.java).apply {
                        putExtra("NOM_TIMER", nom)
                    }
                    val pendingIntent = PendingIntent.getBroadcast(
                        context,
                        nom.hashCode(),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    alarmManager.cancel(pendingIntent)
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text("Stop", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            }
        }
    }
}

fun getNextPuffTime(): Long {
    val calendar = java.util.Calendar.getInstance()
    val currentMinute = calendar.get(java.util.Calendar.MINUTE)
    val targetMinutes = listOf(10, 40)
    var nextTargetMinute = targetMinutes.firstOrNull { it > currentMinute }
    if (nextTargetMinute == null) {
        nextTargetMinute = 10
        calendar.add(java.util.Calendar.HOUR_OF_DAY, 1)
    }
    calendar.set(java.util.Calendar.MINUTE, nextTargetMinute)
    calendar.set(java.util.Calendar.SECOND, 0)
    calendar.set(java.util.Calendar.MILLISECOND, 0)
    if (calendar.timeInMillis <= System.currentTimeMillis()) {
        calendar.add(java.util.Calendar.MINUTE, 30)
    }
    return calendar.timeInMillis
}

fun getNextMondoTime(): Long {
    val calendar = java.util.Calendar.getInstance()
    val currentMinute = calendar.get(java.util.Calendar.MINUTE)
    if (currentMinute >= 55) {
        calendar.add(java.util.Calendar.HOUR_OF_DAY, 1)
    }
    calendar.set(java.util.Calendar.MINUTE, 55)
    calendar.set(java.util.Calendar.SECOND, 0)
    calendar.set(java.util.Calendar.MILLISECOND, 0)
    if (calendar.timeInMillis <= System.currentTimeMillis()) {
        calendar.add(java.util.Calendar.HOUR_OF_DAY, 1)
    }
    return calendar.timeInMillis
}

fun scheduleAlarm(context: Context, type: String, triggerAtMillis: Long) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!alarmManager.canScheduleExactAlarms()) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = "package:${context.packageName}".toUri()
            }
            context.startActivity(intent)
            return
        }
    }

    val intent = Intent(context, AlarmReceiver::class.java).apply {
        putExtra("ALARM_TYPE", type)
        putExtra("NOM_TIMER", if (type == "PUFF") "Puff" else "Mondo Chick")
    }
    val requestCode = if (type == "PUFF") 1001 else 1002
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    try {
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    } catch (e: SecurityException) {
        println("ERREUR ALARME : ${e.message}")
    }
}

fun cancelAlarm(context: Context, type: String) {
    val intent = Intent(context, AlarmReceiver::class.java)
    val requestCode = if (type == "PUFF") 1001 else 1002
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    alarmManager.cancel(pendingIntent)
}

@Composable
fun PuffMondoScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }

    var puffEnabled by remember { mutableStateOf(prefs.getBoolean("puff_enabled", false)) }
    var mondoEnabled by remember { mutableStateOf(prefs.getBoolean("mondo_enabled", false)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "⏱️ Puff & Mondo Alerts",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Puff Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Puff Alert", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    Text("Notifies at XX:10 & XX:40 (5m before spawn)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
                Switch(
                    checked = puffEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                                if (!alarmManager.canScheduleExactAlarms()) {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = "package:${context.packageName}".toUri()
                                    }
                                    context.startActivity(intent)
                                    return@Switch
                                }
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }

                        puffEnabled = enabled
                        prefs.edit { putBoolean("puff_enabled", enabled) }
                        if (enabled) {
                            scheduleAlarm(context, "PUFF", getNextPuffTime())
                        } else {
                            cancelAlarm(context, "PUFF")
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            Spacer(modifier = Modifier.height(16.dp))

            // Mondo Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mondo Chick Alert", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                    Text("Notifies at XX:55 (5m before spawn)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
                Switch(
                    checked = mondoEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                                if (!alarmManager.canScheduleExactAlarms()) {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = "package:${context.packageName}".toUri()
                                    }
                                    context.startActivity(intent)
                                    return@Switch
                                }
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }

                        mondoEnabled = enabled
                        prefs.edit { putBoolean("mondo_enabled", enabled) }
                        if (enabled) {
                            scheduleAlarm(context, "MONDO", getNextMondoTime())
                        } else {
                            cancelAlarm(context, "MONDO")
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                MacroButton(
                    text = "← Back",
                    onClick = { onNavigate("menu") },
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}
