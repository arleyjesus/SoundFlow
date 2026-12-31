package com.example.comarleyaetheraudio.data.player

import com.example.comarleyaetheraudio.domain.model.AudioEffectsState

/** Match every centre frequency before applying gain. Never bind settings to an ephemeral session ID. */
internal data class AudioProfile(
    val enabled: Boolean, val bass: Int, val virtualizer: Int, val bands: List<Pair<Int, Int>>
) {
    fun encode() = listOf("1", enabled, bass, virtualizer, bands.joinToString(",") { "${it.first}:${it.second}" }).joinToString("|")

    fun compatible(state: AudioEffectsState) = state.hasEffects && state.errorMessage == null &&
        state.bands.map { it.frequencyHz } == bands.map { it.first } &&
        state.bassAvailable == (bass >= 0) && state.virtualizerAvailable == (virtualizer >= 0) &&
        bands.all { it.second in state.minBandLevelMb..state.maxBandLevelMb }

    companion object {
        fun from(state: AudioEffectsState) = AudioProfile(state.enabled,
            if (state.bassAvailable) state.bassStrength else -1,
            if (state.virtualizerAvailable) state.virtualizerStrength else -1,
            state.bands.map { it.frequencyHz to it.levelMb })

        fun parse(text: String?): AudioProfile? {
            if (text == null || text.length !in 8..4096) return null
            return try {
                val a = text.split('|')
                require(a.size == 5 && a[0] == "1")
                val bands = if (a[4].isEmpty()) emptyList() else a[4].split(',').map {
                    val pair = it.split(':')
                    require(pair.size == 2 && pair[0].toInt() > 0)
                    pair[0].toInt() to pair[1].toInt()
                }
                require(a[2].toInt() in -1..1000 && a[3].toInt() in -1..1000)
                AudioProfile(a[1].toBooleanStrict(), a[2].toInt(), a[3].toInt(), bands)
            } catch (_: IllegalArgumentException) { null }
        }
    }
}
