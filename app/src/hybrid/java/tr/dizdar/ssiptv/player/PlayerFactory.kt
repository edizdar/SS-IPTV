package tr.dizdar.ssiptv.player

import android.content.Context

object PlayerFactory {
    const val hasVlc: Boolean = true

    fun createVlcPlayer(context: Context, listener: MediaListener): MediaPlayerInterface? =
        VlcMediaPlayer(context, listener)
}
