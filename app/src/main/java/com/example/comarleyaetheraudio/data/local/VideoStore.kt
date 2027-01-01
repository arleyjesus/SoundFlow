package com.example.comarleyaetheraudio.data.local

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.LruCache
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import com.example.comarleyaetheraudio.domain.playback.VideoAudio
import com.example.comarleyaetheraudio.domain.playback.restoredSpeed

internal data class Clip(val uri: Uri, val title: String, val duration: Long, val resolution: String,
                         val collection: String = "", val subtitle: Uri? = null, val vtt: Boolean = false)

internal class VideoStore(private val app: Context) {
    private val resolver = app.contentResolver
    private val prefs = app.getSharedPreferences("videos", 0)
    private val thumbs = LruCache<String, Bitmap>(12)
    private val permits = Semaphore(2)

    fun load(): List<Clip> {
        val data = JSONArray(prefs.getString("clips", "[]"))
        return List(data.length()) {
            val row = data.getJSONArray(it)
            Clip(Uri.parse(row.getString(0)), row.getString(1), row.getLong(2), row.getString(3),
                row.getString(4), row.getString(5).takeIf(String::isNotEmpty)?.let(Uri::parse), row.getBoolean(6))
        }
    }

    fun store(clips: List<Clip>) {
        val data = JSONArray()
        clips.forEach { c -> data.put(JSONArray(listOf(c.uri.toString(), c.title, c.duration, c.resolution,
            c.collection, c.subtitle?.toString().orEmpty(), c.vtt))) }
        prefs.edit().putString("clips", data.toString()).apply()
    }

    fun position(uri: Uri) = prefs.getLong(uri.toString(), 0)
    fun remember(uri: Uri, position: Long) {
        if (position(uri) != position) prefs.edit().putLong(uri.toString(), position.coerceAtLeast(0)).apply()
    }

    fun speed(uri: Uri) = restoredSpeed(prefs.getFloat("speed:$uri", 1f))

    fun selectSpeed(uri: Uri, speed: Float) {
        prefs.edit().putFloat("speed:$uri", restoredSpeed(speed)).apply()
    }

    fun selectAudio(uri: Uri, track: VideoAudio) {
        val data = JSONArray(listOf(track.language, track.label, track.role, track.id))
        prefs.edit().putString("audio:$uri", data.toString()).apply()
    }

    fun audio(uri: Uri): VideoAudio? {
        val data = prefs.getString("audio:$uri", null) ?: return null
        return try {
            val row = JSONArray(data)
            VideoAudio(row.getString(0), row.getString(1), row.getInt(2), row.getString(3))
        } catch (_: org.json.JSONException) { null }
    }

    fun forget(uri: Uri) {
        prefs.edit().remove(uri.toString()).remove("speed:$uri").remove("audio:$uri").apply()
    }

    private fun name(uri: Uri): String {
        require(uri.scheme == "content")
        return resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: "Vídeo"
    }

    fun subtitleBytes(uri: Uri): ByteArray {
        val bytes = java.io.ByteArrayOutputStream()
        checkNotNull(resolver.openInputStream(uri)).use {
            val buf = ByteArray(8192)
            while (true) {
                val n = it.read(buf)
                if (n < 0) break
                require(n > 0 && bytes.size() + n <= 2097152)
                bytes.write(buf, 0, n)
            }
        }
        require(bytes.size() > 0)
        return bytes.toByteArray()
    }

    fun subtitle(clip: Clip, uri: Uri): Clip {
        val file = name(uri).lowercase()
        require(file.endsWith(".srt") || file.endsWith(".vtt"))
        subtitleBytes(uri)
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return clip.copy(subtitle = uri, vtt = file.endsWith(".vtt"))
    }

    private fun <T> inspect(uri: Uri, block: (MediaMetadataRetriever) -> T): T {
        val reader = MediaMetadataRetriever()
        try {
            reader.setDataSource(app, uri)
            return block(reader)
        } finally { reader.release() }
    }

    fun add(uri: Uri): Clip {
        val title = name(uri)
        require(resolver.getType(uri)?.startsWith("video/") == true)
        val clip = inspect(uri) { reader ->
            fun get(k: Int) = reader.extractMetadata(k).orEmpty()
            val w = get(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val h = get(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            require(w.isNotEmpty() && h.isNotEmpty())
            Clip(uri, title, get(MediaMetadataRetriever.METADATA_KEY_DURATION).toLongOrNull() ?: 0, "$w × $h")
        }
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return clip
    }

    suspend fun thumbnail(uri: Uri): Bitmap? = permits.withPermit {
        currentCoroutineContext().ensureActive()
        thumbs.get(uri.toString()) ?: try {
            inspect(uri) { reader ->
                if (Build.VERSION.SDK_INT >= 27) reader.getScaledFrameAtTime(
                    1000000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 360, 240) else null
            }?.also { thumbs.put(uri.toString(), it) }
        } catch (_: Exception) { null }
    }
}
