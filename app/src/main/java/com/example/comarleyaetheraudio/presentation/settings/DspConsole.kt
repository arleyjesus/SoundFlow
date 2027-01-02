@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.comarleyaetheraudio.presentation.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.example.comarleyaetheraudio.data.player.*
import java.util.Locale
import kotlin.math.*
import kotlinx.coroutines.delay

private val gap = Arrangement.spacedBy(8.dp)
private fun number(v: Double) = String.format(Locale.ROOT, "%.1f", v)
private fun gain(v: Int) = (if (v > 0) "+" else "") + "$v dB"

@Composable
internal fun DspConsole(dsp: MusicDsp, req: MusicDsp.Request, status: String, android: Boolean,
    ready: Boolean, index: Int, select: (Int) -> Unit, commit: (MusicDsp.Request) -> Unit) {
    val allowed = !android && ready && dsp.available && !dsp.failed
    val config = req.profile
    var isB by remember(dsp) { mutableStateOf(dsp.compareB) }
    fun use(p: EqProfile) {
        select(0)
        commit(req.copy(bands = p.bands, db = p.db, auto = p.auto))
    }
    var plot by remember(dsp, req) { mutableStateOf(dsp.plot(req)) }
    LaunchedEffect(dsp, req) {
        while (true) {
            plot = if (dsp.unsupported || dsp.failed) null else dsp.plot(req)
            delay(100)
        }
    }
    EffectSection("Ecualización", if (android) "Desactiva los efectos de Android para usar Rust."
        else "Música  ·  $status") {
        FlowRow(horizontalArrangement = gap) {
            listOf("Sin efectos", "Gráfico", "Paramétrico").forEachIndexed { i, title ->
                FilterChip(selected = !android && when (i) {
                    0 -> !req.enabled
                    1 -> req.enabled && !req.advanced
                    else -> req.enabled && req.advanced
                }, onClick = {
                    if (i == 0) commit(MusicDsp.Request())
                    else commit(req.copy(enabled = true, advanced = i == 2, bands = config.bands))
                }, enabled = if (i == 0) !android else allowed, label = { Text(title) })
            }
        }
        if (!req.enabled) {
            Text("Elige un panel para ajustar la música. La salida final también depende de Android y del dispositivo.",
                style = MaterialTheme.typography.bodySmall)
        } else {
            val design = plot
            if (design != null) {
                val rate = design.rate.takeIf { it > 0 } ?: dsp.rate.takeIf { it > 0 } ?: 48000
                val top = upperHz(rate)
                Text(when {
                    req.bypass -> "Objetivo de bypass · 0 dB"
                    dsp.rate == 0 -> "Vista previa · 48 kHz"
                    else -> "Respuesta objetivo · incluye preamplificación"
                }, style = MaterialTheme.typography.labelMedium)
                Response(design, top, index, select)
                if (!req.bypass && config.bands.any { it.active && it.hz > top })
                    Text("Bandas por encima de $top Hz omitidas en este formato.")
            } else Box(Modifier.height(154.dp), contentAlignment = Alignment.Center) {
                Text(if (dsp.unsupported || dsp.failed) "Respuesta no disponible" else "Calculando respuesta…")
            }
            PeakReadout(dsp, req.active)
            FlowRow(horizontalArrangement = gap, verticalArrangement = Arrangement.Center) {
                for (side in listOf(false, true)) {
                    FilterChip(selected = isB == side, label = { Text(if (side) "B" else "A") },
                        onClick = {
                            if (side != isB) {
                                val target = dsp.other
                                dsp.other = config
                                isB = side
                                dsp.compareB = side
                                use(target)
                            }
                        }, modifier = Modifier.semantics { contentDescription = if (side) "Comparar B" else "Comparar A" })
                }
                Profiles(config, ::use)
                TextButton({ use(EqProfile.flat) }) { Text("Restablecer") }
            }
            Text("A y B guardan tus cambios durante la sesión. Guarda un perfil para usarlo después.",
                style = MaterialTheme.typography.bodySmall)
        }
    }
    if (req.enabled) {
        EffectSection("Margen de señal", "El cálculo estima la suma de los filtros. Los transitorios pueden superarla.") {
            Control("Preamp manual", req.db.toFloat(), -18f..6f, gain(req.db)) {
                commit(req.copy(db = it.roundToInt()))
            }
            DspToggle("Compensar ganancia", req.auto, true) { commit(req.copy(auto = it)) }
            if (req.auto) Text("Reduce el nivel si hace falta y conserva la atenuación manual mayor.",
                style = MaterialTheme.typography.bodySmall)
            val design = plot
            if (design != null && req.active && !dsp.failed && !dsp.unsupported) {
                Text("Refuerzo máximo estimado  +${number(design.boost)} dB")
                Text("Preamp recomendado ≤ ${number(if (design.boost == 0.0) 0.0 else -design.boost)} dB\nObjetivo  ${number(design.preamp)} dB",
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                if (design.boost + design.preamp > 0.01)
                    Text("Riesgo de recorte. Reduce el preamp o activa la compensación.", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun PeakReadout(dsp: MusicDsp, active: Boolean) {
    var reading by remember { mutableStateOf("—") }
    var clipped by remember { mutableLongStateOf(0L) }
    LaunchedEffect(dsp, active) {
        while (true) {
            val peak = dsp.peak
            reading = when {
                !active || !dsp.playing || dsp.lastNative == 0L || System.nanoTime() - dsp.lastNative > 800_000_000L -> "—"
                peak == 0f -> "−∞"
                else -> number(20.0 * log10(peak.toDouble()))
            }
            clipped = dsp.clipped
            delay(250)
        }
    }
    Text("Pico de bloque  $reading dBFS", style = MaterialTheme.typography.labelLarge)
    if (clipped > 0) Text("$clipped muestras recortadas o inválidas desde el último reinicio PCM. Baja el nivel.",
        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun Response(design: EqDesign, top: Int, selected: Int, select: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val curve = design.curve
    val bands = design.request.profile.bands
    val ink = colors.primary
    val accent = colors.tertiary
    val grid = colors.onSurfaceVariant
    fun pos(hz: Int) = ln(hz / 20f) / ln(top / 20f)
    val span = max(12, ceil(curve.maxOf { abs(it) }.coerceAtMost(36f) / 6f).toInt() * 6)
    val info = "Respuesta en escala logarítmica de 20 a $top Hz. " +
        "De ${number(curve.min().toDouble())} a ${number(curve.max().toDouble())} dB. " +
        "Escala visible de menos $span a más $span dB."
    Surface(color = colors.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(12.dp).semantics(mergeDescendants = true) { contentDescription = info }) {
            Row {
                Column(Modifier.height(132.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    for (tick in listOf("+$span", "0", "−$span"))
                        Text(tick, style = MaterialTheme.typography.labelSmall)
                }
                Canvas(Modifier.weight(1f).height(132.dp).padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
                    .pointerInput(bands, top) {
                        detectTapGestures { p ->
                            bands.indices.filter { bands[it].hz <= top }.minByOrNull {
                                abs(pos(bands[it].hz) - p.x / size.width)
                            }?.let(select)
                        }
                    }) {
                    val mid = size.height / 2
                    fun y(v: Float) = mid * (1 - (v / span).coerceIn(-1f, 1f))
                    for (i in -2..2) {
                        val h = mid + mid * i / 2
                        drawLine(grid.copy(alpha = if (i == 0) 0.55f else 0.15f), Offset(0f,h), Offset(size.width,h))
                    }
                    for (hz in listOf(20,50,100,200,500,1000,2000,5000,10000,20000)) {
                        if (hz > top) break
                        val x = pos(hz) * size.width
                        drawLine(grid.copy(alpha = 0.18f), Offset(x,0f), Offset(x,size.height))
                    }
                    val path = Path()
                    curve.forEachIndexed { i, v ->
                        if (i == 0) path.moveTo(0f,y(v)) else path.lineTo(size.width * i / curve.lastIndex, y(v))
                    }
                    drawPath(path, Brush.horizontalGradient(listOf(ink,accent)), style = Stroke(2.5.dp.toPx()))
                    path.lineTo(size.width,mid)
                    path.lineTo(0f,mid)
                    path.close()
                    drawPath(path, ink.copy(alpha = 0.12f))
                    if (!design.request.bypass) bands.forEachIndexed { i, band ->
                        if (band.hz <= top) {
                            val f = pos(band.hz)
                            val v = f * curve.lastIndex
                            val j = v.toInt().coerceIn(0,curve.lastIndex-1)
                            val center = Offset(f * size.width, y(curve[j] + (curve[j+1]-curve[j])*(v-j)))
                            if (i == selected) drawCircle(ink.copy(alpha = 0.24f), 9.dp.toPx(), center)
                            drawCircle(if (band.on) ink else grid, (if (i == selected) 5 else 3).dp.toPx(), center)
                            if (!band.on) drawCircle(colors.surfaceContainerLow, 2.dp.toPx(), center)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (f in listOf(20, (20.0 * top).pow(0.5).roundToInt(), top))
                    Text(if (f == 20000) "20 kHz" else "$f Hz", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
internal fun BandEditor(req: MusicDsp.Request, selected: Int, select: (Int) -> Unit,
    commit: (MusicDsp.Request) -> Unit) {
    val bands = req.profile.bands
    val index = selected.coerceIn(bands.indices)
    val band = bands[index]
    fun replace(i: Int, b: EqBand) {
        select(i)
        commit(req.copy(bands = bands.toMutableList().apply { set(i, b) }))
    }
    @Composable fun slider(i: Int, b: EqBand) {
        Control(if (req.advanced) "Ganancia" else "${b.hz} Hz", b.db.toFloat(), -12f..12f, gain(b.db)) {
            replace(i, b.copy(db = it.roundToInt()))
        }
    }
    if (!req.advanced) {
        EffectSection("Gráfico", "Ajusta las ganancias. En Paramétrico puedes cambiar la frecuencia y el filtro.") {
            bands.forEachIndexed { i, b ->
                if (b.on && b.type.hasGain) slider(i,b)
                else TextButton({ select(i); commit(req.copy(advanced = true)) }) {
                    Text("${b.hz} Hz · ${if (b.on) b.type.title else "Desactivada"} · Editar")
                }
            }
        }
        return
    }
    EffectSection("Banda ${index+1} de ${bands.size}", "${band.type.title} · ${band.hz} Hz") {
        FlowRow(horizontalArrangement = gap) {
            bands.forEachIndexed { i, b ->
                FilterChip(selected = i == index, onClick = { select(i) }, label = {
                    Text("${i+1}${if (b.on) "" else " ○"}")
                }, modifier = Modifier.semantics {
                    contentDescription = "Banda ${i+1}, ${b.type.title}, ${b.hz} Hz, ${if (b.on) "activa" else "inactiva"}"
                })
            }
            TextButton({
                val hz = listOf(120,1800,500,6000,40,300,3000,12000).first { f -> bands.none { it.hz == f } }
                select(bands.size)
                commit(req.copy(bands = bands + EqBand(hz)))
            }, enabled = bands.size < 8) { Text("+ Banda") }
            TextButton({
                select((index - 1).coerceAtLeast(0))
                commit(req.copy(bands = bands.filterIndexed { i, _ -> i != index }))
            }, enabled = bands.size > 1) { Text("Quitar") }
        }
        DspToggle("Activar banda ${index+1}", band.on, true) { replace(index, band.copy(on = it)) }
        var open by remember { mutableStateOf(false) }
        Box {
            OutlinedButton({ open = true }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Filtro · ${band.type.title}  ▾")
            }
            DropdownMenu(open, { open = false }) {
                Filter.entries.forEach { type ->
                    DropdownMenuItem(text = { Text(type.title) }, onClick = {
                        open = false
                        replace(index, band.copy(type = type, q = minOf(band.q, type.maxQ),
                            db = if (type.hasGain) band.db else 0))
                    })
                }
            }
        }
        val upper = upperHz(MusicDsp.current?.rate?.takeIf { it > 0 } ?: 48000)
        Control("Frecuencia", ln(band.hz.toFloat()).coerceAtMost(ln(upper.toFloat())),
            ln(20f)..ln(upper.toFloat()), "${band.hz} Hz",
            fine = { delta -> replace(index, band.copy(hz = (band.hz + delta).coerceIn(20, upper))) }) {
            replace(index,band.copy(hz = exp(it).roundToInt().coerceIn(20,upper)))
        }
        if (band.type.hasGain) slider(index,band)
        Control("Factor Q", band.q, 0.25f..band.type.maxQ, String.format(Locale.ROOT, "%.2f", band.q),
            fine = { delta -> replace(index, band.copy(q = ((band.q*100).roundToInt() + delta)
                .coerceIn(25,(band.type.maxQ*100).roundToInt())/100f)) }) {
            replace(index,band.copy(q = (it*100).roundToInt()/100f))
        }
        if (!band.on) Text("Los cambios se oirán al activar la banda.")
    }
}

@Composable
private fun Control(label: String, value: Float, range: ClosedFloatingPointRange<Float>,
    display: String, fine: ((Int) -> Unit)? = null, change: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(display, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (fine != null) IconButton({ fine(-1) }, Modifier.size(48.dp).semantics {
            contentDescription = "Disminuir $label"
        }, enabled = value > range.start) { Text("−") }
        Slider(value, change, valueRange = range, modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            .semantics { contentDescription = label; stateDescription = display })
        if (fine != null) IconButton({ fine(1) }, Modifier.size(48.dp).semantics {
            contentDescription = "Aumentar $label"
        }, enabled = value < range.endInclusive) { Text("+") }
    }
}
