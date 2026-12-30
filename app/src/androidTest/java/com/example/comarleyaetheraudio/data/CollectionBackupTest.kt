package com.example.comarleyaetheraudio.data

import com.example.comarleyaetheraudio.data.local.CollectionBackup
import com.example.comarleyaetheraudio.data.local.entity.PlaylistEntity
import com.example.comarleyaetheraudio.testutil.RoomTestLibrary
import com.example.comarleyaetheraudio.testutil.testSong
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class CollectionBackupTest {
    @Test fun additiveRestoreTwiceAndRejectConflicts(): Unit = runBlocking {
        val fixture = RoomTestLibrary()
        try {
            val db = fixture.database
            val music = db.musicDao()
            val lists = db.playlistDao()
            val backup = CollectionBackup(db)
            music.insertSongs(listOf(testSong(1), testSong(2)))
            music.toggleFavorite(1)
            val original = PlaylistEntity(7, "Local")
            lists.insertPlaylist(original)
            lists.addSongToPlaylist(7, 1)
            val bytes = backup.export()
            assertFalse(String(bytes).contains("content://"))
            lists.deletePlaylistAndRelations(original)
            music.toggleFavorite(1)
            music.toggleFavorite(2)
            music.updateSongTags(1, "Editado", "Autor", "Álbum")
            assertEquals(1, backup.preview(bytes).lists)
            assertFalse(music.isFavorite(1))
            assertTrue(runCatching { backup.restore(bytes.copyOf(bytes.size - 1)) }.isFailure)
            assertTrue(runCatching { backup.restore(bytes.clone().apply { this[10] = 7 }) }.isFailure)
            assertFalse(music.isFavorite(1))
            repeat(2) { backup.restore(bytes) }
            assertEquals(listOf(1L, 2L), music.getFavoriteSongIds().first())
            assertEquals(listOf(1L), lists.getSongIdsForPlaylist(7))
            assertEquals(listOf(original), lists.getAllPlaylists().first())
            assertEquals("Editado", music.getAllSongsSnapshot().single { it.id == 1L }.title)
            music.toggleFavorite(1)
            lists.updatePlaylistName(7, "Nueva")
            assertTrue(runCatching { backup.restore(bytes) }.isFailure)
            assertFalse(music.isFavorite(1))
            lists.updatePlaylistName(7, "Local")
            music.insertSongs(listOf(testSong(1).copy(contentUri = "content://other/doc")))
            assertTrue(runCatching { backup.restore(bytes) }.isFailure)
            assertFalse(music.isFavorite(1))
        } finally { fixture.close() }
    }
}
