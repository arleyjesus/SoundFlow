package com.example.comarleyaetheraudio.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.comarleyaetheraudio.data.local.util.CoverCacheManager
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.ui.theme.SoundFlowIcons
import java.io.File
import com.example.comarleyaetheraudio.domain.model.Playlist
import com.example.comarleyaetheraudio.data.local.util.PlaylistArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PlaylistCover(playlist: Playlist, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val revision by PlaylistArt.revision.collectAsState()
    val custom by produceState<File?>(null, playlist.id, revision) {
        value = withContext(Dispatchers.IO) { PlaylistArt.file(context, playlist.id).takeIf { it.isFile } }
    }
    val tiles = remember(playlist.songs) { playlist.songs.take(4) }
    val frame = modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primaryContainer)
    if (custom != null) {
        key(revision) {
            AsyncImage(coil.request.ImageRequest.Builder(context).data(custom)
                .memoryCachePolicy(coil.request.CachePolicy.DISABLED).build(), null, frame, contentScale = ContentScale.Crop)
        }
        return
    }
    Row(frame, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        val columns = if (tiles.size < 2) 1 else 2
        repeat(columns) { column ->
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val rows = if (tiles.size == 4 || (tiles.size == 3 && column == 1)) 2 else 1
                repeat(rows) { row ->
                    val i = if (tiles.size == 3) column + row else column + row * columns
                    PlaylistTile(tiles.getOrNull(i), Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun PlaylistTile(song: Song?, modifier: Modifier) {
    val context = LocalContext.current
    var file by remember(song?.id, song?.albumArtUri) { mutableStateOf<File?>(null) }
    LaunchedEffect(song?.id, song?.albumArtUri, song?.path) {
        file = song?.let { CoverCacheManager.getOrFetchCover(context, it.id, it.albumArtUri, it.path) }
    }
    Box(modifier, contentAlignment = androidx.compose.ui.Alignment.Center) {
        if (file != null) AsyncImage(file, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(SoundFlowIcons.Playlist, null, tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(6.dp).size(24.dp))
    }
}
