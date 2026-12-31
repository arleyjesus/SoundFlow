package com.example.comarleyaetheraudio.data

import com.example.comarleyaetheraudio.data.remote.BoundedHttpReader
import com.example.comarleyaetheraudio.data.remote.LrcLibService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.HttpURLConnection

class LyricsTransportTest {
    @Test fun successfulResponseUsesEncodedRequestAndHonorsSync() = runBlocking {
        val transport = BoundedHttpReader(open = { url ->
            assertEquals("https://lrclib.net/api/get?artist_name=QA+%26+SF&track_name=Prueba+%2B", url.toString())
            object : HttpURLConnection(url) {
                override fun connect() = Unit
                override fun disconnect() = Unit
                override fun usingProxy() = false
                override fun getResponseCode() = 200
                override fun getContentLengthLong() = -1L
                override fun getInputStream() =
                    """{"syncedLyrics":"[00:01.25]QA1\n[00:02]QA2","plainLyrics":"sin tiempos"}""".byteInputStream()
            }
        })
        val lines = requireNotNull(LrcLibService.fetchSyncedLyrics("Prueba +", "QA & SF", transport))
        assertEquals(listOf(1250L, 2000L), lines.map { it.timeMs })
    }
    private fun response(status: Int) = BoundedHttpReader(open = { url ->
        object : HttpURLConnection(url) {
            override fun connect() = Unit
            override fun disconnect() = Unit
            override fun usingProxy() = false
            override fun getResponseCode() = status
        }
    })

    @Test fun missingLyricsAndServiceFailureAreDistinct() = runBlocking {
        assertEquals(null, LrcLibService.fetchSyncedLyrics("QA", "SF", response(404)))
        try {
            LrcLibService.fetchSyncedLyrics("QA", "SF", response(503))
            org.junit.Assert.fail("Expected transport error")
        } catch (_: java.io.IOException) { Unit }
    }
}
