package com.example.comarleyaetheraudio.data.local.util

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.SystemClock
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.nio.ByteOrder
import sf.SignalCore

data class SignalReport(val hz: Int, val samples: Int, val values: FloatArray, val startUs: Long)

/** On-demand first-channel PCM snapshot. Never attaches to, or changes, the playing session. */
object SignalReader {
    private val gate = Mutex()

    suspend fun read(context: Context, uri: Uri, seekMs: Long = 0): SignalReport? = withContext(Dispatchers.IO) {
        gate.withLock {
            if (!SignalCore.available || uri.scheme !in setOf("content","file")) return@withLock null
            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            try {
                extractor.setDataSource(context.applicationContext, uri, null)
                val track = (0 until extractor.trackCount).firstOrNull {
                    extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
                } ?: return@withLock null
                val format = extractor.getTrackFormat(track)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withLock null
                extractor.selectTrack(track)
                if (seekMs > 0) extractor.seekTo(Math.multiplyExact(seekMs, 1000), MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                var startUs = 0L
                val player = MediaCodec.createDecoderByType(mime)
                codec = player
                player.configure(format, null, null, 0)
                player.start()
                val info = MediaCodec.BufferInfo()
                val data = ShortArray(32768)
                var count = 0
                var rate = 0
                var ended = false
                val deadline = SystemClock.elapsedRealtime() + 5000
                while (count < data.size && SystemClock.elapsedRealtime() < deadline) {
                    currentCoroutineContext().ensureActive()
                    if (!ended) {
                        val i = player.dequeueInputBuffer(5000)
                        if (i >= 0) {
                            val buf = requireNotNull(player.getInputBuffer(i))
                            buf.clear()
                            val n = extractor.readSampleData(buf,0)
                            if (n < 0) {
                                player.queueInputBuffer(i,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                ended = true
                            } else {
                                player.queueInputBuffer(i,0,n,extractor.sampleTime,0)
                                extractor.advance()
                            }
                        }
                    }
                    val index = player.dequeueOutputBuffer(info,5000)
                    if (index < 0) continue
                    try {
                        if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                            if (count == 0) startUs = info.presentationTimeUs.coerceAtLeast(0)
                            val fmt = player.getOutputFormat(index)
                            if (fmt.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                                fmt.getInteger(MediaFormat.KEY_PCM_ENCODING) != AudioFormat.ENCODING_PCM_16BIT) return@withLock null
                            val channels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            val hz = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            if (channels !in 1..32 || (rate != 0 && hz != rate)) return@withLock null
                            rate = hz
                            val buffer = requireNotNull(player.getOutputBuffer(index)).order(ByteOrder.nativeOrder())
                            buffer.position(info.offset)
                            buffer.limit(info.offset + info.size)
                            val samples = buffer.asShortBuffer()
                            for (i in 0 until samples.limit() / channels) {
                                if (count == data.size) break
                                data[count++] = samples[i * channels]
                            }
                        }
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                    } finally { player.releaseOutputBuffer(index,false) }
                }
                currentCoroutineContext().ensureActive()
                val length = count / 2048 * 2048
                SignalCore.inspect(data.copyOf(length), rate)?.let { SignalReport(rate, length, it, startUs) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { null }
            finally { try { codec?.release() } finally { extractor.release() } }
        }
    }
}
