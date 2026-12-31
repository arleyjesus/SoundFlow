package com.example.comarleyaetheraudio.data.local.util

// File mutation deliberately retired. Tag edits use the transactional Room repository.
// This format-neutral reader also accepts legacy file paths for local ID3 lyrics.
internal fun readTagLyrics(file: java.io.File) =
    file.inputStream().buffered().use(com.example.comarleyaetheraudio.domain.playback.EmbeddedLyrics::read)
