package tr.dizdar.ssiptv.livetv

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class LiveTvCountry(
    val code: String,
    val name: String,
    val channelCount: Int
)

data class LiveTvChannel(
    val id: String,
    val name: String,
    val countryCode: String,
    val streamUrls: List<String>,
    val isGeoBlocked: Boolean
)

/**
 * Fetches, parses, and caches worldwide live TV channels from the open Famelack dataset.
 */
object FamelackRepository {

    const val COUNTRIES_URL =
        "https://raw.githubusercontent.com/famelack/famelack-data/main/tv/countries_metadata.json"
    const val COUNTRY_CHANNELS_URL_TEMPLATE =
        "https://raw.githubusercontent.com/famelack/famelack-data/main/tv/countries/%s.json"

    private const val PREFS_NAME = "ssiptv_livetv"
    private const val KEY_LAST_COUNTRY = "last_country_code"
    private const val TIMEOUT_MS = 15_000

    @Volatile
    private var cachedCountries: List<LiveTvCountry>? = null
    private val cachedChannelsByCountry = ConcurrentHashMap<String, List<LiveTvChannel>>()

    fun hasSavedCountryCode(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return !prefs.getString(KEY_LAST_COUNTRY, null).isNullOrBlank()
    }

    fun getLastCountryCode(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_COUNTRY, "TR")?.uppercase(Locale.US) ?: "TR"
    }

    fun saveLastCountryCode(context: Context, code: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LAST_COUNTRY, code.uppercase(Locale.US)).apply()
    }

    suspend fun getCountries(forceRefresh: Boolean = false): List<LiveTvCountry> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                cachedCountries?.let { return@withContext it }
            }
            val body = fetchUrlText(COUNTRIES_URL)
            val parsed = parseCountriesJson(body)
            if (parsed.isNotEmpty()) {
                cachedCountries = parsed
            }
            parsed
        }

    suspend fun getChannels(countryCode: String, forceRefresh: Boolean = false): List<LiveTvChannel> =
        withContext(Dispatchers.IO) {
            val upper = countryCode.trim().uppercase(Locale.US)
            if (!forceRefresh) {
                cachedChannelsByCountry[upper]?.let { return@withContext it }
            }
            val url = String.format(Locale.US, COUNTRY_CHANNELS_URL_TEMPLATE, upper.lowercase(Locale.US))
            val body = fetchUrlText(url)
            val parsed = parseChannelsJson(body, upper)
            cachedChannelsByCountry[upper] = parsed
            parsed
        }

    internal fun parseCountriesJson(json: String): List<LiveTvCountry> {
        val root = JSONObject(json)
        val list = ArrayList<LiveTvCountry>(root.length())
        val keys = root.keys()
        while (keys.hasNext()) {
            val code = keys.next().trim().uppercase(Locale.US)
            if (code.isEmpty()) continue
            val obj = root.optJSONObject(code) ?: root.optJSONObject(code.lowercase(Locale.US)) ?: continue
            val hasChannels = obj.optBoolean("hasChannels", false)
            val count = obj.optInt("channelCount", 0)
            val name = obj.optString("country", code).trim().ifEmpty { code }
            if (hasChannels && count > 0) {
                list.add(LiveTvCountry(code = code, name = name, channelCount = count))
            }
        }
        return list.sortedWith(
            compareBy<LiveTvCountry> { if (it.code == "TR") 0 else 1 }
                .thenBy { it.name.lowercase(Locale.US) }
        )
    }

    internal fun parseChannelsJson(json: String, countryCode: String): List<LiveTvChannel> {
        val array = JSONArray(json)
        val upperCountry = countryCode.trim().uppercase(Locale.US)
        val result = ArrayList<LiveTvChannel>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val name = item.optString("name", "").trim()
            if (name.isEmpty()) continue
            val sources = item.optJSONObject("sources") ?: continue
            val streamsArr = sources.optJSONArray("streams") ?: continue

            val urls = LinkedHashSet<String>()
            for (j in 0 until streamsArr.length()) {
                val u = streamsArr.optString(j, "").trim()
                if (u.startsWith("http://", ignoreCase = true) ||
                    u.startsWith("https://", ignoreCase = true)
                ) {
                    urls.add(u)
                }
            }
            if (urls.isEmpty()) continue

            val id = item.optString("nanoid", "").ifBlank { "${upperCountry}_$i" }
            val geoBlocked = item.optBoolean("isGeoBlocked", false)
            result.add(
                LiveTvChannel(
                    id = id,
                    name = name,
                    countryCode = upperCountry,
                    streamUrls = urls.toList(),
                    isGeoBlocked = geoBlocked
                )
            )
        }
        return result
    }

    private fun fetchUrlText(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            requestMethod = "GET"
            setRequestProperty("User-Agent", "SS-IPTV-Android")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
