package com.example.comarleyaetheraudio.presentation.settings

import com.example.comarleyaetheraudio.presentation.components.AdaptiveSections
import com.example.comarleyaetheraudio.presentation.components.dialogs.SoundFlowDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.BuildConfig
import com.example.comarleyaetheraudio.presentation.components.SettingsActionCard
import com.example.comarleyaetheraudio.presentation.components.SoundFlowPanel
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import com.example.comarleyaetheraudio.domain.model.NetworkFeature
import com.example.comarleyaetheraudio.data.remote.GitHubUpdateChecker
import com.example.comarleyaetheraudio.presentation.components.dialogs.UpdateAvailableDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import com.example.comarleyaetheraudio.data.local.util.CoverCacheManager

@Composable
fun SettingsScreen(
    onNavigateToAudioFx: () -> Unit,
    onNavigateToAppearance: () -> Unit = {},
    onBack: () -> Unit = {},
    onNetworkFeature: (NetworkFeature, Boolean) -> Unit = { _, _ -> },
    onUpdateViewed: suspend (String) -> Unit = {}
) {
    var showAbout by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<GitHubUpdateChecker.UpdateInfo?>(null) }
    var updateMessage by remember { mutableStateOf<String?>(null) }
    val network = LocalNetworkSettings.current
    AdaptiveSections(Modifier.fillMaxSize().background(com.example.comarleyaetheraudio.ui.theme.screenBackgroundColor()),
        PaddingValues(horizontal = 20.dp, vertical = 10.dp), 10.dp, first = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver") }
            Text("Ajustes", style = MaterialTheme.typography.headlineMedium)
        }
        Text("Personalización y reproducción", style = MaterialTheme.typography.titleMedium)
        SettingsActionCard("Apariencia", "Paletas, modo oscuro y efectos visuales", Icons.Rounded.Palette, onNavigateToAppearance)
        SettingsActionCard("Ecualizador y perfiles", "Ecualizador, graves y espacialidad", com.example.comarleyaetheraudio.ui.theme.PrismIcons.Mix, onNavigateToAudioFx)
        val sessions = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("session", 0)
        var restore by remember { mutableStateOf(sessions.getBoolean("auto", false)) }
        NetworkToggle("Recuperar la cola al abrir", "Recuerda el orden y la posición en este dispositivo. Se recupera en pausa. Al desactivar se borra la copia automática.", restore) { enabled ->
            restore = enabled
            scope.launch {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                synchronized(sessions) {
                    val edit = sessions.edit().putBoolean("auto", enabled)
                    if (!enabled) edit.remove("checkpoint")
                    edit.apply()
                }
                }
            }
        }
        LauncherIconPreference()
        val videos = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("videos", 0)
        var show by remember { mutableStateOf(videos.getBoolean("show", false)) }
        NetworkToggle("SoundFlow Video", "Mostrar la biblioteca de vídeos locales en Perfil.", show) {
            show = it
            videos.edit().putBoolean("show", it).apply()
        }
    }, second = {
        Text("Privacidad y servicios en línea", style = MaterialTheme.typography.titleMedium)
        Text("La música se reproduce localmente. Estas consultas opcionales envían el nombre del artista, el título o datos normales de conexión al proveedor indicado. No suben tus archivos de audio.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        NetworkToggle("Imágenes de artistas", "Deezer: nombre del artista. Al desactivar se conserva la caché local.", network.artistImages) {
            onNetworkFeature(NetworkFeature.ARTIST_IMAGES, it)
        }
        NetworkToggle("Buscar letras en línea", "LRCLIB: título y artista. Las letras locales siguen disponibles.", network.lyrics) {
            onNetworkFeature(NetworkFeature.LYRICS, it)
        }
        NetworkToggle("Comprobar actualizaciones", "GitHub: consulta de versiones, sin instalación automática.", network.updates) {
            onNetworkFeature(NetworkFeature.UPDATES, it)
        }
        OutlinedButton(enabled = network.updates && !checking, onClick = {
            scope.launch {
                checking = true
                updateMessage = null
                try {
                    val info = GitHubUpdateChecker.checkForUpdates(throwOnError = true)
                    if (info?.hasUpdate == true) {
                        onUpdateViewed(info.latestVersionName)
                        updateInfo = info
                    }
                    else updateMessage = "No hay una versión estable más reciente publicada."
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { updateMessage = "No se pudo consultar GitHub. Comprueba tu conexión e inténtalo de nuevo." }
                finally { checking = false }
            }
        }) { Text(if (checking) "Comprobando…" else "Buscar actualización ahora") }
        updateMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        BackupPanel()
        Text("Almacenamiento", style = MaterialTheme.typography.titleMedium)
        SoundFlowPanel(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Rounded.Storage, null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Caché de portadas", style = MaterialTheme.typography.titleSmall)
                    val context = LocalContext.current.applicationContext
                    var usage by remember { mutableStateOf<CoverCacheManager.Usage?>(null) }
                    var clearing by remember { mutableStateOf(false) }
                    LaunchedEffect(context, clearing) {
                        if (clearing) CoverCacheManager.clearThumbnails(context)
                        usage = CoverCacheManager.usage(context)
                        clearing = false
                    }
                    fun space(bytes: Long) = android.text.format.Formatter.formatShortFileSize(context, bytes)
                    Text(usage?.let {
                        "Miniaturas · ${space(it.covers)}\nArtistas · ${space(it.artists)}\nCaché total · ${space(it.total)}"
                    } ?: "Calculando espacio…", style = MaterialTheme.typography.bodyMedium)
                    Text("Límite automático de miniaturas de hasta 128 MiB. Al limpiarlas se conservan tu música, listas y copias.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { clearing = true }, enabled = !clearing && (usage?.covers ?: 0L) > 0L) {
                        Text(if (clearing) "Limpiando…" else "Limpiar miniaturas")
                    }
                }
            }
        }
        Text("Acerca de", style = MaterialTheme.typography.titleMedium)
        SettingsActionCard("SoundFlow ${BuildConfig.VERSION_NAME}", "Información de la aplicación", Icons.Rounded.Info) { showAbout = true }
    })
    if (network.updates) updateInfo?.let { info ->
        UpdateAvailableDialog(info) { updateInfo = null }
    }
    if (showAbout) SoundFlowDialog(onDismissRequest = { showAbout = false }, title = { Text("SoundFlow ${BuildConfig.VERSION_NAME}") },
        icon = { CadenciaMark(Modifier.size(64.dp)) },
        text = { Text("Música local con Media3. El inspector usa SoundFlow Core y RustFFT para analizar fragmentos en este dispositivo.") },
        confirmButton = { TextButton({ showAbout = false }) { Text("Entendido") } })
}

@Composable
private fun NetworkToggle(title: String, detail: String, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Card {
        Row(Modifier.fillMaxWidth().toggleable(enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(enabled, onCheckedChange = null)
        }
    }
}
