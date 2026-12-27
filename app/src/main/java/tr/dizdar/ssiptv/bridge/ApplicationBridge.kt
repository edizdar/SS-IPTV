package tr.dizdar.ssiptv.bridge

import android.app.Activity
import android.content.Context
import android.graphics.Point
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.SurfaceView
import android.view.TextureView
import android.view.WindowManager
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.media3.ui.SubtitleView
import org.json.JSONObject
import tr.dizdar.ssiptv.player.MediaController
import tr.dizdar.ssiptv.player.MediaListener
import java.lang.ref.WeakReference

/**
 * Coordinates the WebView JS bridge, device info, and MediaController lifecycle.
 */
class ApplicationBridge private constructor() {

    companion object {
        @Volatile
        private var instance: ApplicationBridge? = null

        fun getInstance(): ApplicationBridge =
            instance ?: synchronized(this) {
                instance ?: ApplicationBridge().also { instance = it }
            }

        fun escapeJsString(input: String): String {
            val sb = StringBuilder(input.length + 16)
            for (ch in input) {
                when (ch) {
                    '\\' -> sb.append("\\\\")
                    '\'' -> sb.append("\\'")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\b' -> sb.append("\\b")
                    '\u000C' -> sb.append("\\f")
                    '\t' -> sb.append("\\t")
                    '\u2028' -> sb.append("\\u2028")
                    '\u2029' -> sb.append("\\u2029")
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        fun buildEventJson(type: String, data: JSONObject): String =
            JSONObject().apply {
                put("type", type)
                put("data", data)
            }.toString()
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingMessages = ArrayList<String>()

    private var activityRef: WeakReference<Activity>? = null
    private var webViewRef: WeakReference<WebView>? = null
    private var deviceInfo: DeviceInfoProvider? = null
    private var onOpenLiveTv: (() -> Unit)? = null
    private var onOpenLocalPlaylist: (() -> Unit)? = null
    private var onOpenAppMenu: (() -> Unit)? = null
    private var onOpenUpdateDialog: (() -> Unit)? = null
    private var onOpenEdApps: (() -> Unit)? = null
    private var appVersionInfoProvider: (() -> String)? = null
    private var onLocalMediaState: ((String, Int, String) -> Unit)? = null
    var mediaController: MediaController? = null
        private set

    @Volatile
    private var ready = false

    fun init(
        activity: Activity,
        webView: WebView,
        surfaceView: SurfaceView,
        textureView: TextureView,
        subtitleView: SubtitleView,
        videoHolder: FrameLayout,
        onOpenLiveTv: (() -> Unit)? = null,
        onOpenLocalPlaylist: (() -> Unit)? = null,
        onOpenAppMenu: (() -> Unit)? = null,
        onOpenUpdateDialog: (() -> Unit)? = null,
        onOpenEdApps: (() -> Unit)? = null,
        appVersionInfoProvider: (() -> String)? = null,
        onLocalMediaState: ((String, Int, String) -> Unit)? = null
    ) {
        activityRef = WeakReference(activity)
        webViewRef = WeakReference(webView)
        this.onOpenLiveTv = onOpenLiveTv
        this.onOpenLocalPlaylist = onOpenLocalPlaylist
        this.onOpenAppMenu = onOpenAppMenu
        this.onOpenUpdateDialog = onOpenUpdateDialog
        this.onOpenEdApps = onOpenEdApps
        this.appVersionInfoProvider = appVersionInfoProvider
        this.onLocalMediaState = onLocalMediaState
        ready = false
        deviceInfo = DeviceInfoProvider(activity.applicationContext)

        mediaController?.release()
        mediaController = MediaController(
            activity = activity,
            surfaceView = surfaceView,
            textureView = textureView,
            subtitleView = subtitleView,
            videoHolder = videoHolder,
            listener = object : MediaListener {
                override fun onStateChanged(playerId: String, state: Int, details: String) {
                    mainHandler.post {
                        this@ApplicationBridge.onLocalMediaState?.invoke(playerId, state, details)
                    }
                    val data = JSONObject().apply {
                        put("type", "state")
                        put("player", playerId)
                        put("state", state)
                        put("details", details)
                    }
                    sendEvent("media", data)
                }
            }
        )
    }

    fun onReady() {
        ready = true
        syncMessages()
    }

    private fun syncMessages() {
        val copy: List<String>
        synchronized(pendingMessages) {
            if (pendingMessages.isEmpty()) return
            copy = ArrayList(pendingMessages)
            pendingMessages.clear()
        }
        for (msg in copy) {
            val data = JSONObject().apply {
                put("type", "message")
                put("message", msg)
            }
            sendEvent("system", data)
        }
    }

    fun onServiceMessage(message: String) {
        if (!ready) {
            synchronized(pendingMessages) {
                pendingMessages.add(message)
            }
            return
        }
        val data = JSONObject().apply {
            put("type", "message")
            put("message", message)
        }
        sendEvent("system", data)
    }

    fun sendBackKey(): Boolean {
        if (!ready) return false
        val data = JSONObject().apply {
            put("type", "keyUp")
            put("key", "back")
        }
        return sendEvent("system", data)
    }

    fun sendEvent(type: String, data: JSONObject): Boolean {
        val payload = buildEventJson(type, data)
        val escaped = escapeJsString(payload)
        val script =
            "if (typeof _ssiptv_androidTV_handler === 'function') { _ssiptv_androidTV_handler('$escaped'); }"

        if (webViewRef?.get() == null) return false
        mainHandler.post {
            val webView = webViewRef?.get() ?: return@post
            runCatching { webView.evaluateJavascript(script, null) }
        }
        return true
    }

    fun getScreenSize(context: Context): Point {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (wm != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bounds = wm.currentWindowMetrics.bounds
                return Point(bounds.width(), bounds.height())
            } else {
                val p = Point()
                @Suppress("DEPRECATION")
                wm.defaultDisplay.getRealSize(p)
                return p
            }
        }
        val dm = context.resources.displayMetrics
        return Point(dm.widthPixels, dm.heightPixels)
    }

    fun getNetworkInfo(): String = deviceInfo?.getNetworkInfo() ?: ""

    fun getSystemInfo(): String = deviceInfo?.getSystemInfo() ?: ""

    fun getLoadStringFromFile(path: String): String =
        deviceInfo?.getLoadStringFromFile(path) ?: ""

    fun clearCache() {
        mainHandler.post {
            webViewRef?.get()?.clearCache(true)
        }
    }

    fun back() {
        mainHandler.post {
            activityRef?.get()?.moveTaskToBack(true)
        }
    }

    fun exit() {
        mainHandler.post {
            mediaController?.stop()
            activityRef?.get()?.finish()
        }
    }

    fun restart() {
        mainHandler.post {
            ready = false
            mediaController?.stop()
            webViewRef?.get()?.loadUrl("file:///android_asset/index.html")
        }
    }

    fun suspend(paused: Boolean) {
        mediaController?.suspend(paused)
    }

    fun openLiveTv() {
        mainHandler.post { onOpenLiveTv?.invoke() }
    }

    fun openLocalPlaylist() {
        mainHandler.post { onOpenLocalPlaylist?.invoke() }
    }

    fun openAppMenu() {
        mainHandler.post { onOpenAppMenu?.invoke() }
    }

    fun openUpdateDialog() {
        mainHandler.post { onOpenUpdateDialog?.invoke() }
    }

    fun openEdApps() {
        mainHandler.post { onOpenEdApps?.invoke() }
    }

    fun getAppVersionInfo(): String = appVersionInfoProvider?.invoke() ?: "{}"

    fun destroy() {
        mainHandler.removeCallbacksAndMessages(null)
        mediaController?.release()
        mediaController = null
        onOpenLiveTv = null
        onOpenLocalPlaylist = null
        onOpenAppMenu = null
        onOpenUpdateDialog = null
        onOpenEdApps = null
        appVersionInfoProvider = null
        onLocalMediaState = null
        webViewRef = null
        activityRef = null
        ready = false
    }
}
