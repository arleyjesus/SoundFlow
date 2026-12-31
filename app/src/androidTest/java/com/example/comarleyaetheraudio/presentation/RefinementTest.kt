package com.example.comarleyaetheraudio.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.domain.library.LibraryOrder
import com.example.comarleyaetheraudio.domain.model.Playlist
import com.example.comarleyaetheraudio.presentation.components.dialogs.CreatePlaylistDialog
import com.example.comarleyaetheraudio.presentation.library.LibraryToolbar
import com.example.comarleyaetheraudio.presentation.search.SearchCategories
import com.example.comarleyaetheraudio.presentation.search.SearchCategory
import com.example.comarleyaetheraudio.presentation.settings.StylePicker
import com.example.comarleyaetheraudio.ui.theme.PrismaStyle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RefinementTest {
    @get:Rule val compose = createComposeRule()

    @Test fun validatesNamesAndCommitsTrimmedNameFromKeyboard() {
        val saved = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                CreatePlaylistDialog(listOf(Playlist(1, "Mar")), onDismiss = {}) { saved.add(it) }
            }
        }
        val field = compose.onNode(hasSetTextAction())
        compose.onNodeWithText("Crear").assertIsNotEnabled()
        field.performTextInput("   ")
        field.performImeAction()
        field.performTextReplacement(" MAR ")
        compose.onNodeWithText("Crear").assertIsNotEnabled()
        field.performTextReplacement("  Horizonte  ")
        compose.onNodeWithText("Crear").assertIsEnabled()
        field.performImeAction()
        compose.runOnIdle { assertEquals(listOf("Horizonte"), saved) }
    }

    @Test fun fixedToolbarDoesNotReflowWithLongStats() {
        var stats by mutableStateOf("1 canción · 2 min")
        var filtered by mutableStateOf(false)
        var order by mutableStateOf(LibraryOrder.ADDED_NEWEST)
        compose.setContent {
            Box(Modifier.width(320.dp)) {
                LibraryToolbar(stats, filtered, order, { filtered = true }, { order = it })
            }
        }
        val left = compose.onNodeWithTag("library_filters")
        val right = compose.onNodeWithTag("library_order")
        val top = left.getUnclippedBoundsInRoot().top
        val height = right.getUnclippedBoundsInRoot().bottom
        compose.runOnIdle { stats = "50000 canciones · 4166 h 40 min" }
        right.performClick()
        compose.onNodeWithText("Artista A–Z").performClick()
        left.performClick()
        compose.onNodeWithText("Filtros activos").assertExists()
        assertEquals(top, right.getUnclippedBoundsInRoot().top)
        assertEquals(height, right.getUnclippedBoundsInRoot().bottom)
        compose.runOnIdle { assertEquals(LibraryOrder.ARTIST, order) }
    }

    @Test fun everyStyleCanBeSelectedWithLargeText() {
        var selected by mutableStateOf(PrismaStyle.ORIGINAL)
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                Column(Modifier.width(300.dp).verticalScroll(rememberScrollState())) {
                    StylePicker(null, selected) { selected = it }
                }
            }
        }
        PrismaStyle.entries.forEach { style ->
            compose.onNodeWithText(style.label).performScrollTo().assertIsDisplayed().performClick()
            compose.onNodeWithText(style.label).assertIsSelected()
            compose.runOnIdle { assertEquals(style, selected) }
        }
    }

    @Test fun categoriesRemainSelectableInNarrowWindows() {
        var category by mutableStateOf(SearchCategory.ALL)
        compose.setContent {
            Box(Modifier.width(224.dp)) { SearchCategories(category) { category = it } }
        }
        for (option in SearchCategory.entries.reversed()) {
            compose.onNodeWithText(option.label).performScrollTo().performClick().assertIsSelected()
            compose.runOnIdle { assertEquals(option, category) }
        }
    }
}
