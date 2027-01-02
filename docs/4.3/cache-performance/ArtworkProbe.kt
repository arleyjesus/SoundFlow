package com.example.comarleyaetheraudio.data

import android.net.Uri
import android.os.Debug
import android.util.Log
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import coil.Coil
import coil.EventListener
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.Decoder
import coil.request.ImageRequest
import coil.request.Options
import coil.request.SuccessResult
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.components.common.CoverImage
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Rule
import org.junit.Test

/** Dedicated disposable emulator only. Run scroll alone on both unmodified debug builds. Run pressure separately on 4.3. */
class ArtworkProbe {
    @get:Rule val rule = createComposeRule()

    @Test fun pressure() = kotlinx.coroutines.runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val cache = com.example.comarleyaetheraudio.data.local.util.CoverCacheManager
        val dir = File(context.cacheDir, "album_covers").apply { mkdirs() }
        val salt = 757487692994L
        val victim = File(dir, "cover_-$salt.jpg")
        val unrelated = File(dir, "probe-user.jpg")
        val source = File(context.cacheDir, "sf43-0.mp3")
        check(source.length() > 0 && !victim.exists() && !unrelated.exists() && dir.listFiles().isNullOrEmpty())
        val uri = Uri.fromFile(source)
        val song = Song(salt, "t", "a", "b", duration = 60000L, contentUri = uri, albumArtUri = uri,
            size = source.length(), mimeType = "audio/mpeg", modifiedAtMs = salt)
        try {
            java.io.RandomAccessFile(victim, "rw").use { it.setLength(128L * 1024 * 1024 + 1) }
            unrelated.writeText("safe")
            val created = checkNotNull(cache.cover(context, song))
            check(!victim.exists() && created.length() > 0L)
            val originalSize = source.length()
            cache.clearThumbnails(context)
            check(!created.exists() && unrelated.readText() == "safe" && source.length() == originalSize)
            check(checkNotNull(cache.cover(context, song)).length() > 0)
        } finally {
            unrelated.delete()
            victim.delete()
        }
        Unit
    }

    @Test fun scroll() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val files = List(6) { File(context.cacheDir, "sf43-$it.mp3").also { f -> check(f.length() > 0L) } }
        val dir = File(context.cacheDir, "album_covers")
        check(dir.listFiles().isNullOrEmpty())
        val songs = List(18) {
            val file = files[it % 6]
            val uri = Uri.fromFile(file)
            Song(1000L + it, "t", "a", "b", duration = 60000L, contentUri = uri, albumArtUri = uri,
                size = file.length(), mimeType = "audio/mpeg", modifiedAtMs = 123L)
        }
        val decoded = AtomicInteger()
        val hits = AtomicInteger()
        val loaded = AtomicInteger()
        val loader = ImageLoader.Builder(context).eventListener(object : EventListener {
            override fun decodeStart(request: ImageRequest, decoder: Decoder, options: Options) {
                decoded.incrementAndGet()
            }
            override fun onSuccess(request: ImageRequest, result: SuccessResult) {
                if (result.dataSource == DataSource.MEMORY_CACHE) hits.incrementAndGet()
                loaded.incrementAndGet()
            }
        }).build()
        Coil.setImageLoader(loader)
        val selected = mutableStateOf(-1)
        rule.setContent {
            key(selected.value) {
                if (selected.value >= 0) CoverImage(songs[selected.value], Modifier.size(52.dp), crossfade = false)
            }
        }
        fun stat() = Debug.getRuntimeStat("art.gc.gc-count")?.toIntOrNull() ?: 0
        try {
            for (phase in listOf("cold", "warm", "evicted")) {
                if (phase == "evicted") loader.memoryCache?.clear()
                val g = stat()
                val h = hits.get()
                val d = decoded.get()
                val times = LongArray(songs.size)
                for (i in songs.indices) {
                    val target = loaded.get() + 1
                    val start = System.nanoTime()
                    selected.value = i
                    rule.waitUntil(5000) { loaded.get() >= target }
                    times[i] = (System.nanoTime() - start) / 1000
                }
                times.sort()
                Log.i("SF43Probe", "phase=$phase n=${songs.size} ram=${hits.get()-h} decodes=${decoded.get()-d} jpg=${dir.listFiles()?.count { it.extension == "jpg" }} gc=${stat()-g} us=${times[8]},${times[17]}")
            }
        } finally {
            rule.runOnIdle { selected.value = -1 }
            rule.waitForIdle()
            Coil.reset()
            loader.shutdown()
        }
    }
}
