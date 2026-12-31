package com.example.comarleyaetheraudio.presentation.playlist

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.components.common.CoverImage
import com.example.comarleyaetheraudio.presentation.components.dialogs.KeyboardViewport
import com.example.comarleyaetheraudio.ui.theme.PrismIcons
import com.example.comarleyaetheraudio.ui.theme.glassPanel
import kotlinx.coroutines.*

@Composable
fun AddSongsToPlaylistDialog(
    availableSongs: List<Song>,
    alreadyAddedSongIds: List<Long> = emptyList(),
    onDismiss: () -> Unit,
    onAddSongsConfirmed: (List<Long>) -> Unit
) {
    val selected = rememberSaveable(alreadyAddedSongIds, saver = listSaver(
        save = { map: androidx.compose.runtime.snapshots.SnapshotStateMap<Long, Boolean> -> map.keys.toList() },
        restore = { ids -> mutableStateMapOf<Long, Boolean>().apply { ids.forEach { put(it, true) } } }
    )) {
        mutableStateMapOf<Long, Boolean>().apply { alreadyAddedSongIds.forEach { put(it, true) } }
    }
    var query by rememberSaveable { mutableStateOf("") }
    val visible by produceState(emptyList<Song>(), query, availableSongs) {
        val needle = query.trim()
        value = withContext(Dispatchers.Default) {
            availableSongs.filter { ensureActive()
                needle.isBlank() || it.title.contains(needle, true) || it.artist.contains(needle, true) ||
                    it.album.contains(needle, true)
            }.distinctBy { it.id }
        }
    }
    val compact = com.example.comarleyaetheraudio.ui.theme.windowSizeDp().height.value.toInt() < 500 ||
        androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.4f
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val focus = LocalFocusManager.current
        Surface(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).imePadding().padding(if (compact) 4.dp else 12.dp).widthIn(max = 560.dp)
            .fillMaxWidth().fillMaxHeight(if (compact) 1f else .92f), shape = MaterialTheme.shapes.extraLarge) {
            KeyboardViewport(Modifier.glassPanel().padding(horizontal = 14.dp, vertical = 8.dp), 212.dp) {
                if (!compact) Text("Editar selección", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(query, { query = it }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                    leadingIcon = { Icon(PrismIcons.Search, null) },
                    trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) {
                        Icon(Icons.Default.Clear, "Limpiar búsqueda")
                    } },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    placeholder = { Text("Buscar música", maxLines = 1) })
                LazyColumn(Modifier.weight(1f)) {
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { visible.forEach { selected[it.id] = true } }) { Text("Todas") }
                            TextButton(onClick = { visible.forEach { selected.remove(it.id) } }) { Text("Ninguna") }
                            Text("· ${visible.size}", style = MaterialTheme.typography.labelMedium)
                        }
                        if (visible.isEmpty()) Text("Sin coincidencias", Modifier.padding(12.dp))
                    }
                    items(visible, key = { it.id }) { song ->
                        val checked = selected.containsKey(song.id)
                        val tint by androidx.compose.animation.animateColorAsState(
                            if (checked) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                            androidx.compose.animation.core.tween(if (com.example.comarleyaetheraudio.ui.theme.LocalAppearance.current.motionEnabled) 140 else 0),
                            label = "selection")
                        Surface(color = tint, shape = MaterialTheme.shapes.large,
                            contentColor = if (checked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface) {
                            Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox) {
                                if (it) selected[song.id] = true else selected.remove(song.id)
                            }.padding(8.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CoverImage(song, Modifier.size(52.dp), shape = MaterialTheme.shapes.medium)
                                Column(Modifier.weight(1f)) {
                                    Text(song.title, style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    val time = if (song.duration > 0) " · %d:%02d".format(song.duration / 60000, song.duration / 1000 % 60) else ""
                                    Text(song.artist + time, style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Checkbox(checked, onCheckedChange = null)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(com.example.comarleyaetheraudio.ui.theme.SoundFlowIcons.Back, "Cancelar")
                    }
                    Button(onClick = {
                        // Keep relations hidden by a filter, and preserve original relative order.
                        val ids = LinkedHashSet<Long>()
                        alreadyAddedSongIds.filterTo(ids) { it in selected }
                        availableSongs.forEach { if (it.id in selected) ids.add(it.id) }
                        onAddSongsConfirmed(ids.toList())
                    }, modifier = Modifier.weight(1f)) { Text("Guardar (${selected.size})") }
                }
            }
        }
    }
}
