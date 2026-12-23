package com.example.bsstimer.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import com.example.bsstimer.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class AppUpdateInfo(
    val tag: String,
    val title: String,
    val notes: String,
    val downloadUrl: String,
    val fileName: String
)

object AppUpdateRepository {
    private const val RELEASE_API = "https://api.github.com/repos/aroulepoupou-bot/Bss_Timer/releases/latest"
    private const val PREFS = "app_update_check"
    private const val RELEASE_KEY = "latest_release_json"
    private const val CHECKED_AT_KEY = "last_check_time"
    private const val CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L

    suspend fun findUpdate(context: Context, forceRefresh: Boolean = false): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cachedJson = prefs.getString(RELEASE_KEY, null)
        val now = System.currentTimeMillis()
        val useCache = !forceRefresh && cachedJson != null && now - prefs.getLong(CHECKED_AT_KEY, 0) < CHECK_INTERVAL_MS
        val release = if (useCache) {
            JSONObject(cachedJson!!)
        } else {
            try {
                val latest = JSONObject(download(RELEASE_API))
                prefs.edit().putString(RELEASE_KEY, latest.toString()).putLong(CHECKED_AT_KEY, now).apply()
                latest
            } catch (error: Exception) {
                cachedJson?.let { JSONObject(it) } ?: throw error
            }
        }

        if (release.optBoolean("draft") || release.optBoolean("prerelease")) return@withContext null
        val tag = release.optString("tag_name")
        if (compareVersions(tag, BuildConfig.VERSION_NAME) <= 0) return@withContext null
        val asset = findApkAsset(release) ?: return@withContext null

        // Fallback when a release tag is bumped on GitHub without updating versionName in Gradle:
        // if the app was installed/updated at or after this release asset was published, treat it as up to date.
        val releaseTimeMs = maxOf(parseIsoUtcMillis(release.optString("published_at")), asset.updatedAtMs)
        val installedAtMs = getAppLastUpdateTime(context)
        if (releaseTimeMs > 0L && installedAtMs >= releaseTimeMs) return@withContext null

        AppUpdateInfo(
            tag = tag,
            title = release.optString("name").ifBlank { "BSS Assistant $tag" },
            notes = release.optString("body").trim(),
            downloadUrl = asset.downloadUrl,
            fileName = asset.fileName
        )
    }

    /**
     * Returns the display version label: uses the latest GitHub release tag when the app was
     * installed at or after that release was published (even if Gradle versionName wasn't bumped).
     */
    fun getInstalledVersionLabel(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cachedJson = prefs.getString(RELEASE_KEY, null) ?: return BuildConfig.VERSION_NAME
        return try {
            val release = JSONObject(cachedJson)
            if (release.optBoolean("draft") || release.optBoolean("prerelease")) return BuildConfig.VERSION_NAME
            val tag = release.optString("tag_name").trim()
            if (tag.isBlank() || compareVersions(tag, BuildConfig.VERSION_NAME) <= 0) return BuildConfig.VERSION_NAME
            val asset = findApkAsset(release)
            val releaseTimeMs = maxOf(
                parseIsoUtcMillis(release.optString("published_at")),
                asset?.updatedAtMs ?: 0L
            )
            if (releaseTimeMs > 0L && getAppLastUpdateTime(context) >= releaseTimeMs) tag else BuildConfig.VERSION_NAME
        } catch (_: Exception) {
            BuildConfig.VERSION_NAME
        }
    }

    private data class ApkAsset(val fileName: String, val downloadUrl: String, val updatedAtMs: Long)

    private fun findApkAsset(release: JSONObject): ApkAsset? {
        val assets = release.optJSONArray("assets") ?: return null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url")
            if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://github.com/")) {
                return ApkAsset(name, url, parseIsoUtcMillis(asset.optString("updated_at")))
            }
        }
        return null
    }

    fun downloadUpdate(context: Context, update: AppUpdateInfo) {
        val request = DownloadManager.Request(Uri.parse(update.downloadUrl))
            .setTitle(update.title)
            .setDescription("Downloading the BSS Assistant update")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, update.fileName)
        val manager = context.getSystemService(DownloadManager::class.java)
            ?: throw IllegalStateException("Android download manager is unavailable.")
        manager.enqueue(request)
    }

    private fun compareVersions(leftRaw: String, rightRaw: String): Int {
        fun parts(value: String): List<Int>? {
            val normalized = value.trim().removePrefix("v").removePrefix("V").substringBefore('-')
            if (!normalized.matches(Regex("\\d+(\\.\\d+){0,3}"))) return null
            return normalized.split('.').map { it.toIntOrNull() ?: 0 }
        }
        val left = parts(leftRaw) ?: return -1
        val right = parts(rightRaw) ?: return -1
        for (index in 0 until maxOf(left.size, right.size)) {
            val a = left.getOrElse(index) { 0 }
            val b = right.getOrElse(index) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }

    private fun getAppLastUpdateTime(context: Context): Long {
        return try {
            @Suppress("DEPRECATION")
            context.applicationContext.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        } catch (_: Exception) {
            0L
        }
    }

    private fun parseIsoUtcMillis(raw: String): Long {
        if (raw.isBlank()) return 0L
        val cleaned = raw.trim().replace(Regex("\\.\\d+(?=Z$)"), "")
        return try {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }.parse(cleaned)?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    private fun download(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 15_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "BSS-Assistant-Android")
        return try {
            val code = connection.responseCode
            require(code in 200..299) { "GitHub returned HTTP $code." }
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
