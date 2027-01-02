package com.example.comarleyaetheraudio.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.decode.DataSource
import com.example.comarleyaetheraudio.domain.model.Song
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.comarleyaetheraudio.data.local.util.ArtworkDecoder
import com.example.comarleyaetheraudio.data.local.util.CoverCacheManager
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(AndroidJUnit4::class)
class ArtworkCacheTest {
    private fun image(width: Int, height: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        return try {
            ByteArrayOutputStream().use {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                it.toByteArray()
            }
        } finally { bitmap.recycle() }
    }

    @Test fun decoderBoundsLargeCoversBeforeDisplay() {
        val bitmap = requireNotNull(ArtworkDecoder.decode(image(2048, 1536), 250))
        try {
            assertTrue(bitmap.width <= 250 && bitmap.height <= 250)
            assertTrue(bitmap.allocationByteCount <= 250 * 250 * 4)
        } finally { bitmap.recycle() }
    }

    @Test fun portraitArtworkKeepsItsAspectRatio() {
        val bitmap = requireNotNull(ArtworkDecoder.decode(image(256, 1024), 250))
        try { assertEquals(bitmap.height, bitmap.width * 4) }
        finally { bitmap.recycle() }
    }

    @Test fun invalidArtworkReturnsNoBitmap() {
        assertNull(ArtworkDecoder.decode(byteArrayOf(1, 2, 3), 250))
    }

    @Test fun concurrentDiskHitsReturnTheSameIntactThumbnail() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val id = -System.nanoTime()
        val directory = File(context.cacheDir, "album_covers").apply { mkdirs() }
        val file = File(directory, "cover_$id.jpg")
        val bytes = image(32, 32)
        try {
            file.writeBytes(bytes)
            val results = coroutineScope {
                List(16) { async { CoverCacheManager.legacy(context, id) } }.awaitAll()
            }
            results.forEach { assertEquals(file, it) }
            assertArrayEquals(bytes, file.readBytes())
            val decoded = BitmapFactory.decodeFile(file.absolutePath)
            try { assertNotNull(decoded) } finally { decoded?.recycle() }
        } finally { CoverCacheManager.clearCacheForSong(id, context) }
    }

    @Test fun recycledRowReusesCoilWithoutRewritingAndRepairsEviction() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val uri = android.net.Uri.parse("content://sf-test/${System.nanoTime()}")
        val song = Song(120, "track", "artist", "album", duration = 50L, contentUri = uri,
            albumArtUri = uri, size = 14L, mimeType = "audio/mp4", modifiedAtMs = 2L)
        val key = CoverCacheManager.key(song)
        val dir = File(context.cacheDir, "album_covers").apply { mkdirs() }
        val file = File(dir, key.filename())
        val loader = context.imageLoader
        try {
            file.writeBytes(image(256, 256))
            val time = file.lastModified()
            assertEquals(file, CoverCacheManager.cover(context, song))
            assertEquals(file, CoverCacheManager.cover(context, song.copy(id = 121, title = "new")))
            assertEquals(time, file.lastModified())
            val request = ImageRequest.Builder(context).data(file).size(256)
                .memoryCacheKey("thumb:${file.name}").build()
            val first = loader.execute(request) as SuccessResult
            assertEquals(DataSource.DISK, first.dataSource)
            val second = loader.execute(request) as SuccessResult
            assertEquals(DataSource.MEMORY_CACHE, second.dataSource)
            assertEquals(file, CoverCacheManager.known(key))
            assertNull(CoverCacheManager.known(CoverCacheManager.key(song.copy(modifiedAtMs = 3L))))
            file.delete()
            CoverCacheManager.failed(key, file)
            assertNull(CoverCacheManager.known(key))
            android.util.Log.i("SF43Measure", "Coil sources=${first.dataSource},${second.dataSource} lastModifiedStable=true")
        } finally {
            file.delete()
        }
        Unit
    }
}
