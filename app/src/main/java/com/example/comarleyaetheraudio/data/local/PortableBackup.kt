package com.example.comarleyaetheraudio.data.local

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.comarleyaetheraudio.data.local.entity.*
import com.example.comarleyaetheraudio.data.player.AudioProfile
import com.example.comarleyaetheraudio.data.repository.SettingsRepository
import com.example.comarleyaetheraudio.domain.library.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.io.*
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** Clear payload only exists inside SFE1. Source indices are local to this archive. */
internal class PortableBackup(context: Context, private val db: MusicDatabase,
    private val settings: SettingsRepository = SettingsRepository(context)) {
    private val library = LibraryTools(context, db)
    private val profiles = context.getSharedPreferences("audio_profiles", 0)
    private val music = db.musicDao()
    private val playlists = db.playlistDao()

    internal data class Track(val hash: String, val title: String, val artist: String, val album: String,
                              val added: Long, val favorite: Boolean, val plays: Int, val last: Long)
    internal data class Collection(val name: String, val order: List<Int>)
    internal data class Plan(val tracks: List<Track>, val lists: List<Collection>,
        val styles: Map<String, String>, val audio: Map<String, String>, val rules: Map<String, String>,
        val days: Map<Int, Day>, val matches: Map<Int, SongEntity>, val ambiguous: Int) {
        val missing get() = tracks.size - matches.size - ambiguous
    }

    private fun DataOutputStream.fields(fields: Map<String, String>) {
        writeInt(fields.size)
        fields.forEach { (key, value) -> writeUTF(key); writeUTF(value) }
    }

    suspend fun export(progress: (Int, Int) -> Unit = { _, _ -> }): ByteArray {
        val snapshot = db.withTransaction {
            Triple(music.getAllSongsSnapshot(), music.getFavoriteSongIds().first().toSet(),
                playlists.getAllPlaylists().first().map { it.name to playlists.getSongIdsForPlaylist(it.id) })
        }
        val (songs, favorites, lists) = snapshot
        require(songs.size <= 50000 && lists.size <= 5000 && lists.sumOf { it.second.size } <= 250000)
        val counts = settings.listeningCounts.first()
        val last = settings.lastHeard.first()
        val indices = songs.mapIndexed { i, s -> s.id to i }.toMap()
        val buffer = ByteArrayOutputStream()
        buffer.write("SFP2".toByteArray())
        DataOutputStream(GZIPOutputStream(buffer)).use { out ->
            out.writeInt(songs.size)
            songs.forEachIndexed { index, s ->
                val hash = library.fingerprint(Uri.parse(s.contentUri)).orEmpty()
                out.writeUTF(hash)
                for (field in listOf(s.title, s.artist, s.album)) {
                    require(field.length <= 1024)
                    out.writeUTF(field)
                }
                out.writeLong(s.addedAtMs ?: 0)
                out.writeBoolean(s.id in favorites)
                out.writeInt(counts[s.id] ?: 0)
                out.writeLong(last[s.id] ?: 0)
                require(out.size() <= MAX_RAW)
                progress(index + 1, songs.size)
            }
            out.writeInt(lists.size)
            lists.forEach { (name, ids) ->
                out.writeUTF(name)
                out.writeInt(ids.size)
                ids.forEach { out.writeInt(indices.getValue(it)) }
            }
            out.fields(settings.appearanceMap())
            out.fields(listOf("A", "B", "active").mapNotNull { key -> profiles.getString(key, null)?.let { key to it } }.toMap())
            out.fields(library.rules.all.mapValues { it.value as String })
            val days = settings.activity.first()
            out.writeInt(days.size)
            days.forEach { (day, data) -> out.writeInt(day); out.writeInt(data.plays); out.writeLong(data.ms) }
            require(out.size() <= MAX_RAW)
        }
        return buffer.toByteArray().also { decode(it) }
    }

    private fun DataInputStream.fields(limit: Int) = buildMap {
        val count = readInt().also { require(it in 0..limit) }
        repeat(count) {
            val key = readUTF().also { require(it.isNotBlank() && it.length <= 80) }
            val value = readUTF().also { require(it.length <= 4096) }
            require(put(key, value) == null)
        }
    }

    private fun decode(bytes: ByteArray): Plan {
        require(isPortable(bytes))
        val stream = GZIPInputStream(ByteArrayInputStream(bytes, 4, bytes.size - 4))
        DataInputStream(object : FilterInputStream(stream) {
            var left = MAX_RAW
            override fun read(): Int { require(left-- >= 0); return super.read() }
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                val n = super.read(b, off, len)
                if (n > 0) { left -= n; require(left >= 0) }
                return n
            }
        }).use { input ->
            fun size(limit: Int) = input.readInt().also { require(it in 0..limit) }
            fun time() = input.readLong().also { require(it in 0..253402300799999L) }
            fun field() = input.readUTF().also { require(it.length <= 1024) }
            val tracks = List(size(50000)) {
                val hash = field()
                require(hash.isEmpty() || hash.length == 44)
                Track(hash, field(), field(), field(), time(), input.readBoolean(), size(1000000), time())
            }
            var links = 250000
            val lists = List(size(5000)) {
                val name = field().also { require(it.isNotBlank() && it.length <= 256) }
                val ids = List(size(minOf(links, tracks.size))) { size(tracks.lastIndex) }
                links -= ids.size
                require(ids.distinct().size == ids.size)
                Collection(name, ids)
            }
            val styles = input.fields(20).also(settings::validateAppearance)
            val audio = input.fields(3)
            audio.forEach { (k, v) -> require(k in setOf("A", "B", "active") && AudioProfile.parse(v) != null) }
            val rules = input.fields(100)
            rules.values.forEach { decodeRule(it) }
            val days = mutableMapOf<Int, Day>()
            repeat(size(3650)) {
                val index = size(100000)
                val day = Day(size(1000000), input.readLong().also { require(it in 0..172800000) })
                require(days.put(index, day) == null)
            }
            require(input.read() == -1)
            return Plan(tracks, lists, styles, audio, rules, days, emptyMap(), 0)
        }
    }

    suspend fun preview(bytes: ByteArray, progress: (Int, Int) -> Unit = { _, _ -> }): Plan {
        val plan = decode(bytes)
        val frequency = plan.tracks.groupingBy { it.hash }.eachCount()
        val byHash = mutableMapOf<String, MutableList<SongEntity>>()
        val local = music.getAllSongsSnapshot()
        local.forEachIndexed { i, s ->
            library.fingerprint(Uri.parse(s.contentUri))?.let { byHash.getOrPut(it) { mutableListOf() }.add(s) }
            progress(i + 1, local.size)
        }
        val matches = mutableMapOf<Int, SongEntity>()
        var ambiguous = 0
        plan.tracks.forEachIndexed { index, s ->
            val hits = byHash[s.hash] ?: return@forEachIndexed
            if (hits.size == 1 && frequency[s.hash] == 1) matches[index] = hits.single()
            else ambiguous++
        }
        return plan.copy(matches = matches, ambiguous = ambiguous)
    }

    suspend fun restore(plan: Plan, useSettings: Boolean, useHistory: Boolean, useTags: Boolean) {
        // A new document or a changed, previously unrelated file can turn a unique
        // preview into an ambiguous match. Re-check outside the Room write lock.
        if (useSettings) {
            settings.validateAppearance(plan.styles)
            require((library.rules.all.keys + plan.rules.keys).size <= 100)
        }
        val snapshot = music.getAllSongsSnapshot().associateBy { it.id }
        val expected = plan.matches.map { (i, song) -> plan.tracks[i].hash to song }.toMap()
        require(expected.size == plan.matches.size)
        val seen = mutableSetOf<String>()
        if (expected.isNotEmpty()) for (song in snapshot.values) {
            currentCoroutineContext().ensureActive()
            val hash = library.fingerprint(Uri.parse(song.contentUri)) ?: continue
            val target = expected[hash] ?: continue
            require(target == song && seen.add(hash))
        }
        require(seen.size == expected.size)
        require(plan.matches.isNotEmpty() || plan.tracks.isEmpty() || useSettings)
        db.withTransaction {
            val local = music.getAllSongsSnapshot().associateBy { it.id }
            require(local == snapshot)
            plan.matches.forEach { (index, s) ->
                val track = plan.tracks[index]
                if (track.favorite) music.insertFavorite(FavoriteSongEntity(s.id))
                if (useTags) music.updateSongTags(s.id, track.title, track.artist, track.album)
                if (track.added > 0) music.retainFirstAddition(s.id, track.added)
            }
            val current = playlists.getAllPlaylists().first().groupBy { it.name }.toMutableMap()
            val occurrence = mutableMapOf<String, Int>()
            for ((name, order) in plan.lists) {
                val ids = order.mapNotNull { plan.matches[it]?.id }
                if (ids.isEmpty() && order.isNotEmpty()) continue
                val n = occurrence[name] ?: 0
                occurrence[name] = n + 1
                val id = current[name]?.getOrNull(n)?.id ?: playlists.insertPlaylist(PlaylistEntity(name = name))
                val previous = playlists.getSongIdsForPlaylist(id)
                playlists.setPlaylistSongs(id, (previous + ids).distinct())
            }
        }
        // Each optional phase is idempotent, so an interrupted import can be retried.
        try {
            if (useHistory) {
                val matched = plan.matches.entries
                settings.mergeHistory(matched.filter { plan.tracks[it.key].plays > 0 }.associate {
                    it.value.id to plan.tracks[it.key].plays
                }, matched.filter { plan.tracks[it.key].last > 0 }.associate {
                    it.value.id to plan.tracks[it.key].last
                }, plan.days)
            }
            if (useSettings) {
                require((library.rules.all.keys + plan.rules.keys).size <= 100)
                settings.restoreAppearance(plan.styles)
                check(profiles.edit().apply { plan.audio.forEach { (key, value) -> putString(key, value) } }.commit())
                check(library.rules.edit().apply { plan.rules.forEach { (key, value) -> putString(key, value) } }.commit())
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { throw PartialRestore(e) }
    }

    class PartialRestore(cause: Throwable) : Exception(cause)
    companion object {
        private const val MAX_RAW = 24 * 1024 * 1024
        fun isPortable(data: ByteArray) = data.size >= 4 && data.copyOf(4).contentEquals("SFP2".toByteArray())
    }
}
