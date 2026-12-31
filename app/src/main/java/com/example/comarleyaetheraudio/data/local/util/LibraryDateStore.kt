package com.example.comarleyaetheraudio.data.local.util

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

private val Context.libraryDates by preferencesDataStore("library_dates")

/** Cosmetic metadata alongside Room: never changes song identities or relations. */
class LibraryDateStore(private val store: DataStore<Preferences>,
    private val readDate: suspend (String) -> Long) {
    constructor(context: Context) : this(context.applicationContext.libraryDates, { 0L })

    // 4.1.2 cached an ambiguous date (MediaStore added OR SAF modified). Preserve only
    // that ordering hint. Never reopen a provider or invent the missing import date.
    suspend fun migrateCached(songs: List<com.example.comarleyaetheraudio.data.local.entity.SongEntity>,
        save: suspend (Map<Long, Long>) -> Unit,
        fillMissing: suspend () -> Unit) = lock.withLock {
        val migrated = booleanPreferencesKey("room_v4_imported")
        val snapshot = store.data.first()
        if (snapshot[migrated] == true || songs.isEmpty()) return@withLock
        val hints = mutableMapOf<Long, Long>()
        val digest = MessageDigest.getInstance("SHA-256")
        val now = System.currentTimeMillis()
        if (snapshot.asMap().isNotEmpty()) for (song in songs) {
            coroutineContext.ensureActive()
            if (song.addedAtMs != null || song.legacyDateMs != null) continue
            val date = snapshot[dateKey(song.contentUri, digest)] ?: continue
            if (date in 1..now) hints[song.id] = date
        }
        if (hints.isNotEmpty()) save(hints)
        fillMissing()
        store.edit { it[migrated] = true }
        Unit
    }

    private fun dateKey(uri: String, digest: MessageDigest): Preferences.Key<Long> {
        val hex = "0123456789abcdef"
        val hash = digest.digest(songIdentity(uri).toString().toByteArray(Charsets.UTF_8))
        return longPreferencesKey(buildString(69) {
            append("date_")
            for (b in hash) {
                append(hex[(b.toInt() and 255) ushr 4])
                append(hex[b.toInt() and 15])
            }
        })
    }

    private val lock = Mutex()

    suspend fun timestamps(uris: List<String>): Map<String, Long> = withContext(Dispatchers.IO) {
        lock.withLock {
            val snapshot = store.data.first()
            val pending = mutableMapOf<Preferences.Key<Long>, Long>()
            val result = uris.associateWith { uri ->
                coroutineContext.ensureActive()
                val key = dateKey(uri, MessageDigest.getInstance("SHA-256"))
                snapshot[key] ?: pending.getOrPut(key) { readDate(uri).coerceAtLeast(0) }
            }
            // Never freeze an unavailable date: permissions/provider metadata may recover later.
            val valid = pending.filterValues { it > 0 }
            if (valid.isNotEmpty()) store.edit { prefs -> valid.forEach { (key, value) -> prefs[key] = value } }
            result
        }
    }
}
