package com.example.comarleyaetheraudio.data.local.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.AtomicFile
import android.util.LruCache
import coil.imageLoader
import com.example.comarleyaetheraudio.domain.model.Song
import java.io.File
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object CoverCacheManager {
    private const val COVER_DIR = "album_covers"
    internal const val MAX_BYTES = 128L * 1024 * 1024
    private const val TARGET_SIZE = 320
    private val requests = Mutex()
    internal val owned = Regex("""cover_(?:-?\d+|v2_[0-9a-f]{64})\.jpg""")
    // File references only. Decoded pixels belong exclusively to Coil.
    private val recent = LruCache<Key, File>(768)
    private val absent = LruCache<Key, Long>(256)
    private var estimated = -1L
    private var writes = 0
    internal data class Key(val source: String, val size: Long, val modified: Long) {
        fun filename(): String {
            val bytes = MessageDigest.getInstance("SHA-256")
                .digest("$size|$modified|$source".toByteArray())
            val hex = "0123456789abcdef"
            return buildString(77) {
                append("cover_v2_")
                for (b in bytes) {
                    append(hex[(b.toInt() ushr 4) and 15])
                    append(hex[b.toInt() and 15])
                }
                append(".jpg")
            }
        }
    }
    internal fun key(song: Song) = Key(
        (song.albumArtUri ?: song.contentUri).toString().ifEmpty { song.path.ifEmpty { "id:${song.id}" } },
        song.size, song.modifiedAtMs
    )
    internal fun known(key: Key): File? = recent.get(key)

    internal suspend fun failed(key: Key, file: File) = withContext(Dispatchers.IO) {
        requests.withLock {
            if (recent.get(key) == file) {
                recent.remove(key)
                if (!valid(file)) AtomicFile(file).delete()
            }
        }
    }

    suspend fun cover(context: Context, song: Song): File? {
        val key = key(song)
        return withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, COVER_DIR)
            if (!dir.isDirectory && !dir.mkdirs() && !dir.isDirectory) return@withContext null
            val file = known(key) ?: File(dir, key.filename())
            if (file.isFile && known(key) == file) return@withContext file
            if (valid(file)) {
                recent.put(key, file)
                return@withContext file
            }
            requests.withLock {
                coroutineContext.ensureActive()
                if (valid(file)) {
                    recent.put(key, file)
                    return@withLock file
                }
                val now = android.os.SystemClock.elapsedRealtime()
                if (now < (absent.get(key) ?: 0L)) return@withLock null
                val retriever = MediaMetadataRetriever()
                try {
                    val uri = song.albumArtUri ?: song.contentUri
                    if (uri != Uri.EMPTY) retriever.setDataSource(context, uri)
                    else if (song.path.isNotBlank()) retriever.setDataSource(song.path)
                    else return@withLock null
                    coroutineContext.ensureActive()
                    val bytes = retriever.embeddedPicture
                    if (bytes == null) {
                        absent.put(key, now + 60_000L)
                        return@withLock null
                    }
                    val bitmap = ArtworkDecoder.decode(bytes, TARGET_SIZE) ?: return@withLock null
                    try {
                        coroutineContext.ensureActive()
                        if (!space(dir)) return@withLock null
                        val atomic = AtomicFile(file)
                        val output = atomic.startWrite()
                        try {
                            check(bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output))
                            atomic.finishWrite(output)
                        } catch (e: Exception) {
                            atomic.failWrite(output)
                            throw e
                        }
                        estimated += file.length()
                        writes++
                        recent.put(key, file)
                        file
                    } finally { bitmap.recycle() }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { null }
                finally { try { retriever.release() } catch (_: Exception) {} }
            }
        }
    }

    private fun valid(file: File): Boolean {
        if (!file.isFile || file.length() == 0L) return false
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        return bounds.outWidth > 0 && bounds.outHeight > 0
    }

    // Called under the writer mutex. Reserve 1 MiB for a single 320 px JPEG.
    private fun space(dir: File): Boolean {
        val budget = minOf(MAX_BYTES, dir.usableSpace / 16)
        val reserve = 1024L * 1024
        if (budget < reserve) return false
        if (estimated < 0 || writes >= 128 || estimated + reserve > budget) {
            val files = dir.listFiles { f -> owned.matches(f.name) && f.isFile } ?: return false
            estimated = files.sumOf { it.length() }
            writes = 0
            if (estimated + reserve > budget) {
                val hot = recent.snapshot().values.toSet()
                for (file in files.sortedWith(compareBy<File> { it in hot }.thenBy { it.lastModified() })) {
                    if (estimated + reserve <= budget * 4 / 5) break
                    val length = file.length()
                    if (file.delete()) estimated -= length
                }
            }
        }
        return estimated + reserve <= budget
    }

    data class Usage(val covers: Long, val artists: Long, val total: Long)
    suspend fun usage(context: Context) = withContext(Dispatchers.IO) {
        val cache = context.cacheDir
        fun bytes(directory: File) = directory.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        Usage(bytes(File(cache, COVER_DIR)), bytes(File(cache, "artist_covers")), bytes(cache))
    }

    /** Deliberately exclude artist downloads, updates, video, preferences and user documents. */
    suspend fun clearThumbnails(context: Context) = withContext(Dispatchers.IO) {
        requests.withLock {
            val files = File(context.cacheDir, COVER_DIR).listFiles { f -> owned.matches(f.name) && f.isFile }
            files?.forEach { AtomicFile(it).delete() }
            estimated = -1
            recent.evictAll()
            absent.evictAll()
            context.imageLoader.memoryCache?.clear()
        }
    }

    // Compatibility for an explicit lookup of an old unversioned entry. Never trust it for a new URI.
    internal suspend fun legacy(context: Context, songId: Long): File? = withContext(Dispatchers.IO) {
        File(File(context.cacheDir, COVER_DIR), "cover_$songId.jpg").takeIf(::valid)
    }
    internal fun clearCacheForSong(songId: Long, context: Context) {
        AtomicFile(File(File(context.cacheDir, COVER_DIR), "cover_$songId.jpg")).delete()
    }
}
