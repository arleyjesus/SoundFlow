package com.example.comarleyaetheraudio.presentation

import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.comarleyaetheraudio.BuildConfig
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.search.SearchScreen
import com.example.comarleyaetheraudio.presentation.home.components.FavoritesBottomSheet
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
class SearchFlowTest {
    @get:Rule val ui = createComposeRule(
        effectContext = kotlinx.coroutines.test.StandardTestDispatcher()
    )

    private fun song(i: Int) = Song(i.toLong(), if (i == 0) "Páramo" else "Pulso $i",
        "Trío ${i % 519}", "Reflejos ${i % 233}", duration = 1000,
        contentUri = Uri.EMPTY, albumArtUri = null, size = 42, mimeType = "audio/mpeg")

    @Test fun favoritesRemoveAndEmpty() {
        val selected = mutableStateOf(listOf(song(0)))
        ui.setContent {
            MaterialTheme {
                FavoritesBottomSheet(selected.value, {}, {}, { selected.value = selected.value - it })
            }
        }
        ui.onNodeWithText("1 canción").assertExists()
        ui.onNodeWithContentDescription("Quitar Páramo de favoritos").performClick()
        ui.onNodeWithText("Páramo").assertDoesNotExist()
        ui.onNodeWithText("No has agregado canciones a tus favoritos.").assertExists()
    }

    @Test fun inputToDisplayedResult() {
        val large = InstrumentationRegistry.getArguments().getString("sf02Large") == "true"
        val sizes = if (large) listOf(1000, 10000, 50000) else listOf(1000)
        val data = mutableStateOf(emptyList<Song>())
        val selected = mutableListOf<Long>()
        ui.setContent { MaterialTheme { SearchScreen(data.value, onSongClick = { selected.add(it.id) }) } }
        val engines = mutableListOf("Literal", "Aproximada")
        if (BuildConfig.RUST_ENABLED) {
            assertTrue(sf.Lab.available)
            engines.add("Rust · JNI")
        }
        val resultRow = hasText("Páramo") and hasText("Trío 0") and hasClickAction()
        var active = "Literal"
        for (size in sizes) {
            val rows = List(size) { song(it) }
            ui.runOnIdle { data.value = rows }
            for (mode in engines) {
                if (mode != active) {
                    ui.onNodeWithText(active).performClick()
                    ui.onNodeWithText(mode).performClick()
                    active = mode
                }
                repeat(if (large) 4 else 1) { run ->
                    val text = if (mode == "Literal") "Páramo" else "paramu"
                    val input = ui.onNode(hasSetTextAction())
                    val start = SystemClock.elapsedRealtimeNanos()
                    input.performTextReplacement(text)
                    ui.waitUntil(90000L) {
                        ui.onAllNodes(resultRow).fetchSemanticsNodes().isNotEmpty()
                    }
                    ui.onNode(resultRow).assertIsDisplayed()
                    val ms = (SystemClock.elapsedRealtimeNanos() - start) / 1e6
                    Log.i("SF02BENCH", "$size,$mode,$run,$ms")
                    ui.onNode(resultRow).performClick()
                    ui.runOnIdle { assertEquals(0L, selected.last()) }
                    input.performTextClearance()
                    ui.waitForIdle()
                }
            }
        }
    }
}
