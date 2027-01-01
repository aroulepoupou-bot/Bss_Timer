package com.example.bsstimer

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/** Local game profiles share the signed-in sync account while keeping timer preferences separate. */
object AccountProfiles {
    private const val ACTIVE = "profile_active"
    private const val NAMES = "profile_names"
    private const val DATA_PREFIX = "profile_data_"
    private const val DEFAULT = "Main"

    fun names(context: Context): List<String> {
        val prefs = prefs(context)
        val stored = prefs.getString(NAMES, null)
        if (stored == null) {
            prefs.edit { putString(NAMES, JSONArray().put(DEFAULT).toString()).putString(ACTIVE, DEFAULT) }
            return listOf(DEFAULT)
        }
        return try { (0 until JSONArray(stored).length()).map { JSONArray(stored).getString(it) }.ifEmpty { listOf(DEFAULT) } }
        catch (_: Exception) { listOf(DEFAULT) }
    }

    fun active(context: Context): String = prefs(context).getString(ACTIVE, DEFAULT) ?: DEFAULT

    fun add(context: Context, rawName: String): String? {
        val name = rawName.trim().take(24)
        if (name.isBlank()) return null
        val current = names(context)
        if (current.any { it.equals(name, ignoreCase = true) }) return null
        prefs(context).edit { putString(NAMES, JSONArray((current + name)).toString()) }
        switchTo(context, name)
        return name
    }

    fun switchTo(context: Context, name: String) {
        val prefs = prefs(context)
        val allNames = names(context)
        if (name !in allNames || name == active(context)) return
        val global = setOf(ACTIVE, NAMES, "app_theme", "app_language", "tutorial_completed_v1")
        val currentData = JSONObject()
        prefs.all.forEach { (key, value) ->
            if (key !in global && !key.startsWith("account_") && !key.startsWith(DATA_PREFIX) && value != null) {
                currentData.put(key, encode(value))
            }
        }
        val craftPrefs = context.getSharedPreferences("bss_craft_stocks", Context.MODE_PRIVATE)
        val currentCraft = JSONObject()
        craftPrefs.all.forEach { (key, value) -> if (value != null) currentCraft.put(key, encode(value)) }
        val craftSnapshotKey = "profile_craft_data_" + active(context)
        val editor = prefs.edit().putString(DATA_PREFIX + active(context), currentData.toString())
            .putString(craftSnapshotKey, currentCraft.toString())
        prefs.all.keys.filter { it !in global && !it.startsWith("account_") && !it.startsWith(DATA_PREFIX) }
            .forEach(editor::remove)
        val target = try { JSONObject(prefs.getString(DATA_PREFIX + name, "{}") ?: "{}") } catch (_: Exception) { JSONObject() }
        val keys = target.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            put(editor, key, target.opt(key))
        }
        val craftEditor = craftPrefs.edit().clear()
        val targetCraft = try { JSONObject(prefs.getString("profile_craft_data_$name", "{}") ?: "{}") } catch (_: Exception) { JSONObject() }
        val craftKeys = targetCraft.keys()
        while (craftKeys.hasNext()) {
            val key = craftKeys.next()
            put(craftEditor, key, targetCraft.opt(key))
        }
        editor.putString(ACTIVE, name).apply()
        craftEditor.apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences("bss_timers", Context.MODE_PRIVATE)
    private fun encode(value: Any): Any = if (value is Set<*>) JSONArray(value.filterIsInstance<String>()) else value
    private fun put(editor: android.content.SharedPreferences.Editor, key: String, value: Any?) {
        when (value) {
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Double -> editor.putFloat(key, value.toFloat())
            is String -> editor.putString(key, value)
            is JSONArray -> editor.putStringSet(key, (0 until value.length()).mapNotNull { value.optString(it, null) }.toSet())
        }
    }
}
