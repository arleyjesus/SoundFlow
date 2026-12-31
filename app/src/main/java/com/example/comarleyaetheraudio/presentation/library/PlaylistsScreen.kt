package com.example.comarleyaetheraudio.presentation.library

import com.example.comarleyaetheraudio.presentation.components.section
import com.example.comarleyaetheraudio.presentation.components.LibraryGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextOverflow
import com.example.comarleyaetheraudio.presentation.components.dialogs.CreatePlaylistDialog
import com.example.comarleyaetheraudio.presentation.components.dialogs.SoundFlowDialog
import com.example.comarleyaetheraudio.presentation.components.playlistSummary
import com.example.comarleyaetheraudio.ui.theme.glassPanel
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.domain.model.AudioPlayerState
import com.example.comarleyaetheraudio.domain.model.Playlist
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.playlist.AddSongsToPlaylistDialog

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(
    playlists: List<Playlist>,
    allSongs: List<Song>,
    playerState: AudioPlayerState,
    favoriteIds: List<Long>,
    onPlaylistClick: (Playlist) -> Unit,
    onSongClick: (Song, List<Song>) -> Unit,
    onPlayAllPlaylist: (Playlist, Boolean) -> Unit,
    onCreatePlaylistClick: (String) -> Unit,
    onRenamePlaylist: (Playlist, String) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    onAddSongsToPlaylist: (Long, List<Long>) -> Unit,
    onMoreSongOptionsClick: (Song) -> Unit = {}
) {
    var playlistMenuTarget by remember { mutableStateOf<Playlist?>(null) }
    var renameId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var playlistIdToAddSongs by rememberSaveable { mutableStateOf<Long?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (playlists.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Crea tu primera playlist",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Crear playlist")
                    }
                }
            }
        } else {
            LibraryGrid(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                section {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tus playlists", modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        IconButton(onClick = { showCreateDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Crear", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                items(playlists, key = { it.id }) { playlist ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassPanel(RoundedCornerShape(20.dp), subtle = true)
                            .combinedClickable(
                                onClick = { onPlaylistClick(playlist) },
                                onLongClick = { playlistMenuTarget = playlist }
                            ),
                        color = androidx.compose.ui.graphics.Color.Transparent,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            com.example.comarleyaetheraudio.presentation.components.PlaylistCover(playlist, Modifier.size(68.dp))

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = playlistSummary(playlist),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Box {
                                IconButton(onClick = { playlistMenuTarget = playlist }) {
                                    Icon(
                                        Icons.Default.MoreVert,
                                        contentDescription = "Opciones",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                DropdownMenu(
                                    expanded = playlistMenuTarget?.id == playlist.id,
                                    onDismissRequest = { playlistMenuTarget = null }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Editar selección") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, null) },
                                        onClick = {
                                            playlistIdToAddSongs = playlist.id
                                            playlistMenuTarget = null
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Cambiar nombre") },
                                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                        onClick = {
                                            renameId = playlist.id
                                            playlistMenuTarget = null
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Eliminar playlist") },
                                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                        onClick = {
                                            deleteId = playlist.id
                                            playlistMenuTarget = null
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) CreatePlaylistDialog(playlists, onDismiss = { showCreateDialog = false }) {
        onCreatePlaylistClick(it)
        showCreateDialog = false
    }
    playlists.find { it.id == renameId }?.let { playlist ->
        CreatePlaylistDialog(playlists, playlist, { renameId = null }) {
            onRenamePlaylist(playlist, it)
            renameId = null
        }
    }
    playlists.find { it.id == deleteId }?.let { playlist ->
        SoundFlowDialog(
            onDismissRequest = { deleteId = null },
            title = { Text("¿Eliminar ${playlist.name}?") },
            text = { Text("Se conservarán las canciones de tu biblioteca.") },
            dismissButton = { TextButton({ deleteId = null }) { Text("Cancelar") } },
            confirmButton = {
                Button({ deleteId = null; onDeletePlaylist(playlist) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                    Text("Eliminar")
                }
            }
        )
    }

    playlistIdToAddSongs?.let { playlistId ->
        val currentPlaylist = playlists.find { it.id == playlistId }
        val existingIds = currentPlaylist?.songs?.map { it.id } ?: emptyList()

        AddSongsToPlaylistDialog(
            availableSongs = allSongs,
            alreadyAddedSongIds = existingIds,
            onDismiss = { playlistIdToAddSongs = null },
            onAddSongsConfirmed = { selectedIds ->
                onAddSongsToPlaylist(playlistId, selectedIds)
                playlistIdToAddSongs = null
            }
        )
    }
}
