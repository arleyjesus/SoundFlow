package com.example.comarleyaetheraudio.data

import android.os.SystemClock
import android.util.Log
import org.junit.Test
import org.junit.Assert.*
import kotlin.math.*
import sf.SignalCore

/** Independent radix-2 reference, confined to androidTest. Both paths include the 32 bands. */
class SpectrumParityTest {
    private val n = 2048
    private val hann = DoubleArray(n) { .5 - .5 * cos(2 * PI * it / n) }
    private val cosines = DoubleArray(n / 2) { cos(-2 * PI * it / n) }
    private val sines = DoubleArray(n / 2) { sin(-2 * PI * it / n) }

    private fun reference(data: ShortArray): FloatArray {
        val re = DoubleArray(n)
        val im = DoubleArray(n)
        val power = DoubleArray(n / 2 + 1)
        var energy = 0.0
        val result = FloatArray(35)
        for (base in data.indices step n) {
            for (i in 0 until n) {
                val j = Integer.reverse(i) ushr 21
                val x = data[base + i] / 32768.0
                result[0] = max(result[0], abs(x).toFloat())
                energy += x*x
                re[j] = hann[i]*x
                im[j] = 0.0
            }
            var half = 1
            while (half < n) {
                val stride = n / (2*half)
                for (p in 0 until n step 2*half) for (k in 0 until half) {
                    val a = p+k
                    val b = a+half
                    val c = cosines[stride*k]
                    val s = sines[stride*k]
                    val x = re[b]*c-im[b]*s
                    val y = re[b]*s+im[b]*c
                    re[b] = re[a]-x
                    im[b] = im[a]-y
                    re[a] += x
                    im[a] += y
                }
                half *= 2
            }
            for (i in power.indices) power[i] += re[i]*re[i]+im[i]*im[i]
        }
        result[1] = sqrt(energy/data.size).toFloat()
        var best = 0f
        for (i in 1..n/2) {
            val mag = (sqrt(power[i]/(data.size/n)) * (if (i==n/2) 2 else 4)/n).toFloat()
            val band = 3 + (log2(i.toDouble())*3.2).toInt().coerceAtMost(31)
            result[band] = max(result[band], mag)
            if (mag > best) {
                best = mag
                result[2] = i * 48000f / n
            }
        }
        return result
    }

    @Test fun compareWholeOperation() {
        for (frames in listOf(1, 4, 16)) {
            val pcm = ShortArray(frames*n) { (sin(2*PI*it/32)*16500 + cos(2*PI*it/9)*5400).roundToInt().toShort() }
            val expected = reference(pcm)
            val samples = Array(2) { LongArray(25) }
            for (round in -5 until 25) for (step in 0..1) {
                val path = (round + step) and 1
                val start = SystemClock.elapsedRealtimeNanos()
                val actual = if (path == 0) reference(pcm) else requireNotNull(SignalCore.inspect(pcm, 48000))
                val took = SystemClock.elapsedRealtimeNanos() - start
                assertArrayEquals(expected, actual, .00005f)
                if (round >= 0) samples[path][round] = took
            }
            samples.forEachIndexed { i, times ->
                Log.i("SF03FFT", "$frames,${if (i == 0) "Kotlin" else "RustJNI"},${times.joinToString(",")}")
            }
        }
    }
}
