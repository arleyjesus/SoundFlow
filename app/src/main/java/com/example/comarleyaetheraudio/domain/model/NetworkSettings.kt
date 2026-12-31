package com.example.comarleyaetheraudio.domain.model

/** Optional online features; only saved opt-ins may send song or artist names. */
data class NetworkSettings(
    val artistImages: Boolean = false,
    val lyrics: Boolean = false,
    val updates: Boolean = true
)

enum class NetworkFeature { ARTIST_IMAGES, LYRICS, UPDATES }
