package com.example.comarleyaetheraudio.data.local.util

import com.example.comarleyaetheraudio.domain.model.LyricLine
import com.example.comarleyaetheraudio.domain.playback.SyncedLyricsParser
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import java.io.File
import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract as Docs
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.domain.playback.EmbeddedLyrics
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.CancellationException

object LrcParser {
    data class LocalResult(val lines: List<LyricLine>, val error: String? = null)

    /** Only inspect siblings inside the tree the user selected. Document IDs are opaque. */
    private suspend fun sibling(resolver: ContentResolver, tree: Uri, audio: Uri): Uri? {
        if (tree.scheme != "content" || tree.authority != audio.authority ||
            !Docs.isTreeUri(tree)) return null
        val target = Docs.getDocumentId(audio)
        val queue = ArrayDeque<String>()
        queue.add(Docs.getTreeDocumentId(tree))
        val visited = HashSet<String>()
        var remaining = 100_000
        val context = currentCoroutineContext()
        while (queue.isNotEmpty()) {
            context.ensureActive()
            val dir = queue.removeFirst()
            if (!visited.add(dir)) continue
            val children = Docs.buildChildDocumentsUriUsingTree(tree, dir)
            val columns = arrayOf(Docs.Document.COLUMN_DOCUMENT_ID, Docs.Document.COLUMN_DISPLAY_NAME,
                Docs.Document.COLUMN_MIME_TYPE)
            var name: String? = null
            val files = mutableListOf<Pair<String, String>>()
            resolver.query(children, columns, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    if (--remaining < 0) throw java.io.IOException()
                    context.ensureActive()
                    val id = cursor.getString(0) ?: continue
                    val title = cursor.getString(1).orEmpty()
                    when {
                        id == target -> name = title
                        cursor.getString(2) == Docs.Document.MIME_TYPE_DIR -> queue.add(id)
                        title.endsWith(".lrc", true) -> files.add(title to id)
                    }
                }
            } ?: throw java.io.IOException()
            name?.let { title ->
                val wanted = title.substringBeforeLast('.') + ".lrc"
                val match = files.singleOrNull { it.first == wanted }
                    ?: files.singleOrNull { it.first.equals(wanted, true) }
                return match?.let { Docs.buildDocumentUriUsingTree(tree, it.second) }
            }
        }
        return null
    }

    suspend fun load(resolver: ContentResolver, song: Song): LocalResult {
        var error: String? = null
        suspend fun attempt(block: suspend () -> List<LyricLine>): List<LyricLine> {
            try {
                currentCoroutineContext().ensureActive()
                return block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: SecurityException) {
                error = "Vuelve a autorizar la carpeta desde Perfil."
            } catch (_: Exception) {
                if (error == null) error = "No se pudo leer la letra local."
            }
            return emptyList()
        }
        if (song.path.startsWith("/")) {
            val disk = attempt { parseLrcForSong(song.path) }
            if (disk.isNotEmpty()) return LocalResult(disk)
        }
        if (song.contentUri.scheme !in listOf("content", "file")) return LocalResult(emptyList(), error)
        val local = attempt {
            val lrc = sibling(resolver, Uri.parse(song.folderUri), song.contentUri)
                ?: return@attempt emptyList()
            val content = resolver.openInputStream(lrc)?.bufferedReader()?.use { it.readTextLimited() }
                ?: throw java.io.IOException()
            SyncedLyricsParser.parse(content).also {
                if (it.isEmpty()) error = "El LRC no tiene marcas válidas o supera el límite."
            }
        }
        if (local.isNotEmpty()) return LocalResult(local)
        val embedded = attempt {
            resolver.openInputStream(song.contentUri)?.buffered()?.use(EmbeddedLyrics::read)
                ?: throw java.io.IOException()
        }
        return LocalResult(embedded, error.takeIf { embedded.isEmpty() })
    }

    private fun parseLrcForSong(songPath: String): List<LyricLine> {
        // 1. Intentar leer archivo .lrc externo con el mismo nombre
        val lrcPath = songPath.substringBeforeLast(".") + ".lrc"
        val lrcFile = File(lrcPath)

        if (lrcFile.isFile && lrcFile.length() <= SyncedLyricsParser.MAX_CHARACTERS) {
            val content = try { lrcFile.reader().use { it.readTextLimited() } }
                catch (_: java.io.IOException) { "" }
                catch (_: SecurityException) { "" }
            val parsed = SyncedLyricsParser.parse(content)
            if (parsed.isNotEmpty()) return parsed
        }

        // 2. Intentar leer etiquetas ID3/USLT incrustadas dentro del propio archivo audio
        try {
            val audioFile = AudioFileIO.read(File(songPath))
            val tag = audioFile.tag
            if (tag != null) {
                val embeddedLyrics = tag.getFirst(FieldKey.LYRICS)
                if (embeddedLyrics.isNotBlank()) {
                    val parsed = SyncedLyricsParser.parse(embeddedLyrics)
                    if (parsed.isNotEmpty()) return parsed
                }
            }
        } catch (_: Exception) {
        }

        // 3. Si no hay letra local ni incrustada, retorna lista vacía (sin textos genéricos de prueba)
        return emptyList()
    }

    private fun java.io.Reader.readTextLimited(): String {
        val buffer = CharArray(SyncedLyricsParser.MAX_CHARACTERS + 1)
        var size = 0
        while (size < buffer.size) {
            val count = read(buffer, size, buffer.size - size)
            if (count < 0) break
            size += count
        }
        return if (size <= SyncedLyricsParser.MAX_CHARACTERS) String(buffer, 0, size) else ""
    }
}
