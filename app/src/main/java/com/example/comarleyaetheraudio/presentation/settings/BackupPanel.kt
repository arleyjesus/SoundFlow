package com.example.comarleyaetheraudio.presentation.settings

import com.example.comarleyaetheraudio.presentation.components.dialogs.SoundFlowDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.example.comarleyaetheraudio.data.local.CollectionBackup
import com.example.comarleyaetheraudio.data.local.MusicDatabase
import kotlinx.coroutines.*
import android.os.Build
import androidx.compose.foundation.layout.Column
import com.example.comarleyaetheraudio.data.local.PortableBackup
import com.example.comarleyaetheraudio.data.local.CollectionEnvelope

@Composable
internal fun BackupPanel() {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val backup = remember(context) { CollectionBackup(MusicDatabase.getDatabase(context)) }
    val portable = remember(context) { PortableBackup(context, MusicDatabase.getDatabase(context)) }
    var plan by remember { mutableStateOf<PortableBackup.Plan?>(null) }
    var progress by remember { mutableStateOf("") }
    fun report(i: Int, n: Int) { progress = "Archivos verificados · $i de $n" }
    val scope = rememberCoroutineScope()
    // Intentionally not rememberSaveable: no secrets in saved instance state.
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<Pair<ByteArray, CollectionBackup.Preview>?>(null) }
    fun perform(block: suspend () -> String) {
        busy = true
        progress = ""
        message = ""
        scope.launch {
            try { message = block() }
            catch (cancel: CancellationException) { throw cancel }
            catch (_: PortableBackup.PartialRestore) {
                message = "Colecciones guardadas. La importación de ajustes o historial quedó incompleta. Puedes repetirla."
            }
            catch (_: Exception) { message = "Operación rechazada. Revisa la frase, el archivo, el catálogo y los permisos." }
            finally { password = ""; busy = false }
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) perform {
            withContext(Dispatchers.IO) {
                val raw = if (Build.VERSION.SDK_INT >= 26) portable.export(::report) else backup.export()
                val bytes = if (Build.VERSION.SDK_INT >= 26) CollectionEnvelope.seal(raw, password) else raw
                checkNotNull(resolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
                val copy = checkNotNull(resolver.openInputStream(uri)).use(CollectionBackup::readEnvelope)
                check(copy.contentEquals(bytes))
                val verified = if (Build.VERSION.SDK_INT >= 26) CollectionEnvelope.open(copy, password) else copy
                check(verified.contentEquals(raw))
                if (Build.VERSION.SDK_INT < 26) backup.preview(verified)
            }
            "Copia guardada y verificada."
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) perform {
            pending = withContext(Dispatchers.IO) {
                val data = checkNotNull(resolver.openInputStream(uri)).use(CollectionBackup::readEnvelope)
                val bytes = if (Build.VERSION.SDK_INT >= 26 && password.isNotEmpty())
                    CollectionEnvelope.open(data, password) else data
                if (password.isNotEmpty() && Build.VERSION.SDK_INT >= 26 && PortableBackup.isPortable(bytes)) {
                    plan = portable.preview(bytes, ::report)
                    null
                } else bytes to backup.preview(bytes)
            }
            ""
        }
    }
    Text("Copia de colecciones", style = MaterialTheme.typography.titleMedium)
    Text(if (Build.VERSION.SDK_INT >= 26)
        "Copia portable cifrada. Primero añade tus carpetas en el otro dispositivo. La comparación lee los archivos completos, incluso en la nube. Las canciones sin acceso quedan sin vincular. La copia excluye audio, vídeo, permisos y fondos externos."
        else "Favoritos y playlists del mismo catálogo. No incluye audio, contraseñas ni permisos.",
        style = MaterialTheme.typography.bodySmall)
    if (Build.VERSION.SDK_INT >= 26) {
        OutlinedTextField(value = password, onValueChange = { if (it.length <= 256) password = it },
            label = { Text("Frase de 12 a 256 caracteres") }, enabled = !busy, singleLine = true,
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Password))
        Text("Guarda la frase por separado. Sin ella no podrás recuperar la copia. Para leer una copia antigua sin cifrar deja el campo vacío.",
            style = MaterialTheme.typography.bodySmall)
    } else Text("Android 7 guarda copias sin cifrar. Elige un destino privado.")
    OutlinedButton(onClick = { save.launch(if (Build.VERSION.SDK_INT >= 26) "SoundFlow.sfe" else "SoundFlow.sfc") },
        enabled = !busy && (Build.VERSION.SDK_INT < 26 || password.length >= 12)) { Text("Guardar copia") }
    OutlinedButton(onClick = { open.launch(arrayOf("*/*")) }, enabled = !busy) { Text("Revisar copia") }
    if (busy) {
        LinearProgressIndicator()
        Text(progress.ifEmpty { "Verificando el respaldo…" })
    }
    plan?.let { data ->
        var styles by remember { mutableStateOf(false) }
        var history by remember { mutableStateOf(false) }
        var tags by remember { mutableStateOf(false) }
        SoundFlowDialog({ plan = null }, { Text("Migrar mi biblioteca") }, {
            Column {
                Text("${data.matches.size} coincidencias seguras · ${data.missing} sin acceso o ausentes · ${data.ambiguous} ambiguas")
                Text("${data.tracks.count { it.favorite }} favoritas y ${data.lists.size} playlists en la copia. Solo se vinculan archivos únicos. Se conserva la fecha de incorporación más antigua y se añaden al final las pistas que faltan en listas del mismo nombre.")
                data.tracks.indices.filterNot { it in data.matches }.take(4).forEach { Text("Se omite · ${data.tracks[it].title}") }
                FilterChip(styles, { styles = !styles }, { Text("Sustituir apariencia, reglas y perfiles de audio") })
                FilterChip(history, { history = !history }, { Text("Combinar historial y actividad diaria por máximo") })
                FilterChip(tags, { tags = !tags }, { Text("Reemplazar título, artista y álbum locales") })
                Text("Las preferencias se aplican después de las colecciones. El consentimiento de historial y de red se mantiene en este dispositivo.")
            }
        }, { Button({
            plan = null
            perform {
                withContext(Dispatchers.IO) { portable.restore(data, styles, history, tags) }
                "Copia aplicada a ${data.matches.size} canciones."
            }
        }, enabled = data.matches.isNotEmpty() || data.tracks.isEmpty() || styles) { Text("Restaurar") } },
            { TextButton({ plan = null }) { Text("Cancelar") } })
    }
    if (message.isNotEmpty()) Text(message)
    pending?.let { (bytes, info) ->
        SoundFlowDialog(onDismissRequest = { pending = null }, title = { Text("Combinar colecciones") },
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
