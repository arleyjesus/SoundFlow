package com.example.comarleyaetheraudio.presentation.library

import com.example.comarleyaetheraudio.presentation.components.section
import com.example.comarleyaetheraudio.presentation.components.LibraryGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.produceState
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.domain.library.LibraryOrder
import com.example.comarleyaetheraudio.domain.model.AudioPlayerState
import com.example.comarleyaetheraudio.domain.model.Playlist
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.components.common.EmptyState
import com.example.comarleyaetheraudio.presentation.components.common.ShimmerTrackList
import com.example.comarleyaetheraudio.presentation.components.dialogs.SoundFlowDialog
import com.example.comarleyaetheraudio.presentation.components.items.SongItem
import com.example.comarleyaetheraudio.presentation.components.items.SongOptionsMenuSheet
import com.example.comarleyaetheraudio.presentation.library.components.ArtistDetailBottomSheet
import com.example.comarleyaetheraudio.presentation.playlist.PlaylistDetailScreen
import com.example.comarleyaetheraudio.ui.theme.LocalAppearance
import com.example.comarleyaetheraudio.ui.theme.PrismIcons
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    songs: List<Song>,
    artistGrouped: Map<String, List<Song>>,
    playlists: List<Playlist>,
    favoriteIds: List<Long>,
    playerState: AudioPlayerState = AudioPlayerState(),
    isLoading: Boolean = false,
    isDarkMode: Boolean = false,
    onSongClick: (Song) -> Unit,
    onSongClickWithPlaylist: (Song, List<Song>) -> Unit = { song, _ -> onSongClick(song) },
    onToggleFavorite: (Song) -> Unit,
    onAddToPlaylist: (Long, Long) -> Unit = { _, _ -> },
    onAddSongsToPlaylist: (Long, List<Long>) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Playlist, String) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    onPlayContext: (Song, List<Song>, Boolean) -> Unit = { song, queue, _ -> onSongClickWithPlaylist(song, queue) },
    libraryOrder: com.example.comarleyaetheraudio.domain.library.LibraryOrder = com.example.comarleyaetheraudio.domain.library.LibraryOrder.ADDED_NEWEST,
    onLibraryOrder: (com.example.comarleyaetheraudio.domain.library.LibraryOrder) -> Unit = {}
) {
    val tabs = remember { listOf("Canciones", "Artistas", "Playlists", "Álbumes") }
    var activeAlbum by remember { mutableStateOf<Pair<String, String>?>(null) }
    val albums by produceState<Map<Pair<String, String>, List<Song>>>(emptyMap(), songs) {
        value = withContext(Dispatchers.Default) {
            songs.groupBy { it.artist to it.album }.entries.sortedBy { it.key.second }.associate { it.toPair() }
        }
    }
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val animationsEnabled = LocalAppearance.current.motionEnabled

    var selectedArtistName by remember { mutableStateOf<String?>(null) }
    var songOptionsId by remember { mutableStateOf<Long?>(null) }
    var selectedPlaylistForDetail by remember { mutableStateOf<Playlist?>(null) }


    // 🎨 ASIGNACIÓN DE COLORES DE FONDO Y TARJETAS UNIFORMES
    val backgroundColor = com.example.comarleyaetheraudio.ui.theme.screenBackgroundColor()
    val cardBgColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onSurface

    val artistList by remember(artistGrouped) {
        derivedStateOf { artistGrouped.keys.sortedWith(String.CASE_INSENSITIVE_ORDER) }
    }

    var genre by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var year by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var longTracks by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var highRate by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var density by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(1) }
    var filters by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val filtering = genre.isNotBlank() || year.isNotBlank() || longTracks || highRate
    if (filters) SoundFlowDialog(onDismissRequest = { filters = false },
        title = { Text("Vista y filtros") },
        text = {
            Column(Modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Compacta", "Equilibrada", "Visual").forEachIndexed { n, label ->
                    FilterChip(selected = density == n, onClick = { density = n }, label = { Text(label) })
                }
                OutlinedTextField(genre, { genre = it.trimStart() }, label = { Text("Género") }, singleLine = true)
                OutlinedTextField(year, { year = it.filter(Char::isDigit).take(4) }, label = { Text("Año") }, singleLine = true)
                FilterChip(selected = longTracks, onClick = { longTracks = !longTracks }, label = { Text("5 minutos o más") })
                FilterChip(selected = highRate, onClick = { highRate = !highRate }, label = { Text("Archivo ≥ 48 kHz") })
            }
        }, confirmButton = { Button(onClick = { filters = false }) { Text("Ver canciones") } },
        dismissButton = { TextButton(onClick = { genre = ""; year = ""; longTracks = false; highRate = false }) { Text("Limpiar") } })
    val totalStatsText = remember(songs) {
        val total = songs.sumOf { it.duration } / 60000
        val duration = if (total >= 60) "${total / 60} h ${total % 60} min" else "$total min"
        val count = if (songs.size == 1) "1 canción" else "${songs.size} canciones"
        "$count · $duration"
    }

    Box(modifier = Modifier.fillMaxSize().background(backgroundColor)) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (com.example.comarleyaetheraudio.ui.theme.windowSizeDp().height.value.toInt() >= 480) Text("Biblioteca", style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 2.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { index, title ->
                    val isSelected = pagerState.currentPage == index
                    Surface(
                        onClick = { scope.launch { if (animationsEnabled) pagerState.animateScrollToPage(index) else pagerState.scrollToPage(index) } },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else cardBgColor,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        tonalElevation = if (isSelected) 6.dp else 0.dp,
                        modifier = Modifier.heightIn(min = 48.dp).semantics { selected = isSelected }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                when (page) {
                    0 -> {
                        // The indexed default order comes straight from Room. Re-keying cancels
                        // old sorts without exposing rows from a previously selected folder.
                        val sortedSongs = if (!filtering && libraryOrder == LibraryOrder.ADDED_NEWEST) songs else
                            androidx.compose.runtime.key(remember(songs) { Any() }) {
                                produceState(songs, libraryOrder, genre, year, longTracks, highRate) {
                                    value = withContext(Dispatchers.Default) {
                                        val matching = if (!filtering) songs else songs.filter {
                                            it.genre.contains(genre.trim(), ignoreCase = true) &&
                                                (year.isEmpty() || it.year.take(4) == year) &&
                                                (!longTracks || it.duration >= 300000L) &&
                                                (!highRate || it.sampleRate >= 48000)
                                        }
                                        if (libraryOrder == LibraryOrder.ADDED_NEWEST) matching else
                                            com.example.comarleyaetheraudio.domain.library.orderedLibrary(
                                                matching, libraryOrder, Song::id, Song::title, Song::artist,
                                                Song::addedAtMs, Song::modifiedAtMs, Song::legacyDateMs)
                                    }
                                }.value
                            }
                        val pin = com.example.comarleyaetheraudio.ui.theme.windowSizeDp().height >= 560.dp &&
                            LocalDensity.current.fontScale <= 1.4f
                        val tools: @Composable () -> Unit = {
                            LibraryToolbar(if (filtering) "${sortedSongs.size} de ${songs.size}" else totalStatsText,
                                filtering, libraryOrder, { filters = true }, onLibraryOrder)
                        }
                        Column {
                            if (pin) Box(Modifier.padding(horizontal = 12.dp)) { tools() }
                            LibraryGrid(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!pin) section { tools() }
                                if (songs.isEmpty()) {
                                    section(key = "empty_or_loading") {
                                        if (isLoading) ShimmerTrackList()
                                        else EmptyState(
                                            icon = Icons.Default.LibraryMusic,
                                            title = "Tu biblioteca está vacía",
                                            message = "Añade una carpeta de música desde Perfil para empezar.",
                                            modifier = Modifier.height(320.dp)
                                        )
                                    }
                                }
                                if (filtering && sortedSongs.isEmpty()) section {
                                    Text("Sin coincidencias. Cambia o limpia los filtros.", Modifier.padding(16.dp))
                                }
                                items(sortedSongs, key = { song -> song.id }, contentType = { "track" }) { song ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = cardBgColor,
                                        modifier = Modifier.fillMaxWidth().testTag("library_song_${song.id}")
                                    ) {
                                        SongItem(
                                            song = song, density = density,
                                            isActive = playerState.currentSong?.id == song.id,
                                            onClick = { onPlayContext(song, sortedSongs, false) },
                                            onMoreOptionsClick = { songOptionsId = song.id }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        LibraryGrid(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(artistList, key = { artist -> artist }) { artist ->
                                val songsOfArtist = artistGrouped[artist]
                                val count = songsOfArtist?.size ?: 0
                                val sampleSong = songsOfArtist?.firstOrNull()

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = cardBgColor,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ArtistListItem(
                                        artistName = artist,
                                        songCount = count,
                                        sampleSong = sampleSong,
                                        onClick = { selectedArtistName = artist }
                                    )
                                }
                            }
                        }
                    }
                    3 -> {
                        LibraryGrid(Modifier.fillMaxSize()) {
                            if (albums.isEmpty()) section { Text("Aún no hay álbumes", Modifier.padding(20.dp)) }
                            items(albums.keys.toList(), key = { "${it.first.length}:${it.first}${it.second}" }, contentType = { "album" }) { key ->
                                ListItem(modifier = Modifier.clickable { activeAlbum = key },
                                    leadingContent = {
                                        com.example.comarleyaetheraudio.presentation.components.common.CoverImage(
                                            song = albums.getValue(key).first(), modifier = Modifier.size(54.dp))
                                    },
                                    headlineContent = { Text(key.second) },
                                    supportingContent = { Text("${key.first} · ${albums.getValue(key).size} pistas") })
                            }
                        }
                    }
                    2 -> {
                        PlaylistsScreen(
                            playlists = playlists,
                            allSongs = songs,
                            playerState = playerState,
                            favoriteIds = favoriteIds,
                            onPlaylistClick = { playlist ->
                                selectedPlaylistForDetail = playlist
                            },
                            onSongClick = { song, playlistSongs -> onSongClickWithPlaylist(song, playlistSongs) },
                            onPlayAllPlaylist = { playlist, isShuffle ->
                                if (playlist.songs.isNotEmpty()) {
                                    val targetSong = if (isShuffle) playlist.songs.shuffled().first() else playlist.songs.first()
                                    onPlayContext(targetSong, playlist.songs, isShuffle)
                                }
                            },
                            onCreatePlaylistClick = onCreatePlaylist,
                            onRenamePlaylist = onRenamePlaylist,
                            onDeletePlaylist = onDeletePlaylist,
                            onAddSongsToPlaylist = onAddSongsToPlaylist
                        )
                    }
                }
            }
        }

        songs.find { it.id == songOptionsId }?.let { song ->
            key(song.id) {
                SongOptionsMenuSheet(
                    song = song,
                    playlists = playlists,
                    isFavorite = song.id in favoriteIds,
                    onDismiss = { songOptionsId = null },
                    onToggleFavorite = { onToggleFavorite(song) },
                    onAddToPlaylist = { playlistId -> onAddToPlaylist(playlistId, song.id) }
                )
            }
        }

        // DETALLE DE PLAYLIST A PANTALLA COMPLETA
        selectedPlaylistForDetail?.let { playlist ->
            val currentPlaylist = playlists.find { it.id == playlist.id } ?: playlist

            PlaylistDetailScreen(
                onPlayContext = onPlayContext,
                playlist = currentPlaylist,
                onToggleFavorite = onToggleFavorite,
                allSongs = songs,
                playerState = playerState,
                favoriteIds = favoriteIds,
                isDarkMode = isDarkMode,
                onBackClick = { selectedPlaylistForDetail = null },
                onAddSongsConfirmed = { selectedIds ->
                    onAddSongsToPlaylist(currentPlaylist.id, selectedIds)
                },
                onPlayAllClick = { isShuffle ->
                    if (currentPlaylist.songs.isNotEmpty()) {
                        val targetSong = if (isShuffle) currentPlaylist.songs.shuffled().first() else currentPlaylist.songs.first()
                        onSongClickWithPlaylist(targetSong, currentPlaylist.songs)
                    }
                },
                onSongClick = { song ->
                    onSongClickWithPlaylist(song, currentPlaylist.songs)
                },
                onRemoveSongClick = { songToRemove ->
                    val updatedIds = currentPlaylist.songs.map { it.id }.toMutableList()
                    updatedIds.remove(songToRemove.id)
                    onAddSongsToPlaylist(currentPlaylist.id, updatedIds)
                }
            )
        }

        activeAlbum?.let { key ->
            val tracks = albums[key].orEmpty()
            ArtistDetailBottomSheet(artistName = key.second, artistSongs = tracks, showArtistPortrait = false,
                onDismiss = { activeAlbum = null }, onSongClick = { onPlayContext(it, tracks, false) })
        }

        // DETALLE DE ARTISTA
        selectedArtistName?.let { artist ->
            ArtistDetailBottomSheet(
                artistName = artist,
                artistSongs = artistGrouped[artist] ?: emptyList(),
                onDismiss = { selectedArtistName = null },
                onSongClick = { song -> onPlayContext(song, artistGrouped[artist].orEmpty(), false) }
            )
        }
    }
}

@Composable
private fun ArtistListItem(artistName: String, songCount: Int, sampleSong: Song?, onClick: () -> Unit) {
    ListItem(modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            com.example.comarleyaetheraudio.presentation.components.ArtistPortrait(
                artistName, sampleSong, Modifier.size(52.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer))
        },
        headlineContent = { Text(artistName, style = MaterialTheme.typography.titleMedium) },
        supportingContent = { Text(if (songCount == 1) "1 canción" else "$songCount canciones") })
}

@Composable
internal fun LibraryToolbar(
    stats: String, filtered: Boolean, order: LibraryOrder,
    showFilters: () -> Unit, sort: (LibraryOrder) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(c.surfaceContainer, MaterialTheme.shapes.large)
        .padding(horizontal = 6.dp, vertical = 1.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(showFilters, Modifier.testTag("library_filters").heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)) {
                Icon(PrismIcons.Mix, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (filtered) "Filtros activos" else "Vista y filtros", style = MaterialTheme.typography.labelMedium)
            }
            Box {
                TextButton({ open = true }, Modifier.testTag("library_order").heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Sort, "Ordenar", Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(order.label, style = MaterialTheme.typography.labelMedium)
                }
                DropdownMenu(open, { open = false }) {
                    LibraryOrder.entries.forEach { option ->
                        DropdownMenuItem({ Text(option.label) }, { sort(option); open = false },
                            trailingIcon = { if (option == order) Icon(Icons.Default.Check, "Seleccionado") })
                    }
                }
            }
        }
        Text(stats, Modifier.padding(start = 10.dp, bottom = 4.dp).horizontalScroll(rememberScrollState()),
            style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant, maxLines = 1)
    }
}
