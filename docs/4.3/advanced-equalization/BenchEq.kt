package com.example.comarleyaetheraudio.data

import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.platform.app.InstrumentationRegistry
import com.example.comarleyaetheraudio.data.player.*
import org.junit.Assert.*
import org.junit.Test
import sf.SignalCore
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.io.File

@OptIn(UnstableApi::class)
class BenchEq {
    @Test fun continuidad() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val ctx = inst.targetContext
        val wav = File.createTempFile("sf43", ".wav", ctx.cacheDir)
        val frames = 48000 * 8
        val data = ByteBuffer.allocate(44 + frames*4).order(ByteOrder.LITTLE_ENDIAN)
        data.put("RIFF".toByteArray()).putInt(36+frames*4).put("WAVEfmt ".toByteArray())
            .putInt(16).putShort(1).putShort(2).putInt(48000).putInt(192000)
            .putShort(4).putShort(16).put("data".toByteArray()).putInt(frames*4)
        repeat(frames) {
            val x = (24000*kotlin.math.sin(it*Math.PI/24)).toInt().toShort()
            data.putShort(x).putShort(x)
        }
        wav.writeBytes(data.array())
        val dsp = MusicDsp(SignalCore.available)
        val repeats = java.util.concurrent.atomic.AtomicInteger()
        val starvation = java.util.concurrent.atomic.AtomicInteger()
        lateinit var player: ExoPlayer
        val probe = MusicDsp.Probe()
        dsp.probe = probe
        inst.runOnMainSync {
            player = ExoPlayer.Builder(ctx, MusicRenderers(ctx, dsp)).build()
            player.volume = 0f
            player.addAnalyticsListener(object : androidx.media3.exoplayer.analytics.AnalyticsListener {
                override fun onAudioUnderrun(eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                    bufferSize: Int, bufferSizeMs: Long, elapsedSinceLastFeedMs: Long) {
                    starvation.incrementAndGet()
                }
            })
            player.addListener(object : androidx.media3.common.Player.Listener {
                override fun onMediaItemTransition(item: MediaItem?, reason: Int) { repeats.incrementAndGet() }
            })
            player.repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
            player.setMediaItem(MediaItem.fromUri(android.net.Uri.fromFile(wav)))
            player.prepare()
            player.play()
        }
        try {
            val modes = listOf("off", "active", "bypass", "flat", "one", "four", "eight", "drag")
            Thread.sleep(3000)
            for ((i, mode) in modes.withIndex()) {
                val p = MusicDsp.Probe()
                dsp.probe = p
                val startCount = dsp.blocks
                val under = starvation.get()
                val transitions = repeats.get()
                val cpu = android.os.Process.getElapsedCpuTime()
                val start = android.os.SystemClock.elapsedRealtime()
                val gc = android.os.Debug.getRuntimeStat("art.gc.gc-count")?.toLongOrNull() ?: -1
                val count = when(mode) { "one" -> 1; "four" -> 4; "eight","drag" -> 8; else -> 0 }
                fun next(step: Int) = MusicDsp.Request(mode != "off", bypass = mode == "bypass",
                    db = if (mode == "flat") 0 else -6, bands = List(count) { j ->
                        EqBand(75 + 450*j + step%137, if (j%2 == 0) -3 else 2, 0.71f + step%50/100f)
                    })
                var changes = 0
                assertTrue(dsp.update(next(0)))
                if (mode == "drag") {
                    while (android.os.SystemClock.elapsedRealtime() - start < 60000) {
                        Thread.sleep(30)
                        assertTrue(dsp.update(next(++changes)))
                    }
                } else Thread.sleep(60_000)
                val collections = (android.os.Debug.getRuntimeStat("art.gc.gc-count")?.toLongOrNull() ?: -1) - gc
                val elapsed = android.os.SystemClock.elapsedRealtime() - start
                val used = android.os.Process.getElapsedCpuTime() - cpu
                val n = p.size
                val times = p.nanos.copyOf(n).sorted()
                val late = (0 until n).count { p.nanos[it] > p.frames[it]*1_000_000_000L/48000 }
                val log = "i=$i gc=$collections changes=$changes mode=$mode ms=$elapsed cpuMs=$used pssKiB=${android.os.Debug.getPss()} " +
                    "transitions=${repeats.get()-transitions} native=${dsp.blocks-startCount} blocks=$n " +
                    "late=$late underruns=${starvation.get()-under} p50=${times[n/2]} " +
                    "p95=${times[n*95/100]} p99=${times[n*99/100]} max=${times.last()}"
                android.util.Log.i("SF43BenchB", log)
                assertTrue(repeats.get()-transitions >= 5)
                assertFalse(dsp.failed)
                assertTrue(if (mode != "off" && mode != "bypass") dsp.blocks-startCount > 100 else dsp.blocks-startCount <= 3)
            }
        } finally {
            inst.runOnMainSync { player.release() }
            dsp.close()
            wav.delete()
        }
    }
}
