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

/** Local to the music service. No pointers, Activity, player or buffers are retained by the UI. */
internal class MusicDsp(val available: Boolean) {
    companion object {
        @Volatile var current: MusicDsp? = null
    }

    data class Request(val enabled: Boolean = false, val bypass: Boolean = false, val db: Int = 0) {
        init { require(db in -18..6) }
        val active = enabled && !bypass
        val gain = if (active) 10.0.pow(db / 20.0).toFloat() else 1f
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
        request = next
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
    private var gain = 1f
    private var target = 1f
    private var remaining = 0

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
        // No delayed samples. A seek/format discontinuity ends the previous ramp.
        remaining = 0
        gain = if (dsp.returning && !dsp.failed) dsp.request.gain else 1f
        target = gain
        dsp.returning = gain != 1f
    }

    override fun onReset() {
        gain = 1f
        target = 1f
        dsp.returning = false
        dsp.rate = 0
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
            dsp.rate = format.sampleRate
            dsp.width = width
            dsp.channels = channels
            dsp.lastPcm = now
            if (target != request.gain) {
                target = request.gain
                remaining = format.sampleRate / 50
            }
            val run = dsp.available && !dsp.failed && !dsp.android && (request.active || gain != 1f)
            if (run && frames > 0 && bytes % stride == 0) {
                val result = SignalCore.render(inputBuffer, out, bytes, channels, width, gain, target, remaining)
                if (result >= 0) {
                    if (frames >= remaining) {
                        gain = target
                        remaining = 0
                    } else {
                        gain += (target - gain) * frames / remaining
                        remaining -= frames
                    }
                    dsp.returning = gain != 1f
                    dsp.lastNative = now
                    dsp.blocks++
                    if (result > 0) dsp.clippedAt = now
                    inputBuffer.position(inputBuffer.position() + bytes)
                    out.limit(bytes)
                    return
                }
            }
            if (run) {
                // Do not keep retrying an invalid native call on every block.
                dsp.failed = true
                gain = 1f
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
