package com.example.comarleyaetheraudio.presentation.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.data.local.util.SignalReader
import com.example.comarleyaetheraudio.domain.model.Song
import kotlin.math.log10
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.comarleyaetheraudio.data.local.util.SignalReport

@Composable
internal fun SignalPanel(song: Song) {
    var seekMs by remember(song) { mutableStateOf<Long?>(null) }
    val start = seekMs
    Text("Análisis con Rust", style = MaterialTheme.typography.titleSmall)
    if (start == null) {
        OutlinedButton({ seekMs = 0 }, Modifier.fillMaxWidth()) { Text("Analizar fragmento") }
        if (song.duration > 2000) TextButton({ seekMs = song.duration / 2 }) { Text("Analizar desde la mitad") }
        return
    }
    val context = LocalContext.current
    val result by produceState<Result<SignalReport>?>(null, song, start) {
        value = null
        val data = SignalReader.read(context, song.contentUri, start)
        value = if (data == null) Result.failure(IllegalStateException()) else Result.success(data)
    }
    val report = result?.getOrNull()
    if (result == null) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        TextButton({ seekMs = null }) { Text("Cancelar análisis") }
    } else if (report == null) {
        Text("Fragmento no disponible. Comprueba el formato y el permiso de lectura.")
        TextButton({ seekMs = null }) { Text("Volver") }
    } else {
        val data = report.values
        val color = MaterialTheme.colorScheme.primary
        val axis = MaterialTheme.colorScheme.outline
        Text("Espectro del archivo", style = MaterialTheme.typography.titleMedium)
        Text("Magnitud · dBFS", style = MaterialTheme.typography.labelSmall)
        Row {
            Column(Modifier.height(108.dp), verticalArrangement = Arrangement.SpaceBetween) {
                listOf("0", "−40", "−80").forEach { Text(it, style = MaterialTheme.typography.labelSmall) }
            }
            Canvas(Modifier.weight(1f).height(108.dp).padding(6.dp).semantics {
                contentDescription = "Espectro de 32 bandas. Máximo a ${data[2].toInt()} hercios."
            }) {
                val step = size.width / 32
                repeat(3) {
                    val y = it * size.height / 2
                    drawLine(axis.copy(alpha = .45f), Offset(0f, y), Offset(size.width, y))
                }
                repeat(32) { band ->
                    val h = ((20f * log10(data[3 + band].coerceAtLeast(.0001f)) + 80f) / 80f).coerceIn(0f, 1f) * size.height
                    if (h > 0) drawRoundRect(color, Offset(step * band, size.height - h), Size(step * .74f, h), CornerRadius(3f))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 22.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("%.1f Hz".format(report.hz / 2048f), "${report.hz / 64} Hz", "%.1f kHz".format(report.hz / 2000f))
                .forEach { Text(it, style = MaterialTheme.typography.labelSmall) }
        }
        fun db(n: Float) = if (n == 0f) "−∞" else "%.1f".format(20 * log10(n))
        Text(if (data[0] == 0f) "Silencio digital" else "Pico ${db(data[0])} dBFS  ·  RMS ${db(data[1])} dBFS")
        if (data[2] > 0f) Text("Frecuencia dominante ≈ ${data[2].toInt()} Hz")
        Text("Desde %.2f s · %d ms del canal 1 · FFT Hann de 2048 muestras · 32 bandas logarítmicas. Solo este fragmento del archivo.".format(
            report.startUs / 1e6, report.samples * 1000 / report.hz), style = MaterialTheme.typography.bodySmall)
        TextButton({ seekMs = null }) { Text("Cambiar fragmento") }
        HorizontalDivider()
    }
}
