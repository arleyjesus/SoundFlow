package com.example.comarleyaetheraudio.presentation.home.components

import com.example.comarleyaetheraudio.presentation.components.LibraryGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.components.items.SongItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesBottomSheet(
    favoriteSongs: List<Song>,
    onDismiss: () -> Unit,
    onSongClick: (Song) -> Unit,
    onRemove: (Song) -> Unit
) {
    ModalBottomSheet(
        sheetMaxWidth = 920.dp,
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxHeight(if (com.example.comarleyaetheraudio.presentation.components.wideWindow()) 1f else .85f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("Favoritos", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold)
                Text(if (favoriteSongs.size == 1) "1 canción" else "${favoriteSongs.size} canciones",
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (favoriteSongs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No has agregado canciones a tus favoritos.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LibraryGrid(
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(favoriteSongs, key = { it.id }) { song ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SongItem(song, modifier = Modifier.weight(1f), onClick = {
                                onSongClick(song)
                                onDismiss()
                            })
                            IconButton(onClick = { onRemove(song) }) {
                                Icon(Icons.Default.Favorite, "Quitar ${song.title} de favoritos",
                                    tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
