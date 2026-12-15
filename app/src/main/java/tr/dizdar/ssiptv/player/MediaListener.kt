package tr.dizdar.ssiptv.player

interface MediaListener {
    fun onStateChanged(playerId: String, state: Int, details: String = "")
}
