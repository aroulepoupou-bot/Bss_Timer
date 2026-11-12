package com.example.bsstimer.util

import android.content.Context
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL

object TelemetryHelper {

    private const val DEFAULT_WEBHOOK_URL = "https://discord.com/api/webhooks/1569810517923471450/ygURf2aqoCMd8el--sbx--4Gc95KEiM2uBviaRx6SDUG7yz4OQ8acYO0L02LkhppoFB4"

    fun sendEvent(context: Context, eventName: String, details: String = "") {
        val prefs = context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE)
        val customWebhook = prefs.getString("discord_webhook_url", "") ?: ""
        val webhookUrl = if (customWebhook.startsWith("https://discord.com/api/webhooks/")) customWebhook else DEFAULT_WEBHOOK_URL

        if (webhookUrl.isEmpty() || !webhookUrl.startsWith("https://discord.com/api/webhooks/")) {
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val jsonPayload = """
                    {
                      "embeds": [
                        {
                          "title": "⚡ BSS Assistant Analytics",
                          "description": "**Event**: $eventName\n**Details**: $details\n**Android OS**: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n**Device**: ${Build.MANUFACTURER} ${Build.MODEL}",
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
                conn.doOutput = true

                conn.outputStream.use { os ->
                    os.write(jsonPayload.toByteArray(Charsets.UTF_8))
                }

                val code = conn.responseCode
                conn.disconnect()
            } catch (e: Exception) {
                println("Telemetry error: ${e.message}")
            }
        }
    }
}
