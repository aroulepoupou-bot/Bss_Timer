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
    private const val API_BASE = "https://bss-assistant-api.aroulepoupou.workers.dev"
    private const val TOKEN_KEY = "account_token"
    private const val USERNAME_KEY = "account_username"
    private const val ROOT_ID_KEY = "account_root_id"
    private const val SELECTED_ID_KEY = "account_selected_id"
    private const val LINKS_KEY = "account_linked_accounts"
    private const val TIMEOUT_MS = 12_000
    private val GLOBAL_KEYS = setOf("app_theme", "app_language", "tutorial_completed_v1")

    suspend fun signIn(context: Context, username: String, password: String, create: Boolean): BssAccount =
        withContext(Dispatchers.IO) {
            val route = if (create) "/api/auth/register" else "/api/auth/login"
            val result = request(API_BASE, "POST", route, JSONObject().put("username", username).put("password", password))
            val accountJson = result.getJSONObject("account")
            val account = BssAccount(accountJson.getString("id"), accountJson.getString("username"))
            val prefs = prefs(context)
            prefs.edit()
                .putString(TOKEN_KEY, result.getString("token"))
                .putString(USERNAME_KEY, account.username)
                .putString(ROOT_ID_KEY, account.id)
                .putString(SELECTED_ID_KEY, account.id)
                .putString(LINKS_KEY, JSONArray().put(accountJson).toString())
                .apply()
            refreshLinkedAccountsInternal(prefs)
            syncWithServer(prefs, account.id)
            account
        }

    suspend fun syncIfSignedIn(context: Context) = withContext(Dispatchers.IO) {
        val prefs = prefs(context)
        if (prefs.getString(TOKEN_KEY, null) == null) return@withContext
        try {
            syncWithServer(prefs, selectedAccountId(prefs))
        } catch (_: Exception) {
            // Keep local timers usable when the account server is offline.
        }
    }

    suspend fun pushLocalState(context: Context, changedKey: String? = null) = withContext(Dispatchers.IO) {
        val prefs = prefs(context)
        val token = prefs.getString(TOKEN_KEY, null) ?: return@withContext
        val accountId = selectedAccountId(prefs)
        val remote = request(API_BASE, "GET", "/api/sync/state?accountId=${encode(accountId)}", token = token)
            .optJSONObject("state")?.optJSONObject("value") ?: JSONObject()
        mergeSyncedValues(remote, prefs)
        if (changedKey != null && changedKey !in prefs.all) remote.remove(changedKey)
        request(API_BASE, "PUT", "/api/sync/state", JSONObject()
            .put("accountId", accountId)
            .put("state", remote)
            .put("timeZone", java.time.ZoneId.systemDefault().id), token)
    }

    suspend fun linkedAccounts(context: Context, refresh: Boolean = true): List<BssAccount> = withContext(Dispatchers.IO) {
        val prefs = prefs(context)
        if (refresh && prefs.getString(TOKEN_KEY, null) != null) refreshLinkedAccountsInternal(prefs)
        cachedAccounts(prefs)
    }

    suspend fun linkAccount(context: Context, username: String, password: String, create: Boolean): List<BssAccount> =
        withContext(Dispatchers.IO) {
            val prefs = prefs(context)
            val token = prefs.getString(TOKEN_KEY, null) ?: error("Sign in to your main account first.")
            if (create) {
                request(API_BASE, "POST", "/api/auth/register", JSONObject()
                    .put("username", username).put("password", password))
            }
            request(API_BASE, "POST", "/api/account/links", JSONObject()
                .put("username", username).put("password", password), token)
            refreshLinkedAccountsInternal(prefs)
        }

    suspend fun switchAccount(context: Context, accountId: String) = withContext(Dispatchers.IO) {
        val prefs = prefs(context)
        val token = prefs.getString(TOKEN_KEY, null) ?: error("Sign in to your main account first.")
        val currentId = selectedAccountId(prefs)
        if (accountId == currentId) return@withContext
        val available = cachedAccounts(prefs).any { it.id == accountId }
        if (!available) error("That account is not linked to this login.")

        pushLocalState(context)
        val remote = request(API_BASE, "GET", "/api/sync/state?accountId=${encode(accountId)}", token = token)
            .optJSONObject("state")?.optJSONObject("value") ?: JSONObject()
        val editor = prefs.edit().putString(SELECTED_ID_KEY, accountId)
        prefs.all.keys.filter(::isSyncedKey).forEach(editor::remove)
        applyRemote(editor, remote)
        editor.apply()
    }

    suspend fun renameAccount(context: Context, accountId: String, currentPassword: String, username: String): BssAccount =
        withContext(Dispatchers.IO) {
            val prefs = prefs(context)
            val result = request(API_BASE, "POST", "/api/account/username", JSONObject()
                .put("accountId", accountId).put("currentPassword", currentPassword).put("username", username), token(prefs))
            val updated = refreshLinkedAccountsInternal(prefs).firstOrNull { it.id == accountId }
                ?: BssAccount(accountId, result.getJSONObject("account").getString("username"))
            if (prefs.getString(ROOT_ID_KEY, null) == accountId) {
                prefs.edit().putString(USERNAME_KEY, updated.username).apply()
            }
            updated
        }

    suspend fun changePassword(context: Context, accountId: String, currentPassword: String, newPassword: String) =
        withContext(Dispatchers.IO) {
            val prefs = prefs(context)
            val result = request(API_BASE, "POST", "/api/account/password", JSONObject()
                .put("accountId", accountId).put("currentPassword", currentPassword).put("newPassword", newPassword), token(prefs))
            result.optString("token").takeIf { it.isNotBlank() }?.let { prefs.edit().putString(TOKEN_KEY, it).apply() }
            refreshLinkedAccountsInternal(prefs)
        }

    suspend fun deleteAccount(context: Context, accountId: String, currentPassword: String) = withContext(Dispatchers.IO) {
        val prefs = prefs(context)
        val rootId = prefs.getString(ROOT_ID_KEY, "").orEmpty()
        val wasSelected = selectedAccountId(prefs) == accountId
        request(API_BASE, "POST", "/api/account/delete", JSONObject()
            .put("accountId", accountId).put("currentPassword", currentPassword), token(prefs))
        if (accountId == rootId) {
            signOut(context)
        } else {
            refreshLinkedAccountsInternal(prefs)
            if (wasSelected) {
                val target = rootId.ifBlank { cachedAccounts(prefs).firstOrNull()?.id.orEmpty() }
                val remote = request(API_BASE, "GET", "/api/sync/state?accountId=${encode(target)}", token = token(prefs))
                    .optJSONObject("state")?.optJSONObject("value") ?: JSONObject()
                val editor = prefs.edit().putString(SELECTED_ID_KEY, target)
                prefs.all.keys.filter(::isSyncedKey).forEach(editor::remove)
                applyRemote(editor, remote)
                editor.apply()
            }
        }
    }

    fun signOut(context: Context) {
        prefs(context).edit()
            .remove(TOKEN_KEY)
            .remove(USERNAME_KEY)
            .remove(ROOT_ID_KEY)
            .remove(SELECTED_ID_KEY)
            .remove(LINKS_KEY)
            .apply()
    }

    fun signedInUsername(context: Context): String? = prefs(context).getString(USERNAME_KEY, null)

    fun activeAccountId(context: Context): String? = prefs(context).getString(SELECTED_ID_KEY, null)

    fun cachedAccounts(context: Context): List<BssAccount> = cachedAccounts(prefs(context))

    private fun refreshLinkedAccountsInternal(prefs: SharedPreferences): List<BssAccount> {
        val rootId = prefs.getString(ROOT_ID_KEY, null) ?: error("Sign in to your main account first.")
        val result = request(API_BASE, "GET", "/api/account/links", token = token(prefs))
        val list = result.optJSONArray("accounts") ?: JSONArray()
        val accounts = (0 until list.length()).mapNotNull { index ->
            list.optJSONObject(index)?.let { obj ->
                val id = obj.optString("id")
                val username = obj.optString("username")
                if (id.isBlank() || username.isBlank()) null else BssAccount(id, username)
            }
        }.toMutableList()
        if (accounts.none { it.id == rootId }) {
            accounts.add(0, BssAccount(rootId, prefs.getString(USERNAME_KEY, "Main account") ?: "Main account"))
        }
        prefs.edit().putString(LINKS_KEY, JSONArray().apply {
            accounts.forEach { put(JSONObject().put("id", it.id).put("username", it.username)) }
        }.toString()).apply()
        if (accounts.none { it.id == selectedAccountId(prefs) }) prefs.edit().putString(SELECTED_ID_KEY, rootId).apply()
        return accounts
    }

    private fun cachedAccounts(prefs: SharedPreferences): List<BssAccount> {
        val value = prefs.getString(LINKS_KEY, null) ?: return emptyList()
        return try {
            val list = JSONArray(value)
            (0 until list.length()).mapNotNull { index ->
                list.optJSONObject(index)?.let { obj ->
                    val id = obj.optString("id")
                    val username = obj.optString("username")
                    if (id.isBlank() || username.isBlank()) null else BssAccount(id, username)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun syncWithServer(prefs: SharedPreferences, accountId: String) {
        val token = token(prefs)
        val remote = request(API_BASE, "GET", "/api/sync/state?accountId=${encode(accountId)}", token = token)
            .optJSONObject("state")?.optJSONObject("value")
        if (remote != null) {
            val editor = prefs.edit()
            applyRemote(editor, remote)
            editor.apply()
        }
        pushLocalState(prefs, accountId)
    }

    private fun pushLocalState(prefs: SharedPreferences, accountId: String) {
        val token = token(prefs)
        val state = request(API_BASE, "GET", "/api/sync/state?accountId=${encode(accountId)}", token = token)
            .optJSONObject("state")?.optJSONObject("value") ?: JSONObject()
        mergeSyncedValues(state, prefs)
        request(API_BASE, "PUT", "/api/sync/state", JSONObject()
            .put("accountId", accountId)
            .put("state", state)
            .put("timeZone", java.time.ZoneId.systemDefault().id), token)
    }

    private fun syncedValues(prefs: SharedPreferences): JSONObject = JSONObject().apply {
        prefs.all.forEach { (key, value) -> if (isSyncedKey(key) && value != null) put(key, encodeValue(value)) }
    }

    private fun mergeSyncedValues(target: JSONObject, prefs: SharedPreferences) {
        val local = syncedValues(prefs)
        val keys = local.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            target.put(key, local.opt(key))
        }
    }

    private fun isSyncedKey(key: String): Boolean =
        !key.startsWith("account_") && !key.startsWith("profile_") && key !in GLOBAL_KEYS

    private fun applyRemote(editor: SharedPreferences.Editor, remote: JSONObject) {
        val keys = remote.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (isSyncedKey(key)) putJsonValue(editor, key, remote.opt(key))
        }
    }

    private fun selectedAccountId(prefs: SharedPreferences): String =
        prefs.getString(SELECTED_ID_KEY, null) ?: prefs.getString(ROOT_ID_KEY, "").orEmpty()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun token(prefs: SharedPreferences): String = prefs.getString(TOKEN_KEY, null)
        ?: error("Sign in to your main account first.")

    private fun encode(value: String): String = java.net.URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun encodeValue(value: Any?): Any? = when (value) {
        is Set<*> -> JSONArray(value.filterIsInstance<String>())
        else -> value
    }

    private fun putJsonValue(editor: SharedPreferences.Editor, key: String, value: Any?) {
        when (value) {
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Double -> editor.putFloat(key, value.toFloat())
            is Number -> editor.putLong(key, value.toLong())
            is String -> editor.putString(key, value)
            is JSONArray -> editor.putStringSet(key, (0 until value.length()).mapNotNull { value.optString(it, null) }.toSet())
        }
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
