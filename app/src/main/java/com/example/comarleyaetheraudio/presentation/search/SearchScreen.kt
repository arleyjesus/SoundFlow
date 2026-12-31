package com.example.comarleyaetheraudio.presentation.search

import com.example.comarleyaetheraudio.presentation.components.section
import com.example.comarleyaetheraudio.presentation.components.LibraryGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.domain.library.*
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.components.common.CoverImage
import com.example.comarleyaetheraudio.presentation.components.dialogs.KeyboardViewport
import com.example.comarleyaetheraudio.presentation.components.items.SongItem
import com.example.comarleyaetheraudio.presentation.library.components.ArtistDetailBottomSheet
import com.example.comarleyaetheraudio.ui.theme.LocalAppearance
import com.example.comarleyaetheraudio.ui.theme.PrismIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal enum class SearchCategory(val label: String) { ALL("Todo"), SONGS("Canciones"), ARTISTS("Artistas"), ALBUMS("Álbumes") }
private fun countLabel(n: Int) = if (n == 1) "1 canción" else "$n canciones"
private data class SearchGroup(val title: String, val subtitle: String, val songs: List<Song>)
private data class SearchSnapshot(val query: String, val source: List<Song>, val category: SearchCategory,
    val matches: List<Song>, val groups: List<SearchGroup>, val requested: SearchMode, val actual: SearchMode)

