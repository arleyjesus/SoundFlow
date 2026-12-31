package com.example.comarleyaetheraudio.presentation.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.R
import com.example.comarleyaetheraudio.presentation.components.SoundFlowPanel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class LauncherIcon(val title: String, val asset: Int) {
    Cadencia("Cadencia", R.drawable.ic_launcher_foreground),
    Classic("Histórico · 4.0.1", R.drawable.ic_classic_foreground),
    Original("Cadencia · A2", R.drawable.ic_cadence_foreground),
    Prisma("Prisma · 4.1.0", R.drawable.ic_prisma_foreground);

    private fun component(context: Context) = ComponentName(context, context.packageName + ".launcher." + name)

    private fun enabled(context: Context) = when (context.packageManager.getComponentEnabledSetting(component(context))) {
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> this == Cadencia
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
        else -> false
    }

    /** Do not disable the real activity. Old Android enables the incoming alias first. */
    fun select(context: Context) {
        val pm = context.packageManager
        val sorted = listOf(this) + entries.filterNot { it == this }
        val changes = sorted.filter { it.enabled(context) != (it == this) }
        if (changes.isEmpty()) return
        if (Build.VERSION.SDK_INT >= 33) {
            pm.setComponentEnabledSettings(changes.map {
                PackageManager.ComponentEnabledSetting(it.component(context), if (it == this) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            })
        } else {
            changes.forEach { pm.setComponentEnabledSetting(it.component(context), if (it == this) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP) }
        }
        check(entries.single { it.enabled(context) } == this)
    }

    companion object {
        fun current(context: Context) = entries.firstOrNull { it.enabled(context) } ?: Cadencia
    }
}

@Composable
internal fun CadenciaMark(modifier: Modifier) {
    Image(painterResource(R.drawable.soundflow_mark), contentDescription = null, modifier = modifier)
}

@Composable
private fun PreviewIcon(icon: LauncherIcon) {
    Image(painterResource(icon.asset), null, Modifier.size(52.dp).background(Color(0xff100d19), CircleShape))
}

@Composable
internal fun LauncherIconPreference() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf(LauncherIcon.current(context)) }
    var choice by remember { mutableStateOf<LauncherIcon?>(null) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    SoundFlowPanel(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable { choice = active }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            PreviewIcon(active)
            Column {
                Text("Icono de la aplicación", style = MaterialTheme.typography.titleMedium)
                Text(active.title, style = MaterialTheme.typography.bodyMedium)
                if (status.isNotEmpty()) Text(status, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    val chosen = choice ?: return
    AlertDialog(onDismissRequest = { if (!busy) choice = null }, title = { Text("Icono de inicio") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                LauncherIcon.entries.forEach { icon ->
                    Row(Modifier.fillMaxWidth().selectable(chosen == icon, enabled = !busy, role = Role.RadioButton) {
                        choice = icon
                    }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PreviewIcon(icon)
                        Text(icon.title, Modifier.weight(1f).padding(horizontal = 10.dp))
                        RadioButton(chosen == icon, onClick = null)
                    }
                }
                Text("Android puede volver al inicio y tardar unos segundos en mostrar el icono. Si desaparece un acceso directo, vuelve a añadirlo desde la lista de aplicaciones.",
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(enabled = !busy, onClick = {
            busy = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { chosen.select(context) }
                    status = "Icono aplicado"
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (_: RuntimeException) { status = "No se pudo completar el cambio. Inténtalo de nuevo." }
                finally { active = LauncherIcon.current(context); busy = false; choice = null }
            }
        }) { Text("Aplicar") } },
        dismissButton = { TextButton({ choice = null }, enabled = !busy) { Text("Cancelar") } })
}
