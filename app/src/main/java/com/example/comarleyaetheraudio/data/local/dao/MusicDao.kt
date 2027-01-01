
package com.example.comarleyaetheraudio.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.comarleyaetheraudio.data.local.entity.FavoriteSongEntity
import com.example.comarleyaetheraudio.data.local.entity.FolderEntity
import com.example.comarleyaetheraudio.data.local.entity.SongEntity
import com.example.comarleyaetheraudio.data.local.util.songIdentity
import kotlinx.coroutines.flow.Flow

data class IndexedDocument(val id: Long, val contentUri: String, val folderUri: String, val modifiedAtMs: Long?)

@Dao
interface MusicDao {

    // CANCIONES

    @Query("SELECT * FROM songs ORDER BY addedAtMs DESC, legacyDateMs DESC, id DESC")
    fun getAllSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs")
    suspend fun getAllSongsSnapshot(): List<SongEntity>

    @Query("SELECT * FROM songs WHERE folderUri = :folderUri")
    suspend fun getSongsForFolderSnapshot(folderUri: String): List<SongEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSongs(songs: List<SongEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertNewSongs(songs: List<SongEntity>)

    @Query("SELECT id, contentUri, folderUri, modifiedAtMs FROM songs")
    suspend fun indexedDocuments(): List<IndexedDocument>

    @Query("UPDATE songs SET modifiedAtMs = :time WHERE id = :id AND modifiedAtMs IS NOT :time")
    suspend fun recordModification(id: Long, time: Long)

    @Query("UPDATE songs SET modifiedAtMs = :time WHERE id = :id AND modifiedAtMs IS NULL AND addedAtMs IS NULL")
    suspend fun fillMissingModification(id: Long, time: Long)

    @Transaction
    suspend fun backfillModifications(entries: Map<Long, Long>) {
        entries.forEach { (id, time) -> fillMissingModification(id, time) }
    }

    @Query("UPDATE songs SET legacyDateMs = :time WHERE id = :id AND addedAtMs IS NULL AND legacyDateMs IS NULL")
    suspend fun preserveLegacyHint(id: Long, time: Long)

    @Transaction
    suspend fun preserveLegacyHints(entries: Map<Long, Long>) {
        entries.forEach { (id, time) -> preserveLegacyHint(id, time) }
    }

    // Mismo documento SAF: proveedor + ID opaco. Otras fuentes: URI exacta.
    // Conservar ID, URI de acceso y metadatos; no fusionar filas historicas.
    @Transaction
    suspend fun insertSongsPreservingIds(songs: List<SongEntity>, folderUri: String? = null): SongImportResult {
        val pending = linkedMapOf<com.example.comarleyaetheraudio.data.local.util.SongIdentity, SongEntity>()
        for (song in songs) {
            require(song.contentUri.isNotBlank())
            pending.putIfAbsent(songIdentity(song.contentUri), song)
        }
        if (pending.isEmpty()) return SongImportResult(0, 0)
        val seen = hashSetOf<com.example.comarleyaetheraudio.data.local.util.SongIdentity>()
        val now = System.currentTimeMillis()
        // One projection and one pass. Never trust IDs supplied by a scanner or merge historical duplicates.
        for (row in indexedDocuments()) {
            val key = songIdentity(row.contentUri)
            val incoming = pending[key] ?: continue
            if (folderUri != null && row.folderUri != folderUri) throw FolderImportConflictException()
            seen.add(key)
            val time = incoming.modifiedAtMs?.takeIf { it in 1..now } ?: continue
            if (folderUri != null && row.modifiedAtMs != time) recordModification(row.id, time)
        }
        val newSongs = pending.filterKeys { it !in seen }.values
        if (newSongs.isNotEmpty()) insertNewSongs(newSongs.map {
            it.copy(id = 0, addedAtMs = now, legacyDateMs = null,
                modifiedAtMs = it.modifiedAtMs?.takeIf { time -> time in 1..now })
        })
        return SongImportResult(newSongs.size, seen.size)
    }

    @Query("SELECT COUNT(*) FROM songs WHERE folderUri = :folderUri")
    suspend fun countSongsForFolder(folderUri: String): Int

    @Transaction
    suspend fun importFolderSongs(folder: FolderEntity, songs: List<SongEntity>): SongImportResult {
        require(songs.all { it.folderUri == folder.uriString })
        val result = insertSongsPreservingIds(songs, folder.uriString)
        // Un resultado vacio o parcial nunca retira canciones anteriores.
        insertFolder(folder.copy(songCount = countSongsForFolder(folder.uriString)))
        return result
    }

    @Query("DELETE FROM songs WHERE folderUri = :folderUri")
    suspend fun deleteSongsByFolderUri(folderUri: String)

    @Query("DELETE FROM songs WHERE path = :path")
    suspend fun deleteSongsByPath(path: String)

    @Query("DELETE FROM songs")
    suspend fun clearAllSongs()

    @Query(
        """
        UPDATE songs
        SET title = :newTitle,
            artist = :newArtist,
            album = :newAlbum
        WHERE id = :songId
        """
    )
    suspend fun updateSongTags(
        songId: Long,
        newTitle: String,
        newArtist: String,
        newAlbum: String
    )

    @Query("UPDATE songs SET addedAtMs=:date WHERE id=:id AND (addedAtMs IS NULL OR addedAtMs<=0 OR addedAtMs>:date)")
    suspend fun retainFirstAddition(id: Long, date: Long)

    // FAVORITOS PERSISTENTES

    @Query("SELECT songId FROM favorite_songs ORDER BY songId")
    fun getFavoriteSongIds(): Flow<List<Long>>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM favorite_songs WHERE songId = :songId)"
    )
    suspend fun isFavorite(songId: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFavorite(favorite: FavoriteSongEntity)

    @Query("DELETE FROM favorite_songs WHERE songId = :songId")
    suspend fun deleteFavorite(songId: Long)

    @Transaction
    suspend fun toggleFavorite(songId: Long) {
        if (isFavorite(songId)) {
            deleteFavorite(songId)
        } else {
            insertFavorite(FavoriteSongEntity(songId))
        }
    }

    // CARPETAS

    @Query("SELECT * FROM folders")
    fun getAllFolders(): Flow<List<FolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE path = :path")
    suspend fun deleteFolderByPath(path: String)

    @Query("SELECT uriString FROM folders WHERE path = :path LIMIT 1")
    suspend fun getFolderUriByPath(path: String): String?

    @Query("DELETE FROM favorite_songs WHERE songId IN (SELECT id FROM songs WHERE folderUri = :folderUri)")
    suspend fun deleteFavoritesForFolder(folderUri: String)

    @Query("DELETE FROM playlist_song_cross_ref WHERE songId IN (SELECT id FROM songs WHERE folderUri = :folderUri)")
    suspend fun deletePlaylistRelationsForFolder(folderUri: String)

    @Transaction
    suspend fun removeFolderAndRelations(path: String) {
        val uri = getFolderUriByPath(path) ?: return
        deleteFavoritesForFolder(uri)
        deletePlaylistRelationsForFolder(uri)
        deleteSongsByFolderUri(uri)
        deleteFolderByPath(path)
    }
}
