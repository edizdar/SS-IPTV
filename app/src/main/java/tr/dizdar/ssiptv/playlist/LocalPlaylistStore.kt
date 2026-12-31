package tr.dizdar.ssiptv.playlist

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

class LocalPlaylistStore(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "ssiptv_playlist_prefs"
        private const val KEY_PLAYLIST_NAME = "playlist_name"
        private const val KEY_CHANNEL_COUNT = "channel_count"
        private const val FILE_NAME = "local_playlist.m3u"
    }

    private val fileLock = Any()

    @Volatile
    private var cachedText: String? = null

    @Volatile
    private var cachedChannels: List<M3uChannel>? = null

    private val playlistFile: File
        get() = File(context.filesDir, FILE_NAME)

    fun saveFromUri(uri: Uri): Int {
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        }.orEmpty()
        return saveText(text, resolveDisplayName(uri))
    }

    fun saveFromFile(file: File): Int {
        if (!file.isFile || !file.canRead()) return 0
        val text = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
        return saveText(text, file.name)
    }

    fun saveFromUrl(urlString: String): Int {
        val trimmed = urlString.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return 0
        }
        var conn: java.net.HttpURLConnection? = null
        return try {
            conn = (java.net.URL(trimmed).openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "VLC/3.0.20 LibVLC/3.0.20")
            }
            if (conn.responseCode !in 200..299) return 0
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val name = trimmed.substringAfterLast('/').substringBefore('?').ifBlank { "remote.m3u" }
            saveText(text, name)
        } catch (_: Throwable) {
            0
        } finally {
            conn?.disconnect()
        }
    }

    private fun saveText(text: String, displayName: String): Int {
        val channels = M3uParser.parse(text)
        if (channels.isEmpty()) return 0

        synchronized(fileLock) {
            playlistFile.writeText(text, Charsets.UTF_8)
            cachedText = text
            cachedChannels = channels
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PLAYLIST_NAME, displayName)
                .putInt(KEY_CHANNEL_COUNT, channels.size)
                .commit()
        }
        return channels.size
    }

    private fun resolveDisplayName(uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val name = cursor.getString(idx)
                            if (!name.isNullOrBlank()) return name
                        }
                    }
                }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "local_playlist.m3u"
    }

    fun hasPlaylist(): Boolean = synchronized(fileLock) {
        playlistFile.isFile && playlistFile.length() > 0L
    }

    fun getPlaylistName(): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PLAYLIST_NAME, "local_playlist.m3u")
            ?: "local_playlist.m3u"

    fun readPlaylistText(): String = synchronized(fileLock) {
        cachedText?.let { return@synchronized it }
        if (!hasPlaylist()) return@synchronized ""
        val text = runCatching { playlistFile.readText(Charsets.UTF_8) }.getOrDefault("")
        cachedText = text
        text
    }

    fun getChannelCount(): Int {
        if (!hasPlaylist()) return 0
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cached = prefs.getInt(KEY_CHANNEL_COUNT, -1)
        if (cached >= 0) return cached
        val computed = getChannels().size
        prefs.edit().putInt(KEY_CHANNEL_COUNT, computed).apply()
        return computed
    }

    fun getChannels(): List<M3uChannel> {
        cachedChannels?.let { return it }
        val parsed = M3uParser.parse(readPlaylistText())
        cachedChannels = parsed
        return parsed
    }

    fun clearPlaylist() {
        synchronized(fileLock) {
            runCatching { playlistFile.delete() }
            cachedText = null
            cachedChannels = null
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_PLAYLIST_NAME)
                .remove(KEY_CHANNEL_COUNT)
                .commit()
        }
    }
}
