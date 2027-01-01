package com.example.comarleyaetheraudio.presentation.settings

import com.example.comarleyaetheraudio.presentation.components.AdaptiveSections
import com.example.comarleyaetheraudio.presentation.components.dialogs.SoundFlowDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.domain.model.AudioEffectsState
import com.example.comarleyaetheraudio.presentation.components.SoundFlowPanel
import kotlin.math.roundToInt
import com.example.comarleyaetheraudio.data.player.MusicDsp
import com.example.comarleyaetheraudio.data.player.AudioProfile
import androidx.compose.ui.platform.LocalContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AudioFxPanel(
    state: AudioEffectsState,
    onEnabled: (Boolean) -> Unit,
    onBand: (Int, Int) -> Unit,
    onBass: (Int) -> Unit,
    onVirtualizer: (Int) -> Unit,
    onReset: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onLoadProfile: ((String) -> Unit)? = null
) {
    val busy = state.isConnecting || state.isUpdating
    var engine by remember { mutableStateOf(MusicDsp.current) }
    var request by remember { mutableStateOf(engine?.request ?: MusicDsp.Request()) }
    var status by remember { mutableStateOf("") }
    var reserved by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            val live = MusicDsp.current
            engine = live
            if (live != null) {
                request = live.request
                reserved = request.enabled || live.returning
                status = describeDsp(live, System.nanoTime())
            } else {
                reserved = false
                status = "Esperando al reproductor"
            }
            kotlinx.coroutines.delay(350)
        }
    }
    fun commit(next: MusicDsp.Request) {
        if (engine?.update(next) == true) {
            request = next
            reserved = next.enabled || engine?.returning == true
            status = engine?.let { describeDsp(it, System.nanoTime()) }.orEmpty()
        }
    }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Audio Lab") }, navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
        })
    }) { padding ->
        AdaptiveSections(Modifier.fillMaxSize().padding(padding),
            PaddingValues(horizontal = 16.dp, vertical = 8.dp), 8.dp, first = {
            SoundFlowPanel {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(Modifier.fillMaxWidth().toggleable(value = state.enabled,
                        enabled = !busy && !reserved && state.hasEffects && state.errorMessage == null,
                        role = Role.Switch, onValueChange = onEnabled)
                        .heightIn(min = 56.dp).semantics { contentDescription = "Activar efectos" },
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(if (state.enabled) "Efectos activados" else "Efectos desactivados", Modifier.weight(1f))
                        Switch(checked = state.enabled, onCheckedChange = null,
                            enabled = !busy && !reserved && state.hasEffects && state.errorMessage == null)
                    }
                }
            }

            val message = state.errorMessage ?: when {
                state.isConnecting -> "Conectando con el reproductor…"
                state.isUpdating -> "Aplicando ajuste…"
                state.sessionId <= 0 -> "Reproduce una canción para comprobar los efectos disponibles."
                !state.hasEffects -> "No hay efectos disponibles para la reproducción actual."
                reserved -> "Los efectos de Android están en pausa mientras usas SoundFlow DSP."
                !state.enabled -> "Activa los efectos para ajustar el sonido."
                else -> "Ajustes confirmados por el motor de audio."
            }
            Surface(color = if (state.errorMessage != null) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom = 12.dp))
                    Text(message, style = MaterialTheme.typography.bodyMedium)
                    if (state.errorMessage != null || (state.sessionId > 0 && !state.hasEffects)) {
                        TextButton(onClick = onRefresh, enabled = !busy) { Text("Volver a comprobar") }
                    }
                }
            }

            EffectSection("SoundFlow DSP", "Preamplificador digital · Rust") {
                val allowed = !state.enabled && !busy && engine?.available == true && engine?.failed != true
                DspToggle("Procesar música", request.enabled, allowed || request.enabled) {
                    commit(request.copy(enabled = it))
                }
                Text(if (state.enabled) "Desactiva los efectos de Android para usar DSP." else status,
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                if (request.enabled) {
                    DspToggle("Bypass", request.bypass, allowed) { commit(request.copy(bypass = it)) }
                    EffectSlider("Preamplificación", request.db, -18, 6, allowed && !request.bypass,
                        format = { (if (it > 0) "+" else "") + "$it dB" }) { commit(request.copy(db = it)) }
                    TextButton({ commit(request.copy(db = 0)) }, enabled = request.db != 0 && allowed) {
                        Text("Volver a 0 dB")
                    }
                    Text("Solo para esta sesión. Ajusta el volumen con cuidado. El PCM describe la señal interna.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }, second = {
            EffectSection("Ecualizador", "Balance por frecuencias") {
                if (state.bands.isEmpty()) Text("Ecualizador no disponible para esta reproducción.")
                else {
                    val ink = MaterialTheme.colorScheme.primary
                    val baseline = MaterialTheme.colorScheme.outline
                    Text("Curva estimada de ajustes · no mide el audio", style = MaterialTheme.typography.labelSmall)
                    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(86.dp).padding(8.dp)) {
                        val span = (state.maxBandLevelMb - state.minBandLevelMb).coerceAtLeast(1)
                        fun y(level: Int) = size.height * ((state.maxBandLevelMb - level).toFloat() / span).coerceIn(0f, 1f)
                        drawLine(baseline, androidx.compose.ui.geometry.Offset(0f,y(0)),
                            androidx.compose.ui.geometry.Offset(size.width,y(0)), 1.dp.toPx())
                        var last: androidx.compose.ui.geometry.Offset? = null
                        state.bands.forEachIndexed { i, band ->
                            val point = androidx.compose.ui.geometry.Offset(size.width * i / state.bands.lastIndex.coerceAtLeast(1), y(band.levelMb))
                            last?.let { drawLine(ink, it, point, 2.dp.toPx()) }
                            drawCircle(ink, 4.dp.toPx(), point)
                            last = point
                        }
                    }
                }
                state.bands.forEach { band ->
                    key(state.sessionId, band.index) {
                        EffectSlider("${band.frequencyHz} Hz", band.levelMb,
                            state.minBandLevelMb, state.maxBandLevelMb, state.canEdit,
                            format = { "%.1f dB".format(it / 100f) }) { onBand(band.index, it) }
                    }
                }
            }
            EffectSection("Graves", "Refuerzo de frecuencias bajas") {
                if (!state.bassAvailable) Text("Control de graves no disponible para esta reproducción.")
                EffectSlider("Intensidad de graves", state.bassStrength, 0, 1000,
                    state.canEdit && state.bassAvailable, format = { "${it / 10}%" }, onCommit = onBass)
            }
            EffectSection("Espacialidad", "Virtualización de audio") {
                if (!state.virtualizerAvailable) Text("Virtualización no disponible para esta reproducción.")
                EffectSlider("Intensidad de espacialidad", state.virtualizerStrength, 0, 1000,
                    state.canEdit && state.virtualizerAvailable, format = { "${it / 10}%" }, onCommit = onVirtualizer)
            }
            OutlinedButton(onClick = onReset, enabled = !busy && state.hasEffects,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Restablecer y desactivar") }
            Text("Los ajustes se recuperan con bandas y efectos compatibles. Restablecer devuelve el sonido a 0 dB y desactiva los efectos.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (onLoadProfile != null) ProfileSlots(state, onLoadProfile, reserved)
        })
    }
}

@Composable
private fun EffectSection(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    SoundFlowPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

@Composable
private fun EffectSlider(label: String, value: Int, min: Int, max: Int, enabled: Boolean,
    format: (Int) -> String, onCommit: (Int) -> Unit) {
    var draft by remember(value) { mutableFloatStateOf(value.toFloat()) }
    // Reset an unconfirmed drag on disabling/error, even when the confirmed value is unchanged.
    LaunchedEffect(enabled, value) { if (!enabled) draft = value.toFloat() }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(format(draft.roundToInt()), style = MaterialTheme.typography.labelLarge)
    }
    Slider(value = draft.coerceIn(min.toFloat(), max.coerceAtLeast(min).toFloat()),
        onValueChange = { draft = it }, onValueChangeFinished = { onCommit(draft.roundToInt()) },
        enabled = enabled && max > min, valueRange = min.toFloat()..max.coerceAtLeast(min + 1).toFloat(),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { contentDescription = label })
}

@Composable
private fun ProfileSlots(state: AudioEffectsState, load: (String) -> Unit, reserved: Boolean) {
    val prefs = LocalContext.current.getSharedPreferences("audio_profiles", 0)
    Text("Mis perfiles", style = MaterialTheme.typography.titleMedium)
    listOf("A", "B").forEach { slot ->
        var raw by remember { mutableStateOf(prefs.getString(slot, null)) }
        val profile = remember(raw) { AudioProfile.parse(raw) }
        var confirm by remember { mutableStateOf(false) }
        fun save() {
            raw = AudioProfile.from(state).encode()
            prefs.edit().putString(slot, raw).apply()
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Perfil $slot", Modifier.weight(1f))
            TextButton({ if (raw == null) save() else confirm = true }, enabled = state.canEdit) { Text("Guardar") }
            TextButton({ raw?.let(load) }, enabled = !reserved && profile?.compatible(state) == true &&
                !state.isUpdating && !state.isConnecting) { Text("Aplicar") }
        }
        if (profile != null && state.hasEffects && !profile.compatible(state))
            Text("Perfil $slot incompatible con esta configuración.", style = MaterialTheme.typography.bodySmall)
        if (confirm) SoundFlowDialog(onDismissRequest = { confirm = false },
            title = { Text("¿Reemplazar el perfil $slot?") },
            confirmButton = { TextButton({ save(); confirm = false }, enabled = state.canEdit) { Text("Reemplazar") } },
            dismissButton = { TextButton({ confirm = false }) { Text("Cancelar") } })
    }
}

@Composable
private fun DspToggle(title: String, checked: Boolean, enabled: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = change)
        .heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
}

internal fun describeDsp(dsp: MusicDsp, now: Long): String {
    val request = dsp.request
    if (!dsp.available || dsp.failed) return "DSP no disponible · Reproducción convencional"
    if (dsp.unsupported) return "Formato incompatible · Reproducción convencional"
    val pcm = if (dsp.rate == 0) "" else {
        val bits = if (dsp.width == 4) "32 flotante" else "16"
        val channels = if (dsp.channels == 2) "estéreo" else "mono"
        "\nPCM $bits · ${dsp.rate} Hz · $channels"
    }
    val text = when {
        !request.active && dsp.returning -> "Volviendo a 0 dB al reproducir"
        !request.enabled -> "Desactivado"
        request.bypass -> "Bypass · Sin ganancia"
        !dsp.playing -> "En espera de reproducción"
        dsp.lastNative == 0L || now - dsp.lastNative > 800_000_000L -> "Sin bloques PCM recientes"
        dsp.clippedAt != 0L && now - dsp.clippedAt < 2_000_000_000L -> "Saturación · Reduce la ganancia"
        else -> "Procesando en Rust"
    }
    return text + pcm
}
