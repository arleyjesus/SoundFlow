package com.example.comarleyaetheraudio.presentation

import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.domain.model.LyricLine
import com.example.comarleyaetheraudio.presentation.playlist.AddSongsToPlaylistDialog
import com.example.comarleyaetheraudio.presentation.player.LyricsView
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
class PrismaExperienceTest {
    @get:Rule val ui = createComposeRule(
        effectContext = kotlinx.coroutines.test.StandardTestDispatcher()
    )

    @Test fun filteredSelectionRetainsHiddenIdsAndDeduplicates() {
        val songs = (1L..3L).map { Song(it, "Pulso $it", "Ensamble", "Prisma",
            duration = 90000, contentUri = Uri.EMPTY, albumArtUri = null, size = 0, mimeType = "audio/mpeg") }
        var result = emptyList<Long>()
        ui.setContent { MaterialTheme {
            AddSongsToPlaylistDialog(songs, listOf(1L, 1L), {}, { result = it })
        } }
        ui.onNode(hasSetTextAction()).performTextInput("3")
        ui.waitUntil(5000) { ui.onAllNodesWithText("Pulso 3").fetchSemanticsNodes().isNotEmpty() &&
            ui.onAllNodesWithText("Pulso 1").fetchSemanticsNodes().isEmpty() }
        ui.onNodeWithText("Pulso 3").performClick()
        ui.onNodeWithText("Guardar (2)").performClick()
        ui.runOnIdle { assertEquals(listOf(1L, 3L), result) }
    }

    @Test fun onlyTimedLinesCanSeek() {
        var offset = -1L
        ui.setContent { MaterialTheme {
            LyricsView(listOf(LyricLine(0L, "Inicio"), LyricLine(2000L, "Eco"), LyricLine(-1L, "Texto")),
                0L, onSeek = { offset = it })
        } }
        ui.onNodeWithText("Eco").performClick()
        ui.runOnIdle { assertEquals(2000L, offset) }
        ui.onNodeWithText("Texto").assertHasNoClickAction()
    }
}
