package com.example.comarleyaetheraudio.presentation.player

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.components.items.SongItem
import com.example.comarleyaetheraudio.ui.theme.glassPanel
import kotlinx.coroutines.launch

@Composable
internal fun QueuePanel(tracks: List<Song>, library: List<Song>, active: Song, shuffle: Boolean,
                        edit: (List<Song>, List<Song>) -> Boolean, save: suspend () -> Boolean,
                        play: (Song) -> Unit) {
    var undo by remember { mutableStateOf<Pair<List<Song>, List<Song>>?>(null) }
    var message by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    fun submit(after: List<Song>, reverse: Boolean = false) {
        message = if (edit(tracks, after)) {
            undo = if (reverse) null else after to tracks
            adding = false
            ""
        } else "La cola cambió. Comprueba el orden e inténtalo de nuevo."
    }
    val list = remember(tracks, library, adding, query) {
        if (!adding) tracks else {
            val seen = tracks.mapTo(HashSet()) { it.id }
            library.filter { it.id !in seen && (it.title.contains(query, true) || it.artist.contains(query, true)) }
        }
    }
    Column(Modifier.fillMaxWidth().glassPanel().padding(horizontal = 16.dp, vertical = 12.dp).navigationBarsPadding().imePadding()) {
        LazyColumn(Modifier.weight(1f, fill = false)) {
            item {
                Text(if (adding) "Añadir a la cola" else "Cola de reproducción", style = MaterialTheme.typography.titleLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { adding = !adding; query = ""; message = "" }) { Text(if (adding) "Volver" else "Añadir") }
                    if (!adding) {
                        TextButton(onClick = { scope.launch {
                            message = if (save()) "Sesión guardada en este dispositivo. Retómala desde Inicio." else "No se pudo guardar la sesión."
                        } }, modifier = Modifier.weight(1f)) { Text("Guardar sesión") }
                        undo?.takeIf { it.first == tracks }?.let { state ->
                            TextButton(onClick = { submit(state.second, true) }) { Text("Deshacer") }
                        }
                    }
                }
                if (adding) OutlinedTextField(query, { query = it }, label = { Text("Buscar canción o artista") }, singleLine = true)
                if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodySmall)
                if (!adding && shuffle) Text("Orden de origen · aleatorio activo", style = MaterialTheme.typography.labelMedium)
                if (list.isEmpty()) Text("Sin canciones nuevas para añadir", Modifier.padding(16.dp))
            }
            itemsIndexed(list, key = { _, s -> s.id }) { i, song ->
                var menu by remember { mutableStateOf(false) }
                if (adding) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.example.comarleyaetheraudio.presentation.components.common.CoverImage(song, Modifier.size(44.dp))
                        TextButton(onClick = { submit(tracks + song) }) { Text("+  ${song.title} · ${song.artist}") }
                    }
                } else Box {
                    SongItem(song, onClick = { play(song) }, isActive = song.id == active.id, onMoreOptionsClick = { menu = true })
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        fun move(to: Int) {
                            menu = false
                            submit(tracks.toMutableList().apply { add(to, removeAt(i)) })
                        }
                        val here = tracks.indexOfFirst { it.id == active.id }
                        if (here >= 0 && !shuffle && i != here && i != here + 1)
                            DropdownMenuItem(text = { Text("Reproducir a continuación") },
                                onClick = { move(if (i < here) here else here + 1) })
                        if (i > 0) DropdownMenuItem(text = { Text("Subir") }, onClick = { move(i - 1) })
                        if (i < tracks.lastIndex) DropdownMenuItem(text = { Text("Bajar") }, onClick = { move(i + 1) })
                        if (i != here) DropdownMenuItem(text = { Text("Quitar de la cola") },
                            onClick = { menu = false; submit(tracks.filterNot { it.id == song.id }) })
                        if (tracks.size == 1) DropdownMenuItem(text = { Text("Añadir otra canción") }, onClick = { menu = false; adding = true })
                    }
                }
            }
        }
    }
}
