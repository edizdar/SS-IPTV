package tr.dizdar.ssiptv.bridge.web

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import tr.dizdar.ssiptv.bridge.ApplicationBridge

/**
 * JavaScript interface exposed to SS IPTV's web UI as `_ssiptv_androidTV`.
 * Preserves every method name and signature from the original Android TV APK.
 */
class WebInterface(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val bridge: ApplicationBridge
        get() = ApplicationBridge.getInstance()

    @JavascriptInterface
    fun back() {
        bridge.back()
    }

    @JavascriptInterface
    fun exit() {
        bridge.exit()
    }

    @JavascriptInterface
    fun restart() {
        bridge.restart()
    }

    @JavascriptInterface
    fun getReady() {
        bridge.onReady()
    }

    @JavascriptInterface
    fun getClearCache() {
        bridge.clearCache()
    }

    @JavascriptInterface
    fun getModel(): String = Build.MODEL ?: ""

    @JavascriptInterface
    fun getScreenWidth(): Int = bridge.getScreenSize(context).x

    @JavascriptInterface
    fun getScreenHeight(): Int = bridge.getScreenSize(context).y

    @JavascriptInterface
    fun getNetworkInfo(): String = bridge.getNetworkInfo()

    @JavascriptInterface
    fun getSystemInfo(): String = bridge.getSystemInfo()

    @JavascriptInterface
    fun getLoadStringFromFile(path: String?): String =
        if (path.isNullOrEmpty()) "" else bridge.getLoadStringFromFile(path)

    @JavascriptInterface
    fun getChannelsList(): String = "[]"

    @JavascriptInterface
    fun showToast(message: String?) {
        if (message.isNullOrBlank()) return
        mainHandler.post {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    @JavascriptInterface
    fun play(url: String?, optionsJson: String?) {
        if (url.isNullOrBlank()) return
        val options = runCatching {
            if (optionsJson.isNullOrBlank()) JSONObject() else JSONObject(optionsJson)
        }.getOrDefault(JSONObject())
        bridge.mediaController?.play(url, options)
    }

    @JavascriptInterface
    fun stop() {
        bridge.mediaController?.stop()
    }

    @JavascriptInterface
    fun pause() {
        bridge.mediaController?.pause()
    }

    @JavascriptInterface
    fun resume() {
        bridge.mediaController?.resume()
    }

    @JavascriptInterface
    fun getLength(): Long = bridge.mediaController?.getLength() ?: 0L

    @JavascriptInterface
    fun getPosition(): Double = bridge.mediaController?.getPosition() ?: 0.0

    @JavascriptInterface
    fun setPosition(position: Double): Double =
        bridge.mediaController?.setPosition(position) ?: 0.0

    @JavascriptInterface
    fun getVideoWidth(): Int = bridge.mediaController?.getVideoWidth() ?: 0

    @JavascriptInterface
    fun getVideoHeight(): Int = bridge.mediaController?.getVideoHeight() ?: 0

    @JavascriptInterface
    fun getStreamInfo(): String = bridge.mediaController?.getStreamInfo() ?: ""

    @JavascriptInterface
    fun getAudioTracks(): String {
        val tracks = bridge.mediaController?.getAudioTracks() ?: emptyList()
        return JSONArray(tracks).toString()
    }

    @JavascriptInterface
    fun setAudioTrackIndex(index: Int) {
        bridge.mediaController?.setAudioTrack(index)
    }

    @JavascriptInterface
    fun getTextTracks(): String {
        val tracks = bridge.mediaController?.getTextTracks() ?: emptyList()
        return JSONArray(tracks).toString()
    }

    @JavascriptInterface
    fun setTextTrackIndex(index: Int) {
        bridge.mediaController?.setTextTrack(index)
    }

    @JavascriptInterface
    fun setTextTrackSource(source: String?) {
        if (!source.isNullOrBlank()) {
            bridge.mediaController?.setTextTrackSource(source)
        }
    }

    @JavascriptInterface
    fun setSurfaceSize(x: Int, y: Int, width: Int, height: Int) {
        bridge.mediaController?.setSurfaceSize(x, y, width, height)
    }

    @JavascriptInterface
    fun setSubtitlesVisibility(visible: Boolean) {
        bridge.mediaController?.setSubtitlesVisibility(visible)
    }

    @JavascriptInterface
    fun openLiveTv() {
        bridge.openLiveTv()
    }

    @JavascriptInterface
    fun openLocalPlaylist() {
        bridge.openLocalPlaylist()
    }

    @JavascriptInterface
    fun openAppMenu() {
        bridge.openAppMenu()
    }

    @JavascriptInterface
    fun openUpdateDialog() {
        bridge.openUpdateDialog()
    }

    @JavascriptInterface
    fun openEdApps() {
        bridge.openEdApps()
    }

    @JavascriptInterface
    fun getAppVersionInfo(): String = bridge.getAppVersionInfo()
}
