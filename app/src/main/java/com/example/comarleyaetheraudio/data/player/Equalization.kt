package com.example.comarleyaetheraudio.data.player

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.pow
import sf.SignalCore

// Explicit wire IDs are shared with Rust and the v1 profile format.
internal enum class Filter(val id: Int, val title: String) {
    BELL(0, "Campana"), LOW(1, "Estante grave"), HIGH(2, "Estante agudo"),
    HP(3, "Pasaaltos"), LP(4, "Pasabajos"), NOTCH(5, "Muesca");
    val hasGain get() = id <= 2
    val maxQ get() = if (this == LOW || this == HIGH) 1f else 10f
}

internal data class EqBand(val hz: Int, val db: Int = 0, val q: Float = 0.71f,
    val type: Filter = Filter.BELL, val on: Boolean = true) {
    init {
        require(hz in 20..20000 && db in -12..12 && q in 0.25f..type.maxQ)
        require(type.hasGain || db == 0)
    }
    val active get() = on && (!type.hasGain || db != 0)
}

internal data class EqProfile(val bands: List<EqBand>, val db: Int = 0, val auto: Boolean = false) {
    init { require(bands.size in 1..8 && db in -18..6) }
    fun encode() = "1|$db|$auto|" + bands.joinToString("|") {
        "${it.type.id},${it.hz},${it.db},${it.q},${it.on}"
    }

    companion object {
        fun parse(raw: String?): EqProfile? = runCatching {
            require(raw != null && raw.length <= 512)
            val fields = raw.split('|')
            require(fields.size in 4..11 && fields.first() == "1")
            EqProfile(fields.drop(3).map { token ->
                val t = token.split(',')
                require(t.size == 5)
                EqBand(t[1].toInt(), t[2].toInt(), t[3].toFloat(),
                    Filter.entries.first { it.id == t[0].toInt() }, t[4].toBooleanStrict())
            }, fields[1].toInt(), fields[2].toBooleanStrict())
        }.getOrNull()

        private fun preset(trim: Int, vararg gains: Int) =
            EqProfile(listOf(60, 230, 910, 3600, 8000, 14000).mapIndexed { i, f ->
                EqBand(f, gains.getOrElse(i) { 0 })
            }, trim)
        val flat = preset(0)
        val stock = linkedMapOf("Plano" to flat, "Graves" to preset(-4, 3, 1),
            "Voces" to preset(-3, -1, -1, 1, 2), "Claridad" to preset(-3, 0, -1, 0, 1, 2),
            "Cálido" to preset(-3, 1, 2, 0, 0, -1, -1))
    }
}

internal fun directLe(bytes: Int): ByteBuffer = ByteBuffer.allocateDirect(bytes).order(ByteOrder.LITTLE_ENDIAN)
internal fun upperHz(rate: Int) = minOf(20000, (rate * 0.49).toInt())

/** Immutable after publication. The plot is the tail of the same native design used by queueInput. */
internal class EqDesign private constructor(val request: MusicDsp.Request, val rate: Int,
    val buffer: ByteBuffer, val boost: Double, val preamp: Double, val curve: List<Float>) {
    companion object {
        fun plain(req: MusicDsp.Request): EqDesign {
            val db = when {
                !req.active -> 0
                req.auto -> minOf(req.db, 0)
                else -> req.db
            }
            return EqDesign(req, 0, directLe(42 * 8).putDouble(0, 10.0.pow(db / 20.0)),
                0.0, db.toDouble(), listOf(db.toFloat(), db.toFloat()))
        }

        fun prepare(req: MusicDsp.Request, rate: Int): EqDesign? {
            val bands = req.bands.filter { it.active && it.hz <= upperHz(rate) }
            val buf = directLe(301 * 8)
            val words = buf.asDoubleBuffer()
            words.put(req.db.toDouble()).put(if (req.auto) 1.0 else 0.0).put(bands.size.toDouble())
            for (b in bands) words.put(b.type.id.toDouble()).put(b.hz.toDouble())
                .put(b.db.toDouble()).put(b.q.toDouble())
            if (!SignalCore.prepare(buf, rate)) return null
            return EqDesign(req, rate, buf, words[42], words[43], List(257) { words[44 + it].toFloat() })
        }
    }
}
