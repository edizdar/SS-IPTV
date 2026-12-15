package tr.dizdar.ssiptv.player

import android.content.Context
import android.net.Uri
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

    private var libVlc: LibVLC? = null
    private var mediaPlayer: MediaPlayer? = null
    private var surfaceView: SurfaceView? = null
    private var textureView: TextureView? = null

    private var videoWidth = 0
    private var videoHeight = 0
    private var wasPlayingBeforeSuspend = false
    private val audioTracks = ArrayList<MediaPlayer.TrackDescription>()
    private val textTracks = ArrayList<MediaPlayer.TrackDescription>()

    override fun attachViews(surfaceView: SurfaceView?, textureView: TextureView?) {
        this.surfaceView = surfaceView
        this.textureView = textureView
    }

    private fun ensurePlayer(options: JSONObject): MediaPlayer {
        release()
        val args = ArrayList<String>().apply {
            add("--network-caching=1500")
            add("--no-drop-late-frames")
            add("--no-skip-frames")
            add("--rtsp-tcp")
            val ua = options.optString("user-agent").ifBlank { options.optString("userAgent") }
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
        audioTracks.clear()
        mp.audioTracks?.forEach { if (it.id != -1) audioTracks.add(it) }
        textTracks.clear()
        mp.spuTracks?.forEach { if (it.id != -1) textTracks.add(it) }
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
            addOption(":network-caching=1500")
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
        runCatching { mediaPlayer?.stop() }
        release()
        listener.onStateChanged(playerId, MediaState.STATE_STOPPED)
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
        runCatching {
            mediaPlayer?.play()
            listener.onStateChanged(playerId, MediaState.STATE_PLAYING)
        }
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
        audioTracks.clear()
        textTracks.clear()
    }
}
