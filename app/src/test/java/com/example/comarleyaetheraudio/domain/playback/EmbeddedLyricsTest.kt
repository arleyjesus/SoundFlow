package com.example.comarleyaetheraudio.domain.playback

import org.junit.Assert.*
import org.junit.Test

class EmbeddedLyricsTest {
    private fun frame(id: String, body: ByteArray, version: Int = 4): ByteArray {
        val frame = id.toByteArray() + byteArrayOf(0,0,0,body.size.toByte(),0,0) + body
        return "ID3".toByteArray() + byteArrayOf(version.toByte(),0,0,0,0,0,frame.size.toByte()) + frame
    }

    @Test fun synchronizedAndPlainText() {
        val prefix = byteArrayOf(3) + "spa".toByteArray()
        val plain = frame("USLT", prefix + byteArrayOf(0) + "Señal".toByteArray())
        assertEquals(-1L, EmbeddedLyrics.read(plain.inputStream()).single().timeMs)
        val timed = frame("SYLT", prefix + byteArrayOf(2,1,0) + "Señal".toByteArray() + byteArrayOf(0,0,0,3,-24))
        val line = EmbeddedLyrics.read(timed.inputStream()).single()
        assertEquals("Señal", line.text)
        assertEquals(1000L, line.timeMs)
        for (i in timed.indices) assertTrue(EmbeddedLyrics.read(timed.inputStream(0, i)).isEmpty())
    }

    @Test fun localOffsetAndRepeatedTime() {
        val body = byteArrayOf(0) + "spa".toByteArray() + byteArrayOf(0) +
            "[offset:+100]\n[00:01.2][00:02.03]Test".toByteArray()
        assertEquals(listOf(1100L, 1930L), EmbeddedLyrics.read(frame("USLT", body, 3).inputStream()).map { it.timeMs })
    }
}
