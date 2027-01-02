package com.example.comarleyaetheraudio.data.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import java.nio.ByteBuffer
import kotlin.math.pow
import sf.SignalCore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/** Local to the music service. No pointers, Activity, player or buffers are retained by the UI. */
internal class MusicDsp(val available: Boolean) {
    companion object {
        @Volatile var current: MusicDsp? = null
    }

    data class Request(val enabled: Boolean = false, val bypass: Boolean = false, val db: Int = 0,
        val bands: List<EqBand> = emptyList(), val auto: Boolean = false, val advanced: Boolean = false) {
        init { require(db in -18..6 && bands.size <= 8) }
        val active = enabled && !bypass
        val gain = if (active) 10.0.pow((if (auto) minOf(0, db) else db) / 20.0).toFloat() else 1f
        val plain = if (!active || bands.none { it.active }) EqDesign.plain(this) else null
        val profile get() = EqProfile(bands.ifEmpty { EqProfile.flat.bands }, db, auto)
    }

    // The producer never waits for filter design. Keep the previous bank at the same
    // rate while dragging. Publish only complete designs, never partial coefficients.
    private val dry = Request().plain!!
    private val changes = Channel<Unit>(Channel.CONFLATED)
    @Volatile private var prepared: EqDesign? = null
    private val worker by lazy {
        CoroutineScope(Dispatchers.Default).launch {
            for (signal in changes) {
                val next = request
                val hz = rate.takeIf { it > 0 } ?: 48000
                if (next.plain != null) continue
                val plan = EqDesign.prepare(next, hz)
                if (request === next && hz == (rate.takeIf { it > 0 } ?: 48000)) {
                    if (plan == null) failed = true else prepared = plan
                }
            }
        }
    }
    fun close() { changes.close() }

    fun formatChanged(hz: Int) {
        if (rate == hz) return
        rate = hz
        if (hz > 0 && request.plain == null) changes.trySend(Unit)
    }

    fun plan(req: Request, hz: Int): EqDesign =
        req.plain ?: prepared?.takeIf { it.rate == hz } ?: dry

    fun plot(req: Request): EqDesign? = plan(req, rate.takeIf { it > 0 } ?: 48000)
        .takeIf { it.request == req }

    var compareB = false
    var other = EqProfile.flat
    @Volatile var peak = 0f
    @Volatile var clipped = 0L
    @Volatile var transition = false
    @Volatile var applied: EqDesign? = null

    private fun schedule(next: Request) {
        if (next.plain == null) {
            worker.start()
            changes.trySend(Unit)
        } else prepared = null
    }

    @Volatile var request = Request()
        private set
    @Volatile var android = false
        private set
    @Volatile var playing = false
    @Volatile var unsupported = false
    @Volatile var failed = false
    @Volatile var rate = 0
    @Volatile var channels = 0
    @Volatile var width = 0
    @Volatile var lastPcm = 0L
    @Volatile var lastNative = 0L
    @Volatile var clippedAt = 0L
    @Volatile var blocks = 0L
    @Volatile var underruns = 0L
    @Volatile var processing = false
    @Volatile var returning = false
    @Volatile var probe: Probe? = null

    // Optional fixed-size recorder for instrumented tests. Disabled during normal use.
    class Probe {
        val nanos = LongArray(4096)
        val frames = IntArray(nanos.size)
        @Volatile var size = 0
        fun record(ns: Long, count: Int) {
            val i = size
            if (i < nanos.size) {
                frames[i] = count
                nanos[i] = ns
                size = i + 1
            }
        }
    }

    // Serialized only between the app's UI and the Android effects worker, never in queueInput.
    @Synchronized fun update(next: Request): Boolean {
        if (next.enabled && (!available || android || failed)) return false
        if (next == request) return true
        request = next
        schedule(next)
        return true
    }

    @Synchronized fun reserveAndroid(): Boolean {
        if (request.enabled || processing || returning) return false
        android = true
        return true
    }

