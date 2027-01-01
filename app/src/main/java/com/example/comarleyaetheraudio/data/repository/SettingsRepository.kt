package com.example.comarleyaetheraudio.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.comarleyaetheraudio.ui.theme.AppTheme
import com.example.comarleyaetheraudio.ui.theme.AppearanceSettings
import com.example.comarleyaetheraudio.ui.theme.PrismaStyle
import com.example.comarleyaetheraudio.domain.model.NetworkSettings
import com.example.comarleyaetheraudio.domain.model.NetworkFeature
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import com.example.comarleyaetheraudio.domain.library.*
import kotlinx.coroutines.flow.distinctUntilChanged

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings_prefs")
private val Context.listeningStore: DataStore<Preferences> by preferencesDataStore(name = "listening_private")

class SettingsRepository(private val store: DataStore<Preferences>, private val historyStore: DataStore<Preferences> = store) {
    private val activityKey = stringPreferencesKey("activity")
    internal val activity = historyStore.data.map { decodeActivity(it[activityKey]) }.distinctUntilChanged().flowOn(Dispatchers.Default)
    private val flags get() = listOf(adaptiveKey, oledKey, IS_DARK_MODE_KEY, ANIMATIONS_KEY, TRANSPARENCIES_KEY, FOLLOW_SYSTEM_KEY)
    private val values get() = listOf(styleKey, SELECTED_THEME_KEY, LIBRARY_ORDER_KEY)
    internal suspend fun appearanceMap(): Map<String, String> {
        val prefs = store.data.first()
        return (flags.mapNotNull { k -> prefs[k]?.let { k.name to it.toString() } } +
            values.mapNotNull { k -> prefs[k]?.let { k.name to it } }).toMap()
    }
    internal fun validateAppearance(data: Map<String, String>) {
        require(data.keys.all { name -> (flags + values).any { it.name == name } })
        flags.forEach { data[it.name]?.toBooleanStrict() }
        data[styleKey.name]?.let { PrismaStyle.valueOf(it) }
        data[SELECTED_THEME_KEY.name]?.let { AppTheme.valueOf(it) }
        data[LIBRARY_ORDER_KEY.name]?.let { LibraryOrder.valueOf(it) }
    }
    internal suspend fun restoreAppearance(data: Map<String, String>) {
        validateAppearance(data)
        store.edit { prefs ->
            flags.forEach { key -> data[key.name]?.let { prefs[key] = it.toBooleanStrict() } ?: prefs.remove(key) }
            values.forEach { key -> data[key.name]?.let { prefs[key] = it } ?: prefs.remove(key) }
        }
    }
    internal suspend fun mergeHistory(counts: Map<Long, Int>, times: Map<Long, Long>, days: Map<Int, Day>) {
        historyStore.edit { prefs ->
            val merged = decodeListeningCounts(prefs[LISTENING_COUNTS]).toMutableMap()
            val last = decodeHeard(prefs[heard]).toMutableMap()
            counts.forEach { (id, n) -> merged[id] = maxOf(n, merged[id] ?: 0) }
            times.forEach { (id, t) -> last[id] = maxOf(t, last[id] ?: 0L) }
            prefs[LISTENING_COUNTS] = encodeListeningCounts(merged)
            prefs[heard] = last.entries.sortedByDescending { it.value }.take(50000).joinToString(";") { "${it.key}:${it.value}" }
            val activity = decodeActivity(prefs[activityKey]).toMutableMap()
            days.forEach { (day, entry) ->
                val old = activity[day] ?: Day()
                activity[day] = Day(maxOf(entry.plays, old.plays), maxOf(entry.ms, old.ms))
            }
            prefs[activityKey] = encodeActivity(activity)
        }
    }
    val versionNotices = VersionNoticeStore(store)
    constructor(context: Context) : this(context.applicationContext.dataStore, context.applicationContext.listeningStore)

