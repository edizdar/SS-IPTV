package tr.dizdar.ssiptv.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import tr.dizdar.ssiptv.ui.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import tr.dizdar.ssiptv.BuildConfig
import java.io.File
import java.io.FileOutputStream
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

data class GitHubApkApp(
    val repoName: String,
    val displayName: String,
    val description: String,
    val versionTag: String,
    val apkName: String,
    val apkUrl: String,
    val sizeBytes: Long
)

object UpdateChecker {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/edizdar/SS-IPTV/releases/latest"
    private const val RELEASES_PAGE =
        "https://github.com/edizdar/SS-IPTV/releases"
    private const val EDAPPS_PREFS = "ssiptv_edapps_cache"
    private const val KEY_EDAPPS_JSON = "apps_json"
    private const val KEY_EDAPPS_TS = "apps_ts"
    private const val EDAPPS_CACHE_TTL_MS = 30L * 60L * 1000L

    @Volatile
    private var cachedDeveloperApps: List<GitHubApkApp>? = null
    @Volatile
    private var cachedDeveloperAppsTs: Long = 0L

    private fun readPersistedApps(context: Context?): Pair<List<GitHubApkApp>, Long>? {
        context ?: return null
        val prefs = context.getSharedPreferences(EDAPPS_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_EDAPPS_JSON, null) ?: return null
        val ts = prefs.getLong(KEY_EDAPPS_TS, 0L)
        val parsed = runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<GitHubApkApp>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val apkUrl = obj.optString("apkUrl", "")
                if (apkUrl.isBlank()) continue
                list.add(
                    GitHubApkApp(
                        repoName = obj.optString("repoName", ""),
                        displayName = obj.optString("displayName", ""),
                        description = obj.optString("description", ""),
                        versionTag = obj.optString("versionTag", "latest"),
                        apkName = obj.optString("apkName", ""),
                        apkUrl = apkUrl,
                        sizeBytes = obj.optLong("sizeBytes", 0L)
                    )
                )
            }
            list
        }.getOrNull() ?: return null
        return if (parsed.isEmpty()) null else parsed to ts
    }

    private fun persistApps(context: Context?, apps: List<GitHubApkApp>, nowMs: Long) {
        context ?: return
        val arr = JSONArray()
        for (app in apps) {
            arr.put(JSONObject().apply {
                put("repoName", app.repoName)
                put("displayName", app.displayName)
                put("description", app.description)
                put("versionTag", app.versionTag)
                put("apkName", app.apkName)
                put("apkUrl", app.apkUrl)
                put("sizeBytes", app.sizeBytes)
            })
        }
        context.getSharedPreferences(EDAPPS_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EDAPPS_JSON, arr.toString())
            .putLong(KEY_EDAPPS_TS, nowMs)
            .apply()
    }

    suspend fun checkForUpdate(
        currentVersion: String,
        editionName: String = BuildConfig.EDITION_NAME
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

    suspend fun fetchDeveloperApkApps(
        username: String = "edizdar",
        isEnglish: Boolean = false,
        forceRefresh: Boolean = false,
        context: Context? = null
    ): Result<List<GitHubApkApp>> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val persisted = readPersistedApps(context)
        val fallbackCached = cachedDeveloperApps ?: persisted?.first

        if (!forceRefresh) {
            val mem = cachedDeveloperApps
            if (mem != null && (now - cachedDeveloperAppsTs) < EDAPPS_CACHE_TTL_MS) {
                return@withContext Result.success(mem)
            }
            if (persisted != null && (now - persisted.second) < EDAPPS_CACHE_TTL_MS) {
                cachedDeveloperApps = persisted.first
                cachedDeveloperAppsTs = persisted.second
                return@withContext Result.success(persisted.first)
            }
        }
        var listConn: HttpURLConnection? = null
        try {
            val reposUrl = "https://api.github.com/users/$username/repos?per_page=100&sort=updated"
            listConn = (URL(reposUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "SS-IPTV-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = listConn.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                if ((code == 403 || code == 429) && fallbackCached != null) {
                    return@withContext Result.success(fallbackCached)
                }
                val msg = when {
                    code == 403 || code == 429 -> if (isEnglish) {
                        "GitHub rate limit reached. Please try again later."
                    } else {
                        "GitHub istek sınırına ulaşıldı. Lütfen biraz sonra tekrar deneyin."
                    }
                    isEnglish -> "GitHub error (HTTP $code)"
                    else -> "GitHub hatası (HTTP $code)"
                }
                return@withContext Result.failure(IllegalStateException(msg))
            }
            val body = listConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val reposArray = JSONArray(body)
            val candidates = ArrayList<Triple<String, String, String>>(reposArray.length())
            for (i in 0 until reposArray.length()) {
                val obj = reposArray.optJSONObject(i) ?: continue
                if (obj.optBoolean("fork", false) || obj.optBoolean("archived", false)) continue
                val repoName = obj.optString("name", "")
                if (repoName.isBlank()) continue
                val desc = obj.optString("description", "").let { if (it == "null") "" else it }
                val pretty = repoName.replace("-", " ").replace("_", " ")
                candidates.add(Triple(repoName, pretty, desc))
            }

            val found = coroutineScope {
                candidates.map { (repoName, pretty, desc) ->
                    async(Dispatchers.IO) {
                        var relConn: HttpURLConnection? = null
                        try {
                            val relUrl = "https://api.github.com/repos/$username/$repoName/releases/latest"
                            relConn = (URL(relUrl).openConnection() as HttpURLConnection).apply {
                                connectTimeout = 6000
                                readTimeout = 6000
                                requestMethod = "GET"
                                setRequestProperty("Accept", "application/vnd.github+json")
                                setRequestProperty("User-Agent", "SS-IPTV-Android/${BuildConfig.VERSION_NAME}")
                            }
                            if (relConn.responseCode != HttpURLConnection.HTTP_OK) return@async null
                            val relBody = relConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                            val relJson = JSONObject(relBody)
                            val tag = relJson.optString("tag_name", "latest")
                            val assets = relJson.optJSONArray("assets") ?: return@async null

                            var fallback: Triple<String, String, Long>? = null
                            var preferred: Triple<String, String, Long>? = null
                            for (j in 0 until assets.length()) {
                                val asset = assets.optJSONObject(j) ?: continue
                                val name = asset.optString("name", "")
                                val url = asset.optString("browser_download_url", "")
                                val size = asset.optLong("size", 0L)
                                if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                                    if (fallback == null) fallback = Triple(name, url, size)
                                    if (!name.contains("debug", ignoreCase = true)) {
                                        preferred = Triple(name, url, size)
                                    }
                                }
                            }
                            val chosen = preferred ?: fallback ?: return@async null
                            GitHubApkApp(
                                repoName = repoName,
                                displayName = pretty,
                                description = desc,
                                versionTag = tag,
                                apkName = chosen.first,
                                apkUrl = chosen.second,
                                sizeBytes = chosen.third
                            )
                        } catch (_: Throwable) {
                            null
                        } finally {
                            relConn?.disconnect()
                        }
                    }
                }.awaitAll().filterNotNull()
            }
            cachedDeveloperApps = found
            cachedDeveloperAppsTs = now
            persistApps(context, found, now)
            Result.success(found)
        } catch (e: Throwable) {
            if (fallbackCached != null) {
                return@withContext Result.success(fallbackCached)
            }
            val msg = if (isEnglish) {
                "Offline or GitHub unreachable."
            } else {
                "İnternet yok veya GitHub'a erişilemiyor."
            }
            Result.failure(IllegalStateException(msg, e))
        } finally {
            listConn?.disconnect()
        }
    }

    suspend fun downloadAndInstallApk(
        context: Context,
        apkUrl: String,
        fileName: String = "SS-IPTV-update.apk",
        onProgress: ((Int) -> Unit)? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        val safeFile = fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "SS-IPTV-update.apk" }
        val outFile = File(context.cacheDir, safeFile)
        val tmpFile = File(context.cacheDir, "$safeFile.tmp")
        try {
            if (tmpFile.exists()) tmpFile.delete()
            conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "SS-IPTV-Android/${BuildConfig.VERSION_NAME}")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(IllegalStateException("HTTP ${conn.responseCode}"))
            }

            val totalBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                conn.contentLengthLong
            } else {
                conn.contentLength.toLong()
            }
            var downloaded = 0L
            var lastPercent = -1

            conn.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                        downloaded += read
                        if (onProgress != null && totalBytes > 0L) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastPercent) {
                                lastPercent = pct
                                withContext(Dispatchers.Main) {
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (outFile.exists()) outFile.delete()
            if (!tmpFile.renameTo(outFile)) {
                tmpFile.copyTo(outFile, overwrite = true)
                tmpFile.delete()
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                withContext(Dispatchers.Main) {
                    val isTr = AppLanguage.current(context) == AppLanguage.TR
                    Toast.makeText(
                        context,
                        if (isTr) {
                            "Kurulum için 'Bilinmeyen uygulamaları yükle' iznini açın."
                        } else {
                            "Enable 'Install unknown apps' permission to install."
                        },
                        Toast.LENGTH_LONG
                    ).show()
                    runCatching { context.startActivity(settingsIntent) }
                }
                return@withContext Result.success(Unit)
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(installIntent)
            }
            Result.success(Unit)
        } catch (e: Throwable) {
            runCatching { if (tmpFile.exists()) tmpFile.delete() }
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }
}
