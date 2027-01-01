package com.example.comarleyaetheraudio.domain.playback

/** A Media3 group index is local to one preparation of one document. */
internal data class VideoAudio(val language: String, val label: String, val role: Int, val id: String)

/** Only supported tracks belong in available. Leave the default to Media3 on ambiguity. */
internal fun restoredAudioIndex(saved: VideoAudio?, available: List<VideoAudio>): Int? {
    if (saved == null) return null
    val compatible = available.indices.filter {
        val other = available[it]
        other.language == saved.language && other.label == saved.label && other.role == saved.role
    }
    return compatible.singleOrNull { available[it].id == saved.id }
        ?: compatible.singleOrNull()?.takeIf { saved.language.isNotBlank() || saved.label.isNotBlank() }
}

internal val videoSpeeds = listOf(.5f, 1f, 1.25f, 1.5f, 2f)
internal fun restoredSpeed(value: Float): Float = if (value in videoSpeeds) value else 1f
