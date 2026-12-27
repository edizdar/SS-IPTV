package tr.dizdar.ssiptv.player

import android.content.Context
import android.net.Uri
import android.view.SurfaceView
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.ui.SubtitleView
import org.json.JSONObject

/**
 * Modern Media3 ExoPlayer implementation supporting HLS, DASH, RTSP, and MPEG-TS.
 */
@OptIn(UnstableApi::class)
class ExoMediaPlayer(
    private val context: Context,
    private val subtitleView: SubtitleView?,
    private val listener: MediaListener
) : MediaPlayerInterface {

    override val playerId: String = "exo"

    private var player: ExoPlayer? = null
    private var surfaceView: SurfaceView? = null
    private var textureView: TextureView? = null
    private var videoWidth = 0
    private var videoHeight = 0
    private var lastUrl = ""
    private var lastHeaderKey = ""
    private var lastOptions = JSONObject()
    private var wasPlayingBeforeSuspend = false

    private val audioTrackGroups = ArrayList<Pair<Tracks.Group, Int>>()
    private val textTrackGroups = ArrayList<Pair<Tracks.Group, Int>>()

    override fun attachViews(surfaceView: SurfaceView?, textureView: TextureView?) {
        this.surfaceView = surfaceView
        this.textureView = textureView
        player?.let { p ->
            p.clearVideoSurface()
            if (textureView != null) {
                p.setVideoTextureView(textureView)
            } else if (surfaceView != null) {
                p.setVideoSurfaceView(surfaceView)
            }
        }
    }

    private fun headerKeyFor(options: JSONObject): String {
        val userAgent = options.optString("user-agent").ifBlank {
            options.optString("userAgent").ifBlank { "SS-IPTV/1.0 (Android)" }
        }
        val referer = options.optString("referer").ifBlank { options.optString("referrer") }
        return "$userAgent|$referer"
    }

    private fun buildPlayer(options: JSONObject): ExoPlayer {
        val headers = HashMap<String, String>()
        val userAgent = options.optString("user-agent").ifBlank {
            options.optString("userAgent").ifBlank { "SS-IPTV/1.0 (Android)" }
        }
        val referer = options.optString("referer").ifBlank { options.optString("referrer") }
        if (referer.isNotBlank()) {
            headers["Referer"] = referer
        }

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(userAgent)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(20_000)
            .setReadTimeoutMs(20_000)
        if (headers.isNotEmpty()) {
            httpFactory.setDefaultRequestProperties(headers)
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000, // minBufferMs
                50_000, // maxBufferMs (cushion for low-bandwidth streams)
                1_500,  // bufferForPlaybackMs
                4_000   // bufferForPlaybackAfterRebufferMs
            )
            .build()

        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
            .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(5))

        return ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(mediaSourceFactory)
            .build().apply {
                addListener(playerListener)
                if (textureView != null) {
                    setVideoTextureView(textureView)
                } else if (surfaceView != null) {
                    setVideoSurfaceView(surfaceView)
                }
            }
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> listener.onStateChanged(playerId, MediaState.STATE_BUFFERING)
                Player.STATE_READY -> {
                    val isPlaying = player?.playWhenReady == true
                    listener.onStateChanged(
                        playerId,
                        if (isPlaying) MediaState.STATE_PLAYING else MediaState.STATE_PAUSED
                    )
                }
                Player.STATE_ENDED -> listener.onStateChanged(playerId, MediaState.STATE_FINISHED)
                Player.STATE_IDLE -> Unit
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (player?.playbackState == Player.STATE_READY) {
                listener.onStateChanged(
                    playerId,
                    if (playWhenReady) MediaState.STATE_PLAYING else MediaState.STATE_PAUSED
                )
            }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            videoWidth = videoSize.width
            videoHeight = videoSize.height
        }

        override fun onTracksChanged(tracks: Tracks) {
            audioTrackGroups.clear()
            textTrackGroups.clear()
            for (group in tracks.groups) {
                for (i in 0 until group.length) {
                    if (!group.isTrackSupported(i)) continue
                    when (group.type) {
                        C.TRACK_TYPE_AUDIO -> audioTrackGroups.add(group to i)
                        C.TRACK_TYPE_TEXT -> textTrackGroups.add(group to i)
                    }
                }
            }
        }

        override fun onCues(cueGroup: CueGroup) {
            subtitleView?.setCues(cueGroup.cues)
        }

        override fun onPlayerError(error: PlaybackException) {
            listener.onStateChanged(playerId, MediaState.STATE_ERROR, error.message ?: "ExoPlayer error")
        }
    }

    override fun play(url: String, options: JSONObject) {
        val newKey = headerKeyFor(options)
        if (player != null && newKey != lastHeaderKey) {
            release()
        } else {
            player?.stop()
            audioTrackGroups.clear()
            textTrackGroups.clear()
            subtitleView?.setCues(emptyList())
        }
        lastUrl = url
        lastOptions = options
        lastHeaderKey = newKey
        videoWidth = 0
        videoHeight = 0
        wasPlayingBeforeSuspend = false

        listener.onStateChanged(playerId, MediaState.STATE_CONNECTING)
        val exo = player ?: buildPlayer(options).also { player = it }

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(url))
            .build()
        exo.setMediaItem(mediaItem)
        exo.prepare()
        exo.playWhenReady = true
    }

    override fun stop() {
        wasPlayingBeforeSuspend = false
        player?.stop()
        audioTrackGroups.clear()
        textTrackGroups.clear()
        subtitleView?.setCues(emptyList())
        listener.onStateChanged(playerId, MediaState.STATE_STOPPED)
    }

    override fun pause() {
        wasPlayingBeforeSuspend = false
        player?.let {
            it.playWhenReady = false
            listener.onStateChanged(playerId, MediaState.STATE_PAUSED)
        }
    }

    override fun resume() {
        player?.let {
            it.playWhenReady = true
            if (it.playbackState == Player.STATE_READY) {
                listener.onStateChanged(playerId, MediaState.STATE_PLAYING)
            }
        }
    }

    override fun suspend(paused: Boolean) {
        val p = player ?: return
        if (paused) {
            wasPlayingBeforeSuspend = p.playWhenReady
            if (wasPlayingBeforeSuspend) {
                p.playWhenReady = false
            }
        } else if (wasPlayingBeforeSuspend) {
            wasPlayingBeforeSuspend = false
            p.playWhenReady = true
        }
    }

    override fun getLength(): Long {
        val dur = player?.duration ?: C.TIME_UNSET
        return if (dur == C.TIME_UNSET || dur < 0) 0L else dur
    }

    override fun getPosition(): Double {
        val p = player ?: return 0.0
        val dur = p.duration
        if (dur == C.TIME_UNSET || dur <= 0L) return 0.0
        return (p.currentPosition.toDouble() / dur.toDouble()).coerceIn(0.0, 1.0)
    }

    override fun setPosition(position: Double): Double {
        val p = player ?: return 0.0
        val dur = p.duration
        if (dur == C.TIME_UNSET || dur <= 0L) return 0.0
        val clamped = position.coerceIn(0.0, 1.0)
        p.seekTo((dur * clamped).toLong())
        return clamped
    }

    override fun getVideoWidth(): Int = videoWidth

    override fun getVideoHeight(): Int = videoHeight

    override fun getStreamInfo(): String {
        val p = player ?: return ""
        val vf = p.videoFormat
        val af = p.audioFormat
        val info = JSONObject()
        if (vf != null) {
            info.put("videoCodec", vf.sampleMimeType ?: "")
            info.put("width", vf.width)
            info.put("height", vf.height)
            if (vf.frameRate > 0f && vf.frameRate.isFinite()) {
                info.put("fps", vf.frameRate)
            }
        }
        if (af != null) {
            info.put("audioCodec", af.sampleMimeType ?: "")
            info.put("channels", af.channelCount)
            info.put("sampleRate", af.sampleRate)
        }
        return info.toString()
    }

    override fun getAudioTracks(): List<String> =
        audioTrackGroups.mapIndexed { idx, (group, trackIndex) ->
            val fmt = group.getTrackFormat(trackIndex)
            fmt.label ?: fmt.language ?: "Audio ${idx + 1}"
        }

    override fun setAudioTrackIndex(index: Int) {
        val p = player ?: return
        val entry = audioTrackGroups.getOrNull(index) ?: return
        val override = TrackSelectionOverride(entry.first.mediaTrackGroup, entry.second)
        p.trackSelectionParameters = p.trackSelectionParameters
            .buildUpon()
            .setOverrideForType(override)
            .build()
    }

    override fun getTextTracks(): List<String> =
        textTrackGroups.mapIndexed { idx, (group, trackIndex) ->
            val fmt = group.getTrackFormat(trackIndex)
            fmt.label ?: fmt.language ?: "Subtitle ${idx + 1}"
        }

    override fun setTextTrackIndex(index: Int) {
        val p = player ?: return
        if (index < 0) {
            p.trackSelectionParameters = p.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .build()
            return
        }
        val entry = textTrackGroups.getOrNull(index) ?: return
        val override = TrackSelectionOverride(entry.first.mediaTrackGroup, entry.second)
        p.trackSelectionParameters = p.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(override)
            .build()
    }

    override fun setTextTrackSource(source: String) {
        val p = player ?: return
        if (lastUrl.isBlank()) return
        val pos = p.currentPosition
        val mime = when {
            source.endsWith(".vtt", ignoreCase = true) -> MimeTypes.TEXT_VTT
            source.endsWith(".ass", ignoreCase = true) || source.endsWith(".ssa", ignoreCase = true) -> MimeTypes.TEXT_SSA
            else -> MimeTypes.APPLICATION_SUBRIP
        }
        val sub = MediaItem.SubtitleConfiguration.Builder(Uri.parse(source))
            .setMimeType(mime)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        val item = MediaItem.Builder()
            .setUri(Uri.parse(lastUrl))
            .setSubtitleConfigurations(listOf(sub))
            .build()
        p.setMediaItem(item, pos)
        p.prepare()
    }

    override fun release() {
        player?.let {
            it.removeListener(playerListener)
            it.release()
        }
        player = null
        audioTrackGroups.clear()
        textTrackGroups.clear()
        subtitleView?.setCues(emptyList())
    }
}
