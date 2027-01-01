package com.example.comarleyaetheraudio.data.local

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.room.withTransaction
import com.example.comarleyaetheraudio.data.local.entity.PlaylistEntity
import com.example.comarleyaetheraudio.domain.library.*
import com.example.comarleyaetheraudio.domain.model.Song
import java.security.MessageDigest
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONArray

internal fun Rule.encode() = JSONArray(listOf(shelf.name, artist, genre, year, minimum, favorites)).toString()
internal fun decodeRule(text: String): Rule {
    val data = JSONArray(text)
    fun field(i: Int) = data.getString(i).also { require(it.length <= 100) }
    return Rule(Shelf.valueOf(field(0)), field(1), field(2), field(3),
        data.getInt(4).also { require(it in 0..1000000) }, data.getBoolean(5))
}

internal data class FileReport(val unavailable: List<Song>, val noArtwork: List<Song>,
                               val identical: List<List<Song>>)

internal class LibraryTools(private val context: Context, private val db: MusicDatabase) {
    private val resolver = context.contentResolver
    val rules = context.getSharedPreferences("discovery", 0)

    suspend fun fingerprint(uri: Uri): String? = try {
        val digest = MessageDigest.getInstance("SHA-256")
        var length = 0L
        checkNotNull(resolver.openInputStream(uri)).use { input ->
            val buf = ByteArray(65536)
            while (true) {
                currentCoroutineContext().ensureActive()
                val n = input.read(buf)
                if (n < 0) break
                check(n != 0)
                digest.update(buf, 0, n)
                length += n
            }
        }
        if (length == 0L) null else android.util.Base64.encodeToString(digest.digest(), android.util.Base64.NO_WRAP)
    } catch (e: CancellationException) { throw e } catch (_: Exception) { null }

    suspend fun inspect(songs: List<Song>, progress: (Int) -> Unit): FileReport {
        val unavailable = mutableListOf<Song>()
        val art = mutableListOf<Song>()
        val groups = mutableMapOf<String, MutableList<Song>>()
        songs.forEachIndexed { index, song ->
            val hash = fingerprint(song.contentUri)
            if (hash == null) unavailable.add(song)
            else {
                groups.getOrPut(hash) { mutableListOf() }.add(song)
                val reader = MediaMetadataRetriever()
                try {
                    reader.setDataSource(context, song.contentUri)
                    if (reader.embeddedPicture == null) art.add(song)
                } catch (_: RuntimeException) { art.add(song) }
                finally { reader.release() }
            }
            progress(index + 1)
        }
        return FileReport(unavailable, art, groups.values.filter { it.size > 1 })
    }

    suspend fun names(songs: List<Song>): Map<Long, String> = songs.associate { song ->
        currentCoroutineContext().ensureActive()
        val uri = song.contentUri
        val name = try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        } catch (_: RuntimeException) { null }
        song.id to (name ?: song.path.substringAfterLast('/'))
    }

    suspend fun create(name: String, ids: List<Long>) = db.withTransaction {
        val dao = db.playlistDao()
        require(name.isNotBlank() && name.length <= 80 && ids.isNotEmpty())
        require(dao.getAllPlaylists().first().none { it.name.equals(name, true) })
        val known = db.musicDao().getAllSongsSnapshot().mapTo(hashSetOf()) { it.id }
        require(known.containsAll(ids))
        dao.setPlaylistSongs(dao.insertPlaylist(PlaylistEntity(name = name)), ids)
    }

    suspend fun edit(songs: List<Song>, artist: String, album: String) = db.withTransaction {
        require(artist.isNotBlank() || album.isNotBlank())
        val dao = db.musicDao()
        val current = dao.getAllSongsSnapshot().associateBy { it.id }
        songs.forEach { s ->
            val track = current.getValue(s.id)
            require(track.contentUri == s.contentUri.toString())
            dao.updateSongTags(s.id, track.title, artist.ifBlank { track.artist }, album.ifBlank { track.album })
        }
    }
}
