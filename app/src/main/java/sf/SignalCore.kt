package sf

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Stable ABI for the one-shot file inspector. The music processor also uses this library when explicitly enabled. */
object SignalCore {
    val available by lazy { try { System.loadLibrary("soundflow_core"); true }
        catch (_: LinkageError) { false } catch (_: SecurityException) { false } }
    // Both buffers are live only during this call. Only the processor owns output.
    private external fun pcm(source: java.nio.ByteBuffer, offset: Int, output: java.nio.ByteBuffer,
        bytes: Int, channels: Int, width: Int, from: Float, to: Float, rampFrames: Int): Int

    fun render(source: java.nio.ByteBuffer, output: java.nio.ByteBuffer, bytes: Int, channels: Int,
        width: Int, from: Float, to: Float, rampFrames: Int): Int {
        if (!source.isDirect || !output.isDirect || output.isReadOnly || output.position() != 0 ||
            source === output || bytes !in 1..65536 || bytes > source.remaining() || bytes > output.remaining() ||
            source.order() != java.nio.ByteOrder.LITTLE_ENDIAN || output.order() != java.nio.ByteOrder.LITTLE_ENDIAN ||
            !available) return -1
        return try { pcm(source, source.position(), output, bytes, channels, width, from, to, rampFrames) }
        catch (_: LinkageError) { -1 }
    }

    private external fun design(buffer: ByteBuffer, rate: Int): Int
    private external fun cascade(source: ByteBuffer, offset: Int, output: ByteBuffer, bytes: Int,
        channels: Int, width: Int, rate: Int, config: ByteBuffer, history: ByteBuffer): Long

    private fun ByteBuffer.valid() = isDirect && order() == ByteOrder.LITTLE_ENDIAN
    fun prepare(buffer: ByteBuffer, rate: Int): Boolean {
        if (!buffer.valid() || buffer.isReadOnly || buffer.limit() < 301 * 8 || !available) return false
        return try { design(buffer, rate) == 0 } catch (_: LinkageError) { false }
    }

    fun process(source: ByteBuffer, output: ByteBuffer, bytes: Int, channels: Int, width: Int,
        rate: Int, config: ByteBuffer, history: ByteBuffer): Long {
        if (!source.valid() || !output.valid() || !config.valid() || !history.valid() ||
            output.isReadOnly || history.isReadOnly || output.position() != 0 ||
            bytes !in 1..65536 || bytes > source.remaining() || bytes > output.remaining() ||
            config.limit() < 42 * 8 || history.limit() < 1280 || !available) return -1
        return try { cascade(source, source.position(), output, bytes, channels, width, rate, config, history) }
        catch (_: LinkageError) { -1 }
    }

    private external fun measure(samples: ShortArray, rate: Int, values: FloatArray): Int
    fun inspect(samples: ShortArray, rate: Int): FloatArray? {
        if (!available || rate !in 8000..384000 || samples.size !in 2048..32768 || samples.size % 2048 != 0) return null
        val out = FloatArray(35)
        return try { out.takeIf { measure(samples, rate, out) == 0 && out.all { it.isFinite() && it >= 0f } &&
            out[0] <= 1f && out[1] <= 1f && out[2] <= rate / 2f } } catch (_: LinkageError) { null }
    }
}
