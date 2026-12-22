package com.example.bsstimer.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class BeequipMarketRoll(
    val group: String,
    val name: String,
    val price: String,
    val demand: Int?
)

data class BeequipMarketValue(
    val name: String,
    val lastUpdated: String?,
    val note: String?,
    val rolls: List<BeequipMarketRoll>,
    val isCached: Boolean
)

object BeequipValueRepository {
    private const val API = "https://bssmvalues.com/api/values"
    private const val PREFS = "beequip_market_values"

    suspend fun getValue(context: Context, beequipName: String): BeequipMarketValue = withContext(Dispatchers.IO) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cacheKey = "beequip_${beequipName.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
        val cachedJson = prefs.getString(cacheKey, null)

        try {
            val root = JSONObject(download(API))
            val beequip = root.optJSONObject("Beequip")?.optJSONObject(beequipName)
                ?: throw IllegalArgumentException("No value data was found for this beequip.")
            prefs.edit().putString(cacheKey, beequip.toString()).apply()
            parse(beequipName, beequip, isCached = false)
        } catch (error: Exception) {
            val cached = cachedJson?.let { runCatching { parse(beequipName, JSONObject(it), isCached = true) }.getOrNull() }
            cached ?: throw error
        }
    }

    private fun parse(name: String, beequip: JSONObject, isCached: Boolean): BeequipMarketValue {
        val groups = beequip.optJSONObject("stat_groups") ?: JSONObject()
        val rolls = buildList {
            val groupNames = groups.keys().asSequence().toList().sorted()
            for (groupName in groupNames) {
                val variants = groups.optJSONObject(groupName) ?: continue
                val variantNames = variants.keys().asSequence().toList().sorted()
                for (variantName in variantNames) {
                    val variant = variants.optJSONObject(variantName) ?: continue
                    val low = variant.optString("value_min").trim()
                    val high = variant.optString("value_max").trim().takeUnless { it.isBlank() || it == "null" }
                    if (low.isBlank() || low == "null") continue
                    val price = when {
                        high == null -> low.replaceFirst(">=", "≥")
                        high == low -> "$low ★"
                        else -> "$low–$high ★"
                    }
                    add(BeequipMarketRoll(
                        group = groupName,
                        name = variantName,
                        price = price,
                        demand = if (variant.isNull("demand")) null else variant.optInt("demand")
                    ))
                }
            }
        }
        return BeequipMarketValue(
            name = name,
            lastUpdated = beequip.optString("last_updated").takeIf { it.isNotBlank() && it != "null" },
            note = beequip.optString("note").takeIf { it.isNotBlank() && it != "null" },
            rolls = rolls,
            isCached = isCached
        )
    }

    private fun download(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 20_000
        connection.setRequestProperty("Accept", "application/json")
        return try {
            val code = connection.responseCode
            require(code in 200..299) { "BSS Values returned HTTP $code." }
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
