package tr.dizdar.ssiptv.player

/**
 * Exact MediaState integer constants expected by SS IPTV's web frontend.
 */
object MediaState {
    const val STATE_STOPPED = 0
    const val STATE_PLAYING = 1
    const val STATE_PAUSED = 2
    const val STATE_CONNECTING = 3
    const val STATE_BUFFERING = 4
    const val STATE_FINISHED = 5
    const val STATE_ERROR = 6
    const val STATE_SUBTITLE = 7
    const val STATE_INFO = 8
}
