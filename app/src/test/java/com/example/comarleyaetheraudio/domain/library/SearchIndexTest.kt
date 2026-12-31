package com.example.comarleyaetheraudio.domain.library

import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CancellationException

class SearchIndexTest {
    private val docs = listOf("Paramo azul", "Páramo", "Parimo", "A".repeat(512) + " Selva")
    private val index = SearchIndex(4) { SearchDocument(docs[it], "Niebla", "Río") }

    @Test fun exactBeforeSubstringBeforeTypos() {
        assertEquals(listOf(1,0,2), index.find("PÁRAMO", SearchField.ALL, SearchMode.KOTLIN).positions)
        assertEquals(listOf(1,0), index.find("parámo", SearchField.TITLE, SearchMode.LITERAL).positions)
        assertEquals(listOf(3), index.find("Selva", SearchField.TITLE, SearchMode.LITERAL).positions)
        assertTrue(index.find("Niebla", SearchField.ALBUM, SearchMode.LITERAL).positions.isEmpty())
        assertEquals(4, index.find("rio", SearchField.ALBUM, SearchMode.LITERAL).positions.size)
        assertEquals(4, index.find("nievla", SearchField.ARTIST, SearchMode.KOTLIN).positions.size)
    }
    @Test fun kotlinOnlyAndRebuild() {
        assertEquals(listOf(SearchMode.LITERAL, SearchMode.KOTLIN), SearchMode.entries.toList())
        assertEquals(2, index.find("parimo", SearchField.ALL, SearchMode.KOTLIN).positions.first())
        val next = SearchIndex(1) { SearchDocument("Renombrada", "", "") }
        assertTrue(next.find("paramo", SearchField.ALL, SearchMode.LITERAL).positions.isEmpty())
    }
    @Test(expected = CancellationException::class) fun cancelledWhileScanning() {
        var iterations = 0
        index.find("paramo", SearchField.ALL, SearchMode.KOTLIN) {
            if (++iterations == 2) throw CancellationException()
        }
    }
    @Test fun cacheSurvivesReorderWithoutReusingStaleOffsets() {
        val terms = SearchTerms(8)
        val alpha = terms.get("Árbol")
        val first = SearchIndex(2, cache = terms) { SearchDocument(listOf("Árbol", "Árboles")[it], "Sol", "") }
        assertSame(alpha, terms.get("Árbol"))
        val second = SearchIndex(2, cache = terms) { SearchDocument(listOf("Otro", "Árbol")[it], "Sol", "") }
        assertEquals(0, first.find("arbol", SearchField.TITLE, SearchMode.KOTLIN).positions.first())
        assertEquals(listOf(1), second.find("arbol", SearchField.TITLE, SearchMode.KOTLIN).positions)
        assertTrue(second.find("arboles", SearchField.TITLE, SearchMode.LITERAL).positions.isEmpty())
    }
}
