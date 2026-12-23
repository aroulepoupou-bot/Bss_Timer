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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.bsstimer.ui.components.*
import com.example.bsstimer.ui.theme.*
import com.example.bsstimer.util.t
import kotlinx.coroutines.delay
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

        // Planter Misc Drops
        "🎲 Tacky Planter (Mountain Top)" -> Pair(2592000, "planter_misc") // 30 days
        "🎲 Heat-Treated Planter (Mushroom)" -> Pair(79200, "planter_misc") // 22 hours
        "🎲 Hydroponic Planter (Blue Flower)" -> Pair(79200, "planter_misc") // 22 hours
        "🔴 Heat-Treated (Mushroom → Strawberry → Rose → Pepper)" -> Pair(2592000, "planter_misc") // 30 days
        "🔵 Hydroponic (Blue Flower → Bamboo → Pine Tree → Stump)" -> Pair(2592000, "planter_misc") // 30 days
        "🧴 Candy Planter (Stump x3)" -> Pair(604800, "planter_misc") // 7 days
        "🥤 Planter of Plenty (Bamboo)" -> Pair(2592000, "planter_misc") // 30 days
        "🥤 Plastic Planter (any field)" -> Pair(2592000, "planter_misc") // 30 days
        "🫐 Pesticide Planter (Stump → Mountain Top → Coconut)" -> Pair(604800, "planter_misc") // 7 days

        // Dispenser
        "🍓 Strawberry", "🫐 Blueberry", "🥥 Coconut", "🌩️ Honey storm" -> Pair(14400, "dispenser")
        "🍬 Treat", "🍯 Honey" -> Pair(3600, "dispenser")
        "🧴 Glue", "🤖 Robo pass", "👑 Royal jelly", "☄️ Meteor" -> Pair(79200, "dispenser")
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PanelCard {
                Text(
                    text = t("unknown_section", menu),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                PrimaryActionButton(
                    text = t("return_dashboard"),
                    onClick = { onNavigate("menu") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun TimerScreen(title: String, duration: Int, backTarget: String, onNavigate: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TimerItem(nom = title, duree = duration)
    }
}

@Composable
fun TimerItem(nom: String, duree: Int) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }
    val finSauvegardee = remember(nom) { prefs.getLong("fin_$nom", 0L) }

    var finTimer by remember { mutableLongStateOf(finSauvegardee) }
    var isPinned by remember { mutableStateOf(prefs.getBoolean("pinned_$nom", false)) }
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val reduction = remember(prefs) {
        (prefs.getString("reduction_respawn", "0") ?: "0").toIntOrNull() ?: 0
    }
    val supportsReduction = remember(nom) {
        nom.contains("King beetle") || nom.contains("Coconut crab") ||
            nom.contains("Tunnel bear") || nom.contains("Snail") || nom.contains("Commando chick")
    }
    val effectiveDuration = remember(duree, reduction, supportsReduction) {
        if (supportsReduction) (duree * (100 - reduction)) / 100 else duree
    }

    LaunchedEffect(finTimer, lifecycleOwner) {
        if (finTimer > System.currentTimeMillis()) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (System.currentTimeMillis() < finTimer) {
                    currentTime = System.currentTimeMillis()
                    delay(1000L.milliseconds)
                }
                currentTime = System.currentTimeMillis()
            }
        }
    }

    val notifDisabledMsg = t("notifications_timer")
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            android.widget.Toast.makeText(
                context,
                notifDisabledMsg,
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    val isRunning = finTimer > currentTime
    val remainingSec = if (isRunning) ((finTimer - currentTime) / 1000L).coerceAtLeast(0L) else 0L
    val progress = if (isRunning && effectiveDuration > 0) {
        (1f - (remainingSec.toFloat() / effectiveDuration.toFloat())).coerceIn(0f, 1f)
    } else {
        0f
    }

    PanelCard(contentPadding = PaddingValues(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cleanTimerLabel(nom),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (supportsReduction && reduction > 0) {
                        t("duration_respawn", formatDurationShort(effectiveDuration), reduction)
                    } else {
                        t("base_duration", formatDurationShort(duree))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            StatusBadge(
                text = if (isRunning) t("active") else t("ready"),
                textColor = if (isRunning) MaterialTheme.colorScheme.primary else StatusReady,
                containerColor = if (isRunning) MaterialTheme.colorScheme.primaryContainer else StatusReadyContainer,
                dotColor = if (isRunning) MaterialTheme.colorScheme.primary else StatusReady
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Main Readout
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SurfaceElevated,
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isRunning) formatCountdown(remainingSec) else t("ready"),
                    style = TabularNumberStyle.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = if (isRunning) TextPrimary else StatusReady
                )

                if (isRunning) {
                    Spacer(modifier = Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = SurfaceHigher
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryActionButton(
                text = if (isRunning) t("restart") else t("start"),
                modifier = Modifier.weight(1.2f),
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                        if (!alarmManager.canScheduleExactAlarms()) {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = "package:${context.packageName}".toUri()
                            }
                            context.startActivity(intent)
                            return@PrimaryActionButton
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }

                    val tempsFin = System.currentTimeMillis() + (effectiveDuration * 1000L)
                    prefs.edit { putLong("fin_$nom", tempsFin) }

                    currentTime = System.currentTimeMillis()
                    finTimer = tempsFin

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
                    } catch (_: SecurityException) {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            finTimer,
                            pendingIntent
                        )
                    }
                }
            )

            SecondaryActionButton(
                text = t("reset"),
                modifier = Modifier.weight(1f),
                onClick = {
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
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            onClick = {
                isPinned = !isPinned
                prefs.edit { putBoolean("pinned_$nom", isPinned) }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(10.dp),
            color = if (isPinned) MaterialTheme.colorScheme.primaryContainer else SurfaceElevated,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isPinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else BorderSubtle
            )
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StarIcon(
                    filled = isPinned,
                    tint = if (isPinned) MaterialTheme.colorScheme.primary else TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isPinned) t("pinned to dashboard") else t("pin to dashboard"),
                    color = if (isPinned) TextPrimary else TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
