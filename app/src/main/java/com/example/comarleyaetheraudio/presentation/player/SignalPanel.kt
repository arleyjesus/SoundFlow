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

@Composable
internal fun SignalPanel(song: Song) {
    var inspect by remember(song) { mutableStateOf(false) }
    if (!inspect) {
        OutlinedButton(onClick = { inspect = true }) { Text("Analizar fragmento") }
        return
    }
    val context = LocalContext.current
    // Removing this composition cancels decoding on the next bounded dequeue.
    val result by produceState<Result<FloatArray>?>(null, song) {
        val data = SignalReader.read(context, song.contentUri)
        value = if (data == null) Result.failure(IllegalStateException())
            else Result.success(data.values + floatArrayOf(data.hz.toFloat(),data.samples.toFloat()))
    }
    val data = result?.getOrNull()
    if (result == null) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        TextButton({ inspect = false }) { Text("Cancelar análisis") }
    } else if (data == null) {
        Text("Fragmento no disponible. Comprueba el formato y el permiso de lectura.")
        TextButton({ inspect = false }) { Text("Volver") }
    } else {
        val color = MaterialTheme.colorScheme.primary
        val axis = MaterialTheme.colorScheme.outline
        Text("Espectro del archivo", style = MaterialTheme.typography.titleMedium)
        Canvas(Modifier.fillMaxWidth().height(86.dp)) {
            val step = size.width / 32
            drawLine(axis,Offset(0f,size.height),Offset(size.width,size.height))
            repeat(32) { band ->
                val h = ((20f * log10(data[3+band].coerceAtLeast(.0001f)) + 80f) / 80f).coerceIn(0f,1f) * size.height
                if (h > 0) drawRoundRect(color, Offset(step * band,size.height-h),Size(step*.72f,h),CornerRadius(3f))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Graves", style = MaterialTheme.typography.labelSmall)
            Text("Agudos", style = MaterialTheme.typography.labelSmall)
        }
        fun db(n:Float) = if (n==0f) "−∞" else "%.1f".format(20*log10(n))
        Text(if (data[0]==0f) "Silencio digital" else "Pico ${db(data[0])} dBFS  ·  RMS ${db(data[1])} dBFS")
        if (data[2] > 0f) Text("Banda dominante ≈ ${data[2].toInt()} Hz")
        Text("Primeros ${(data[36]*1000/data[35]).toInt()} ms del canal 1 · FFT Hann · 32 bandas logarítmicas. Muestra del archivo, independiente de la salida.", style=MaterialTheme.typography.bodySmall)
    }
}