    @Synchronized fun confirmAndroid(enabled: Boolean) { android = enabled }
}

@OptIn(UnstableApi::class)
internal class MusicRenderers(context: Context, private val dsp: MusicDsp) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(context: Context, enableFloatOutput: Boolean,
        enableAudioTrackPlaybackParams: Boolean): AudioSink =
        DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(enableFloatOutput)
            .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
            .setAudioProcessors(arrayOf(MusicProcessor(dsp)))
            .build()
}

/** The renderer owns this instance. Only flush commits the pending format. */
@OptIn(UnstableApi::class)
internal class MusicProcessor(private val dsp: MusicDsp) : BaseAudioProcessor() {
    private val history = directLe(1280)
    private fun clearHistory() {
        for (i in 0 until history.capacity() step 8) history.putLong(i, 0L)
        dsp.returning = false
        dsp.transition = false
        dsp.applied = null
        dsp.clipped = 0
        dsp.peak = 0f
    }

    override fun onConfigure(input: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val supported = input.channelCount in 1..2 && input.sampleRate in 8000..384000 &&
            (input.encoding == C.ENCODING_PCM_16BIT || input.encoding == C.ENCODING_PCM_FLOAT)
        dsp.unsupported = !supported
        if (!supported) dsp.lastNative = 0L
        return if (supported) input else AudioProcessor.AudioFormat.NOT_SET
    }

    override fun onFlush() {
        dsp.lastNative = 0
        dsp.lastPcm = 0
        dsp.clippedAt = 0
        clearHistory()
        dsp.formatChanged(inputAudioFormat.sampleRate.coerceAtLeast(0))
    }

    override fun onReset() {
        clearHistory()
        dsp.formatChanged(0)
        dsp.channels = 0
        dsp.width = 0
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (!inputBuffer.hasRemaining()) return
        val format = inputAudioFormat
        val channels = format.channelCount
        val width = if (format.encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val stride = channels * width
        val bytes = minOf(inputBuffer.remaining(), 65536)
        val out = replaceOutputBuffer(bytes)
        val probe = dsp.probe
        val started = if (probe == null) 0L else System.nanoTime()
        val frames = if (stride > 0) bytes / stride else 0
        dsp.processing = true
        try {
            val request = dsp.request
            val now = System.nanoTime()
            if (dsp.rate != format.sampleRate) dsp.formatChanged(format.sampleRate)
            dsp.width = width
            dsp.channels = channels
            dsp.lastPcm = now
            val plan = dsp.plan(request, format.sampleRate)
            val run = dsp.available && !dsp.failed && !dsp.android && (plan.request.active || dsp.returning)
            if (run && frames > 0 && bytes % stride == 0) {
                val result = SignalCore.process(inputBuffer, out, bytes, channels, width,
                    format.sampleRate, plan.buffer, history)
                if (result >= 0) {
                    dsp.returning = (result and (1L shl 56)) != 0L
                    dsp.transition = (result and (1L shl 57)) != 0L
                    dsp.applied = plan
                    dsp.peak = Float.fromBits(result.toInt())
                    val count = (result ushr 32) and 0xffffffL
                    dsp.lastNative = now
                    dsp.blocks++
                    if (count > 0) {
                        dsp.clippedAt = now
                        dsp.clipped += count
                    }
                    inputBuffer.position(inputBuffer.position() + bytes)
                    out.limit(bytes)
                    return
                }
            }
            if (run) {
                // Do not keep retrying an invalid native call on every block.
                dsp.failed = true
                clearHistory()
                dsp.returning = false
            }
            dsp.lastNative = 0L
            val limit = inputBuffer.limit()
            inputBuffer.limit(inputBuffer.position() + bytes)
            out.put(inputBuffer)
            inputBuffer.limit(limit)
            out.flip()
        } finally {
            dsp.processing = false
            if (probe != null) probe.record(System.nanoTime() - started, frames)
        }
    }
}
