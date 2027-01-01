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
        assertTrue(runCatching { CollectionEnvelope.open(sealed, phrase.reversed()) }.isFailure)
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

    @Test fun newDuplicateAfterPreviewStopsImport() = runBlocking {
        val db = target.database
        db.musicDao().insertSongs(listOf(track(12, "b"), track(13, "other")))
        val other = files.last()
        val copy = PortableBackup(context, db)
        val plan = copy.preview(export())
        other.writeText("b")
        assertTrue(runCatching { copy.restore(plan, false, false, true) }.isFailure)
        assertTrue(db.playlistDao().getAllPlaylists().first().isEmpty())
        assertFalse(db.musicDao().isFavorite(12))
    }

    @Test fun interruptedPreviewLeavesExistingPlaylistAlone() = runBlocking {
        val db = target.database
        db.musicDao().insertSongs(listOf(track(12, "b"), track(13, "a")))
        val list = db.playlistDao().insertPlaylist(PlaylistEntity(name = "Local"))
        db.playlistDao().setPlaylistSongs(list, listOf(13))
        val bytes = export()
        val failure = runCatching {
            PortableBackup(context, db).preview(bytes) { _, _ -> throw kotlinx.coroutines.CancellationException() }
        }.exceptionOrNull()
        assertTrue(failure is kotlinx.coroutines.CancellationException)
        assertEquals(listOf(13L), db.playlistDao().getSongIdsForPlaylist(list))
        assertFalse(db.musicDao().isFavorite(12))
    }

    @Test fun retryAfterProfileCommitFailureIsIdempotent() = runBlocking {
        val db = target.database
        db.musicDao().insertSongs(listOf(track(12, "b"), track(13, "a")))
        val work = kotlinx.coroutines.SupervisorJob()
        val file = File(context.cacheDir, "restore-${java.util.UUID.randomUUID()}.preferences_pb")
        files.add(file)
        val store = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(
            scope = kotlinx.coroutines.CoroutineScope(work + kotlinx.coroutines.Dispatchers.IO)
        ) { file }
        val prefs = com.example.comarleyaetheraudio.data.repository.SettingsRepository(store)
        val normal = PortableBackup(context, db, prefs)
        val bytes = export()
        val broken = object : android.content.ContextWrapper(context) {
            override fun getSharedPreferences(name: String, mode: Int): android.content.SharedPreferences {
                val prefs = super.getSharedPreferences(name, mode)
                if (name != "audio_profiles") return prefs
                return object : android.content.SharedPreferences by prefs {
                    override fun edit() = object : android.content.SharedPreferences.Editor by prefs.edit() {
                        override fun commit() = false
                    }
                }
            }
        }
        val before = prefs.appearanceMap()
        val copy = PortableBackup(broken, db, prefs)
        val plan = copy.preview(bytes)
        val index = plan.matches.entries.single { it.value.id == 12L }.key
        val enriched = plan.copy(styles = before + ("oled" to "true"),
            tracks = plan.tracks.mapIndexed { i, t -> if (i == index) t.copy(plays = 12) else t })
        val prior = prefs.listeningCounts.first()[12L] ?: 0
        try {
            val failure = runCatching { copy.restore(enriched, true, true, true) }.exceptionOrNull()
            assertTrue(failure is PortableBackup.PartialRestore)
            assertTrue(db.musicDao().isFavorite(12))
            assertEquals("true", prefs.appearanceMap()["oled"])
            repeat(2) {
                val fresh = normal.preview(bytes)
                normal.restore(enriched.copy(matches = fresh.matches), true, true, true)
            }
            val playlist = db.playlistDao().getAllPlaylists().first().single()
            assertEquals(listOf(12L, 13L), db.playlistDao().getSongIdsForPlaylist(playlist.id))
            assertEquals(maxOf(12, prior), prefs.listeningCounts.first()[12L])
            assertEquals(2000L, db.musicDao().getAllSongsSnapshot().single { it.id == 12L }.addedAtMs)
        } finally {
            work.cancel()
            work.join()
        }
    }
}
