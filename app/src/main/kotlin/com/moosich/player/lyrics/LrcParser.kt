package com.moosich.player.lyrics

data class LyricLine(val text: String, val timeMs: Long? = null)

data class LrcDocument(val lines: List<LyricLine>) {
    val timed get() = lines.firstOrNull()?.timeMs != null

    fun active(positionMs: Long): Int {
        if (!timed) return -1
        var low = 0
        var high = lines.size
        while (low < high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timeMs!! <= positionMs) low = mid + 1 else high = mid
        }
        return low - 1
    }
}

object LrcParser {
    private val stamp = Regex("""\[(\d{1,5}):([0-5]\d)(?:[.:](\d{1,3}))?]""")
    private val offset = Regex("""\[offset:\s*([+-]?\d{1,8})]""", RegexOption.IGNORE_CASE)
    private val tag = Regex("""^\[(?:\d|[A-Za-z]+:)""")

    fun parse(source: String): LrcDocument {
        val shift = offset.find(source)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val timed = mutableListOf<LyricLine>()
        val plain = mutableListOf<LyricLine>()
        for (raw in source.removePrefix("\uFEFF").lineSequence()) {
            val text = raw.trim()
            if (text.isEmpty()) continue
            val times = mutableListOf<Long>()
            var index = 0
            while (index < text.length) {
                val token = stamp.matchAt(text, index) ?: break
                val (m, s, fraction) = token.destructured
                times += (60000 * m.toLong() + 1000 * s.toLong() + fraction.padEnd(3, '0').toLong() + shift)
                    .coerceAtLeast(0)
                index = token.range.last + 1
                while (text.getOrNull(index)?.isWhitespace() == true) index++
            }
            val line = text.substring(index)
            if (line.isBlank() || tag.containsMatchIn(line)) continue
            if (times.isEmpty()) plain += LyricLine(line)
            else times.forEach { timed += LyricLine(line, it) }
        }
        return LrcDocument(if (timed.isEmpty()) plain else timed.sortedBy { it.timeMs })
    }
}