    private val styleKey = stringPreferencesKey("prisma_style")
    private val adaptiveKey = booleanPreferencesKey("artwork_color")
    suspend fun setAdaptive(enabled: Boolean) { store.edit { it[adaptiveKey] = enabled } }
    private val oledKey = booleanPreferencesKey("oled")
    suspend fun setPrisma(style: PrismaStyle) { store.edit { it[styleKey] = style.name } }
    suspend fun setOled(enabled: Boolean) { store.edit { it[oledKey] = enabled } }
    private val IS_DARK_MODE_KEY = booleanPreferencesKey("is_dark_mode")
    private val SELECTED_THEME_KEY = stringPreferencesKey("selected_theme_style")
    private val ANIMATIONS_KEY = booleanPreferencesKey("appearance_animations")
    private val TRANSPARENCIES_KEY = booleanPreferencesKey("appearance_transparencies")
    private val FOLLOW_SYSTEM_KEY = booleanPreferencesKey("appearance_follow_system")
    private val LIBRARY_ORDER_KEY = stringPreferencesKey("library_order")
    private val BACKGROUND_KEY = stringPreferencesKey("appearance_background_uri")
    private val LISTENING_ENABLED = booleanPreferencesKey("listening_history_enabled")
    private val LISTENING_COUNTS = stringPreferencesKey("listening_history_counts")
    private val heard = stringPreferencesKey("last_heard")
    internal val lastHeard = historyStore.data.map { prefs -> decodeHeard(prefs[heard]) }.distinctUntilChanged().flowOn(Dispatchers.Default)
    private fun decodeHeard(raw: String?) = raw.orEmpty().split(';').mapNotNull {
        val id = it.substringBefore(':').toLongOrNull()
        val time = it.substringAfter(':').toLongOrNull()
        if (id == null || time == null) null else id to time
    }.toMap()
    val listeningEnabled: Flow<Boolean> = historyStore.data.map { it[LISTENING_ENABLED] ?: false }.distinctUntilChanged()
    val listeningCounts: Flow<Map<Long, Int>> = historyStore.data.map {
        com.example.comarleyaetheraudio.domain.library.decodeListeningCounts(it[LISTENING_COUNTS])
    }
    suspend fun setListeningEnabled(enabled: Boolean) { historyStore.edit { it[LISTENING_ENABLED] = enabled } }
    suspend fun clearListeningCounts() { historyStore.edit { it.remove(LISTENING_COUNTS); it.remove(heard); it.remove(activityKey); it[historyRevision] = (it[historyRevision] ?: 0L) + 1 } }
    private val historyRevision = androidx.datastore.preferences.core.longPreferencesKey("history_revision")
    internal val recording = historyStore.data.map {
        (it[LISTENING_ENABLED] ?: false) to (it[historyRevision] ?: 0L)
    }.distinctUntilChanged()

    suspend fun recordListening(id: Long) = recordActivity(id, 0L, null)

    internal suspend fun recordActivity(id: Long?, ms: Long, revision: Long?) { historyStore.edit {
        if (it[LISTENING_ENABLED] != true) return@edit
        if (revision != null && (it[historyRevision] ?: 0L) != revision) return@edit
        val day = dayIndex()
        val days = decodeActivity(it[activityKey]).toMutableMap()
        val old = days[day] ?: Day()
        days[day] = Day(old.plays + if (id == null) 0 else 1, old.ms + ms)
        it[activityKey] = encodeActivity(days)
        if (id == null) return@edit
        it[heard] = (decodeHeard(it[heard]) + (id to System.currentTimeMillis())).entries
            .sortedByDescending { entry -> entry.value }.take(50000).joinToString(";") { entry -> "${entry.key}:${entry.value}" }
        val counts = com.example.comarleyaetheraudio.domain.library.decodeListeningCounts(it[LISTENING_COUNTS]).toMutableMap()
        counts[id] = ((counts[id] ?: 0) + 1).coerceAtMost(1_000_000)
        it[LISTENING_COUNTS] = com.example.comarleyaetheraudio.domain.library.encodeListeningCounts(counts)
    } }
    suspend fun setBackground(uri: String?) {
        store.edit { if (uri == null) it.remove(BACKGROUND_KEY) else it[BACKGROUND_KEY] = uri }
    }
    val libraryOrder: Flow<com.example.comarleyaetheraudio.domain.library.LibraryOrder> = store.data.map { prefs ->
        com.example.comarleyaetheraudio.domain.library.LibraryOrder.entries.firstOrNull { it.name == prefs[LIBRARY_ORDER_KEY] }
            ?: com.example.comarleyaetheraudio.domain.library.LibraryOrder.ADDED_NEWEST
    }
    suspend fun setLibraryOrder(order: com.example.comarleyaetheraudio.domain.library.LibraryOrder) {
        store.edit { it[LIBRARY_ORDER_KEY] = order.name }
    }
    private fun networkKey(feature: NetworkFeature) = booleanPreferencesKey("network_${feature.name.lowercase(java.util.Locale.ROOT)}")

