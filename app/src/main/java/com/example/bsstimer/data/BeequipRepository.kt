package com.example.bsstimer.data

import android.content.Context
import com.example.bsstimer.model.Beequip
import com.example.bsstimer.model.BeequipStat
import org.json.JSONObject

object BeequipRepository {

    @Volatile
    private var cachedBeequips: List<Beequip>? = null

    fun getBeequips(context: Context): List<Beequip> {
        cachedBeequips?.let { return it }

        return synchronized(this) {
            cachedBeequips?.let { return it }

            val parsed = try {
                val appContext = context.applicationContext ?: context
                val jsonString = appContext.assets.open("beequips.json").bufferedReader().use { it.readText() }
                val rootObj = JSONObject(jsonString)
                val beequipsArray = rootObj.getJSONArray("beequips")
                val list = mutableListOf<Beequip>()

                for (i in 0 until beequipsArray.length()) {
                    val bObj = beequipsArray.getJSONObject(i)
                    val id = bObj.getString("id")
                    val name = bObj.getString("name")
                    val sourcePage = bObj.getInt("sourcePage")

                    val statsArray = bObj.getJSONArray("stats")
                    val statsList = mutableListOf<BeequipStat>()

                    for (j in 0 until statsArray.length()) {
                        val sObj = statsArray.getJSONObject(j)
                        statsList.add(
                            BeequipStat(
                                id = sObj.optString("id", ""),
                                kind = sObj.optString("kind", ""),
                                slotLabel = sObj.optString("slotLabel", ""),
                                statName = sObj.optString("statName", ""),
                                minBaseValue = sObj.optString("minBaseValue", "-"),
                                maxBaseValue = sObj.optString("maxBaseValue", "-"),
                                maxTotalValue = sObj.optString("maxTotalValue", "-"),
                                baseStatChance = sObj.optString("baseStatChance", "-"),
                                upgradeWeight = sObj.optString("upgradeWeight", "-"),
                                maxUpgrades = sObj.optString("maxUpgrades", "-"),
                                upgradeValue1 = sObj.optString("upgradeValue1", "-"),
                                bias = sObj.optString("bias", "-"),
                                upgradeValue2 = sObj.optString("upgradeValue2", "-"),
                                causticNeeded = sObj.optBoolean("causticNeeded", false)
                            )
                        )
                    }

                    // Keep both bee_stat and hive_bonus even if statName is identical (e.g. Smiley Sticker Mark Duration)
                    val uniqueStats = statsList.distinctBy { "${it.kind}_${it.statName}" }
                    list.add(Beequip(id, name, sourcePage, uniqueStats))
                }
                list
            } catch (e: Exception) {
                println("Error parsing beequips.json: ${e.message}")
                emptyList()
            }

            if (parsed.isNotEmpty()) {
                cachedBeequips = parsed
            }
            parsed
        }
    }
}
