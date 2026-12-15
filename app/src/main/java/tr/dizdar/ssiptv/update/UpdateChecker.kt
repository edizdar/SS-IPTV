package tr.dizdar.ssiptv.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object VersionComparator {
    fun parseSemver(version: String): List<Int> {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        return cleaned.split(".")
            .map { it.toIntOrNull() ?: 0 }
            .let { parts ->
                listOf(
                    parts.getOrElse(0) { 0 },
                    parts.getOrElse(1) { 0 },
                    parts.getOrElse(2) { 0 }
                )
            }
    }

    fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
        val r = parseSemver(remoteVersion)
        val c = parseSemver(currentVersion)
        for (i in 0..2) {
            if (r[i] > c[i]) return true
            if (r[i] < c[i]) return false
        }
        return false
    }
}

sealed class UpdateResult {
    data class UpdateAvailable(
        val version: String,
        val notes: String,
        val downloadUrl: String
    ) : UpdateResult()

    data class UpToDate(val currentVersion: String) : UpdateResult()
    data object Unavailable : UpdateResult()
}

object UpdateChecker {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/edizdar/SS-IPTV/releases/latest"
    private const val RELEASES_PAGE =
        "https://github.com/edizdar/SS-IPTV/releases"

    suspend fun checkForUpdate(
        currentVersion: String,
        editionName: String = tr.dizdar.ssiptv.BuildConfig.EDITION_NAME
    ): UpdateResult = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL(LATEST_RELEASE_API)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "SS-IPTV-Android/$currentVersion")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext UpdateResult.Unavailable
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").ifBlank { json.optString("name") }
            if (tagName.isBlank()) return@withContext UpdateResult.Unavailable

            if (!VersionComparator.isNewer(tagName, currentVersion)) {
                return@withContext UpdateResult.UpToDate(currentVersion)
            }

            val htmlUrl = json.optString("html_url").ifBlank { RELEASES_PAGE }
            var apkUrl = htmlUrl
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true) &&
                        name.contains(editionName, ignoreCase = true)
                    ) {
                        apkUrl = asset.optString("browser_download_url").ifBlank { htmlUrl }
                        break
                    }
                }
            }
            val notes = json.optString("body").trim().take(280)
            UpdateResult.UpdateAvailable(tagName, notes, apkUrl)
        } catch (_: Throwable) {
            UpdateResult.Unavailable
        } finally {
            conn?.disconnect()
        }
    }
}
