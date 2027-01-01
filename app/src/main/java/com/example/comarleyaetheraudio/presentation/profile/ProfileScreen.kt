package com.example.comarleyaetheraudio.presentation.profile

import com.example.comarleyaetheraudio.presentation.components.AdaptiveSections
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.BuildConfig
import com.example.comarleyaetheraudio.domain.model.LibraryFolder
import com.example.comarleyaetheraudio.presentation.components.SettingsActionCard
import com.example.comarleyaetheraudio.presentation.components.SoundFlowPanel
import com.example.comarleyaetheraudio.presentation.folders.FoldersScreen
import com.example.comarleyaetheraudio.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    currentTheme: AppTheme,
    isDarkMode: Boolean,
    folders: List<LibraryFolder>,
    onSelectTheme: (AppTheme) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onAddFolder: (Uri) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAudioFx: () -> Unit,
    isUpdatingFolders: Boolean = false,
    folderMessage: String? = null,
    onDismissFolderMessage: () -> Unit = {},
    folderAccessToRestore: String? = null,
    onRestoreFolderAccess: (String, Uri) -> Unit = { _, _ -> },
    onNavigateToAppearance: () -> Unit = onNavigateToSettings
) {
    var showFoldersDialog by remember { mutableStateOf(false) }
    AdaptiveSections(Modifier.fillMaxSize().background(com.example.comarleyaetheraudio.ui.theme.screenBackgroundColor()),
        PaddingValues(20.dp), 14.dp, first = {
        Text("Perfil", style = MaterialTheme.typography.headlineLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
        Text((if (folders.size == 1) "1 carpeta" else "${folders.size} carpetas") + " · ${currentTheme.displayName}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        SettingsActionCard("Ajustes", "Actualizaciones, sesiones, copias y privacidad", com.example.comarleyaetheraudio.ui.theme.PrismIcons.Settings, onNavigateToSettings)
        Text("Personalización", style = MaterialTheme.typography.titleMedium)
        SettingsActionCard("Apariencia", "Colores, animaciones y superficies de cristal", Icons.Rounded.Palette, onNavigateToAppearance)
        SoundFlowPanel(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().toggleable(isDarkMode, role = Role.Switch, onValueChange = onToggleDarkMode)
                .padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (isDarkMode) Icons.Rounded.DarkMode else Icons.Rounded.LightMode, null, tint = MaterialTheme.colorScheme.primary)
                Text("Modo oscuro", Modifier.weight(1f).padding(horizontal = 16.dp))
                Switch(isDarkMode, onCheckedChange = null)
            }
        }
    }, second = {
        val context = androidx.compose.ui.platform.LocalContext.current
        if (context.getSharedPreferences("videos", 0).getBoolean("show", false)) {
            SettingsActionCard("SoundFlow Video", "Vídeos locales y playlists", Icons.Rounded.Movie) {
                context.startActivity(android.content.Intent(context,
                    com.example.comarleyaetheraudio.presentation.video.VideoActivity::class.java))
            }
        }
        Text("Biblioteca y herramientas", style = MaterialTheme.typography.titleMedium)
        SettingsActionCard("Carpetas de Música", "Gestiona las carpetas y sus permisos", com.example.comarleyaetheraudio.ui.theme.PrismIcons.Folder) { showFoldersDialog = true }
        SettingsActionCard("Ecualizador & DSP", "Ajusta el sonido de tu reproducción", com.example.comarleyaetheraudio.ui.theme.PrismIcons.Mix, onNavigateToAudioFx)
        Text("SoundFlow ${BuildConfig.VERSION_NAME} · Música local", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
    })
    if (showFoldersDialog) {
        ModalBottomSheet(sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = { showFoldersDialog = false }) {
            FoldersScreen(folders, onAddFolder, onRemoveFolder, {}, isUpdatingFolders, folderMessage,
                onDismissFolderMessage, folderAccessToRestore, onRestoreFolderAccess)
        }
    }
}
