package com.example.comarleyaetheraudio.presentation.home

import com.example.comarleyaetheraudio.presentation.components.dialogs.SoundFlowDialog
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.data.player.AudioPlayerHandler
import com.example.comarleyaetheraudio.domain.playback.SavedQueue
import com.example.comarleyaetheraudio.presentation.components.SoundFlowPanel
import kotlinx.coroutines.launch

@Composable
fun SessionActions(handler: AudioPlayerHandler) {
    val scope = rememberCoroutineScope()
    var snapshot by remember { mutableStateOf<SavedQueue?>(null) }
    var open by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    // The queue panel calls this screen again after closing the player via a revision.
    val revision by handler.sessionRevision.collectAsState()
    LaunchedEffect(revision) { snapshot = handler.savedSession() }
    val session = snapshot ?: return
    SoundFlowPanel(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        TextButton(onClick = { open = true }) { Text("Retomar sesión · ${session.ids.size} pistas") }
        if (message.isNotBlank()) Text(message, Modifier.padding(12.dp))
    }
    if (open) SoundFlowDialog(onDismissRequest = { open = false },
        title = { Text("Sesión guardada") },
        text = { Text("Se sustituirá la cola actual. La pista quedará en pausa en %d:%02d.".format(
            session.position / 60000, session.position / 1000 % 60)) },
        confirmButton = { Button(onClick = {
            message = if (handler.restoreSession(session)) "Sesión recuperada en pausa."
                else "Comprueba las carpetas y la conexión del reproductor. Se conserva la cola actual."
            open = false
        }) { Text("Recuperar") } },
        dismissButton = {
            TextButton(onClick = { open = false }) { Text("Cancelar") }
            TextButton(onClick = { scope.launch {
                if (handler.forgetSession()) snapshot = null else message = "No se pudo borrar."
                open = false
            } }) { Text("Olvidar") }
        })
}
