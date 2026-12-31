package tr.dizdar.ssiptv.adblock

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Blocks startup pre-roll video ads, VAST/AdFox/IMA requests, and telemetry
 * injected by the official remote SS IPTV bundle (`app.ss-iptv.com/tv.js`).
 */
object AdBlocker {

    private const val TV_JS_USER_AGENT =
        "Mozilla/5.0 (Linux; Android) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
    private const val TIMEOUT_MS = 15_000

    private val BLOCKED_HOST_SUFFIXES = listOf(
        "imasdk.googleapis.com",
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "google-analytics.com",
        "googletagmanager.com",
        "adservice.google.com",
        "adfox.ru",
        "an.yandex.ru",
        "mc.yandex.ru",
        "bs.yandex.ru",
        "awaps.yandex.ru",
        "adriver.ru",
        "ad.mail.ru",
        "target.my.com",
        "top-fwz1.mail.ru",
        "betweendigital.com",
        "buzzoola.com",
        "viqeo.tv",
        "nativeroll.tv",
        "pladform.ru",
        "yandexadexchange.net"
    )

    private val BLOCKED_HOST_PATHS = listOf(
        "yastatic.net/pcode/adfox",
        "vk.com/rtrg",
        "api.ss-iptv.com/log/"
    )

    private val ALLOWED_EXACT_HOSTS = setOf(
        "app.ss-iptv.com",
        "epg.ss-iptv.com",
        "img.ss-iptv.com",
        "cloud-api.yandex.net",
        "drive.google.com",
        "api.onedrive.com",
        "pastebin.com",
        "raw.githubusercontent.com",
        "127.0.0.1",
        "localhost"
    )

    private val SERVICE_CALL_REGEX = Regex(
        """serviceCall:function\(([A-Za-z0-9_$]+),([A-Za-z0-9_$]+),([A-Za-z0-9_$]+),([A-Za-z0-9_$]+),([A-Za-z0-9_$]+)\)\{"""
    )
    private val GET_AD_CONTENT_REGEX = Regex(
        """getAdContent:function\(([A-Za-z0-9_$]+),([A-Za-z0-9_$]+)(?:,[A-Za-z0-9_$]+)*\)\{"""
    )
    private val GET_LOAD_AD_HANDLER_REGEX = Regex(
        """getLoadAdContentHandler:function\(([A-Za-z0-9_$]+)\)\{if\("""
    )
    private val SHORTCUT_INFO_REGEX = Regex(
        """lblInfo\.set_text\(this\.getShortCutInfo\(.*?\)\);"""
    )
    private val HOME_TILES_REGEX = Regex(
        """if\("home"==([A-Za-z0-9_$]+)\.data\.type\)\{((?:[^{}]|\{\})*?for\([A-Za-z0-9_$]+=([A-Za-z0-9_$]+)\.length<)"""
    )
    private val SET_APP_TITLE_REGEX = Regex(
        """setApplicationTitle:function\(([A-Za-z0-9_$]+),([A-Za-z0-9_$]+)\)\{"""
    )
    private val GET_SHOW_PRELOADER_REGEX = Regex(
        """getShowPreloader:function\(([A-Za-z0-9_$]+)\)\{"""
    )
    private val ALWAYS_SHOW_MY_PLAYLIST_REGEX = Regex(
        """([A-Za-z0-9_$]+)\.type==([A-Za-z0-9_$]+)&&0<this\.getContentCount\(\1\.type\)"""
    )
    private val KEEP_EMPTY_MY_PLAYLIST_CONTENT_REGEX = Regex(
        """0<([A-Za-z0-9_$]+)\.length&&\(0<=([A-Za-z0-9_$]+)\?this\._content\[\2\]=\{id:([A-Za-z0-9_$]+)\.id,list:\1,type:([A-Za-z0-9_$]+)\}:this\._content\.push\(\{id:\3\.id,list:\1,type:\4\}\)\)"""
    )

