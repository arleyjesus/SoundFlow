package com.example.comarleyaetheraudio.presentation.library

import com.example.comarleyaetheraudio.ui.theme.LocalAppearance

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.comarleyaetheraudio.data.local.util.ArtistImageFetcher
import com.example.comarleyaetheraudio.data.local.util.CoverCacheManager
import com.example.comarleyaetheraudio.domain.model.AudioPlayerState
import com.example.comarleyaetheraudio.domain.model.Playlist
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.components.common.EmptyState
import com.example.comarleyaetheraudio.presentation.components.common.ShimmerTrackList
import com.example.comarleyaetheraudio.presentation.components.items.SongItem
import com.example.comarleyaetheraudio.presentation.components.items.SongOptionsMenuSheet
import com.example.comarleyaetheraudio.presentation.library.components.ArtistDetailBottomSheet
import com.example.comarleyaetheraudio.presentation.playlist.PlaylistDetailScreen
import kotlinx.coroutines.launch
import java.io.File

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
    val albums = remember(songs) { songs.groupBy { it.artist to it.album } }
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val animationsEnabled = LocalAppearance.current.motionEnabled

    var selectedArtistName by remember { mutableStateOf<String?>(null) }
    var songOptionsId by remember { mutableStateOf<Long?>(null) }
    var selectedPlaylistForDetail by remember { mutableStateOf<Playlist?>(null) }

    // ⚡ Estado para el filtro de ordenamiento en la pestaña de canciones
    var showOrderMenu by remember { mutableStateOf(false) }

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
    var filters by remember { mutableStateOf(false) }
    val filtering = genre.isNotBlank() || year.isNotBlank() || longTracks || highRate
    if (filters) AlertDialog(onDismissRequest = { filters = false },
        title = { Text("Vista y filtros") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
    val totalStatsText by remember(songs) {
        derivedStateOf {
            val totalMs = songs.sumOf { it.duration }
            val hours = totalMs / (1000 * 60 * 60)
            val minutes = (totalMs % (1000 * 60 * 60)) / (1000 * 60)
            if (hours > 0) "${songs.size} Canciones • ${hours} h ${minutes} min"
            else "${songs.size} Canciones • ${minutes} min"
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(backgroundColor)) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (com.example.comarleyaetheraudio.ui.theme.windowSizeDp().height.value.toInt() >= 480) Text("Biblioteca", style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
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
                        // ⚡ Lista de canciones ordenada dinámicamente
                        val ordered = remember(songs, libraryOrder) {
                            com.example.comarleyaetheraudio.domain.library.orderedLibrary(songs, libraryOrder,
                                { it.id }, { it.title }, { it.artist }, { it.addedAtMs })
                        }

                        val sortedSongs = remember(ordered, genre, year, longTracks, highRate) {
                            if (!filtering) ordered else ordered.filter {
                                it.genre.contains(genre.trim(), ignoreCase = true) &&
                                    (year.isEmpty() || it.year.take(4) == year) &&
                                    (!longTracks || it.duration >= 300000L) &&
                                    (!highRate || it.sampleRate >= 48000)
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (songs.isEmpty()) {
                                item(key = "empty_or_loading") {
                                    if (isLoading) ShimmerTrackList()
                                    else EmptyState(
                                        icon = Icons.Default.LibraryMusic,
                                        title = "Tu biblioteca está vacía",
                                        message = "Añade una carpeta de música desde Perfil para empezar.",
                                        modifier = Modifier.height(320.dp)
                                    )
                                }
                            }
                            item(contentType = "header_stats") {
                                androidx.compose.foundation.layout.FlowRow(
                                    modifier = Modifier.fillMaxWidth()
                                        .background(cardBgColor, RoundedCornerShape(16.dp))
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    itemVerticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (filtering) "${sortedSongs.size} de ${songs.size}" else totalStatsText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(onClick = { filters = true }) {
                                        Text(if (filtering) "Filtros activos" else "Vista y filtros")
                                    }
                                    Box {
                                    TextButton(onClick = { showOrderMenu = true }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = "Ordenar",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = libraryOrder.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    DropdownMenu(expanded = showOrderMenu, onDismissRequest = { showOrderMenu = false }) {
                                        com.example.comarleyaetheraudio.domain.library.LibraryOrder.entries.forEach { order ->
                                            DropdownMenuItem(text = { Text(order.label) }, onClick = {
                                                onLibraryOrder(order); showOrderMenu = false
                                            })
                                        }
                                    }
                                    }
                                }
                            }
                            if (filtering && sortedSongs.isEmpty()) item {
                                Text("Sin coincidencias. Cambia o limpia los filtros.", Modifier.padding(16.dp))
                            }
                            items(sortedSongs, key = { song -> song.id }) { song ->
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
                    1 -> {
                        LazyColumn(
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
                        LazyColumn(Modifier.fillMaxSize()) {
                            if (albums.isEmpty()) item { Text("Aún no hay álbumes", Modifier.padding(20.dp)) }
                            items(albums.keys.sortedBy { it.second }) { key ->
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
        supportingContent = { Text("$songCount canciones") })
}
