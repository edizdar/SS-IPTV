package tr.dizdar.ssiptv.playlist

data class M3uChannel(
    val name: String,
    val url: String,
    val group: String = ""
)

object M3uParser {
    private val GROUP_REGEX = Regex("""group-title="([^"]*)"""")

    fun parse(content: String): List<M3uChannel> {
        if (content.isBlank()) return emptyList()
        val channels = ArrayList<M3uChannel>()
        var pendingName = ""
        var pendingGroup = ""

        for (rawLine in content.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                pendingGroup = GROUP_REGEX.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val commaIdx = line.lastIndexOf(',')
                pendingName = if (commaIdx >= 0 && commaIdx + 1 < line.length) {
                    line.substring(commaIdx + 1).trim()
                } else {
                    ""
                }
            } else if (line.startsWith("#")) {
                continue
            } else if (line.contains("://")) {
                val displayName = pendingName.ifBlank { "Channel ${channels.size + 1}" }
                channels.add(M3uChannel(name = displayName, url = line, group = pendingGroup))
                pendingName = ""
                pendingGroup = ""
            }
        }
        return channels
    }
}
