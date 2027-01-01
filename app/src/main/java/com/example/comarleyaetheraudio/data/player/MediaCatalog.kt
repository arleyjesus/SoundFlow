package com.example.comarleyaetheraudio.data.player

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.example.comarleyaetheraudio.domain.model.Song

/** Resolve opaque IDs against a current snapshot. External rows never expose file or artwork URIs. */
internal object MediaCatalog {
    fun playable(song: Song) = MediaItem.Builder()
        .setMediaId(song.id.toString())
        .setUri(song.contentUri)
        .setMediaMetadata(metadata(song).setArtworkUri(song.albumArtUri?.takeUnless { it == song.contentUri }).build())
        .build()

    private fun metadata(song: Song) = MediaMetadata.Builder().setTitle(song.title)
        .setArtist(song.artist).setAlbumTitle(song.album)

    fun page(songs: List<Song>, page: Int, size: Int): List<MediaItem> {
        require(page >= 0 && size in 1..100)
        val start = page.toLong() * size
        if (start >= songs.size) return emptyList()
        return songs.subList(start.toInt(), minOf(start + size, songs.size.toLong()).toInt()).map {
            MediaItem.Builder().setMediaId(it.id.toString()).setMediaMetadata(
                metadata(it).setIsPlayable(true).setIsBrowsable(false).build()
            ).build()
        }
    }

    fun resolve(id: String, snapshot: Map<Long, Song>): MediaItem? {
        val key = id.toLongOrNull()?.takeIf { it > 0 && it.toString() == id } ?: return null
        return snapshot[key]?.takeIf { it.id == key }?.let(::playable)
    }
}
