package com.example.comarleyaetheraudio.data

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.AudioProcessor.AudioFormat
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
class MusicDspTest {
    private fun direct(n: Int) = ByteBuffer.allocateDirect(n).order(ByteOrder.LITTLE_ENDIAN)

    @Test fun validAndInvalidJniBuffers() {
        assertTrue(SignalCore.available)
        val source = direct(16).putInt(1234).putFloat(0.5f).putFloat(-0.5f).putFloat(Float.NaN)
        source.position(4)
        val dst = direct(12)
        fun render(input: ByteBuffer, out: ByteBuffer, n: Int) = SignalCore.render(input, out, n, 1, 4, 1f, 0.5f, 0)
        assertEquals(1, render(source, dst, 12))
        assertEquals(0.25f, dst.getFloat(0), 0f)
        assertEquals(-0.25f, dst.getFloat(4), 0f)
        assertEquals(0f, dst.getFloat(8), 0f)
        assertTrue(render(source, source.slice().order(ByteOrder.LITTLE_ENDIAN), 12) < 0)
        assertTrue(render(source, dst, 14) < 0)
        assertTrue(render(source, dst, 11) < 0)
        assertTrue(render(ByteBuffer.allocate(16), dst, 12) < 0)
        assertTrue(render(source, dst.asReadOnlyBuffer(), 12) < 0)
        source.position(1)
        assertTrue(render(source, dst, 12) < 0)
    }

    @Test fun processorRampsAndBypassesWithoutLeakingFrames() {
        val dsp = MusicDsp(true)
        val p = MusicProcessor(dsp)
        val input = direct(4096)
        repeat(2048) { input.putShort(20000) }
        fun block(): ByteBuffer {
            input.rewind()
            p.queueInput(input)
            assertEquals(0, input.remaining())
            return p.output.also { assertEquals(4096, it.remaining()) }
        }
        val format = AudioFormat(48000, 2, C.ENCODING_PCM_16BIT)
        assertEquals(format, p.configure(format))
        p.flush()
        assertEquals(20000, block().getShort(0).toInt())
        assertEquals(0L, dsp.blocks)
        assertTrue(dsp.update(MusicDsp.Request(true, db = -6)))
        val down = block()
        assertTrue(down.getShort(0).toInt() in 19985..20000)
        assertEquals(10024, down.getShort(4094).toInt())
        assertTrue(dsp.update(MusicDsp.Request(true, db = 6)))
        assertEquals(32767, block().getShort(4094).toInt())
        assertTrue(dsp.clippedAt != 0L)
        dsp.update(MusicDsp.Request(true, bypass = true))
        block()
        val n = dsp.blocks
        val dry = block()
        input.rewind()
        assertEquals(input, dry)
        assertEquals(n, dsp.blocks)
        p.queueEndOfStream()
        assertTrue(p.isEnded)
        p.reset()
        assertFalse(p.isActive)
        assertEquals(AudioFormat.NOT_SET, p.configure(AudioFormat(48000, 6, C.ENCODING_PCM_16BIT)))
        assertFalse(p.isActive)
        p.configure(AudioFormat(44100, 1, C.ENCODING_PCM_FLOAT))
        p.flush()
        dsp.update(MusicDsp.Request(true, db = -6))
        val samples = direct(4000)
        repeat(1000) { samples.putFloat(0.5f) }
        samples.flip()
        p.queueInput(samples)
        assertEquals(0.250594f, p.output.getFloat(3996), 0.00001f)
        assertEquals(44100, dsp.rate)
        p.reset()
    }

    @Test fun benchmarkBlocks() {
        val input = direct(4096)
        val output = direct(4096)
        repeat(2048) { input.putShort((it * 13).toShort()) }
        input.rewind()
        val gain = MusicDsp.Request(true, db = -6).gain
        fun measure(label: String, n: Int, test: () -> Unit) {
            repeat(1000) { test() }
            val times = LongArray(4000)
            val alloc = android.os.Debug.getRuntimeStat("art.gc.bytes-allocated")?.toLongOrNull()
            for (i in times.indices) {
                val start = System.nanoTime()
                test()
                times[i] = System.nanoTime() - start
            }
            val end = android.os.Debug.getRuntimeStat("art.gc.bytes-allocated")?.toLongOrNull()
            times.sort()
            android.util.Log.i("SF43Measure", "$label frames=$n ns=${times[1999]},${times[3799]},${times[3959]},${times.last()} processAlloc=${if (alloc != null && end != null) end - alloc else -1}")
        }
        for (frames in intArrayOf(1, 240, 1024)) {
            measure("JNI", frames) {
                check(SignalCore.render(input, output, frames * 4, 2, 2, gain, gain, 0) == 0)
            }
            measure("Kotlin", frames) {
                for (i in 0 until frames * 2) {
                    val v = input.getShort(i * 2) * gain
                    output.putShort(i * 2, kotlin.math.round(v).toInt().coerceIn(-32768, 32767).toShort())
                }
            }
        }
        assertTrue(output.getShort(4094).toInt() in 13336..13338)
    }

    @Test fun realRendererDecodesWavAndProcessesMusic() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val ctx = inst.targetContext
        val wav = File.createTempFile("sf43", ".wav", ctx.cacheDir)
        val frames = 48000 * 4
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
        val probe = MusicDsp.Probe()
        dsp.probe = probe
        assertTrue(dsp.update(MusicDsp.Request(true, db = 6)))
        lateinit var player: ExoPlayer
        inst.runOnMainSync {
            player = ExoPlayer.Builder(ctx, MusicRenderers(ctx, dsp)).build()
            player.volume = 0f
            player.setMediaItem(MediaItem.fromUri(android.net.Uri.fromFile(wav)))
            player.prepare()
            player.play()
        }
        try {
            val until = System.nanoTime() + 12_000_000_000L
            while (dsp.blocks < 18 && System.nanoTime() < until) Thread.sleep(25)
            assertTrue(dsp.blocks >= 18)
            assertTrue(dsp.clippedAt != 0L)
            assertEquals(48000, dsp.rate)
            val count = dsp.blocks
            dsp.update(MusicDsp.Request(true, db = -12))
            inst.runOnMainSync { player.pause(); player.seekTo(500); player.play() }
            while (dsp.blocks < count + 12 && System.nanoTime() < until) Thread.sleep(25)
            assertTrue(dsp.blocks >= count + 12)
            assertFalse(dsp.failed)
            val size = probe.size
            val times = probe.nanos.copyOf(size).sorted()
            val late = (0 until size).count { probe.nanos[it] > probe.frames[it]*1_000_000_000L/48000 }
            android.util.Log.i("SF43Measure", "renderer n=$size late=$late p50=${times[size/2]} p95=${times[size*95/100]} p99=${times[size*99/100]} max=${times.last()}")
        } finally {
            inst.runOnMainSync { player.release() }
            wav.delete()
        }
    }
}
