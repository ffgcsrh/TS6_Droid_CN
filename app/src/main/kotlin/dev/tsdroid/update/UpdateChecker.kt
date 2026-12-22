package dev.tsdroid.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val tagName: String,
    val versionName: String,
    val changelog: String,
    val downloadUrl: String,
    val apkSize: Long,
)

data class CheckResult(
    val update: UpdateInfo?,
    val error: String?,
)

object UpdateChecker {
    private const val TAG = "UpdateChecker"
    private const val REPO = "ffgcsrh/TS6_Droid_CN"
    private const val API_URL = "https://api.github.com/repos/$REPO/releases/latest"

    suspend fun checkForUpdate(currentVersionName: String): CheckResult = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL(API_URL)
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 10000
                setRequestProperty("Accept", "application/vnd.github.v3+json")
                setRequestProperty("User-Agent", "TS6-Droid/2.0")
            }

            if (conn.responseCode != 200) {
                return@withContext CheckResult(null, "服务器返回 ${conn.responseCode}")
            }

            val json = conn.inputStream.bufferedReader().use { it.readText() }

            val obj = JSONObject(json)
            val tagName = obj.optString("tag_name", "")
            val versionName = tagName.removePrefix("v")
            val body = obj.optString("body", "")

            if (!isNewerVersion(currentVersionName, versionName)) {
                return@withContext CheckResult(null, null) // no update, no error
            }

            val assets = obj.optJSONArray("assets") ?: org.json.JSONArray()
            val downloadUrl: String
            val apkSize: Long
            var apkAsset: JSONObject? = null
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                if (asset.optString("browser_download_url", "").endsWith(".apk", ignoreCase = true)) {
                    apkAsset = asset
                    break
                }
            }
            if (apkAsset != null) {
                downloadUrl = apkAsset.optString("browser_download_url", "")
                apkSize = apkAsset.optLong("size", 0L)
            } else {
                downloadUrl = "https://github.com/$REPO/releases/tag/$tagName"
                apkSize = 0L
            }

            CheckResult(
                UpdateInfo(
                    tagName = tagName,
                    versionName = versionName.removeSuffix("-Han"),
                    changelog = body,
                    downloadUrl = downloadUrl,
                    apkSize = apkSize,
                ),
                error = null,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Update check failed", e)
            CheckResult(null, e.message ?: "网络请求失败")
        } finally {
            conn?.disconnect()
        }
    }

    private data class ParsedVersion(
        val numbers: List<Int>,
        val isPrerelease: Boolean,
        val preNumber: Int?,
    )

    private fun parseVersion(raw: String): ParsedVersion {
        val trimmed = raw.trim().removePrefix("v")
        val core = trimmed.substringBefore('-')
        val suffix = trimmed.substringAfter('-', missingDelimiterValue = "")
        val numbers = core.split(".").map { it.toIntOrNull() ?: 0 }
        // "-Han" alone is a stable channel marker, not a prerelease tag.
        val isPre = suffix.isNotEmpty() && !suffix.equals("Han", ignoreCase = true)
        val preNum = if (isPre) Regex("(\\d+)$").find(suffix)?.groupValues?.get(1)?.toIntOrNull() else null
        return ParsedVersion(numbers, isPre, preNum)
    }

    // internal so the unit tests can exercise the comparison directly
    internal fun isNewerVersion(current: String, latest: String): Boolean {
        val cur = parseVersion(current)
        val lat = parseVersion(latest)

        val maxLen = maxOf(cur.numbers.size, lat.numbers.size)
        for (i in 0 until maxLen) {
            val c = cur.numbers.getOrElse(i) { 0 }
            val l = lat.numbers.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        // Same core version: stable > prerelease; among prereleases compare trailing number if both have one.
        if (cur.isPrerelease && !lat.isPrerelease) return true
        if (!cur.isPrerelease && lat.isPrerelease) return false
        if (cur.isPrerelease && lat.isPrerelease && cur.preNumber != null && lat.preNumber != null) {
            return lat.preNumber > cur.preNumber
        }
        return false
    }

    fun openDownload(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open URL", e)
        }
    }
}