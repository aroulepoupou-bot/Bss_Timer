package com.example.bsstimer.ui

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.bsstimer.AlarmReceiver
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

fun getTimerDetails(menu: String): Pair<Int, String> {
    return when (menu) {
        // Swirled Planters
        "🥥 Plastic in coconut", "🌵 Candy in cactus", "🌻 Red clay in sunflower", "🕷️ Blue clay in spider",
        "🎃 Tacky in pumpking", "🍓 Pesticide in strawberry", "💧 Heat treated in blue flower",
        "🍄 Hydroponic in mushroom", "🌾 Petal in straw" -> Pair(3110400, "swirled")
        "🌲 Red clay in pine tree" -> Pair(604800, "swirled") // Weekly timer (7 days = 604,800s)

        // Caustic Planters
        "🌹 Plastic in rose", "⛰️ Candy in mountain", "🍀 Blue clay in clover", "☘️ Red clay in clover",
        "🎋 Tacky in bamboo", "🥥 Heat treated in coconut", "🥥 Hydroponic in coconut",
        "🌼 Petal in dandelion" -> Pair(3110400, "caustic")

        // Endgame Planters
        "🔥 Heat-Treated Planter" -> Pair(43200, "planter")
        "💧 Hydroponic Planter" -> Pair(43200, "planter")
        "🌸 Petal Planter" -> Pair(50400, "planter")
        "🏆 Planter Of Plenty" -> Pair(57600, "planter")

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
fun TimerOrFallbackScreen(menu: String, onNavigate: (String) -> Unit) {
    val (duration, backTarget) = remember(menu) { getTimerDetails(menu) }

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
    val finSauvegardee = remember(nom) { prefs.getLong("fin_$nom", 0L) }

    var finTimer by remember { mutableLongStateOf(finSauvegardee) }
    var estLance by remember { mutableStateOf(finSauvegardee > System.currentTimeMillis()) }
    var isPinned by remember { mutableStateOf(prefs.getBoolean("pinned_$nom", false)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            android.widget.Toast.makeText(
                context,
                "⚠️ Notifications disabled. Timer will run in-app only.",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        TimerTickerDisplay(finTimer = finTimer, nom = nom)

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
                            duree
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
                Text("Start", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            Button(
                onClick = {
                    estLance = false
                    finTimer = 0L
                    prefs.edit { remove("fin_$nom") }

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
                Text("Stop", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            Button(
                onClick = {
                    isPinned = !isPinned
                    prefs.edit { putBoolean("pinned_$nom", isPinned) }
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Text(if (isPinned) "★ Pin" else "☆ Pin", color = if (isPinned) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun TimerTickerDisplay(finTimer: Long, nom: String) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(finTimer, lifecycleOwner) {
        if (finTimer > System.currentTimeMillis()) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (System.currentTimeMillis() < finTimer) {
                    currentTime = System.currentTimeMillis()
                    delay(1000L.milliseconds)
                }
            }
        }
    }

    val isRunning = finTimer > currentTime
    val message = if (isRunning) {
        val rem = (finTimer - currentTime) / 1000L
        val j = rem / 86400
        val h = (rem % 86400) / 3600
        val m = (rem % 3600) / 60
        val s = rem % 60
        String.format(Locale.getDefault(), "%02dd %02dh %02dm %02ds", j, h, m, s)
    } else {
        "$nom ready"
    }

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
}
