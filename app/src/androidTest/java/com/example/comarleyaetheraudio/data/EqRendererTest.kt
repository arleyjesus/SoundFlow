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
class EqRendererTest {
    private fun direct(n: Int) = ByteBuffer.allocateDirect(n).order(ByteOrder.LITTLE_ENDIAN)


    @Test fun filterGraphMatchesPcmAndBypassAfterSeek() {
        val dsp = MusicDsp(SignalCore.available)
        val p = MusicProcessor(dsp)
        p.configure(AudioFormat(48000, 2, C.ENCODING_PCM_FLOAT))
        p.flush()
        val req = MusicDsp.Request(true, bands = listOf(EqBand(1000, 6), EqBand(1000, 6), EqBand(1000,-7,on = false)))
        fun waitFor(r: MusicDsp.Request): EqDesign {
            assertTrue(dsp.update(r))
            repeat(500) {
                dsp.plot(r)?.let { return it }
                Thread.sleep(5)
            }
            error("design failed")
        }
        val input = direct(4800 * 8)
        repeat(4800) { input.putFloat((0.1*kotlin.math.sin(it*Math.PI/24)).toFloat()).putFloat(0f) }
        fun block(): ByteBuffer {
            input.rewind()
            p.queueInput(input)
            return p.output
        }
        try {
            val plan = waitFor(req)
            assertEquals(12.0, plan.boost, 0.001)
            assertEquals(12f, plan.curve.max(), 0.02f)
            val wet = block()
            assertEquals(0.398107f, wet.getFloat(4620*8), 1e-5f)
            for (i in 0 until 4800) assertEquals(0f, wet.getFloat(i*8+4), 0f)
            assertSame(plan, dsp.applied)
            val safe = waitFor(req.copy(auto = true))
            assertEquals(-12.0, safe.preamp, 0.001)
            assertEquals(0.1f, block().getFloat(4620*8), 1e-5f)
            p.flush()
            assertEquals(0.1f, block().getFloat(4620*8), 1e-5f)
            repeat(35) { dsp.update(req.copy(bands = listOf(EqBand(1000+it, 3)))) }
            waitFor(req.copy(bands = listOf(EqBand(1000, type = Filter.NOTCH))))
            assertEquals(0f, block().getFloat(4620*8), 1e-5f)
            dsp.update(req.copy(bypass = true))
            block()
            val output = block()
            input.rewind()
            assertEquals(input, output)
            assertFalse(dsp.failed)
            p.configure(AudioFormat(16000, 1, C.ENCODING_PCM_16BIT))
            p.flush()
            val low = waitFor(req.copy(bands = listOf(EqBand(14000, 5))))
            assertEquals(16000, low.rate)
            assertEquals(0.0, low.boost, 0.0)
        } finally { p.reset(); dsp.close() }
    }

    @Test fun jniRejectsAliasesAndTruncationAndMeasuresBoundary() {
        val c = EqDesign.plain(MusicDsp.Request(true)).buffer
        val h = direct(1280)
        val input = direct(4)
        val out = direct(4)
        fun run(o: ByteBuffer, state: ByteBuffer) = SignalCore.process(input,o,4,2,2,48000,c,state)
        assertTrue(run(input,h) < 0)
        assertTrue(run(out,direct(300)) < 0)
        assertTrue(run(out,h.asReadOnlyBuffer()) < 0)
        repeat(500) { assertEquals(0L,run(out,h)) }
        val times = LongArray(4000) {
            val t = System.nanoTime()
            check(run(out,h) == 0L)
            System.nanoTime() - t
        }
        times.sort()
        android.util.Log.i("SF43Eq", "1 frame ns ${times[1999]},${times[3799]},${times[3959]},${times.last()}")
    }
}
