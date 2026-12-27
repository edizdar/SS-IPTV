package tr.dizdar.ssiptv.player

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.media3.ui.SubtitleView
import org.json.JSONObject
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

enum class EngineMode(val prefValue: String) {
    AUTO_HYBRID("auto"),
    EXO_ONLY("exo"),
    VLC_ONLY("vlc");

    companion object {
        fun fromPref(value: String?): EngineMode =
            entries.firstOrNull { it.prefValue == value } ?: AUTO_HYBRID
    }
}

/**
 * Orchestrates playback across Hybrid (Media3 ExoPlayer + LibVLC) and Lite (Media3 ExoPlayer only)
 * editions, ensuring all player calls run safely on the Android main thread.
 */
class MediaController(
    private val activity: Activity,
    private val surfaceView: SurfaceView,
    private val textureView: TextureView,
    private val subtitleView: SubtitleView,
    private val videoHolder: FrameLayout,
    private val listener: MediaListener
) {
    companion object {
        private const val PREFS_NAME = "ssiptv_player_prefs"
        private const val KEY_ENGINE_MODE = "engine_mode"

        fun getSavedEngineMode(context: Context): EngineMode {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return EngineMode.fromPref(prefs.getString(KEY_ENGINE_MODE, EngineMode.AUTO_HYBRID.prefValue))
        }

        fun saveEngineMode(context: Context, mode: EngineMode) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ENGINE_MODE, mode.prefValue)
                .apply()
        }

        fun resolveUseVlc(hasVlc: Boolean, mode: EngineMode, requestedPlayer: String): Boolean {
            if (!hasVlc) return false
            val normalized = requestedPlayer.lowercase()
            return when (mode) {
                EngineMode.VLC_ONLY -> true
                EngineMode.EXO_ONLY -> false
                EngineMode.AUTO_HYBRID -> normalized == "vlc" || normalized == "native"
            }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activePlayer: MediaPlayerInterface? = null
    private var currentUrl: String = ""
    private var currentOptions: JSONObject = JSONObject()
    private var fallbackAttempted: Boolean = false
    private var useTexture: Boolean = false
    @Volatile
    private var playbackGeneration: Long = 0L

    private val internalListener = object : MediaListener {
        override fun onStateChanged(playerId: String, state: Int, details: String) {
            if (PlayerFactory.hasVlc &&
                state == MediaState.STATE_ERROR &&
                playerId == "exo" &&
                !fallbackAttempted &&
                getSavedEngineMode(activity) == EngineMode.AUTO_HYBRID &&
                currentUrl.isNotBlank()
            ) {
                fallbackAttempted = true
                val gen = playbackGeneration
                mainHandler.post {
                    startVlcFallback(gen)
                }
                return
            }

            mainHandler.post {
                val keepOn = state == MediaState.STATE_PLAYING ||
                    state == MediaState.STATE_BUFFERING ||
                    state == MediaState.STATE_CONNECTING
                setKeepScreenOn(keepOn)
            }
            listener.onStateChanged(playerId, state, details)
        }
    }

    private fun <T> runOnMainSync(timeoutMs: Long = 1500L, fallback: T, block: () -> T): T {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return runCatching(block).getOrDefault(fallback)
        }
        val result = AtomicReference(fallback)
        val latch = CountDownLatch(1)
        val posted = mainHandler.post {
            try {
                result.set(runCatching(block).getOrDefault(fallback))
            } finally {
                latch.countDown()
            }
        }
        if (!posted) return fallback
        runCatching { latch.await(timeoutMs, TimeUnit.MILLISECONDS) }
        return result.get()
    }

    private fun startVlcFallback(expectedGeneration: Long) {
        if (expectedGeneration != playbackGeneration || currentUrl.isBlank()) return
        val vlc = PlayerFactory.createVlcPlayer(activity.applicationContext, internalListener) ?: return
        activePlayer?.release()
        activePlayer = vlc
        attachActiveViews(vlc)
        runCatching {
            vlc.play(currentUrl, currentOptions)
        }.onFailure { err ->
            internalListener.onStateChanged(vlc.playerId, MediaState.STATE_ERROR, err.message ?: "Playback error")
        }
    }

    private fun attachActiveViews(player: MediaPlayerInterface) {
        if (useTexture) {
            surfaceView.visibility = View.GONE
            textureView.visibility = View.VISIBLE
            player.attachViews(null, textureView)
        } else {
            textureView.visibility = View.GONE
            surfaceView.visibility = View.VISIBLE
            player.attachViews(surfaceView, null)
        }
    }

    private fun setKeepScreenOn(keepOn: Boolean) {
        val window = activity.window ?: return
        if (keepOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    fun play(url: String, options: JSONObject) {
        mainHandler.post {
            playbackGeneration++
            currentUrl = url
            currentOptions = options
            fallbackAttempted = false

            val ps = options.optJSONObject("playerSettings")
            useTexture = ps?.optString("target") == "texture"

            val mode = getSavedEngineMode(activity)
            val requested = options.optString("player")
            val useVlc = resolveUseVlc(PlayerFactory.hasVlc, mode, requested)

            val current = activePlayer
            val canReuse = current != null && ((useVlc && current.playerId == "vlc") || (!useVlc && current.playerId == "exo"))
            val player: MediaPlayerInterface = if (canReuse) {
                current!!
            } else {
                current?.release()
                if (useVlc) {
                    PlayerFactory.createVlcPlayer(activity.applicationContext, internalListener)
                        ?: ExoMediaPlayer(activity.applicationContext, subtitleView, internalListener)
                } else {
                    ExoMediaPlayer(activity.applicationContext, subtitleView, internalListener)
                }
            }
            activePlayer = player
            attachActiveViews(player)
            runCatching {
                player.play(url, options)
            }.onFailure { err ->
                internalListener.onStateChanged(player.playerId, MediaState.STATE_ERROR, err.message ?: "Playback error")
            }
        }
    }

    fun stop() {
        mainHandler.post {
            playbackGeneration++
            currentUrl = ""
            activePlayer?.stop()
            setKeepScreenOn(false)
        }
    }

    fun pause() {
        mainHandler.post {
            activePlayer?.pause()
            setKeepScreenOn(false)
        }
    }

    fun resume() {
        mainHandler.post {
            activePlayer?.resume()
        }
    }

    fun suspend(paused: Boolean) {
        mainHandler.post {
            activePlayer?.suspend(paused)
            if (paused) setKeepScreenOn(false)
        }
    }

    fun getLength(): Long = runOnMainSync(fallback = 0L) { activePlayer?.getLength() ?: 0L }

    fun getPosition(): Double = runOnMainSync(fallback = 0.0) { activePlayer?.getPosition() ?: 0.0 }

    fun setPosition(position: Double): Double =
        runOnMainSync(fallback = 0.0) { activePlayer?.setPosition(position) ?: 0.0 }

    fun getVideoWidth(): Int = runOnMainSync(fallback = 0) { activePlayer?.getVideoWidth() ?: 0 }

    fun getVideoHeight(): Int = runOnMainSync(fallback = 0) { activePlayer?.getVideoHeight() ?: 0 }

    fun getStreamInfo(): String = runOnMainSync(fallback = "") { activePlayer?.getStreamInfo() ?: "" }

    fun getAudioTracks(): List<String> =
        runOnMainSync(fallback = emptyList()) { activePlayer?.getAudioTracks() ?: emptyList() }

    fun setAudioTrack(index: Int) {
        mainHandler.post { activePlayer?.setAudioTrackIndex(index) }
    }

    fun getTextTracks(): List<String> =
        runOnMainSync(fallback = emptyList()) { activePlayer?.getTextTracks() ?: emptyList() }

    fun setTextTrack(index: Int) {
        mainHandler.post { activePlayer?.setTextTrackIndex(index) }
    }

    fun setTextTrackSource(source: String) {
        mainHandler.post { activePlayer?.setTextTrackSource(source) }
    }

    fun setSurfaceSize(x: Int, y: Int, width: Int, height: Int) {
        mainHandler.post {
            val lp = videoHolder.layoutParams as? FrameLayout.LayoutParams ?: return@post
            if (width <= 0 || height <= 0) {
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT
                lp.height = ViewGroup.LayoutParams.MATCH_PARENT
                lp.leftMargin = 0
                lp.topMargin = 0
            } else {
                lp.width = width
                lp.height = height
                lp.leftMargin = x
                lp.topMargin = y
            }
            videoHolder.layoutParams = lp
            val effectiveW = if (width > 0) width else videoHolder.width.takeIf { it > 0 } ?: activity.resources.displayMetrics.widthPixels
            val effectiveH = if (height > 0) height else videoHolder.height.takeIf { it > 0 } ?: activity.resources.displayMetrics.heightPixels
            activePlayer?.onSurfaceSizeChanged(effectiveW, effectiveH)
        }
    }

    fun setSubtitlesVisibility(visible: Boolean) {
        mainHandler.post {
            subtitleView.visibility = if (visible) View.VISIBLE else View.GONE
        }
    }

    fun release() {
        val cleanup = Runnable {
            activePlayer?.release()
            activePlayer = null
            setKeepScreenOn(false)
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            cleanup.run()
        } else {
            mainHandler.post(cleanup)
        }
    }
}
