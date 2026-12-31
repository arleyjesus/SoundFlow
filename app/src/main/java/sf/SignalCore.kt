package sf

/** Stable ABI for the one-shot file inspector. The player never depends on native loading. */
object SignalCore {
    val available by lazy { try { System.loadLibrary("soundflow_core"); true }
        catch (_: LinkageError) { false } catch (_: SecurityException) { false } }
    private external fun measure(samples: ShortArray, rate: Int, values: FloatArray): Int
    fun inspect(samples: ShortArray, rate: Int): FloatArray? {
        if (!available || rate !in 8000..384000 || samples.size !in 2048..32768 || samples.size % 2048 != 0) return null
        val out = FloatArray(35)
        return try { out.takeIf { measure(samples, rate, out) == 0 && out.all { it.isFinite() && it >= 0f } &&
            out[0] <= 1f && out[1] <= 1f && out[2] <= rate / 2f } } catch (_: LinkageError) { null }
    }
}
