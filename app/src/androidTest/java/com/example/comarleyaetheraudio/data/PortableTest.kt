package com.example.comarleyaetheraudio.data

import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.example.comarleyaetheraudio.data.local.*
import com.example.comarleyaetheraudio.data.local.entity.*
import com.example.comarleyaetheraudio.testutil.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import java.io.File

class PortableTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val source = RoomTestLibrary()
    private val target = RoomTestLibrary()
    private val files = mutableListOf<File>()
    private fun track(id: Long, value: String) = testSong(id).copy(
        contentUri = Uri.fromFile(File.createTempFile("sfp", ".bin", context.cacheDir).apply {
            files.add(this)
            writeText(value)
        }).toString(), addedAtMs = id * 1000L, modifiedAtMs = id * 2000L)
    private suspend fun export(): ByteArray {
        val db = source.database
        db.musicDao().insertSongs(listOf(track(1, "a"), track(2, "b"), track(3, "c")))
        db.musicDao().insertFavorite(FavoriteSongEntity(2))
        val list = db.playlistDao().insertPlaylist(PlaylistEntity(name = "Ruta"))
        db.playlistDao().setPlaylistSongs(list, listOf(2, 3, 1))
        return PortableBackup(context, db).export()
    }
    @After fun close() { source.close(); target.close(); files.forEach { it.delete() } }

    @androidx.test.filters.SdkSuppress(minSdkVersion = 26)
    @Test fun authenticatedPortableRoundTrip() = runBlocking {
        val bytes = export()
        val phrase = java.util.UUID.randomUUID().toString()
        val sealed = CollectionEnvelope.seal(bytes, phrase)
        val verified = CollectionEnvelope.open(sealed, phrase)
        assertArrayEquals(bytes, verified)
        assertTrue(PortableBackup.isPortable(verified))
        sealed[sealed.lastIndex] = (sealed.last().toInt() xor 1).toByte()
        assertTrue(runCatching { CollectionEnvelope.open(sealed, phrase) }.isFailure)
    }

    @Test fun movedAndReordered() = runBlocking {
        val db = target.database
        db.musicDao().insertSongs(listOf(track(11, "b"), track(12, "a")))
        val copy = PortableBackup(context, db)
        val bytes = export()
        repeat(2) {
            val plan = copy.preview(bytes)
            assertEquals(1, plan.missing)
            assertEquals(setOf(11L, 12L), plan.matches.values.map { it.id }.toSet())
            copy.restore(plan, false, false, true)
        }
        target.reopen()
        val result = target.database
        val list = result.playlistDao().getAllPlaylists().first().single()
        assertEquals(listOf(11L, 12L), result.playlistDao().getSongIdsForPlaylist(list.id))
        assertTrue(result.musicDao().isFavorite(11))
        val song = result.musicDao().getAllSongsSnapshot().single { it.id == 11L }
        assertEquals(testSong(2).title, song.title)
        assertEquals(2000L, song.addedAtMs)
        assertEquals(22000L, song.modifiedAtMs)
    }

    @Test fun ambiguityDoesNotTransferFavorites() = runBlocking {
        val db = target.database
        db.musicDao().insertSongs(listOf(track(21, "b"), track(22, "b"), track(23, "a")))
        val copy = PortableBackup(context, db)
        val plan = copy.preview(export())
        assertEquals(1, plan.ambiguous)
        assertEquals(1, plan.missing)
        copy.restore(plan, false, false, false)
        assertTrue(db.musicDao().getFavoriteSongIds().first().isEmpty())
    }

    @Test fun changedAfterPreviewIsRejected() = runBlocking {
        val db = target.database
        db.musicDao().insertSongs(listOf(track(12, "b")))
        val copy = PortableBackup(context, db)
        val plan = copy.preview(export())
        files.first().writeText("different")
        assertTrue(runCatching { copy.restore(plan, false, false, true) }.isFailure)
        assertTrue(db.playlistDao().getAllPlaylists().first().isEmpty())
        assertFalse(db.musicDao().isFavorite(12))
    }
}
