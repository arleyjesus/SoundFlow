package com.example.comarleyaetheraudio.presentation.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.core.content.edit
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.data.player.EqProfile
import com.example.comarleyaetheraudio.presentation.components.dialogs.SoundFlowDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Profiles(current: EqProfile, load: (EqProfile) -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("sf_eq_v1", 0) }
    var show by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var source by remember { mutableStateOf(current) }
    var action by remember { mutableStateOf("") }
    TextButton({ show = true }) { Text("Perfiles") }
    if (!show) return
    val personal = prefs.all.toSortedMap()
    val stock = EqProfile.stock
    fun close() { action = ""; name = ""; show = false }
    if (action.isNotEmpty()) {
        val create = action == "Guardar" || action == "Duplicar"
        val key = name.trim()
        val valid = !create || key.isNotBlank() && (personal.keys + stock.keys).none { it.equals(key, true) }
        SoundFlowDialog(onDismissRequest = { action = "" },
            title = { Text("$action perfil") },
            text = {
                if (create) OutlinedTextField(value = name, onValueChange = { if (it.length <= 36) name = it },
                    singleLine = true, label = { Text("Nombre único") }, isError = key.isNotBlank() && !valid)
                else Text("¿$action «$key»${if (action == "Reemplazar") " con el ajuste actual" else ""}?")
            }, confirmButton = {
                TextButton({
                    prefs.edit {
                        if (action == "Eliminar") remove(key)
                        else putString(key, source.encode())
                    }
                    close()
                }, enabled = valid) { Text(action) }
            }, dismissButton = { TextButton({ action = "" }) { Text("Cancelar") } })
        return
    }
    SoundFlowDialog(onDismissRequest = ::close, title = { Text("Perfiles de música") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Aplica el perfil al lado seleccionado. Ajusta el volumen antes de comparar.")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    stock.forEach { (label, profile) ->
                        FilterChip(current == profile, { load(profile); close() }, label = { Text(label) })
                    }
                }
                personal.forEach { (key, raw) ->
                    val p = EqProfile.parse(raw as? String)
                    HorizontalDivider()
                    if (p == null) Text("$key · versión incompatible")
                    else {
                        Text("$key · ${p.bands.size} bandas · ${p.db} dB", style = MaterialTheme.typography.titleSmall)
                        FlowRow {
                            TextButton({ load(p); close() }) { Text("Aplicar") }
                            TextButton({ source = current; name = key; action = "Reemplazar" }) { Text("Reemplazar") }
                            TextButton({ source = p; name = ""; action = "Duplicar" }) { Text("Duplicar") }
                            TextButton({ name = key; action = "Eliminar" }) { Text("Eliminar") }
                        }
                    }
                }
            }
        }, confirmButton = {
            TextButton({ source = current; name = ""; action = "Guardar" }) { Text("Guardar actual") }
        }, dismissButton = { TextButton(::close) { Text("Cerrar") } })
}
