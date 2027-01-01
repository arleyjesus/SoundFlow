package com.example.comarleyaetheraudio.presentation.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.data.repository.SettingsRepository
import com.example.comarleyaetheraudio.domain.library.*
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.components.SoundFlowPanel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class Ranking(val label: String, val entries: List<Pair<String, Int>>)

@Composable
internal fun Insights(songs: List<Song>, counts: Map<Long, Int>, enabled: Boolean,
                      enable: (Boolean) -> Unit, clear: () -> Unit) {
    val context = LocalContext.current
    val days by remember { SettingsRepository(context).activity }.collectAsState(emptyMap())
    val today = remember(days) { dayIndex() }
    val summary by produceState(emptyList<Ranking>(), songs, counts, today) {
        value = withContext(Dispatchers.Default) {
            fun rank(label: String, category: (Song) -> String): Ranking {
                val totals = mutableMapOf<String, Int>()
                for (song in songs) {
                    val n = counts[song.id] ?: continue
                    val key = category(song)
                    if (key.isNotBlank()) totals[key] = (totals[key] ?: 0) + n
                }
                return Ranking(label, totals.toList().sortedByDescending { it.second }.take(5))
            }
            val zone = java.util.TimeZone.getDefault()
            listOf(rank("Artistas") { it.artist }, rank("Álbumes") { "${it.album} · ${it.artist}" },
                rank("Géneros") { it.genre }, Ranking("Biblioteca", listOf(
                    "Altas en los últimos 30 días" to songs.count {
                        it.addedAtMs > 0 && dayIndex(it.addedAtMs, zone) in today - 29..today
                    })))
        }
    }
    val time = days.values.sumOf { it.ms } / 1000
    var streak = 0
    while ((days[today - streak]?.plays ?: 0) > 0) streak++
    var confirm by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("SoundFlow Insights", style = MaterialTheme.typography.headlineSmall)
            Text("Solo en este dispositivo. El tiempo comienza a contar con la primera escucha válida desde 4.2. Los saltos de posición se excluyen.")
            TextButton({ enable(!enabled) }) { Text(if (enabled) "Pausar historial" else "Activar historial") }
        }
        item {
            SoundFlowPanel {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${time / 3600} h ${time / 60 % 60} min ${time % 60} s", style = MaterialTheme.typography.headlineMedium)
                    Text(if (streak == 1) "Racha actual · 1 día" else "Racha actual · $streak días")
                    val totals = listOf(1, 7, 30).map { period -> days.filterKeys { it in today - period + 1..today }.values.sumOf { it.plays } }
                    totals.forEachIndexed { i, n ->
                        Text("${listOf("Hoy", "7 días", "30 días")[i]} · $n ${if (n == 1) "escucha" else "escuchas"}")
                        LinearProgressIndicator(progress = { n.toFloat() / totals.last().coerceAtLeast(1) },
                            modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
        items(summary.filter { it.entries.isNotEmpty() }) { ranking ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(ranking.label, style = MaterialTheme.typography.titleLarge)
                ranking.entries.forEach { (label, n) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(label, Modifier.weight(1f))
                        Text(n.toString(), color = MaterialTheme.colorScheme.primary)
                    }
                }
                HorizontalDivider()
            }
        }
        item {
            Text("Los rankings incluyen el historial previo disponible. Las fechas antiguas desconocidas quedan fuera de las series.", style = MaterialTheme.typography.bodySmall)
            if (counts.isNotEmpty() || days.isNotEmpty()) TextButton({ confirm = true }) { Text("Borrar historial de escuchas") }
        }
    }
    if (confirm) com.example.comarleyaetheraudio.presentation.components.dialogs.SoundFlowDialog(
        { confirm = false }, { Text("Borrar historial") },
        { Text("Se eliminarán los rankings, las fechas de escucha y el tiempo acumulado.") },
        { TextButton({ clear(); confirm = false }) { Text("Borrar") } },
        { TextButton({ confirm = false }) { Text("Cancelar") } })
}