@Composable
fun SearchScreen(
    songs: List<Song>,
    isDarkMode: Boolean = false,
    onSongClick: (Song) -> Unit,
    onPlayContext: (Song, List<Song>) -> Unit = { song, _ -> onSongClick(song) }
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(SearchCategory.ALL) }
    var selectedGroup by remember { mutableStateOf<SearchGroup?>(null) }
    val focusManager = LocalFocusManager.current

    val backgroundColor = com.example.comarleyaetheraudio.ui.theme.screenBackgroundColor()
    val cardBgColor = MaterialTheme.colorScheme.surface

    var mode by rememberSaveable { mutableStateOf(SearchMode.LITERAL) }
    val terms = remember { com.example.comarleyaetheraudio.domain.library.SearchTerms() }
    val index by produceState<Pair<List<Song>, SearchIndex>?>(null, songs, mode != SearchMode.LITERAL) {
        value = null
        if (mode == SearchMode.LITERAL) return@produceState
        value = songs to withContext(Dispatchers.Default) {
            val job = currentCoroutineContext()
            SearchIndex(songs.size, { job.ensureActive() }, terms) { i ->
                val song = songs[i]
                SearchDocument(song.title, song.artist, song.album)
            }
        }
    }
    val snapshot by produceState<SearchSnapshot?>(null, searchQuery, songs, index, category, mode) {
        value = null
        val ready = index?.takeIf { it.first == songs }
        val text = searchQuery.trim()
        val requested = mode
        val filter = category
        value = withContext(Dispatchers.Default) {
            val job = currentCoroutineContext()
            val result = if (requested == SearchMode.LITERAL || ready == null) {
                val exact = mutableListOf<Int>()
                val partial = mutableListOf<Int>()
                if (text.isNotEmpty()) songs.forEachIndexed { i, song ->
                    if (i % 64 == 0) job.ensureActive()
                    val fields = when (filter) {
                        SearchCategory.ALL -> listOf(song.title, song.artist, song.album)
                        SearchCategory.SONGS -> listOf(song.title)
                        SearchCategory.ARTISTS -> listOf(song.artist)
                        SearchCategory.ALBUMS -> listOf(song.album)
                    }
                    if (fields.any { it.equals(text, true) }) exact.add(i)
                    else if (fields.any { it.contains(text, true) }) partial.add(i)
                }
                SearchResult(exact + partial, SearchMode.LITERAL)
            } else requireNotNull(ready).second.find(text, SearchField.entries[filter.ordinal], requested) { job.ensureActive() }
            val matches = result.positions.map { songs[it] }
            val groups = when (filter) {
                SearchCategory.ARTISTS -> matches.groupBy { it.artist }.map { (artist, tracks) -> SearchGroup(artist, countLabel(tracks.size), tracks) }
                SearchCategory.ALBUMS -> matches.groupBy { it.artist to it.album }.map { (key, tracks) -> SearchGroup(key.second, "${key.first} · ${countLabel(tracks.size)}", tracks) }
                else -> emptyList()
            }
            SearchSnapshot(text, songs, filter, matches, groups, requested, result.mode)
        }
    }
    // Match produceState's key equality, including an equivalent immutable list instance.
    val current = snapshot?.takeIf { it.query == searchQuery.trim() && it.source == songs && it.category == category && it.requested == mode }
    val filteredSongs = current?.matches.orEmpty()

    KeyboardViewport(Modifier.fillMaxSize().background(backgroundColor), 244.dp) {
        val compact = com.example.comarleyaetheraudio.ui.theme.windowSizeDp().height.value.toInt() < 500 ||
            androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.4f
        if (!compact) Text(
            text = "Buscar",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 6.dp)
        )

        var open by remember { mutableStateOf(false) }
        Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = searchQuery, onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar música", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(PrismIcons.Search, null) },
                trailingIcon = {
                    Row {
                        if (searchQuery.isNotEmpty()) IconButton({ searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, "Limpiar Búsqueda")
                        }
                        Box {
                            IconButton({ focusManager.clearFocus(); open = true }) {
                                Icon(PrismIcons.Mix, "Modo de búsqueda, ${mode.label}",
                                    tint = if (mode == SearchMode.LITERAL) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.primary)
                            }
                            DropdownMenu(open, { open = false }) {
                                SearchMode.entries.forEach { engine ->
                                    DropdownMenuItem({ Text(engine.label) }, { mode = engine; open = false },
                                        trailingIcon = { if (engine == mode) Icon(Icons.Default.Check, "Seleccionado") })
                                }
                            }
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cardBgColor, unfocusedContainerColor = cardBgColor,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant)
            )
            SearchCategories(category) { category = it }
        }

        if (mode != SearchMode.LITERAL && index == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("Preparando coincidencias aproximadas…", Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelMedium)
        }
        if (searchQuery.isBlank()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!compact) Icon(com.example.comarleyaetheraudio.ui.theme.PrismIcons.Search, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = "Escribe para empezar a buscar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else if (current == null || (filteredSongs.isEmpty() && index == null && mode != SearchMode.LITERAL)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(32.dp))
            }
        } else if (filteredSongs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!compact) Icon(Icons.Rounded.SearchOff, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = "Sin coincidencias para \"$searchQuery\"", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LibraryGrid(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                section { Text(if (filteredSongs.size == 1) "1 canción" else "${filteredSongs.size} canciones", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp)) }
                if (category == SearchCategory.ARTISTS || category == SearchCategory.ALBUMS) {
                    items(current.groups) { group ->
                        ListItem(modifier = Modifier.clip(MaterialTheme.shapes.medium)
                            .clickable { focusManager.clearFocus(); selectedGroup = group },
                            leadingContent = { CoverImage(group.songs.first(), Modifier.size(52.dp),
                                shape = if (category == SearchCategory.ARTISTS) androidx.compose.foundation.shape.CircleShape
                                    else MaterialTheme.shapes.medium) },
                            headlineContent = { Text(group.title) }, supportingContent = { Text(group.subtitle) })
                    }
                } else {
                items(filteredSongs, key = { it.id }) { song ->
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
                        SongItem(
                            song = song,
                            onClick = {
                                focusManager.clearFocus()
                                onPlayContext(song, filteredSongs)
                            }
                        )
                    }
                }
                }
            }
        }
    }
    selectedGroup?.let { group ->
        ArtistDetailBottomSheet(artistName = group.title, artistSongs = group.songs,
            showArtistPortrait = category == SearchCategory.ARTISTS,
            onDismiss = { selectedGroup = null }, onSongClick = { onPlayContext(it, group.songs) })
    }
}

@Composable
internal fun SearchCategories(current: SearchCategory, select: (SearchCategory) -> Unit) {
    val c = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.extraLarge
    Row(Modifier.fillMaxWidth().clip(shape).background(c.surfaceContainer)
        .horizontalScroll(rememberScrollState()).selectableGroup().padding(3.dp),
        horizontalArrangement = Arrangement.SpaceEvenly) {
        SearchCategory.entries.forEach { item ->
            val active = current == item
            val tint by androidx.compose.animation.animateColorAsState(
                if (active) c.primaryContainer else Color.Transparent,
                androidx.compose.animation.core.tween(if (LocalAppearance.current.motionEnabled) 140 else 0),
                label = "categoría")
            Box(Modifier.clip(shape).background(tint).selectable(active, role = Role.Tab) { select(item) }
                .heightIn(min = 48.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                Text(item.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                    color = if (active) c.onPrimaryContainer else c.onSurfaceVariant)
            }
        }
    }
}
