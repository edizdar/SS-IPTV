package tr.dizdar.ssiptv.player

import android.content.Context

object PlayerFactory {
    const val hasVlc: Boolean = false

    fun createVlcPlayer(context: Context, listener: MediaListener): MediaPlayerInterface? = null
}
