package com.example.comarleyaetheraudio.data.remote

import com.example.comarleyaetheraudio.domain.model.LyricLine
import com.example.comarleyaetheraudio.domain.playback.SyncedLyricsParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.coroutineContext

object LrcLibService {
    private val reader = BoundedHttpReader()
    suspend fun fetchSyncedLyrics(trackName: String, artistName: String,
        transport: BoundedHttpReader = reader): List<LyricLine>? {
        return withContext(Dispatchers.IO) {
            try {
                coroutineContext.ensureActive()
                val encodedTrack = URLEncoder.encode(trackName, "UTF-8")
                val encodedArtist = URLEncoder.encode(artistName, "UTF-8")
                val urlString = "https://lrclib.net/api/get?artist_name=$encodedArtist&track_name=$encodedTrack"

                val taskContext = coroutineContext
                val bytes = transport.read(URL(urlString), 256 * 1024) { taskContext.ensureActive() }
                val json = JSONObject(String(bytes, Charsets.UTF_8))
                val synced = SyncedLyricsParser.parse(json.optString("syncedLyrics", ""))
                if (synced.isNotEmpty()) synced else if (json.isNull("plainLyrics")) null else
                    json.optString("plainLyrics").lineSequence().filter(String::isNotBlank)
                        .take(8192).map { LyricLine(-1, it) }.toList().takeIf { it.isNotEmpty() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpStatusException) {
                if (e.status == 404) null else throw e
            }
        }
    }

}
