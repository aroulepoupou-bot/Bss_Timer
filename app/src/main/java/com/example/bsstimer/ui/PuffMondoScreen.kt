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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.net.toUri
import com.example.bsstimer.AlarmReceiver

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
    ) { isGranted ->
        if (!isGranted) {
            android.widget.Toast.makeText(
                context,
                "⚠️ Notifications disabled. Alerts will not appear in notification bar.",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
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
