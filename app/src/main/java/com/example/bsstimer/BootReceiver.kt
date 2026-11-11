package com.example.bsstimer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.bsstimer.ui.getNextMondoTime
import com.example.bsstimer.ui.getNextPuffTime

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val prefs = context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE)
            val allKeys = prefs.all
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val currentTime = System.currentTimeMillis()

            // 1. Restore standard active timers
            for ((key, value) in allKeys) {
                if (key.startsWith("fin_") && value is Long) {
                    val finTime = value
                    if (finTime > currentTime) {
                        val nomTimer = key.removePrefix("fin_")
                        val alarmIntent = Intent(context, AlarmReceiver::class.java).apply {
                            putExtra("NOM_TIMER", nomTimer)
                        }
                        val pendingIntent = PendingIntent.getBroadcast(
                            context,
                            nomTimer.hashCode(),
                            alarmIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )

                        try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                if (alarmManager.canScheduleExactAlarms()) {
                                    alarmManager.setExactAndAllowWhileIdle(
                                        AlarmManager.RTC_WAKEUP,
                                        finTime,
                                        pendingIntent
                                    )
                                }
                            } else {
                                alarmManager.setExactAndAllowWhileIdle(
                                    AlarmManager.RTC_WAKEUP,
                                    finTime,
                                    pendingIntent
                                )
                            }
                        } catch (e: SecurityException) {
                            println("BOOT_RECEIVER_ERROR: ${e.message}")
                        }
                    }
                }
            }

            // 2. Restore recurring Puff Alert if enabled
            val puffEnabled = prefs.getBoolean("puff_enabled", false)
            if (puffEnabled) {
                val puffIntent = Intent(context, AlarmReceiver::class.java).apply {
                    putExtra("ALARM_TYPE", "PUFF")
                    putExtra("NOM_TIMER", "Puff")
                }
                val puffPending = PendingIntent.getBroadcast(
                    context,
                    1001,
                    puffIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                try {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            getNextPuffTime(),
                            puffPending
                        )
                    }
                } catch (e: SecurityException) {
                    println("BOOT_PUFF_ERROR: ${e.message}")
                }
            }

            // 3. Restore recurring Mondo Alert if enabled
            val mondoEnabled = prefs.getBoolean("mondo_enabled", false)
            if (mondoEnabled) {
                val mondoIntent = Intent(context, AlarmReceiver::class.java).apply {
                    putExtra("ALARM_TYPE", "MONDO")
                    putExtra("NOM_TIMER", "Mondo Chick")
                }
                val mondoPending = PendingIntent.getBroadcast(
                    context,
                    1002,
                    mondoIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                try {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            getNextMondoTime(),
                            mondoPending
                        )
                    }
                } catch (e: SecurityException) {
                    println("BOOT_MONDO_ERROR: ${e.message}")
                }
            }
        }
    }
}
