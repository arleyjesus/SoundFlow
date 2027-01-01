package com.example.comarleyaetheraudio.presentation.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.data.local.*
import com.example.comarleyaetheraudio.data.repository.SettingsRepository
import com.example.comarleyaetheraudio.domain.library.*
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.components.dialogs.SoundFlowDialog
import com.example.comarleyaetheraudio.presentation.components.items.SongItem
import kotlinx.coroutines.*

@Composable
private fun Field(value: String, label: String, update: (String) -> Unit) {
    OutlinedTextField(value, { update(it.take(80)) }, Modifier.fillMaxWidth(),
        singleLine = true, label = { Text(label) })
}

@Composable
internal fun Discover(page: Int, songs: List<Song>, favorites: List<Long>, counts: Map<Long, Int>,
    play: (Song, List<Song>) -> Unit) {
    val context = LocalContext.current.applicationContext
    val db = remember { MusicDatabase.getDatabase(context) }
    val tools = remember { LibraryTools(context, db) }
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    var job by remember { mutableStateOf<Job?>(null) }
    fun run(task: suspend () -> String) {
        message = ""
        job = scope.launch {
            try { message = withContext(Dispatchers.IO) { task() } }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { message = "Revisa el archivo, el permiso o si ya existe ese nombre." }
            finally { job = null }
        }
    }
    val last = if (page == 1) remember { SettingsRepository(context).lastHeard }
        .collectAsState(emptyMap()).value else emptyMap()
    var rule by remember { mutableStateOf(Rule()) }
    var advanced by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(tools.rules.all.keys.sorted()) }
    var edit by remember { mutableStateOf<List<Song>?>(null) }
    // A superseded filter must never leave an actionable stale bulk selection.
    val result = remember(songs, rule, favorites, counts, last) { mutableStateOf<List<Song>?>(null) }
    LaunchedEffect(result) {
        val filter = rule
        if (page == 1) {
            if (songs.size > 500) delay(140)
            result.value = withContext(Dispatchers.Default) { filter.select(songs, favorites.toSet(), counts, last) }
        }
    }
    val matches = result.value.orEmpty()
    var report by remember(songs) { mutableStateOf<FileReport?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    val state = rememberLazyListState()
    LaunchedEffect(message) { if (message.isNotBlank()) state.scrollToItem(0) }
    LazyColumn(Modifier.fillMaxSize().imePadding(), state, contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (job != null) item {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            TextButton({ job?.cancel() }) { Text("Cancelar tarea") }
        }
        if (message.isNotEmpty()) item { Text(message, color = MaterialTheme.colorScheme.primary) }
        when (page) {
            1 -> {
                item {
                    Text("Colecciones automáticas", style = MaterialTheme.typography.titleLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(Shelf.entries) { s ->
                            FilterChip(rule.shelf == s, { rule = rule.copy(shelf = s) }, { Text(s.label) })
                        }
                    }
                    if (rule.shelf != Shelf.ADDED && rule.shelf != Shelf.INCOMPLETE)
                        Text("Depende del historial local. Las fechas de escucha se guardan desde 4.2.", style = MaterialTheme.typography.bodySmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(saved) { key ->
                            AssistChip({
                                tools.rules.getString(key, null)?.let { rule = decodeRule(it); name = key; advanced = true }
                            }, label = { Text(key) })
                        }
                    }
                    TextButton({ advanced = !advanced }) { Text(if (advanced) "Ocultar reglas" else "Filtros y listas inteligentes") }
                }
                if (advanced) item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Field(rule.artist, "Artista") { rule = rule.copy(artist = it) }
                        Field(rule.genre, "Género") { rule = rule.copy(genre = it) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) { Field(rule.year, "Año") { rule = rule.copy(year = it.take(4)) } }
                            Box(Modifier.weight(1f)) { Field(rule.minimum.takeIf { it > 0 }?.toString().orEmpty(), "Mín. escuchas") {
                                rule = rule.copy(minimum = it.filter(Char::isDigit).take(6).toIntOrNull() ?: 0)
                            } }
                        }
                        FilterChip(rule.favorites, { rule = rule.copy(favorites = !rule.favorites) }, { Text("Solo favoritas") })
                        Field(name, "Nombre de la lista dinámica") { name = it }
                        Row {
                            Button({
                                tools.rules.edit().putString(name.trim(), rule.encode()).apply()
                                saved = tools.rules.all.keys.sorted()
                            }, enabled = name.isNotBlank() && (saved.size < 100 || name.trim() in saved)) {
                                Text(if (name.trim() in saved) "Actualizar" else "Guardar reglas")
                            }
                            if (name.trim() in saved) TextButton({
                                tools.rules.edit().remove(name.trim()).apply()
                                saved = tools.rules.all.keys.sorted()
                                name = ""
                            }) { Text("Quitar lista") }
                        }
                        TextButton({ name = ""; rule = Rule() }) { Text("Limpiar filtros") }
                    }
                }
                item {
                    Text(if (result.value == null) "Buscando…" else if (matches.size == 1) "1 canción" else "${matches.size} canciones", style = MaterialTheme.typography.titleMedium)
                    if (matches.isNotEmpty()) {
                        Button({ play(matches.first(), matches) }, Modifier.fillMaxWidth()) { Text("Reproducir selección") }
                        TextButton({ edit = matches }, enabled = job == null) { Text("Editar datos de la selección") }
                    }
                }
                items(matches, key = { it.id }) { song -> SongItem(song, onClick = { play(song, matches) }) }
            }
            2 -> {
                item {
                    Text("Salud de la biblioteca", style = MaterialTheme.typography.titleLarge)
                    Text("Lee cada archivo completo para comprobar coincidencias exactas y carátulas incrustadas. Puede tardar y consumir datos si usas un proveedor en la nube. Tus archivos se conservan.")
                    Button({ run {
                        report = tools.inspect(songs) { progress = it }
                        "Revisión completada."
                    } }, enabled = job == null && songs.isNotEmpty()) {
                        Text(if (job == null) "Revisar ${songs.size} archivos" else "$progress de ${songs.size}")
                    }
                }
                report?.let { r ->
                    item { Text("Contenido idéntico · ${r.identical.size} grupos", style = MaterialTheme.typography.titleMedium) }
                    itemsIndexed(r.identical) { index, group ->
                        Text("Grupo ${index + 1} · ${group.size} canciones")
                        group.take(10).forEach { Text("${it.title} · ${it.folderPath}") }
                    }
                    item {
                        Text("Sin acceso · ${r.unavailable.size}", style = MaterialTheme.typography.titleMedium)
                        Text("Comprueba si cambiaron de carpeta o si falta autorización.")
                    }
                    items(r.unavailable) { Text(it.title) }
                    item { Text("Sin portada incrustada verificable · ${r.noArtwork.size}", style = MaterialTheme.typography.titleMedium) }
                    items(r.noArtwork) { s -> SongItem(s, onClick = { play(s, r.noArtwork) }) }
                }
            }
            3 -> item(key = "exchange") { Exchange(songs, db, tools, job == null, ::run) }
        }
    }
    edit?.let { selected ->
        var artist by remember { mutableStateOf("") }
        var album by remember { mutableStateOf("") }
        SoundFlowDialog({ edit = null }, { Text("Editar ${selected.size} canciones") }, {
            Column {
                Text("Solo en la biblioteca. Los campos vacíos conservan el valor anterior.")
                Field(artist, "Artista") { artist = it }
                Field(album, "Álbum") { album = it }
            }
        }, { Button({
            edit = null
            run { tools.edit(selected, artist.trim(), album.trim()); "Datos actualizados en ${selected.size} canciones." }
        }, enabled = artist.isNotBlank() || album.isNotBlank()) { Text("Aplicar") } },
            { TextButton({ edit = null }) { Text("Cancelar") } })
    }
}

