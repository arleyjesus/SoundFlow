package com.example.comarleyaetheraudio.data

import android.net.Uri
import com.example.comarleyaetheraudio.data.player.MediaCatalog
import androidx.test.platform.app.InstrumentationRegistry
import com.example.comarleyaetheraudio.data.local.*
import com.example.comarleyaetheraudio.domain.library.*
import com.example.comarleyaetheraudio.domain.model.Song
import org.junit.Assert.*
import org.junit.Test

class MediaLibraryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val song = Song(1, "Prueba", "Azul", "Sur", "Pop", "2026", duration = 8000L,
        contentUri = Uri.EMPTY, albumArtUri = null, size = 100, mimeType = "audio/flac")
    @Test fun dynamicRulesDoNotGuessDates() {
        val tracks = listOf(song, song.copy(id = 2, year = "1999"), song.copy(id = 3, artist = "Gris"))
        val plays = mapOf(1L to 3, 2L to 1)
        val times = mapOf(1L to 1000L)
        val choice = Rule(Shelf.OLD, "az", "pop", "2026", 3, true)
        assertEquals(choice, decodeRule(choice.encode()))
        assertEquals(listOf(song), choice.select(tracks, setOf(1L), plays, times, 31 * 86400000L))
        assertTrue(choice.select(tracks, emptySet(), plays, times, 31 * 86400000L).isEmpty())
        assertEquals(3L, Rule(Shelf.NONE).select(tracks, emptySet(), plays, times).single().id)
        assertEquals(1L, Rule(Shelf.RECENT).select(tracks, emptySet(), plays, times).single().id)
    }
    @Test fun pagedCatalogDoesNotForwardUris() {
        val source = song.copy(contentUri = Uri.parse("content://soundflow.test/folder/file"))
        val items = List(103) { source.copy(id = it + 1L) }
        val page = MediaCatalog.page(items, 1, 100)
        assertEquals(listOf("101", "102", "103"), page.map { it.mediaId })
        assertNull(page.first().localConfiguration)
        assertTrue(MediaCatalog.page(items, Int.MAX_VALUE, 100).isEmpty())
        val index = items.associateBy { it.id }
        assertEquals(source.contentUri, MediaCatalog.resolve("101", index)?.localConfiguration?.uri)
        assertNull(MediaCatalog.resolve("104", index))
        assertNull(MediaCatalog.resolve(source.contentUri.toString(), index))
    }
    @Test fun videosRejectNonDocuments() {
        val store = VideoStore(context)
        assertTrue(runCatching { store.add(Uri.parse("https://example.invalid/video.mp4")) }.isFailure)
        assertTrue(runCatching { store.add(Uri.parse("file:///not-authorized.mp4")) }.isFailure)
    }
    @Test fun videoSelectionsSurviveReopeningAndStayLocalToTheDocument() {
        val first = Uri.parse("content://soundflow.test/first")
        val other = Uri.parse("content://soundflow.test/other")
        val store = VideoStore(context)
        val track = com.example.comarleyaetheraudio.domain.playback.VideoAudio("es", "Pista 2", 1, "7")
        try {
            store.remember(first, 19482)
            store.selectSpeed(first, 1.25f)
            store.selectAudio(first, track)
            val reopened = VideoStore(context)
            assertEquals(track, reopened.audio(first))
            assertEquals(1.25f, reopened.speed(first), 0f)
            assertEquals(19482L, reopened.position(first))
            assertNull(reopened.audio(other))
            assertEquals(1f, reopened.speed(other), 0f)
        } finally {
            store.forget(first)
        }
        assertNull(store.audio(first))
        assertEquals(1f, store.speed(first), 0f)
        assertEquals(0L, store.position(first))
    }

    @Test fun resumeIsPerVideo() {
        val store = VideoStore(context)
        val a = Uri.parse("content://soundflow.test/test-a")
        val b = Uri.parse("content://soundflow.test/test-b")
        store.remember(a, 23811)
        assertEquals(23811L, VideoStore(context).position(a))
        assertEquals(0L, VideoStore(context).position(b))
        store.remember(a, -1)
        assertEquals(0L, store.position(a))
    }
}
