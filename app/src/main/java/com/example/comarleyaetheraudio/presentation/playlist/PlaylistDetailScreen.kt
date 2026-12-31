package com.example.comarleyaetheraudio.presentation.playlist

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.data.local.util.PlaylistArt
import com.example.comarleyaetheraudio.domain.model.AudioPlayerState
import com.example.comarleyaetheraudio.domain.model.Playlist
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.components.PlaylistCover
import com.example.comarleyaetheraudio.presentation.components.common.CoverImage
import com.example.comarleyaetheraudio.presentation.components.playlistSummary
import com.example.comarleyaetheraudio.ui.theme.PrismIcons
import com.example.comarleyaetheraudio.ui.theme.SoundFlowIcons
import com.example.comarleyaetheraudio.ui.theme.appBackdropModifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PlaylistDetailScreen(
    playlist: Playlist,
    allSongs: List<Song> = emptyList(),
    playerState: AudioPlayerState,
    favoriteIds: List<Long>,
    isDarkMode: Boolean = false,
    onBackClick: () -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onAddSongsConfirmed: (List<Long>) -> Unit,
    onPlayAllClick: (Boolean) -> Unit,
    onSongClick: (Song) -> Unit,
    onRemoveSongClick: (Song) -> Unit,
    onPlayContext: ((Song, List<Song>, Boolean) -> Unit)? = null
) {
    BackHandler {
        onBackClick()
    }

    val context = LocalContext.current
    var expandedMenuSongId by remember { mutableStateOf<Long?>(null) }
    var showAddSongsDialog by rememberSaveable(playlist.id) { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    var coverMessage by remember(playlist.id) { mutableStateOf("") }
    fun setCover(uri: android.net.Uri?) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { PlaylistArt.update(context, playlist.id, uri) }
            coverMessage = if (ok) "" else "No se pudo leer la imagen. Se conservó la portada."
        }
    }
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) setCover(uri)
    }
    var query by rememberSaveable(playlist.id) { mutableStateOf("") }
    var alphabetic by rememberSaveable(playlist.id) { mutableStateOf(false) }
    val sortedPlaylistSongs = remember(playlist.songs, alphabetic, query) {
        val term = query.trim()
        val matches = if (term.isEmpty()) playlist.songs else playlist.songs.filter {
            it.title.contains(term, true) || it.artist.contains(term, true) || it.album.contains(term, true)
        }
        if (alphabetic) matches.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }) else matches
    }
    fun move(song: Song, delta: Int) {
        expandedMenuSongId = null
        val ids = playlist.songs.map { it.id }.toMutableList()
        val from = ids.indexOf(song.id)
        if (from >= 0 && from + delta in ids.indices) {
            ids.add(from + delta, ids.removeAt(from))
            onAddSongsConfirmed(ids)
        }
    }
    fun playVisible(shuffle: Boolean) {
        if (onPlayContext == null) onPlayAllClick(shuffle)
        else if (sortedPlaylistSongs.isNotEmpty()) {
            val first = if (shuffle) sortedPlaylistSongs.random() else sortedPlaylistSongs.first()
            onPlayContext(first, sortedPlaylistSongs, shuffle)
        }
    }

    // This detail is layered on top of the library, so its scrim must end in an opaque color.
    val backgroundColor = MaterialTheme.colorScheme.background
    val cardBgColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onSurface

    var coverMenu by remember { mutableStateOf(false) }
    val favorites = remember(favoriteIds) { favoriteIds.toSet() }
    Column(Modifier.fillMaxSize().background(backgroundColor).appBackdropModifier()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBackClick) { Icon(SoundFlowIcons.Back, "Volver") }
            Text("Playlist", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            IconButton({ showAddSongsDialog = true }) { Icon(Icons.Rounded.Add, "Editar selección") }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        PlaylistCover(playlist, Modifier.widthIn(max = 208.dp).fillMaxWidth(.85f)
                            .aspectRatio(1f).clip(MaterialTheme.shapes.large)
                            .clickable(onClickLabel = "Cambiar portada") { coverMenu = true })
                        FilledTonalIconButton({ coverMenu = true }, Modifier.align(Alignment.BottomEnd)) {
                            Icon(Icons.Rounded.Collections, "Portada")
                        }
                        DropdownMenu(coverMenu, { coverMenu = false }) {
                            DropdownMenuItem({ Text("Elegir portada") }, {
                                coverMenu = false
                                choose.launch("image/*")
                            })
                            DropdownMenuItem({ Text("Usar mosaico") }, { coverMenu = false; setCover(null) })
                        }
                    }
                    if (coverMessage.isNotBlank()) Text(coverMessage, color = MaterialTheme.colorScheme.error)
                    Text(playlist.name, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, maxLines = 3, textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis)
                    Text(playlistSummary(playlist), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (playlist.songs.isEmpty()) {
                        Button({ showAddSongsDialog = true }) { Text("Añadir canciones") }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button({ playVisible(false) }, Modifier.weight(1f).heightIn(min = 48.dp),
                                enabled = sortedPlaylistSongs.isNotEmpty()) {
                                Icon(SoundFlowIcons.Play, null, Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reproducir")
                            }
                            FilledTonalIconButton({ playVisible(true) }, enabled = sortedPlaylistSongs.isNotEmpty()) {
                                Icon(SoundFlowIcons.Shuffle, "Aleatorio")
                            }
                        }
                        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
                            leadingIcon = { Icon(PrismIcons.Search, null) },
                            trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) {
                                Icon(Icons.Rounded.Clear, "Limpiar búsqueda")
                            } },
                            label = { Text("Buscar en la playlist", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true, shape = MaterialTheme.shapes.large)
                        TextButton({ alphabetic = !alphabetic }, Modifier.align(Alignment.Start)) {
                            Icon(Icons.AutoMirrored.Filled.Sort, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (alphabetic) "Título A–Z" else "Orden de la playlist")
                        }
                        if (sortedPlaylistSongs.isEmpty()) Text("Sin coincidencias")
                    }
                }
            }
            items(sortedPlaylistSongs, key = { it.id }) { song ->
                val isCurrentPlaying = playerState.currentSong?.id == song.id
                val isFavorite = song.id in favorites

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCurrentPlaying) MaterialTheme.colorScheme.primaryContainer else cardBgColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .clickable { if (onPlayContext != null) onPlayContext(song, sortedPlaylistSongs, false) else onSongClick(song) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverImage(song, Modifier.size(48.dp), shape = MaterialTheme.shapes.medium)

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isCurrentPlaying) MaterialTheme.colorScheme.primary else textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconToggleButton(isFavorite, { onToggleFavorite(song) }) {
                            Icon(if (isFavorite) SoundFlowIcons.FavoriteSelected else SoundFlowIcons.Favorite,
                                if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos")
                        }

                        Box {
                            IconButton(onClick = { expandedMenuSongId = song.id }) {
                                Icon(SoundFlowIcons.More, contentDescription = "Opciones de ${song.title}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            DropdownMenu(
                                expanded = expandedMenuSongId == song.id,
                                onDismissRequest = { expandedMenuSongId = null }
                            ) {
                                if (!alphabetic && query.isBlank()) {
                                    if (song != playlist.songs.firstOrNull())
                                        DropdownMenuItem({ Text("Subir una posición") }, { move(song, -1) })
                                    if (song != playlist.songs.lastOrNull())
                                        DropdownMenuItem({ Text("Bajar una posición") }, { move(song, 1) })
                                }
                                DropdownMenuItem(
                                    text = { Text("Eliminar de la playlist") },
                                    onClick = {
                                        onRemoveSongClick(song)
                                        expandedMenuSongId = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showAddSongsDialog) {
            val existingIds = playlist.songs.map { it.id }
            AddSongsToPlaylistDialog(
                availableSongs = allSongs,
                alreadyAddedSongIds = existingIds,
                onDismiss = { showAddSongsDialog = false },
                onAddSongsConfirmed = { selectedIds ->
                    onAddSongsConfirmed(selectedIds)
                    showAddSongsDialog = false
                }
            )
        }
    }
}