@Composable
private fun Exchange(songs: List<Song>, db: MusicDatabase, tools: LibraryTools, ready: Boolean,
                     run: (suspend () -> String) -> Unit) {
    val resolver = LocalContext.current.contentResolver
    val lists by remember { db.playlistDao().getAllPlaylists() }.collectAsState(emptyList())
    var selected by remember { mutableLongStateOf(0L) }
    var match by remember(songs) { mutableStateOf<PlaylistMatch?>(null) }
    var name by remember { mutableStateOf("") }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) run {
            match = null
            val names = tools.names(songs)
            val result = checkNotNull(resolver.openInputStream(uri)).use { M3u.match(it, names) }
            match = result
            "${result.ids.size} canciones · ${result.ambiguous} ambiguas · ${result.missing} sin coincidencia"
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        if (uri != null) run {
            val byId = songs.associateBy { it.id }
            val entries = db.playlistDao().getSongIdsForPlaylist(selected).map { byId.getValue(it) }
            val names = tools.names(entries)
            val bytes = M3u.encode(entries.map { names.getValue(it.id) })
            checkNotNull(resolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
            "Lista M3U guardada · ${entries.size} canciones"
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Intercambiar playlists", style = MaterialTheme.typography.titleLarge)
        Text("M3U en UTF-8. Se usan nombres de archivo locales y se omiten los enlaces externos y las coincidencias ambiguas. Guarda la lista junto a los archivos.")
        Button({ open.launch(arrayOf("*/*")) }, enabled = ready) { Text("Leer M3U") }
        match?.let { result ->
            Field(name, "Nueva playlist") { name = it }
            Button({ run {
                tools.create(name.trim(), result.ids)
                match = null
                "Playlist creada."
            } }, enabled = ready && result.ids.isNotEmpty() && name.isNotBlank()) { Text("Importar ${result.ids.size} canciones") }
        }
        HorizontalDivider()
        Text("Exportar una playlist", style = MaterialTheme.typography.titleMedium)
        if (lists.isEmpty()) Text("Crea una playlist para poder exportarla.")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(lists) { list ->
                FilterChip(selected == list.id, { selected = list.id }, { Text(list.name) }, enabled = ready)
            }
        }
        OutlinedButton({ save.launch("SoundFlow.m3u8") }, enabled = ready && selected != 0L) { Text("Guardar M3U") }
    }
}
