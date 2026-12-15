package tr.dizdar.ssiptv.player

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.SurfaceView
import android.view.TextureView
import org.json.JSONObject
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.interfaces.IVLCVout

/**
 * LibVLC 3.6.0 player implementation for legacy/exotic IPTV codecs (AC-3, DTS, MPEG-2, FLV, UDP, RTSP).
 */
class VlcMediaPlayer(
    private val context: Context,
    private val listener: MediaListener
) : MediaPlayerInterface, IVLCVout.Callback {

    override val playerId: String = "vlc"

    private val mainHandler = Handler(Looper.getMainLooper())
    private var libVlc: LibVLC? = null
    private var mediaPlayer: MediaPlayer? = null
    private var surfaceView: SurfaceView? = null
    private var textureView: TextureView? = null

    private var videoWidth = 0
    private var videoHeight = 0
    private var lastUserAgent = ""
    private var wasPlayingBeforeSuspend = false

    @Volatile
    private var audioTracks: List<MediaPlayer.TrackDescription> = emptyList()

    @Volatile
    private var textTracks: List<MediaPlayer.TrackDescription> = emptyList()

    override fun attachViews(surfaceView: SurfaceView?, textureView: TextureView?) {
        val changed = this.surfaceView !== surfaceView || this.textureView !== textureView
        this.surfaceView = surfaceView
        this.textureView = textureView
        if (!changed) return

        val mp = mediaPlayer ?: return
        runCatching {
            val vout = mp.vlcVout
            if (vout.areViewsAttached()) {
                vout.detachViews()
            }
            if (textureView != null) {
                vout.setVideoView(textureView)
            } else if (surfaceView != null) {
                vout.setVideoView(surfaceView)
            }
            vout.attachViews { _, width, height, _, _, _, _ ->
                if (width > 0 && height > 0) {
                    videoWidth = width
                    videoHeight = height
                }
            }
        }
    }

    private fun ensurePlayer(options: JSONObject): MediaPlayer {
        val ua = options.optString("user-agent").ifBlank { options.optString("userAgent") }
        val existingMp = mediaPlayer
        if (libVlc != null && existingMp != null && ua == lastUserAgent) {
            runCatching { existingMp.stop() }
            audioTracks = emptyList()
            textTracks = emptyList()
            return existingMp
        }
        release()
        lastUserAgent = ua
        val args = ArrayList<String>().apply {
            add("--network-caching=2000")
            add("--http-reconnect")
            add("--rtsp-tcp")
            if (ua.isNotBlank()) {
                add("--http-user-agent=$ua")
            }
        }
        val lib = LibVLC(context, args)
        libVlc = lib
        val mp = MediaPlayer(lib)
        mediaPlayer = mp

        val vout = mp.vlcVout
        vout.addCallback(this)
        if (textureView != null) {
            vout.setVideoView(textureView)
        } else if (surfaceView != null) {
            vout.setVideoView(surfaceView)
        }
        vout.attachViews { _, width, height, _, _, _, _ ->
            if (width > 0 && height > 0) {
                videoWidth = width
                videoHeight = height
            }
        }

        mp.setEventListener { event ->
            when (event.type) {
                MediaPlayer.Event.Opening -> listener.onStateChanged(playerId, MediaState.STATE_CONNECTING)
                MediaPlayer.Event.Buffering -> {
                    if (event.buffering < 100f) {
                        listener.onStateChanged(playerId, MediaState.STATE_BUFFERING)
                    } else {
                        listener.onStateChanged(playerId, MediaState.STATE_PLAYING)
                    }
                }
                MediaPlayer.Event.Playing -> {
                    refreshTracks(mp)
                    listener.onStateChanged(playerId, MediaState.STATE_PLAYING)
                }
                MediaPlayer.Event.Paused -> listener.onStateChanged(playerId, MediaState.STATE_PAUSED)
                MediaPlayer.Event.Stopped -> listener.onStateChanged(playerId, MediaState.STATE_STOPPED)
                MediaPlayer.Event.EndReached -> listener.onStateChanged(playerId, MediaState.STATE_FINISHED)
                MediaPlayer.Event.EncounteredError ->
                    listener.onStateChanged(playerId, MediaState.STATE_ERROR, "LibVLC playback error")
            }
        }
        return mp
    }

    private fun refreshTracks(mp: MediaPlayer) {
        val aList = mp.audioTracks?.filter { it.id != -1 } ?: emptyList()
        val tList = mp.spuTracks?.filter { it.id != -1 } ?: emptyList()
        mainHandler.post {
            audioTracks = aList
            textTracks = tList
        }
    }

    override fun play(url: String, options: JSONObject) {
        videoWidth = 0
        videoHeight = 0
        wasPlayingBeforeSuspend = false
        listener.onStateChanged(playerId, MediaState.STATE_CONNECTING)
        val mp = ensurePlayer(options)
        val lib = libVlc ?: return
        val media = Media(lib, Uri.parse(url)).apply {
            setHWDecoderEnabled(true, false)
            addOption(":network-caching=2000")
            addOption(":http-reconnect")
            val referer = options.optString("referer").ifBlank { options.optString("referrer") }
            if (referer.isNotBlank()) {
                addOption(":http-referrer=$referer")
            }
        }
        mp.media = media
        media.release()
        mp.play()
    }

    override fun stop() {
        wasPlayingBeforeSuspend = false
        audioTracks = emptyList()
        textTracks = emptyList()
        val mp = mediaPlayer
        if (mp != null) {
            runCatching { mp.stop() }
        } else {
            listener.onStateChanged(playerId, MediaState.STATE_STOPPED)
        }
    }

    override fun pause() {
        wasPlayingBeforeSuspend = false
        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                listener.onStateChanged(playerId, MediaState.STATE_PAUSED)
            }
        }
    }

    override fun resume() {
        val mp = mediaPlayer ?: return
        runCatching { mp.play() }
    }

    override fun suspend(paused: Boolean) {
        val mp = mediaPlayer ?: return
        if (paused) {
            wasPlayingBeforeSuspend = runCatching { mp.isPlaying }.getOrDefault(false)
            if (wasPlayingBeforeSuspend) {
                runCatching {
                    mp.pause()
                    listener.onStateChanged(playerId, MediaState.STATE_PAUSED)
                }
            }
        } else if (wasPlayingBeforeSuspend) {
            wasPlayingBeforeSuspend = false
            resume()
        }
    }

    override fun getLength(): Long = (mediaPlayer?.length ?: 0L).coerceAtLeast(0L)

    override fun getPosition(): Double =
        (mediaPlayer?.position ?: 0f).toDouble().coerceIn(0.0, 1.0)

    override fun setPosition(position: Double): Double {
        val clamped = position.coerceIn(0.0, 1.0)
        mediaPlayer?.position = clamped.toFloat()
        return clamped
    }

    override fun getVideoWidth(): Int = videoWidth

    override fun getVideoHeight(): Int = videoHeight

    override fun getStreamInfo(): String =
        JSONObject().apply {
            put("engine", "libvlc")
            put("width", videoWidth)
            put("height", videoHeight)
        }.toString()

    override fun getAudioTracks(): List<String> = audioTracks.map { it.name ?: "Audio" }

    override fun setAudioTrackIndex(index: Int) {
        val track = audioTracks.getOrNull(index) ?: return
        mediaPlayer?.setAudioTrack(track.id)
    }

    override fun getTextTracks(): List<String> = textTracks.map { it.name ?: "Subtitle" }

    override fun setTextTrackIndex(index: Int) {
        if (index < 0) {
            mediaPlayer?.setSpuTrack(-1)
            return
        }
        val track = textTracks.getOrNull(index) ?: return
        mediaPlayer?.setSpuTrack(track.id)
    }

    override fun setTextTrackSource(source: String) {
        mediaPlayer?.addSlave(IMedia.Slave.Type.Subtitle, Uri.parse(source), true)
    }

    override fun onSurfaceSizeChanged(width: Int, height: Int) {
        if (width > 0 && height > 0) {
            runCatching { mediaPlayer?.vlcVout?.setWindowSize(width, height) }
        }
    }

    override fun onSurfacesCreated(vlcVout: IVLCVout?) = Unit

    override fun onSurfacesDestroyed(vlcVout: IVLCVout?) = Unit

    override fun release() {
        wasPlayingBeforeSuspend = false
        runCatching {
            mediaPlayer?.let { mp ->
                mp.setEventListener(null)
                mp.vlcVout.removeCallback(this)
                mp.vlcVout.detachViews()
                mp.release()
            }
        }
        mediaPlayer = null
        runCatching { libVlc?.release() }
        libVlc = null
        audioTracks = emptyList()
        textTracks = emptyList()
    }
}
