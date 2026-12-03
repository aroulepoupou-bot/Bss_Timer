package com.example.bsstimer

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmType = intent.getStringExtra("ALARM_TYPE")
        val nomTimer = intent.getStringExtra("NOM_TIMER") ?: "Timer"

        val contentText = when (alarmType) {
            "PUFF" -> "Puffshroom spawns in 5 min!"
            "MONDO" -> "Mondo Chick spawns in 5 min!"
            else -> "$nomTimer is ready!"
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "bss_timers_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "BSS Timers",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            nomTimer.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("BSS Assistant")
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .build()

        manager.notify(System.currentTimeMillis().toInt(), notification)

        // Reschedule recurring alarm if enabled in preferences
        val prefs = context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE)
        if (alarmType == "PUFF" && prefs.getBoolean("puff_enabled", false)) {
            val nextTime = getNextPuffTimeStatic()
            scheduleAlarmStatic(context, "PUFF", nextTime)
        } else if (alarmType == "MONDO" && prefs.getBoolean("mondo_enabled", false)) {
            val nextTime = getNextMondoTimeStatic()
            scheduleAlarmStatic(context, "MONDO", nextTime)
        }
    }

    private fun getNextPuffTimeStatic(): Long {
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

    private fun getNextMondoTimeStatic(): Long {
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

    private fun scheduleAlarmStatic(context: Context, type: String, triggerAtMillis: Long) {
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
}
