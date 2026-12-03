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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.bsstimer.AlarmReceiver
import com.example.bsstimer.ui.components.*
import com.example.bsstimer.ui.theme.*
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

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
    } catch (_: SecurityException) {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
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
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember { context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE) }

    var puffEnabled by remember { mutableStateOf(prefs.getBoolean("puff_enabled", false)) }
    var mondoEnabled by remember { mutableStateOf(prefs.getBoolean("mondo_enabled", false)) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = System.currentTimeMillis()
                delay(1000L.milliseconds)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            android.widget.Toast.makeText(
                context,
                "Notifications disabled. Alerts will not appear in notification bar.",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    val nextPuffRem = ((getNextPuffTime() - now) / 1000L).coerceAtLeast(0L)
    val nextMondoRem = ((getNextMondoTime() - now) / 1000L).coerceAtLeast(0L)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionLabel(text = "Recurring Spawn Notifications")

        AlertToggleCard(
            title = "Puffshroom Alert",
            schedule = "Triggers at :10 and :40 (5m before spawn)",
            nextTriggerLabel = "Next alert in ${formatCountdown(nextPuffRem)}",
            enabled = puffEnabled,
            onToggle = { enabled ->
                if (enabled) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                        if (!alarmManager.canScheduleExactAlarms()) {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = "package:${context.packageName}".toUri()
                            }
                            context.startActivity(intent)
                            return@AlertToggleCard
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

        AlertToggleCard(
            title = "Mondo Chick Alert",
            schedule = "Triggers at :55 (5m before hourly spawn)",
            nextTriggerLabel = "Next alert in ${formatCountdown(nextMondoRem)}",
            enabled = mondoEnabled,
            onToggle = { enabled ->
                if (enabled) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                        if (!alarmManager.canScheduleExactAlarms()) {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = "package:${context.packageName}".toUri()
                            }
                            context.startActivity(intent)
                            return@AlertToggleCard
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
}

@Composable
private fun AlertToggleCard(
    title: String,
    schedule: String,
    nextTriggerLabel: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    PanelCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    if (enabled) {
                        StatusBadge(
                            text = "ON",
                            textColor = StatusReady,
                            containerColor = StatusReadyContainer
                        )
                    }
                }
                Text(
                    text = schedule,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = nextTriggerLabel,
            style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle).copy(
                fontWeight = FontWeight.Medium
            ),
            color = if (enabled) MaterialTheme.colorScheme.primary else TextMuted
        )
    }
}
