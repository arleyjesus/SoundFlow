package com.example.comarleyaetheraudio.domain.library

import java.text.Normalizer
import java.util.Locale

enum class SearchMode(val label: String) { LITERAL("Literal"), KOTLIN("Aproximada"), RUST("Rust · JNI") }
enum class SearchField { ALL, TITLE, ARTIST, ALBUM }
data class SearchResult(val positions: List<Int>, val mode: SearchMode)
data class SearchDocument(val title: String, val artist: String, val album: String)

private val marks = Regex("\\p{M}+")
private val words = Regex("[\\p{L}\\p{N}]+")
private fun fold(value: String) = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    .replace(marks, "").trim()

/** Screen lifetime. Only immutable, normalized terms survive between library revisions.
 * Dictionary offsets belong exclusively to each completed index. */
class SearchTerms(private val capacity: Int = 60000) {
    internal class Terms(val text: String, val tokens: List<String>)
    private val cache = object : LinkedHashMap<String, Terms>(256, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Terms>?) = size > capacity
    }
    @Synchronized internal fun get(raw: String): Terms {
        cache[raw]?.let { return it }
        val text = fold(raw)
        val result = Terms(text, words.findAll(text).take(96).map { it.value }
            .filter { it.codePointCount(0, it.length) in 2..32 }.toList())
        if (raw.length <= 512) cache[raw] = result
        return result
    }
}

/** Reuse repeated artists, titles and albums within each snapshot too. */
class SearchIndex(size: Int, check: () -> Unit = {}, cache: SearchTerms = SearchTerms(),
                  source: (Int) -> SearchDocument) {
    private class Field(val text: String, val tokens: IntArray)
    private val dictionary = ArrayList<IntArray>()
    private val rows: Array<Array<Field>>

    init {
        val ids = HashMap<String, Int>()
        val shared = HashMap<String, Field>()
        fun field(raw: String): Field = shared.getOrPut(raw) {
            val terms = cache.get(raw)
            Field(terms.text, IntArray(terms.tokens.size) { i ->
                val term = terms.tokens[i]
                ids.getOrPut(term) {
                    dictionary.add(term.codePoints().toArray())
                    dictionary.lastIndex
                }
            })
        }
        rows = Array(size) { i ->
            if (i % 64 == 0) check()
            val doc = source(i)
            arrayOf(field(doc.title), field(doc.artist), field(doc.album))
        }
        check()
    }

    fun find(raw: String, field: SearchField, requested: SearchMode,
             check: () -> Unit = {}): SearchResult {
        check()
        val q = fold(raw)
        var mode = if (requested == SearchMode.RUST && !sf.Lab.available) SearchMode.KOTLIN else requested
        if (q.isEmpty()) return SearchResult(emptyList(), mode)
        val fuzzy = mode != SearchMode.LITERAL && q.codePointCount(0, q.length) in 3..32 && words.matches(q)
        val scores = if (fuzzy) IntArray(dictionary.size) else IntArray(0)
        val query = if (fuzzy) q.codePoints().toArray() else IntArray(0)
        val scratch = IntArray(33)
        for (start in scores.indices step 512) {
            check()
            val end = minOf(start + 512, dictionary.size)
            if (mode == SearchMode.RUST) {
                var n = query.size + 1
                for (i in start until end) n += dictionary[i].size + 1
                val input = IntArray(n)
                var p = 0
                fun append(word: IntArray) {
                    input[p++] = word.size
                    word.copyInto(input, p)
                    p += word.size
                }
                append(query)
                for (i in start until end) append(dictionary[i])
                val out = IntArray(end - start)
                val ok = try { sf.Lab.run(1, input, out) >= 0 && out.all { it in 0..3 } }
                    catch (_: LinkageError) { false }
                if (ok) {
                    out.copyInto(scores, start)
                    continue
                }
                mode = SearchMode.KOTLIN
            }
            for (i in start until end) scores[i] = distance(query, dictionary[i], scratch)
        }
        val ranks = Array(4) { ArrayList<Int>() }
        val threshold = if (query.size >= 7) 2 else 1
        val range = if (field == SearchField.ALL) 0..2 else (field.ordinal - 1)..(field.ordinal - 1)
        rows.forEachIndexed { i, fields ->
            if (i % 64 == 0) check()
            var rank = 4
            for (j in range) {
                val f = fields[j]
                if (f.text == q) { rank = 0; break }
                if (q in f.text) rank = 1
                if (fuzzy && rank > 1) for (id in f.tokens) {
                    if (scores[id] <= threshold) rank = minOf(rank, 1 + scores[id])
                }
            }
            if (rank < 4) ranks[rank].add(i)
        }
        check()
        return SearchResult(ranks.flatMap { it }, mode)
    }

    private fun distance(a: IntArray, b: IntArray, row: IntArray): Int {
        if (kotlin.math.abs(a.size - b.size) > 2) return 3
        for (j in 0..b.size) row[j] = j
        for (i in a.indices) {
            var diagonal = row[0]
            row[0] = i + 1
            var best = row[0]
            for (j in b.indices) {
                val old = row[j + 1]
                row[j + 1] = minOf(1 + minOf(old, row[j]), diagonal + if (a[i] == b[j]) 0 else 1)
                best = minOf(best, row[j + 1])
                diagonal = old
            }
            if (best > 2) return 3
        }
        return row[b.size].coerceAtMost(3)
    }
}
