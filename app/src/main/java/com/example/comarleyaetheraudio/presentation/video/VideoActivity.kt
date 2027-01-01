package com.example.comarleyaetheraudio.presentation.video

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import com.example.comarleyaetheraudio.data.player.PlaybackHandoff
import com.example.comarleyaetheraudio.domain.playback.VideoAudio
import com.example.comarleyaetheraudio.domain.playback.restoredAudioIndex
import com.example.comarleyaetheraudio.domain.playback.videoSpeeds
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.*
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.comarleyaetheraudio.data.local.*
import com.example.comarleyaetheraudio.data.repository.SettingsRepository
import com.example.comarleyaetheraudio.presentation.components.dialogs.SoundFlowDialog
import com.example.comarleyaetheraudio.ui.theme.*
import kotlinx.coroutines.*

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class VideoActivity : ComponentActivity() {
    private val store by lazy { VideoStore(applicationContext) }
    private lateinit var engine: ExoPlayer
    private var clips by mutableStateOf<List<Clip>>(emptyList())
    private var current by mutableStateOf<Clip?>(null)
    private var fullscreen by mutableStateOf(false)
    private var pip by mutableStateOf(false)
    private var note by mutableStateOf("")
    private var speed by mutableFloatStateOf(1f)
    private var pendingAudio: VideoAudio? = null
    private var tracks by mutableStateOf(Tracks.EMPTY)
    private var audioOnly by mutableStateOf(false)
    private val bars get() = WindowCompat.getInsetsController(window, window.decorView)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The system owns system-bar contrast when embedded in PiP.
        engine = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(AudioAttributes.DEFAULT, true)
            setHandleAudioBecomingNoisy(true)
            addListener(object : Player.Listener {
                override fun onTracksChanged(value: Tracks) {
                    tracks = value
                    restoreAudio(value)
                }
                override fun onPlayerError(error: PlaybackException) {
                    note = "No se pudo reproducir. Revisa formato, subtítulos y permisos."
                    expand(false)
                }
                override fun onPlaybackStateChanged(state: Int) {
                    if (state != Player.STATE_ENDED) return
                    val clip = current ?: return
                    store.remember(clip.uri, 0)
                    val list = clips.filter { it.collection == clip.collection }
                    if (clip.collection.isNotBlank()) list.getOrNull(list.indexOf(clip) + 1)?.let { play(it, 0) }
                }
            })
        }
        PlaybackHandoff.attach(engine)
        val appearance = SettingsRepository(this).appearance
        setContent {
            val prefs by appearance.collectAsState(AppearanceSettings())
            val theme = platformAppearance(prefs)
            SideEffect {
                bars.isAppearanceLightStatusBars = !theme.isDarkMode
                bars.isAppearanceLightNavigationBars = !theme.isDarkMode
            }
            CompositionLocalProvider(LocalAppearance provides theme) {
                ComarleyjesusaetheraudioTheme(theme.isDarkMode, theme.theme) {
                    Surface(Modifier.fillMaxSize()) { Content() }
                }
            }
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pip = isInPictureInPictureMode
    }

    override fun onStart() {
        super.onStart()
        // A stopped activity can return from Recents or a document picker.
        // Prepare at the retained position, leaving playback paused.
        if (current != null && engine.playbackState == Player.STATE_IDLE && engine.playerError == null) {
            engine.prepare()
        }
    }

    override fun onStop() {
        engine.pause()
        checkpoint()
        // Dismissing PiP can leave the task STOPPED indefinitely. Free both
        // decoders here. A visible PiP only pauses the activity and keeps playing.
        engine.stop()
        super.onStop()
    }

    override fun onDestroy() {
        PlaybackHandoff.detach(engine)
        engine.release()
        super.onDestroy()
    }

    private fun checkpoint() {
        current?.let { if (engine.playbackState != Player.STATE_IDLE)
            store.remember(it.uri, if (engine.playbackState == Player.STATE_ENDED) 0 else engine.currentPosition) }
    }

    private fun expand(value: Boolean) {
        fullscreen = value
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (value) bars.hide(WindowInsetsCompat.Type.systemBars()) else bars.show(WindowInsetsCompat.Type.systemBars())
    }

    private fun Format.identity() = VideoAudio(language.orEmpty(), label.orEmpty(), roleFlags, id.orEmpty())

    private fun restoreAudio(value: Tracks) {
        val wanted = pendingAudio ?: return
        if (engine.currentMediaItem?.mediaId != current?.uri?.toString()) return
        val choices = value.groups.filter { it.type == C.TRACK_TYPE_AUDIO }.flatMap { group ->
            (0 until group.length).filter { group.isTrackSupported(it) }.map { group to it }
        }
        if (choices.isEmpty()) return
        // Consume before notifying the player to avoid a second override on a reentrant event.
        pendingAudio = null
        val index = restoredAudioIndex(wanted, choices.map { (g, i) -> g.getTrackFormat(i).identity() }) ?: return
        val (group, track) = choices[index]
        engine.trackSelectionParameters = engine.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track)).build()
    }

    private fun changeSubtitle(clip: Clip) {
        current = clip
        note = ""
        engine.trackSelectionParameters = engine.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, clip.subtitle != null).build()
    }

    private fun play(clip: Clip, from: Long = store.position(clip.uri)) {
        note = ""
        current = clip
        pendingAudio = null
        val media = MediaItem.Builder().setUri(clip.uri).setMediaId(clip.uri.toString())
        engine.trackSelectionParameters = engine.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, clip.subtitle != null).build()
        engine.setMediaItem(media.build(), from)
        pendingAudio = store.audio(clip.uri)
        speed = store.speed(clip.uri)
        engine.setPlaybackSpeed(speed)
        engine.prepare()
        engine.play()
    }

    private fun update(list: List<Clip>) {
        clips = list
        store.store(list)
    }

    @Composable
    private fun Content() {
        val scope = rememberCoroutineScope()
        var busy by remember { mutableStateOf(true) }
        var editing by remember { mutableStateOf<Clip?>(null) }
        var filter by remember { mutableStateOf("") }
        LaunchedEffect(Unit) {
            clips = withContext(Dispatchers.IO) { store.load() }
            busy = false
            while (isActive) {
                delay(10000)
                if (engine.isPlaying) checkpoint()
            }
        }
        val add = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { files ->
            if (files.isNotEmpty()) scope.launch {
                busy = true
                try {
                    val known = clips.map { it.uri }.toSet()
                    val imported = withContext(Dispatchers.IO) {
                        files.distinct().filterNot { it in known }.take(100).mapNotNull { uri ->
                            ensureActive()
                            runCatching { store.add(uri) }.getOrNull()
                        }
                    }
                    update(clips + imported)
                    filter = ""
                    note = if (imported.size == files.size) "" else
                        "${imported.size} añadidos · ${files.size - imported.size} repetidos, incompatibles o fuera del límite de 100"
                } finally { busy = false }
            }
        }
        fun back() {
            when {
                fullscreen -> expand(false)
                current != null -> {
                    checkpoint()
                    engine.stop()
                    engine.clearMediaItems()
                    current = null
                    note = ""
                    window.attributes = window.attributes.apply { screenBrightness = -1f }
                }
                else -> finish()
            }
        }
        BackHandler { back() }
        val active = current
        if (active != null && (pip || fullscreen)) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                Movie()
                if (!pip) FilledIconButton({ expand(false) }, Modifier.align(Alignment.TopEnd).displayCutoutPadding().padding(12.dp)) {
                    Icon(Icons.Rounded.FullscreenExit, "Salir de pantalla completa")
                }
            }
            return
        }
        Column(Modifier.fillMaxSize().appBackdropModifier().safeDrawingPadding()) {
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton({ back() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver") }
                Text(active?.title ?: "SoundFlow Video", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                if (active == null) IconButton({ add.launch(arrayOf("video/*")) }, enabled = !busy) {
                    Icon(Icons.Rounded.Add, "Añadir vídeos")
                } else IconButton({ expand(true) }) { Icon(Icons.Rounded.Fullscreen, "Pantalla completa") }
            }
            if (note.isNotBlank()) Text(note, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall)
            if (active != null) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    if (maxWidth > maxHeight) Row {
                        Box(Modifier.weight(1.6f).fillMaxHeight()) { Movie() }
                        Box(Modifier.weight(1f)) { Options(active) }
                    } else Column {
                        Box(Modifier.fillMaxWidth().height(this@BoxWithConstraints.maxHeight * .46f)) { Movie() }
                        Options(active)
                    }
                }
            } else {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                val labels = clips.map { it.collection }.distinct().filter { it.isNotBlank() }
                if (labels.isNotEmpty()) LazyRow(contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("") + labels) { key ->
                        FilterChip(filter == key, { filter = key }, { Text(key.ifBlank { "Todos" }) })
                    }
                }
                if (clips.isEmpty() && !busy) Column(Modifier.padding(24.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Movie, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Tu sala de vídeo", style = MaterialTheme.typography.headlineMedium)
                    Text("Elige archivos locales. SoundFlow recuerda dónde te quedaste. Puedes agruparlos en playlists sin moverlos.")
                    Button({ add.launch(arrayOf("video/*")) }) { Text("Elegir vídeos") }
                }
                LazyVerticalGrid(GridCells.Adaptive(160.dp), contentPadding = PaddingValues(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(clips.filter { filter.isBlank() || it.collection == filter }, key = { it.uri.toString() }) { c ->
                        Card(onClick = { play(c) }, enabled = !busy) {
                            val bitmap by produceState<android.graphics.Bitmap?>(null, c.uri) {
                                value = withContext(Dispatchers.IO) { store.thumbnail(c.uri) }
                            }
                            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9).background(Color.Black)) {
                                bitmap?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                                Icon(Icons.Rounded.PlayCircle, null, Modifier.align(Alignment.Center).size(36.dp), tint = Color.White)
                            }
                            Row(Modifier.padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(c.title, Modifier.weight(1f), maxLines = 2)
                                IconButton({ editing = c }, enabled = !busy) { Icon(Icons.Rounded.MoreVert, "Organizar ${c.title}") }
                            }
                            Text("${c.resolution} · ${duration(c.duration)}", Modifier.padding(horizontal = 10.dp),
                                style = MaterialTheme.typography.bodySmall)
                            val position = store.position(c.uri)
                            Text(if (position > 0) "Continuar en ${duration(position)}" else c.collection,
                                Modifier.padding(10.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        editing?.let { c ->
            var label by remember { mutableStateOf(c.collection) }
            SoundFlowDialog({ editing = null }, { Text("Organizar vídeo") }, {
                Column {
                    Text("Usa el mismo nombre para agrupar vídeos. Se reproducen en orden de incorporación.")
                    OutlinedTextField(label, { label = it.take(64) }, singleLine = true, label = { Text("Playlist") })
                    TextButton({
                        update(clips - c)
                        store.forget(c.uri)
                        filter = ""
                        editing = null
                    }) { Text("Quitar de la biblioteca") }
                    Text("El archivo se conserva.")
                }
            }, { Button({
                update(clips.map { if (it == c) c.copy(collection = label.trim()) else it })
                filter = ""
                editing = null
            }) { Text("Guardar") } }, { TextButton({ editing = null }) { Text("Cancelar") } })
        }
    }

    private fun duration(ms: Long) = "%d:%02d".format(ms / 60000, ms / 1000 % 60)

    @Composable
    private fun Movie() {
        // Keep native controls and subtitle rendering. Only claim vertical drags in the middle band.
        var tip by remember { mutableStateOf("") }
        LaunchedEffect(tip) { if (tip.isNotBlank()) { delay(1200); tip = "" } }
        Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(engine, pip) {
            // PlayerView consumes moves in the main pass. Claim only a vertical
            // drag above the seek bar, leaving taps and horizontal scrubbing native.
            if (!pip) awaitEachGesture {
                val down = awaitFirstDown(false, PointerEventPass.Initial)
                if (down.position.y > size.height * .79f) return@awaitEachGesture
                val left = down.position.x < size.width / 2
                var claimed = false
                var lastY = down.position.y
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                    if (!change.pressed || change.id != down.id) break
                    if (!claimed) {
                        val offset = change.position - down.position
                        if (kotlin.math.abs(offset.x) > viewConfiguration.touchSlop) break
                        if (kotlin.math.abs(offset.y) < viewConfiguration.touchSlop) continue
                        claimed = true
                    }
                    change.consume()
                    val delta = (change.position.y - lastY) / size.height.coerceAtLeast(1)
                    lastY = change.position.y
                    if (left) {
                        val params = window.attributes
                        val before = params.screenBrightness.takeIf { it >= 0 } ?: .5f
                        params.screenBrightness = (before - delta).coerceIn(.05f, 1f)
                        window.attributes = params
                        tip = "Brillo ${(params.screenBrightness * 100).toInt()} %"
                    } else {
                        engine.volume = (engine.volume - delta).coerceIn(0f, 1f)
                        tip = "Volumen ${(engine.volume * 100).toInt()} %"
                    }
                }
            }
        }) {
            AndroidView(factory = { PlayerView(it).apply {
                player = engine
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
            } }, modifier = Modifier.fillMaxSize(), onRelease = { it.player = null },
                update = { it.useController = !pip })
            current?.subtitle?.let { uri ->
                val view = remember { androidx.media3.ui.SubtitleView(this@VideoActivity) }
                AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
                LaunchedEffect(uri, current?.uri) {
                    view.setCues(emptyList())
                    val webVtt = current?.vtt == true
                    val timeline = try {
                        withContext(Dispatchers.IO) {
                            val parser: androidx.media3.extractor.text.SubtitleParser = if (webVtt)
                                androidx.media3.extractor.text.webvtt.WebvttParser()
                            else androidx.media3.extractor.text.subrip.SubripParser()
                            val bytes = store.subtitleBytes(uri)
                            parser.parseToLegacySubtitle(bytes, 0, bytes.size).also { require(it.eventTimeCount > 0) }
                        }
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) {
                        if (current?.subtitle == uri) {
                            engine.trackSelectionParameters = engine.trackSelectionParameters.buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).build()
                            note = "No fue posible leer los subtítulos. Prueba otro archivo."
                        }
                        return@LaunchedEffect
                    }
                    engine.trackSelectionParameters = engine.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
                    var previous = Int.MIN_VALUE
                    while (isActive) {
                        val us = engine.currentPosition * 1000
                        val event = timeline.getNextEventTimeIndex(us)
                        if (event != previous) view.setCues(timeline.getCues(us))
                        previous = event
                        delay(if (engine.isPlaying) 80L else 300L)
                    }
                }
            }
            if (tip.isNotBlank()) Text(tip, Modifier.align(Alignment.TopCenter).background(Color.Black).padding(8.dp), Color.White)
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun Options(clip: Clip) {
        val scope = rememberCoroutineScope()
        val attach = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) scope.launch {
                val changed = try { withContext(Dispatchers.IO) { store.subtitle(clip, uri) } }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { note = "Elige un SRT o WebVTT de hasta 2 MiB."; return@launch }
                if (clip == current) {
                    update(clips.map { if (it == clip) changed else it })
                    changeSubtitle(changed)
                }
            }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${clip.resolution} · ${duration(clip.duration)}", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(audioOnly, {
                    audioOnly = !audioOnly
                    engine.trackSelectionParameters = engine.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, audioOnly).build()
                }, { Text("Solo audio") }, enabled = tracks.groups.any { it.type == C.TRACK_TYPE_AUDIO && it.isSupported })
                if (Build.VERSION.SDK_INT >= 26 && packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
                    AssistChip({
                        val ok = runCatching {
                            val size = engine.videoSize
                            val ratio = (size.width.toFloat() / size.height.coerceAtLeast(1)).coerceIn(.5f, 2f)
                            enterPictureInPictureMode(PictureInPictureParams.Builder()
                                .setAspectRatio(Rational((ratio * 100).toInt(), 100)).build())
                        }.getOrDefault(false)
                        if (!ok) note = "Ventana flotante no disponible. Comprueba los ajustes de Android."
                    }, { Text("Ventana flotante") }, enabled = !audioOnly)
                }
                AssistChip({ attach.launch(arrayOf("*/*")) }, { Text(if (clip.subtitle == null) "Añadir subtítulos" else "Cambiar subtítulos") })
                if (clip.subtitle != null) AssistChip({
                    val clean = clip.copy(subtitle = null)
                    update(clips.map { if (it == clip) clean else it })
                    changeSubtitle(clean)
                }, { Text("Quitar subtítulos") })
            }
            Text("Velocidad", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                videoSpeeds.forEach { value ->
                    FilterChip(speed == value, {
                        engine.setPlaybackSpeed(value)
                        speed = value
                        store.selectSpeed(clip.uri, value)
                    }, { Text("$value×") })
                }
            }
            Text("Audio", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }.forEachIndexed { n, group ->
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        FilterChip(group.isTrackSelected(i), {
                            pendingAudio = null
                            store.selectAudio(clip.uri, format.identity())
                            engine.trackSelectionParameters = engine.trackSelectionParameters.buildUpon()
                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i)).build()
                        }, { Text(format.label ?: format.language ?: "Pista ${n + 1}.${i + 1}") },
                            enabled = group.isTrackSupported(i))
                    }
                }
            }
            Text("Desliza en vertical a la izquierda para ajustar el brillo y a la derecha para cambiar el volumen del vídeo. El audio continúa mientras mantengas esta pantalla abierta.",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}
