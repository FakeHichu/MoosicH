package com.moosich.player.lyrics

import java.io.DataInputStream
import java.io.InputStream

/** Read unsynchronised text frames from ordinary ID3v2.3 and v2.4 tags. */
object EmbeddedLyrics {
    private const val MAX_TAG = 8 * 1024 * 1024

    fun read(input: InputStream): String? {
        val stream = DataInputStream(input)
        val header = ByteArray(10)
        try {
            stream.readFully(header)
            if (String(header, 0, 3, Charsets.US_ASCII) != "ID3") return null
            val version = header[3].toInt()
            if (version !in 3..4 || header[5].toInt() and 0xc0 != 0) return null
            var remaining = length(header, true)
            if (remaining !in 1..MAX_TAG) return null
            while (remaining >= 10) {
                stream.readFully(header)
                remaining -= 10
                if (header[0].toInt() == 0) return null
                val size = length(header, version == 4, 4)
                if (size !in 1..remaining) return null
                if (String(header, 0, 4, Charsets.US_ASCII) == "USLT" &&
                    header[9].toInt() == 0 && size in 6..524288) {
                    val bytes = ByteArray(size)
                    stream.readFully(bytes)
                    val charset = when (bytes[0].toInt()) {
                        0 -> Charsets.ISO_8859_1
                        1 -> Charsets.UTF_16
                        2 -> Charsets.UTF_16BE
                        3 -> Charsets.UTF_8
                        else -> return null
                    }
                    val step = if (bytes[0].toInt() in 1..2) 2 else 1
                    var start = 4
                    while (start + step <= size) {
                        if (bytes[start].toInt() == 0 && (step == 1 || bytes[start + 1].toInt() == 0)) {
                            start += step
                            return String(bytes, start, size - start, charset).trimEnd('\u0000').takeIf { it.isNotBlank() }
                        }
                        start += step
                    }
                    return null
                }
                if (stream.skipBytes(size) != size) return null
                remaining -= size
            }
        } catch (_: java.io.IOException) {
            return null
        }
        return null
    }

    private fun length(bytes: ByteArray, syncSafe: Boolean, offset: Int = 6): Int {
        var result = 0
        for (index in offset until offset + 4) {
            val value = bytes[index].toInt() and 255
            if (syncSafe && value >= 128) return -1
            result = (result shl if (syncSafe) 7 else 8) or value
        }
        return result
    }
}
