package com.example.comarleyaetheraudio.data.local

import androidx.room.withTransaction
import com.example.comarleyaetheraudio.data.local.entity.*
import java.io.*
import java.security.MessageDigest
import kotlinx.coroutines.flow.first

/** Version 1 is an additive collection backup, scoped to the same local catalog. */
class CollectionBackup(private val db: MusicDatabase) {
    data class Preview(val favorites: Int, val lists: Int, val links: Int)
    private val music = db.musicDao()
    private val lists = db.playlistDao()
    private fun digest(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)

    suspend fun export(): ByteArray = db.withTransaction {
        val buffer = ByteArrayOutputStream()
        val songs = music.getAllSongsSnapshot().associateBy { it.id }
        val favorites = music.getFavoriteSongIds().first()
        val playlists = lists.getAllPlaylists().first()
        val links = lists.getAllPlaylistSongsFlow().first()
        val refs = favorites.toSet() + links.map { it.songId }
        require(refs.size <= 50000 && links.size <= 100000 && playlists.size <= 1000)
        val ids = playlists.map { it.id }.toSet()
        require(links.all { it.playlistId in ids })
        DataOutputStream(buffer).use { out ->
            out.writeInt(MAGIC)
            out.writeInt(1)
            out.writeInt(refs.size)
            for (id in refs.sorted()) {
                out.writeLong(id)
                out.write(digest(songs.getValue(id).contentUri.toByteArray()))
            }
            out.writeInt(favorites.size)
            favorites.forEach(out::writeLong)
            out.writeInt(playlists.size)
            playlists.forEach {
                require(it.name.isNotBlank() && it.name.length <= 256)
                out.writeLong(it.id)
                out.writeUTF(it.name)
                out.writeLong(it.createdAt)
            }
            out.writeInt(links.size)
            links.forEach { out.writeLong(it.playlistId); out.writeLong(it.songId) }
        }
        val bytes = buffer.toByteArray()
        require(bytes.size + 32 <= LIMIT)
        bytes + digest(bytes)
    }

    suspend fun preview(bytes: ByteArray) = validate(bytes, false)
    suspend fun restore(bytes: ByteArray) = validate(bytes, true)

    private suspend fun validate(bytes: ByteArray, apply: Boolean): Preview {
        require(bytes.size in 56..LIMIT)
        val body = bytes.copyOf(bytes.size - 32)
        require(digest(body).contentEquals(bytes.copyOfRange(body.size, bytes.size)))
        val input = DataInputStream(body.inputStream())
        require(input.readInt() == MAGIC && input.readInt() == 1)
        fun count(max: Int) = input.readInt().also { require(it in 0..max) }
        return db.withTransaction {
            val catalog = music.getAllSongsSnapshot().associateBy { it.id }
            val refs = hashSetOf<Long>()
            repeat(count(50000)) {
                val id = input.readLong()
                require(id > 0 && refs.add(id))
                val expected = ByteArray(32).also { input.readFully(it) }
                require(expected.contentEquals(digest(catalog.getValue(id).contentUri.toByteArray())))
            }
            val favorites = hashSetOf<Long>()
            repeat(count(refs.size)) {
                val id = input.readLong()
                require(id in refs && favorites.add(id))
            }
            val current = lists.getAllPlaylists().first().associateBy { it.id }
            val imported = linkedMapOf<Long, PlaylistEntity>()
            repeat(count(1000)) {
                val item = PlaylistEntity(input.readLong(), input.readUTF(), input.readLong())
                require(item.id in 1L..Int.MAX_VALUE.toLong() && item.name.isNotBlank() && item.name.length <= 256)
                require(item.id !in imported && (item.id !in current || item == current[item.id]))
                if (item.id !in current) require((current.values + imported.values).none { it.name.equals(item.name, true) })
                imported[item.id] = item
            }
            val links = linkedSetOf<PlaylistSongCrossRef>()
            repeat(count(100000)) {
                val ref = PlaylistSongCrossRef(input.readLong(), input.readLong())
                require(ref.playlistId in imported && ref.songId in refs && links.add(ref))
            }
            require(input.read() == -1 && refs == favorites + links.map { it.songId })
            if (apply) {
                imported.values.filter { it.id !in current }.forEach { lists.insertRestoredPlaylist(it) }
                favorites.forEach { music.insertFavorite(FavoriteSongEntity(it)) }
                links.forEach { lists.addSongToPlaylist(it.playlistId, it.songId) }
            }
            Preview(favorites.size, imported.size, links.size)
        }
    }

    companion object {
        private const val MAGIC = 0x53464342
        private const val LIMIT = 5 * 1024 * 1024

        fun read(stream: InputStream): ByteArray = readBounded(stream, LIMIT)

        internal fun readEnvelope(stream: InputStream) = readBounded(stream, LIMIT + 48)

        private fun readBounded(stream: InputStream, max: Int): ByteArray {
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            while (true) {
                val n = stream.read(chunk)
                if (n < 0) return buffer.toByteArray()
                require(n > 0 && buffer.size() + n <= max)
                buffer.write(chunk, 0, n)
            }
        }
    }
}
