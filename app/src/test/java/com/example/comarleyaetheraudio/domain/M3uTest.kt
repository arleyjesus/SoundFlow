package com.example.comarleyaetheraudio.domain

import com.example.comarleyaetheraudio.domain.library.*
import org.junit.Assert.*
import org.junit.Test

class M3uTest {
    @Test fun orderedUnicodeRoundtrip() {
        val files = mapOf(1L to "luz.flac", 2L to "Árbol.mp3")
        val bytes = M3u.encode(listOf("Árbol.mp3", "luz.flac", "Árbol.mp3"))
        assertEquals(PlaylistMatch(listOf(2L, 1L), 0, 0), M3u.match(bytes.inputStream(), files))
    }
    @Test fun skipsAmbiguousAndRemote() {
        val files = mapOf(1L to "a.wav", 2L to "b.wav", 3L to "A.wav")
        val m3u = "\uFEFF#EXTM3U\r\nX:\\\\m\\\\a.wav\nhttps://site/b.wav\ny/b.wav\nmissing.mp3"
        assertEquals(PlaylistMatch(listOf(2L), 2, 1), M3u.match(m3u.byteInputStream(), files))
    }
    @Test(expected = IllegalArgumentException::class) fun rejectsControlCharacters() {
        M3u.encode(listOf("abc\nx.mp3"))
    }
    @Test(expected = IllegalArgumentException::class) fun boundsInput() {
        M3u.match(ByteArray(2000001).inputStream(), emptyMap())
    }
}
