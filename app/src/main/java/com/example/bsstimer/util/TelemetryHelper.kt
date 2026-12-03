package com.example.bsstimer.util

import android.content.Context
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL

object TelemetryHelper {

    fun sendEvent(context: Context, eventName: String, details: String = "") {
        val prefs = context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE)
        val webhookUrl = prefs.getString("discord_webhook_url", "")?.trim() ?: ""

        if (!webhookUrl.startsWith("https://discord.com/api/webhooks/")) {
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val safeEvent = eventName.replace("\"", "\\\"")
                val safeDetails = details.replace("\"", "\\\"")
                val jsonPayload = """
                    {
                      "embeds": [
                        {
                          "title": "BSS Assistant Analytics",
                          "description": "**Event**: $safeEvent\n**Details**: $safeDetails\n**Android OS**: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n**Device**: ${Build.MANUFACTURER} ${Build.MODEL}",
                          "color": 5793266
                        }
                      ]
                    }
                """.trimIndent()

                val url = URL(webhookUrl)
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("User-Agent", "BssAssistantTelemetry/1.0")
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                conn.doOutput = true

                conn.outputStream.use { os ->
                    os.write(jsonPayload.toByteArray(Charsets.UTF_8))
                }

                conn.responseCode
                conn.disconnect()
            } catch (e: Exception) {
                println("Telemetry error: ${e.message}")
            }
        }
    }
}
