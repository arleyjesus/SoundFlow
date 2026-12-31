package com.example.comarleyaetheraudio.domain.playback

import com.example.comarleyaetheraudio.domain.model.RepeatMode

/** An explicit, device-local bookmark. Never serializes paths, lyrics, art or playWhenReady. */
data class SavedQueue(val ids: List<Long>, val current: Long, val position: Long,
                      val shuffle: Boolean, val repeat: RepeatMode) {
    init {
        require(ids.size in 1..50000 && current in ids && ids.distinct().size == ids.size)
        require(position >= 0 && position < Long.MAX_VALUE / 1000)
    }

    fun encode(): String = "1|$current|$position|$shuffle|${repeat.name}|" + ids.joinToString(",")

    companion object {
        fun parse(raw: String?): SavedQueue? {
            if (raw == null || raw.length > 1_100_000) return null
            return try {
                val fields = raw.split('|', limit = 6)
                require(fields.size == 6 && fields[0] == "1")
                SavedQueue(fields[5].split(',', limit = 50001).map { it.toLong() }, fields[1].toLong(),
                    fields[2].toLong(), fields[3].toBooleanStrict(), RepeatMode.valueOf(fields[4]))
            } catch (_: IllegalArgumentException) { null }
        }
    }
}
