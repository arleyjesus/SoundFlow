package com.example.comarleyaetheraudio.presentation.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.example.comarleyaetheraudio.data.local.CollectionBackup
import com.example.comarleyaetheraudio.data.local.MusicDatabase
import kotlinx.coroutines.*

@Composable
internal fun BackupPanel() {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val backup = remember(context) { CollectionBackup(MusicDatabase.getDatabase(context)) }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<Pair<ByteArray, CollectionBackup.Preview>?>(null) }
    fun perform(block: suspend () -> String) {
        busy = true
        message = ""
        scope.launch {
            try { message = block() }
            catch (cancel: CancellationException) { throw cancel }
            catch (_: Exception) { message = "Operación rechazada. Comprueba el archivo, el catálogo y los permisos." }
            finally { busy = false }
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) perform {
            withContext(Dispatchers.IO) {
                val bytes = backup.export()
                checkNotNull(resolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
                val copy = checkNotNull(resolver.openInputStream(uri)).use(CollectionBackup::read)
                check(copy.contentEquals(bytes))
                backup.preview(copy)
            }
            "Copia guardada y verificada."
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) perform {
            pending = withContext(Dispatchers.IO) {
                val bytes = checkNotNull(resolver.openInputStream(uri)).use(CollectionBackup::read)
                bytes to backup.preview(bytes)
            }
            ""
        }
    }
    Text("Copia de colecciones", style = MaterialTheme.typography.titleMedium)
    Text("Favoritos y playlists del mismo catálogo. Incluye nombres sin cifrar. Elige un destino privado y abre solo copias propias. No contiene audio ni permisos.",
        style = MaterialTheme.typography.bodySmall)
    OutlinedButton(onClick = { save.launch("SoundFlow.sfc") }, enabled = !busy) { Text("Guardar copia") }
    OutlinedButton(onClick = { open.launch(arrayOf("*/*")) }, enabled = !busy) { Text("Revisar copia") }
    if (busy) LinearProgressIndicator()
    if (message.isNotEmpty()) Text(message)
    pending?.let { (bytes, info) ->
        AlertDialog(onDismissRequest = { pending = null }, title = { Text("Combinar colecciones") },
            text = {
                val favorites = if (info.favorites == 1) "1 favorito" else "${info.favorites} favoritos"
                val lists = if (info.lists == 1) "1 playlist" else "${info.lists} playlists"
                val links = if (info.links == 1) "1 vínculo" else "${info.links} vínculos"
                Text("La copia contiene $favorites, $lists y $links. Se añadirán solo los que falten.")
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancelar") } },
            confirmButton = { Button(onClick = {
                pending = null
                perform {
                    withContext(Dispatchers.IO) { backup.restore(bytes) }
                    "Colecciones combinadas."
                }
            }) { Text("Restaurar") } })
    }
}
