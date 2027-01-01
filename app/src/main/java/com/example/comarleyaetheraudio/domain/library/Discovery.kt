package com.example.comarleyaetheraudio.domain.library

import com.example.comarleyaetheraudio.domain.model.Song
import java.io.InputStream
import java.nio.charset.StandardCharsets

internal enum class Shelf(val label: String) {
    ADDED("Incorporadas"), TOP("Más escuchadas"), RECENT("Escuchadas hace poco"),
    NONE("Sin escuchas registradas"), OLD("Sin escuchar en 30 días"), INCOMPLETE("Datos incompletos")
}

internal data class Rule(
    val shelf: Shelf = Shelf.ADDED, val artist: String = "", val genre: String = "",
    val year: String = "", val minimum: Int = 0, val favorites: Boolean = false
) {
    fun select(songs: List<Song>, stars: Set<Long>, counts: Map<Long, Int>, last: Map<Long, Long>,
               now: Long = System.currentTimeMillis()): List<Song> {
        val result = songs.filter { s ->
            val heard = counts[s.id] ?: 0
            (!favorites || s.id in stars) && heard >= minimum &&
                s.artist.contains(artist.trim(), true) && s.genre.contains(genre.trim(), true) &&
                (year.isBlank() || s.year == year.trim()) && when (shelf) {
                    Shelf.TOP -> heard > 0
                    Shelf.RECENT -> s.id in last
                    Shelf.NONE -> heard == 0 && s.id !in last
                    Shelf.OLD -> last[s.id]?.let { now - it >= 30 * 86400000L } == true
                    Shelf.INCOMPLETE -> listOf(s.title, s.artist, s.album, s.genre, s.year).any {
                        it.isBlank() || it.startsWith("Desconocid", true) || it.equals("<unknown>", true)
                    }
                    Shelf.ADDED -> true
                }
        }
        return when (shelf) {
            Shelf.TOP -> result.sortedByDescending { counts[it.id] }
            Shelf.RECENT -> result.sortedByDescending { last[it.id] }
            Shelf.OLD -> result.sortedBy { last[it.id] }
            Shelf.ADDED -> result.sortedByDescending { it.addedAtMs }
            else -> result
        }
    }
}

internal data class PlaylistMatch(val ids: List<Long>, val missing: Int, val ambiguous: Int)

internal object M3u {
    private fun leaf(path: String) = path.substringAfterLast('/').substringAfterLast('\\').trim()
    fun encode(names: List<String>): ByteArray {
        require(names.size in 1..50000)
        return buildString {
            appendLine("#EXTM3U")
            names.forEach {
                val name = leaf(it)
                require(name.isNotBlank() && name.none(Char::isISOControl))
                appendLine("./$name")
                require(length <= 2_000_000)
            }
        }.toByteArray().also { require(it.size <= 2_000_000) }
    }

    fun match(input: InputStream, catalog: Map<Long, String>): PlaylistMatch {
        val bytes = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            require(n > 0 && bytes.size() + n <= 2_000_000)
            bytes.write(buf, 0, n)
        }
        val text = StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes.toByteArray()))
        val byName = catalog.entries.groupBy { leaf(it.value).lowercase() }
        val ids = linkedSetOf<Long>()
        var missing = 0
        var ambiguous = 0
        text.removePrefix("\uFEFF").lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
            .forEachIndexed { i, line ->
                require(i < 50000 && line.length <= 4096)
                val hits = if ("://" in line || line.startsWith("//")) null else byName[leaf(line).lowercase()]
                when (hits?.size) {
                    null, 0 -> missing++
                    1 -> ids.add(hits.single().key)
                    else -> ambiguous++
                }
            }
        return PlaylistMatch(ids.toList(), missing, ambiguous)
    }
}
