package com.example.comarleyaetheraudio.presentation.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.components.items.SongItem
import com.example.comarleyaetheraudio.domain.library.*
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.comarleyaetheraudio.presentation.library.components.ArtistDetailBottomSheet
import com.example.comarleyaetheraudio.presentation.components.SoundFlowPanel

private enum class SearchCategory(val label: String) { ALL("Todo"), SONGS("Canciones"), ARTISTS("Artistas"), ALBUMS("Álbumes") }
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
                SearchCategory.ARTISTS -> matches.groupBy { it.artist }.map { (artist, tracks) -> SearchGroup(artist, "${tracks.size} canciones", tracks) }
                SearchCategory.ALBUMS -> matches.groupBy { it.artist to it.album }.map { (key, tracks) -> SearchGroup(key.second, "${key.first} · ${tracks.size} canciones", tracks) }
                else -> emptyList()
            }
            SearchSnapshot(text, songs, filter, matches, groups, requested, result.mode)
        }
    }
    // Match produceState's key equality, including an equivalent immutable list instance.
    val current = snapshot?.takeIf { it.query == searchQuery.trim() && it.source == songs && it.category == category && it.requested == mode }
    val filteredSongs = current?.matches.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        val compact = com.example.comarleyaetheraudio.ui.theme.windowSizeDp().height.value.toInt() < 500 ||
            androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.4f
        if (!compact) Text(
            text = "Buscar",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 12.dp)
        )

        SoundFlowPanel(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Canciones, artistas o álbumes...") },
            leadingIcon = { Icon(com.example.comarleyaetheraudio.ui.theme.PrismIcons.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Limpiar Búsqueda")
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = cardBgColor,
                unfocusedContainerColor = cardBgColor,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Color.Transparent
            )
        )
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                var open by remember { mutableStateOf(false) }
                Box {
                    AssistChip(colors = AssistChipDefaults.assistChipColors(containerColor = cardBgColor),
                        onClick = { open = true }, label = {
                        Text(if (mode == SearchMode.RUST && current?.actual == SearchMode.KOTLIN) "Aproximada" else mode.label)
                    }, trailingIcon = { Text("⌄") })
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        SearchMode.entries.filter { it != SearchMode.RUST ||
                            com.example.comarleyaetheraudio.BuildConfig.RUST_ENABLED }.forEach { engine ->
                            DropdownMenuItem(text = { Text(engine.label) },
                                onClick = { mode = engine; open = false })
                        }
                    }
                }
            }
            items(SearchCategory.entries) { option ->
                FilterChip(colors = FilterChipDefaults.filterChipColors(containerColor = cardBgColor),
                    selected = category == option, onClick = { category = option }, label = { Text(option.label) })
            }
        }

        if (mode != SearchMode.LITERAL && index == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("Preparando coincidencias aproximadas…", Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelMedium)
        }
        if (searchQuery.isBlank()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(com.example.comarleyaetheraudio.ui.theme.PrismIcons.Search, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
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
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.SearchOff, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = "Sin coincidencias para \"$searchQuery\"", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item { Text(if (filteredSongs.size == 1) "1 canción" else "${filteredSongs.size} canciones", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp)) }
                if (category == SearchCategory.ARTISTS || category == SearchCategory.ALBUMS) {
                    items(current.groups) { group ->
                        ListItem(modifier = Modifier.clickable { selectedGroup = group },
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
