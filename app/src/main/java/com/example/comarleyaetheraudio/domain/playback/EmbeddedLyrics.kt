package com.example.comarleyaetheraudio.domain.playback

import com.example.comarleyaetheraudio.domain.model.LyricLine
import java.io.DataInputStream
import java.io.IOException
import java.io.InputStream

/** ID3v2.3/2.4. Skip artwork, encrypted/compressed and transformed frames without decoding them. */
internal object EmbeddedLyrics {
    private fun size(b: ByteArray, syncSafe: Boolean): Int {
        var result = 0
        for (i in 4..7) {
            val n = b[i].toInt() and 255
            if (syncSafe && n > 127) return -1
            result = (result shl if (syncSafe) 7 else 8) or n
        }
        return result
    }

    fun read(stream: InputStream): List<LyricLine> {
        val input = DataInputStream(stream)
        val header = ByteArray(10)
        try {
            input.readFully(header)
            val version = header[3].toInt()
            if (String(header, 0, 3, Charsets.US_ASCII) != "ID3" || version !in 3..4 ||
                header[5].toInt() and 0xc0 != 0) return emptyList()
            header.copyInto(header, 4, 6, 10)
            var left = size(header, true)
            if (left !in 10..(8 * 1024 * 1024)) return emptyList()
            var plain = emptyList<LyricLine>()
            var frames = 0
            while (left >= 10 && frames++ < 512) {
                input.readFully(header)
                left -= 10
                val id = String(header, 0, 4, Charsets.US_ASCII)
                val length = size(header, version == 4)
                if (length !in 1..left) break
                left -= length
                if (id in setOf("USLT", "SYLT") && header[9].toInt() == 0 &&
                    length in 5..SyncedLyricsParser.MAX_CHARACTERS) {
                    val bytes = ByteArray(length)
                    input.readFully(bytes)
                    val result = decode(bytes, id == "SYLT")
                    if (result.firstOrNull()?.timeMs?.let { it >= 0 } == true) return result
                    if (result.isNotEmpty()) plain = result
                } else if (input.skipBytes(length) != length) break
            }
            return plain
        } catch (_: IOException) {
            return emptyList()
        }
    }

    private fun decode(data: ByteArray, timed: Boolean): List<LyricLine> {
        val charset = when (data[0].toInt()) {
            0 -> Charsets.ISO_8859_1
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            3 -> Charsets.UTF_8
            else -> return emptyList()
        }
        val unit = if (data[0].toInt() in 1..2) 2 else 1
        if (timed && (data.size < 7 || data[4].toInt() != 2 || data[5].toInt() != 1)) return emptyList()
        var pos = if (timed) 6 else 4
        fun part(): String? {
            val start = pos
            while (pos + unit <= data.size) {
                val end = pos
                pos += unit
                if (data[end].toInt() == 0 && data[pos - 1].toInt() == 0)
                    return String(data, start, end - start, charset)
            }
            return null
        }
        part() ?: return emptyList()
        if (!timed) {
            val text = String(data, pos, data.size - pos, charset).trimEnd('\u0000')
            return SyncedLyricsParser.parse(text).ifEmpty {
                text.lineSequence().filter { it.isNotBlank() }.take(4096).map { LyricLine(-1, it) }.toList()
            }
        }
        val lines = mutableListOf<LyricLine>()
        while (pos < data.size && lines.size < 4096) {
            val text = part() ?: return emptyList()
            if (pos + 4 > data.size) return emptyList()
            var time = 0L
            repeat(4) { time = (time shl 8) or (data[pos++].toLong() and 255L) }
            if (text.isNotBlank()) lines.add(LyricLine(time, text))
        }
        return lines.sortedBy { it.timeMs }
    }
}
