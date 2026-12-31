package com.example.comarleyaetheraudio.data.local.util

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.example.comarleyaetheraudio.data.local.entity.SongEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException

class FolderScanner(private val context: Context) {

    suspend fun scanFolderUri(
        folderUri: Uri,
        folderName: String,
        existingSongs: List<SongEntity> = emptyList(),
        existingOnly: Boolean = false
    ): List<SongEntity> = withContext(Dispatchers.IO) {
        val songEntities = mutableListOf<SongEntity>()
        val existingByIdentity = existingSongs.associateBy { songIdentity(it.contentUri) }
        val scanContext = currentCoroutineContext()
        val rootDocument = DocumentFile.fromTreeUri(context, folderUri)
            ?: throw IllegalArgumentException("Carpeta SAF no valida")
        if (!rootDocument.exists() || !rootDocument.isDirectory || !rootDocument.canRead()) {
            throw SecurityException("No se puede leer la carpeta seleccionada")
        }
        val visitedDirectories = hashSetOf<SongIdentity>()

        data class Child(val uri: Uri, val type: String?, val name: String?, val size: Long?, val modified: Long?)
        fun listChildren(dir: DocumentFile): List<Child> {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                dir.uri, DocumentsContract.getDocumentId(dir.uri)
            )
            val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_SIZE, DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            val cursor = context.contentResolver.query(childrenUri, columns, null, null, null)
                ?: throw IOException("El proveedor no pudo listar la carpeta")
            return cursor.use {
                val children = mutableListOf<Child>()
                val indices = columns.map(it::getColumnIndex)
                fun number(i: Int) = indices[i].takeIf { col -> col >= 0 && !it.isNull(col) }
                    ?.let { col -> it.getString(col)?.toLongOrNull() }
                val now = System.currentTimeMillis()
                while (it.moveToNext()) {
                    scanContext.ensureActive()
                    val uri = DocumentsContract.buildDocumentUriUsingTree(dir.uri, it.getString(indices[0]))
                    val doc by lazy { DocumentFile.fromSingleUri(context, uri) }
                    val type = if (indices[1] >= 0) it.getString(indices[1]) else doc?.type
                    val name = if (indices[2] >= 0) it.getString(indices[2]) else doc?.name
                    children.add(Child(uri, type, name, number(3), number(4)?.takeIf { ms -> ms in 1..now }))
                }
                children
            }
        }

        // Recorrido recursivo seguro para escanear carpetas y subcarpetas
        fun traverseDirectory(dir: DocumentFile) {
            scanContext.ensureActive()
            if (!visitedDirectories.add(songIdentity(dir.uri.toString()))) return
            if (!dir.canRead()) throw SecurityException("No se puede leer una subcarpeta")
            val files = listChildren(dir)
            for (file in files) {
                scanContext.ensureActive()
                if (file.type == DocumentsContract.Document.MIME_TYPE_DIR) {
                    traverseDirectory(DocumentFile.fromSingleUri(context, file.uri)
                        ?: throw IOException("Subcarpeta no disponible"))
                } else if (isAudioFile(file.type, file.name)) {
                    val fileUri = file.uri
                    val existing = existingByIdentity[songIdentity(fileUri.toString())]
                    if (existing != null) {
                        // El DAO vuelve a comprobar identidad y pertenencia en su transaccion.
                        // Usar la URI leida permite detectar solapamientos sin reabrir metadatos.
                        songEntities.add(existing.copy(
                            contentUri = fileUri.toString(),
                            folderUri = folderUri.toString(),
                            folderName = folderName,
                            modifiedAtMs = file.modified
                        ))
                        continue
                    }
                    if (existingOnly) continue
                    val metadata = extractMetadata(context, fileUri, file.name ?: "Desconocido")

                    songEntities.add(
                        SongEntity(
                            title = metadata.title,
                            artist = metadata.artist,
                            album = metadata.album,
                            genre = metadata.genre,
                            year = metadata.year,
                            trackNumber = metadata.trackNumber,
                            duration = metadata.duration,
                            contentUri = fileUri.toString(),
                            albumArtUri = fileUri.toString(), // ExoPlayer y CoverCacheManager extraen la portada directamente del Uri
                            size = file.size ?: 0L,
                            mimeType = file.type ?: "audio/*",
                            bitrate = metadata.bitrate,
                            sampleRate = metadata.sampleRate,
                            isHiRes = metadata.isHiRes,
                            path = fileUri.toString(),
                            folderUri = folderUri.toString(),
                            folderName = folderName,
                            modifiedAtMs = file.modified
                        )
                    )
                }
            }
        }

        traverseDirectory(rootDocument)
        scanContext.ensureActive()

        // Un documento puede aparecer bajo varios directorios del proveedor.
        return@withContext songEntities.distinctBy { songIdentity(it.contentUri) }
    }

    private fun isAudioFile(mimeType: String?, fileName: String?): Boolean {
        if (mimeType != null && mimeType.startsWith("audio/")) return true
        val name = fileName?.lowercase() ?: return false
        return name.endsWith(".mp3") || name.endsWith(".flac") || name.endsWith(".wav") ||
                name.endsWith(".m4a") || name.endsWith(".aac") || name.endsWith(".ogg")
    }

    private data class ParsedMetadata(
        val title: String,
        val artist: String,
        val album: String,
        val genre: String,
        val year: String,
        val trackNumber: String,
        val duration: Long,
        val bitrate: Int,
        val sampleRate: Int,
        val isHiRes: Boolean
    )

    private fun extractMetadata(context: Context, uri: Uri, fallbackName: String): ParsedMetadata {
        val retriever = MediaMetadataRetriever()
        var title = fallbackName.substringBeforeLast(".")
        var artist = "<Artista Desconocido>"
        var album = "<Álbum Desconocido>"
        var genre = "Desconocido"
        var year = ""
        var trackNumber = ""
        var duration = 0L
        var bitrate = 0
        var sampleRate = 0

        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.let { if (it.isNotBlank()) title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.let { if (it.isNotBlank()) artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.let { if (it.isNotBlank()) album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.let { if (it.isNotBlank()) genre = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)?.let { if (it.isNotBlank()) year = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)?.let { if (it.isNotBlank()) trackNumber = it }

            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { duration = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()?.let { bitrate = it / 1000 }
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()?.let { sampleRate = it }
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            throw e
        } catch (_: Exception) {
            // Manejo silencioso en archivos con etiquetas corruptas
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }

        // Source bit depth is unknown during import. Inspection is explicit and on demand.
        val isHiRes = false

        return ParsedMetadata(title, artist, album, genre, year, trackNumber, duration, bitrate, sampleRate, isHiRes)
    }
}