    fun isTvScriptUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.substringBefore('?').substringBefore('#').lowercase(Locale.US)
        return lower == "https://app.ss-iptv.com/tv.js" || lower == "http://app.ss-iptv.com/tv.js"
    }

    fun isBlockedAdUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        val parsed = runCatching { URL(trimmed) }.getOrNull() ?: return false
        val protocol = parsed.protocol.lowercase(Locale.US)
        if (protocol != "http" && protocol != "https") return false

        val host = parsed.host.lowercase(Locale.US)
        if (host.isEmpty()) return false

        val path = (parsed.path ?: "").lowercase(Locale.US)
        val hostAndPath = host + path

        // Explicit allowlist for core SS IPTV & playlist hosts (except /log/ telemetry).
        if (host == "api.ss-iptv.com") {
            return path.startsWith("/log/")
        }
        if (host in ALLOWED_EXACT_HOSTS) {
            return false
        }

        for (blockedPath in BLOCKED_HOST_PATHS) {
            if (hostAndPath.startsWith(blockedPath)) {
                return true
            }
        }
        for (suffix in BLOCKED_HOST_SUFFIXES) {
            if (host == suffix || host.endsWith(".$suffix")) {
                return true
            }
        }
        return false
    }

    /**
     * Patches SS IPTV's remote `tv.js` bundle so `action: "getAd"`, `getAdContent`,
     * and `getLoadAdContentHandler` short-circuit cleanly without loading or playing ads.
     */
    fun patchTvJs(js: String): String {
        var patched = js

        patched = SERVICE_CALL_REGEX.replace(patched) { match ->
            val argA = match.groupValues[1]
            val argCb = match.groupValues[5]
            match.value + """if($argA&&"getAd"==$argA.action){setTimeout(function(){$argCb({success:!1,list:[]})},0);return;}"""
        }

        patched = GET_AD_CONTENT_REGEX.replace(patched) { match ->
            val dispatcher = match.groupValues[1]
            val event = match.groupValues[2]
            match.value + """null!=$dispatcher&&null!=$event&&$dispatcher.dispatchEvent($event);return;"""
        }

        patched = GET_LOAD_AD_HANDLER_REGEX.replace(patched) { match ->
            val arg = match.groupValues[1]
            """getLoadAdContentHandler:function($arg){if(!1&&"""
        }

        // Remove the bottom shortcut code text (e.g. UVBTJIxRUFs) on the Main Screen only.
        patched = SHORTCUT_INFO_REGEX.replace(patched) {
            """lblInfo.set_text("");"""
        }

        // Remove the default "Open TV" / "TV'yi Aç" public tile from the Home Screen
        // and notify the overlay layer immediately when Home tiles are prepared.
        patched = HOME_TILES_REGEX.replace(patched) { match ->
            val eventVar = match.groupValues[1]
            val bodyPrefix = match.groupValues[2]
            val listVar = match.groupValues[3]
            """if("home"==$eventVar.data.type){window.__dizdarHooked=!0;window.__dizdarHomeReady=!0;window.__dizdarOnScreen&&window.__dizdarOnScreen("home");$listVar=$listVar.filter(function(x){var s=x&&x.get_source?String(x.get_source()).toLowerCase():"";var tl=x&&x.get_title?String(x.get_title()).toLowerCase():"";return s.indexOf("public")<0&&s!=="content://6"&&s.indexOf("content://6:")<0&&tl!=="open tv"&&tl!=="tv'yi aç";});$bodyPrefix"""
        }

        // Hook screen title and preloader transitions for zero-delay overlay synchronization.
        patched = SET_APP_TITLE_REGEX.replace(patched) { match ->
            val arg1 = match.groupValues[1]
            val arg2 = match.groupValues[2]
            match.value + """window.__dizdarHooked=!0;window.__dizdarOnTitle&&window.__dizdarOnTitle($arg1,$arg2);"""
        }
        patched = GET_SHOW_PRELOADER_REGEX.replace(patched) { match ->
            val arg1 = match.groupValues[1]
            match.value + """window.__dizdarHooked=!0;window.__dizdarOnPreloader&&window.__dizdarOnPreloader(!!$arg1);"""
        }

        // Keep the official "My Playlist" / "Oynatma Listem" (type 1) tile visible on Home
        // even on new devices where no channels have been synced from ss-iptv.com yet.
        patched = KEEP_EMPTY_MY_PLAYLIST_CONTENT_REGEX.replace(patched) { match ->
            val listVar = match.groupValues[1]
            val idxVar = match.groupValues[2]
            val itemVar = match.groupValues[3]
            val typeVar = match.groupValues[4]
            """(1==$typeVar||0<$listVar.length)&&(0<=$idxVar?this._content[$idxVar]={id:$itemVar.id,list:$listVar,type:$typeVar}:this._content.push({id:$itemVar.id,list:$listVar,type:$typeVar}))"""
        }
        patched = ALWAYS_SHOW_MY_PLAYLIST_REGEX.replace(patched) { match ->
            val itemVar = match.groupValues[1]
            val typeVar = match.groupValues[2]
            """$itemVar.type==$typeVar&&(1==$typeVar||0<this.getContentCount($itemVar.type))"""
        }

        return patched
    }

    fun fetchAndPatchTvJs(url: String): WebResourceResponse? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", TV_JS_USER_AGENT)
            }
            if (conn.responseCode !in 200..299) return null
            val rawJs = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val patchedBytes = patchTvJs(rawJs).toByteArray(Charsets.UTF_8)
            val headers = mapOf(
                "Access-Control-Allow-Origin" to "*",
                "Cache-Control" to "no-store"
            )
            WebResourceResponse(
                "application/javascript",
                "UTF-8",
                200,
                "OK",
                headers,
                ByteArrayInputStream(patchedBytes)
            )
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun emptyBlockedResponse(): WebResourceResponse {
        val headers = mapOf("Access-Control-Allow-Origin" to "*")
        return WebResourceResponse(
            "text/plain",
            "UTF-8",
            204,
            "No Content",
            headers,
            ByteArrayInputStream(ByteArray(0))
        )
    }

    fun shouldBlockUri(uri: Uri?): Boolean =
        uri != null && isBlockedAdUrl(uri.toString())
}
