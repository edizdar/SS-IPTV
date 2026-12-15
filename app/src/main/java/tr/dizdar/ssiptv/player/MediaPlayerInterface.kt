package tr.dizdar.ssiptv.player

import android.view.SurfaceView
import android.view.TextureView
import org.json.JSONObject

interface MediaPlayerInterface {
    val playerId: String
    fun attachViews(surfaceView: SurfaceView?, textureView: TextureView?)
    fun play(url: String, options: JSONObject)
    fun stop()
    fun pause()
    fun resume()
    fun suspend(paused: Boolean)
    fun getLength(): Long
    fun getPosition(): Double
    fun setPosition(position: Double): Double
    fun getVideoWidth(): Int
    fun getVideoHeight(): Int
    fun getStreamInfo(): String
    fun getAudioTracks(): List<String>
    fun setAudioTrackIndex(index: Int)
    fun getTextTracks(): List<String>
    fun setTextTrackIndex(index: Int)
    fun setTextTrackSource(source: String)
    fun onSurfaceSizeChanged(width: Int, height: Int) {}
    fun release()
}