    val networkSettings: Flow<NetworkSettings> = store.data.map { prefs ->
        NetworkSettings(
            artistImages = prefs[networkKey(NetworkFeature.ARTIST_IMAGES)] ?: false,
            lyrics = prefs[networkKey(NetworkFeature.LYRICS)] ?: false,
            updates = prefs[networkKey(NetworkFeature.UPDATES)] ?: true
        )
    }

    suspend fun setNetworkFeature(feature: NetworkFeature, enabled: Boolean) {
        store.edit { it[networkKey(feature)] = enabled }
    }

    val appearance: Flow<AppearanceSettings> = store.data.map { prefs ->
        AppearanceSettings(
            isDarkMode = prefs[IS_DARK_MODE_KEY] ?: true,
            theme = AppTheme.entries.firstOrNull { it.name == prefs[SELECTED_THEME_KEY] } ?: AppTheme.PRINCIPAL,
            animationsEnabled = prefs[ANIMATIONS_KEY] ?: true,
            transparenciesEnabled = prefs[TRANSPARENCIES_KEY] ?: true,
            followSystemTheme = prefs[FOLLOW_SYSTEM_KEY] ?: false,
            backgroundUri = prefs[BACKGROUND_KEY],
            prisma = PrismaStyle.entries.firstOrNull { it.name == prefs[styleKey] } ?: PrismaStyle.FLOW,
            adaptive = prefs[adaptiveKey] ?: true,
            oled = prefs[oledKey] ?: false
        )
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        store.edit { it[ANIMATIONS_KEY] = enabled }
    }

    suspend fun setTransparenciesEnabled(enabled: Boolean) {
        store.edit { it[TRANSPARENCIES_KEY] = enabled }
    }

    suspend fun setFollowSystemTheme(enabled: Boolean) {
        store.edit { it[FOLLOW_SYSTEM_KEY] = enabled }
    }

    suspend fun resetAppearance() {
        store.edit {
            it.remove(styleKey)
            it.remove(adaptiveKey)
            it.remove(oledKey)
            it.remove(IS_DARK_MODE_KEY)
            it.remove(SELECTED_THEME_KEY)
            it.remove(ANIMATIONS_KEY)
            it.remove(TRANSPARENCIES_KEY)
            it.remove(FOLLOW_SYSTEM_KEY)
            it.remove(BACKGROUND_KEY)
        }
    }

    // Escucha del Modo Oscuro
    val isDarkMode: Flow<Boolean> = store.data.map { prefs ->
        prefs[IS_DARK_MODE_KEY] ?: true
    }

    // Escucha del Tema Dinámico (Principal, Clásico, Cool, Minimalista)
    val selectedTheme: Flow<AppTheme> = store.data.map { prefs ->
        val themeName = prefs[SELECTED_THEME_KEY] ?: AppTheme.PRINCIPAL.name
        try {
            AppTheme.valueOf(themeName)
        } catch (_: Exception) {
            AppTheme.PRINCIPAL
        }
    }

    // Guardar preferencia de Modo Oscuro
    suspend fun setDarkMode(enabled: Boolean) {
        store.edit { prefs ->
            prefs[IS_DARK_MODE_KEY] = enabled
            prefs[FOLLOW_SYSTEM_KEY] = false
        }
    }

    // Guardar preferencia de Tema Dinámico
    suspend fun setSelectedTheme(theme: AppTheme) {
        store.edit { prefs ->
            prefs[SELECTED_THEME_KEY] = theme.name
        }
    }
}
