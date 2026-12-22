package com.example.bsstimer

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class BssAccount(val id: String, val username: String)

object AccountClient {
    private const val PREFS_NAME = "bss_timers"
    private const val DEFAULT_SERVER = "https://axel.tailb9bb8a.ts.net"
    private const val TOKEN_KEY = "account_token"
    private const val USERNAME_KEY = "account_username"
    private const val TIMEOUT_MS = 12_000

    suspend fun signIn(context: Context, username: String, password: String, create: Boolean): BssAccount =
        withContext(Dispatchers.IO) {
            val base = DEFAULT_SERVER
            val route = if (create) "/api/auth/register" else "/api/auth/login"
            val result = request(base, "POST", route, JSONObject().put("username", username).put("password", password))
            val token = result.getString("token")
            val accountJson = result.getJSONObject("account")
            val account = BssAccount(accountJson.getString("id"), accountJson.getString("username"))
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(TOKEN_KEY, token)
                .putString(USERNAME_KEY, account.username)
                .apply()
            syncWithServer(prefs, base, token)
            account
        }

    suspend fun syncIfSignedIn(context: Context) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val token = prefs.getString(TOKEN_KEY, null) ?: return@withContext
        try {
            syncWithServer(prefs, DEFAULT_SERVER, token)
        } catch (_: Exception) {
            // Keep local timers usable when the home server is offline.
        }
    }

    suspend fun pushLocalState(context: Context, changedKey: String? = null) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val token = prefs.getString(TOKEN_KEY, null) ?: return@withContext
        val base = DEFAULT_SERVER
        val state = request(base, "GET", "/api/sync/state", token = token)
            .optJSONObject("state")?.optJSONObject("value") ?: JSONObject()
        prefs.all.forEach { (key, value) ->
            if (key !in setOf(TOKEN_KEY, USERNAME_KEY)) state.put(key, encodeValue(value))
        }
        if (changedKey != null && changedKey !in prefs.all) state.remove(changedKey)
        request(base, "PUT", "/api/sync/state", JSONObject()
            .put("state", state)
            .put("timeZone", java.time.ZoneId.systemDefault().id), token)
    }

    fun signOut(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove(TOKEN_KEY)
            .remove(USERNAME_KEY)
            .apply()
    }

    fun signedInUsername(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(USERNAME_KEY, null)

    private fun syncWithServer(prefs: SharedPreferences, base: String, token: String) {
        val remote = request(base, "GET", "/api/sync/state", token = token).optJSONObject("state")?.optJSONObject("value")
        if (remote != null) {
            val editor = prefs.edit()
            val keys = remote.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key !in setOf(TOKEN_KEY, USERNAME_KEY)) putJsonValue(editor, key, remote.opt(key))
            }
            editor.apply()
        }
        val local = JSONObject()
        prefs.all.forEach { (key, value) ->
            if (key !in setOf(TOKEN_KEY, USERNAME_KEY)) local.put(key, encodeValue(value))
        }
        request(base, "PUT", "/api/sync/state", JSONObject()
            .put("state", local)
            .put("timeZone", java.time.ZoneId.systemDefault().id), token)
    }

    private fun putJsonValue(editor: SharedPreferences.Editor, key: String, value: Any?) {
        when (value) {
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Double -> editor.putFloat(key, value.toFloat())
            is String -> editor.putString(key, value)
            is JSONArray -> editor.putStringSet(key, (0 until value.length()).mapNotNull { value.optString(it, null) }.toSet())
        }
    }

    private fun encodeValue(value: Any?): Any? = when (value) {
        is Set<*> -> JSONArray(value.filterIsInstance<String>())
        else -> value
    }

    private fun request(base: String, method: String, path: String, body: JSONObject? = null, token: String? = null): JSONObject {
        val connection = (URL(base + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            if (token != null) setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val response = if (text.isBlank()) JSONObject() else JSONObject(text)
            if (code !in 200..299) throw IllegalStateException(response.optString("error", "Server returned $code."))
            return response
        } finally {
            connection.disconnect()
        }
    }
}
