package com.example.comarleyaetheraudio.presentation.components.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.example.comarleyaetheraudio.domain.model.Playlist
import com.example.comarleyaetheraudio.ui.theme.SoundFlowIcons

@Composable
internal fun CreatePlaylistDialog(
    playlists: List<Playlist>,
    editing: Playlist? = null,
    onDismiss: () -> Unit,
    save: (String) -> Unit
) {
    var name by rememberSaveable(editing?.id) { mutableStateOf(editing?.name.orEmpty()) }
    val clean = name.trim()
    val error = when {
        name.isNotEmpty() && clean.isBlank() -> "Escribe un nombre"
        playlists.any { it.id != editing?.id && it.name.trim().equals(clean, true) } ->
            "Ya hay una playlist con ese nombre"
        else -> null
    }
    val valid = clean.isNotBlank() && error == null && clean != editing?.name
    fun submit() { if (valid) save(clean) }
    SoundFlowDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Nueva playlist" else "Cambiar nombre") },
        text = {
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(),
                leadingIcon = { Icon(SoundFlowIcons.Playlist, null) },
                singleLine = true, label = { Text("Nombre") },
                shape = MaterialTheme.shapes.large, isError = error != null,
                supportingText = error?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }))
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } },
        confirmButton = { Button(::submit, enabled = valid) { Text(if (editing == null) "Crear" else "Guardar") } }
    )
}
