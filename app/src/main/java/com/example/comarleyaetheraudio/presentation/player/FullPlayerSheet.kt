package com.example.comarleyaetheraudio.presentation.player

import kotlinx.coroutines.isActive
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.example.comarleyaetheraudio.ui.theme.PrismaStyle
import com.example.comarleyaetheraudio.ui.theme.PrismIcons
import com.example.comarleyaetheraudio.ui.theme.prismaLight
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.comarleyaetheraudio.ui.theme.SoundFlowIcons
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.Crossfade
import com.example.comarleyaetheraudio.ui.theme.glassPanel
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.comarleyaetheraudio.data.local.util.LrcParser
import com.example.comarleyaetheraudio.data.local.util.ArtworkDecoder
import com.example.comarleyaetheraudio.data.remote.LrcLibService
import com.example.comarleyaetheraudio.domain.model.AudioPlayerState
import com.example.comarleyaetheraudio.domain.model.LyricLine
import com.example.comarleyaetheraudio.domain.playback.AudioInspection
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.domain.playback.SleepTimerState
import com.example.comarleyaetheraudio.presentation.components.dialogs.SleepTimerDialog
import com.example.comarleyaetheraudio.presentation.components.dialogs.TagEditorDialog
import com.example.comarleyaetheraudio.ui.theme.DynamicThemeExtractor
import com.example.comarleyaetheraudio.ui.theme.LocalAppearance
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullPlayerSheet(
    isDarkMode: Boolean = false, // ⚡ AHORA RECIBE DIRECTAMENTE EL ESTADO
    currentTimerMinutes: Int = 0,
    onStartTimer: (Int, Boolean) -> Unit = { _, _ -> },
    onCancelTimer: () -> Unit = {},
    playerState: AudioPlayerState,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onRewind: () -> Unit,
    onForward: () -> Unit,
    onToggleShuffle: () -> Unit,
    onEditTags: (String, String, String) -> Unit,
    onRetry: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    sleepTimerState: SleepTimerState = if (currentTimerMinutes > 0)
        SleepTimerState.CountingDown(currentTimerMinutes) else SleepTimerState.Off,
    inspectAudio: suspend (Song) -> AudioInspection = { AudioInspection() },
    queue: List<Song> = emptyList(),
    onOpenFx: (() -> Unit)? = null,
    onEditQueue: (List<Song>, List<Song>) -> Boolean = { _, _ -> false },
    onSaveSession: suspend () -> Boolean = { false },
    library: List<Song> = emptyList(),
    onPlayFromQueue: (Song) -> Unit = {}
) {
    val song = playerState.currentSong ?: return
    var font by remember { mutableIntStateOf(20) }
    var reading by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }

    var showLyrics by remember { mutableStateOf(false) }
    var showTagEditor by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showMenuOptions by remember { mutableStateOf(false) }
    var showFileInfo by remember(song.id) { mutableStateOf(false) }

    val onlineLyrics = com.example.comarleyaetheraudio.presentation.settings.LocalNetworkSettings.current.lyrics
    var fetchedLyrics by remember(song, onlineLyrics) { mutableStateOf<List<LyricLine>?>(null) }
    val resolver = androidx.compose.ui.platform.LocalContext.current.contentResolver
    var localError by remember(song, onlineLyrics, attempt) { mutableStateOf<String?>(null) }
    var isLoadingLyrics by remember(song, onlineLyrics, attempt) { mutableStateOf(false) }

    LaunchedEffect(showLyrics, song, onlineLyrics, attempt) {
        if (showLyrics && fetchedLyrics == null) {
            isLoadingLyrics = true
            try {
                kotlinx.coroutines.delay(160)
                val result = withContext(Dispatchers.IO) { LrcParser.load(resolver, song) }
                localError = result.error
                val localLyrics = result.lines
                fetchedLyrics = if (localLyrics.isNotEmpty()) localLyrics else if (!onlineLyrics) emptyList() else {
                    val cleanTitle = song.title.replace(Regex("(?i)\\(official.*?\\)|\\[official.*?\\]|\\.(mp3|flac|m4a)"), "").trim()
                    val cleanArtist = if (song.artist.contains("Unknown", ignoreCase = true)) "" else song.artist.trim()
                    LrcLibService.fetchSyncedLyrics(cleanTitle, cleanArtist) ?: emptyList()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: java.io.IOException) {
                if (localError == null) localError = "No se pudo consultar LRCLIB. Comprueba la conexión y vuelve a intentarlo."
                fetchedLyrics = emptyList()
            } catch (_: Exception) {
                localError = "No se pudo leer la respuesta de letras."
                fetchedLyrics = emptyList()
            } finally {
                if (kotlinx.coroutines.currentCoroutineContext().isActive) isLoadingLyrics = false
            }
        }
    }

    val artworkData = playerState.artworkData
    val bitmapState = produceState<Bitmap?>(null, artworkData) {
        value = null
        value = withContext(Dispatchers.Default) {
            artworkData?.let { bytes ->
                ArtworkDecoder.decode(bytes, 1024)
            }
        }
    }

    val bitmap = bitmapState.value
    val settings = LocalAppearance.current
    val style = settings.prisma
    val studio = style == PrismaStyle.STUDIO
    val hifi = style == PrismaStyle.HIFI
    val wide = com.example.comarleyaetheraudio.presentation.components.wideWindow()
    val compact = com.example.comarleyaetheraudio.ui.theme.windowSizeDp().height.value.toInt() < 590 ||
        androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.4f
    var showQueue by remember { mutableStateOf(false) }
    val transparencies = settings.glass
    val dominantColor = MaterialTheme.colorScheme.primary
    val artworkAccent by produceState(dominantColor, bitmap, dominantColor, settings.adaptive) {
        value = withContext(Dispatchers.Default) {
            if (settings.adaptive) DynamicThemeExtractor.extractDominantColor(bitmap, dominantColor) else dominantColor
        }
    }
    val backdropColor by animateColorAsState(artworkAccent, tween(if (settings.motionEnabled) 320 else 0), label = "portada")
    val actionColor = com.example.comarleyaetheraudio.ui.theme.playerAccent(
        backdropColor, MaterialTheme.colorScheme.background, dominantColor)
    val playContentColor = com.example.comarleyaetheraudio.ui.theme.contrastingContent(actionColor)

    val baseBgColor = MaterialTheme.colorScheme.background
    val textColor = MaterialTheme.colorScheme.onSurface
    val contentScroll = rememberScrollState()

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = baseBgColor,
        dragHandle = null,
        sheetMaxWidth = if (wide) 1120.dp else 640.dp,
        shape = RectangleShape,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(baseBgColor)
                .then(if (transparencies)
                    Modifier.prismaLight(isDarkMode, backdropColor, style) else Modifier)
        ) {
            // A brighter rim must never run through the synchronized lines.
            if (transparencies && showLyrics) Box(Modifier.fillMaxSize().background(baseBgColor.copy(.66f)))
            val flow = style == PrismaStyle.FLOW
            val height = com.example.comarleyaetheraudio.ui.theme.windowSizeDp().height.value.toInt()
            val systemScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
            val reserved = (if (hifi) 452 else 425) + (100 * (systemScale - 1f).coerceAtLeast(0f)).toInt()
            val coverSize = (height - reserved).coerceIn(136, 410).dp
            val artwork: @Composable (Modifier) -> Unit = { frame ->
                Crossfade(bitmap, frame, animationSpec = tween(if (settings.motionEnabled) 220 else 0), label = "arte") { art ->
                    if (art != null) Image(art.asImageBitmap(), "Carátula", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer), Alignment.Center) {
                        Icon(PrismIcons.Album, "Sin carátula", Modifier.fillMaxSize(.44f),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
            val titleBlock: @Composable () -> Unit = {
                val centered = hifi || style == PrismaStyle.ORIGINAL
                val align = if (centered) TextAlign.Center else TextAlign.Start
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start) {
                    Text(song.title, color = textColor, maxLines = if (wide) 1 else 2, textAlign = align,
                        overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (studio) 20.sp else if (hifi) 28.sp else 25.sp,
                            lineHeight = if (studio) 24.sp else 31.sp,
                            fontFamily = if (hifi) FontFamily.Serif else FontFamily.SansSerif,
                            fontWeight = if (hifi) FontWeight.Medium else FontWeight.Bold))
                    Text(song.artist, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge, textAlign = align, maxLines = if (wide) 1 else 2, overflow = TextOverflow.Ellipsis)
                }
            }

            // Never insert a row above the transport during a burst of skips.
            val preparing by produceState(false, playerState.isBuffering) {
                value = false
                if (playerState.isBuffering) {
                    kotlinx.coroutines.delay(450)
                    value = true
                }
            }
            val header: @Composable () -> Unit = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { if (showLyrics) { showLyrics = false; reading = false } else onDismiss() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                SoundFlowIcons.Back,
                                contentDescription = "Volver",
                                tint = textColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(when { preparing -> "Preparando audio…"; showLyrics -> "Letras"; studio -> "Prisma Studio"; hifi -> "Prisma Hi-Fi"; style == PrismaStyle.FLOW -> "Prisma Flow"; else -> "Ahora suena" }, style = MaterialTheme.typography.titleMedium, color = textColor,
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 1,
                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    Box {
                        Surface(
                            onClick = { showMenuOptions = true },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    SoundFlowIcons.More,
                                    contentDescription = "Opciones",
                                    tint = textColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showMenuOptions,
                            onDismissRequest = { showMenuOptions = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Información del archivo") },
                                leadingIcon = { Icon(SoundFlowIcons.Info, contentDescription = null) },
                                onClick = { showMenuOptions = false; showFileInfo = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Editar información") },
                                leadingIcon = { Icon(SoundFlowIcons.Edit, contentDescription = null) },
                                onClick = {
                                    showMenuOptions = false
                                    showTagEditor = true
                                }
                            )
                        }
                    }
                }
            }
            val lines: @Composable ColumnScope.() -> Unit = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { font -= 2 }, enabled = font > 14) { Icon(Icons.Default.Remove, "Disminuir letra") }
                    Text("$font sp", style = MaterialTheme.typography.labelMedium)
                    IconButton(onClick = { font += 2 }, enabled = font < 32) { Icon(Icons.Default.Add, "Aumentar letra") }
                    IconButton(onClick = { reading = !reading }) {
                        Icon(if (reading) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            if (reading) "Ver controles" else "Solo letra")
                    }
                }
                if (isLoadingLyrics) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = dominantColor)
                    }
                } else if (!fetchedLyrics.isNullOrEmpty()) {
                    if (fetchedLyrics?.firstOrNull()?.timeMs == -1L) {
                        Text("Texto sin sincronizar", style = MaterialTheme.typography.labelMedium)
                    }
                    LyricsView(
                        lyrics = fetchedLyrics!!, onSeek = onSeekTo, font = font,
                        currentPositionMs = playerState.currentPosition,
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    )
                } else {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text(localError ?: if (onlineLyrics) "No se encontraron letras." else "No hay letras locales. La búsqueda en línea está desactivada en Ajustes.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { fetchedLyrics = null; attempt++ }) { Text("Reintentar") }
                        }
                    }
                }
            }
            val actions: @Composable () -> Unit = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) SoundFlowIcons.FavoriteSelected else SoundFlowIcons.Favorite,
                            contentDescription = if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos",
                            tint = if (isFavorite) dominantColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    if (queue.isNotEmpty()) {
                        IconButton(onClick = { showQueue = true }) {
                            Icon(PrismIcons.Queue, "Cola de reproducción", tint = textColor)
                        }
                    }
                    Row {
                        IconButton(
                            onClick = { showTimerDialog = true },
                            enabled = !playerState.isConnecting && playerState.errorMessage == null,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                SoundFlowIcons.Timer,
                                contentDescription = "Temporizador",
                                tint = if (sleepTimerState.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = { showLyrics = !showLyrics; reading = compact && !wide },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                SoundFlowIcons.Lyrics,
                                contentDescription = "Letras",
                                tint = if (showLyrics) dominantColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            val transport: @Composable () -> Unit = {
                SeekBar(playerState.currentPosition, playerState.duration, actionColor, onSeekTo,
                    enabled = !playerState.isConnecting && playerState.duration > 0,
                    trackKey = song.id)
                if (!wide) Spacer(Modifier.height(8.dp))
                PlayerControls(playerState.isPlaying, playerState.isShuffleEnabled, playerState.repeatMode,
                    actionColor, playContentColor, onTogglePlayPause, onPrevious, onNext,
                    onToggleShuffle, onCycleRepeat, enabled = !playerState.isConnecting,
                    modifier = Modifier.padding(bottom = 4.dp))
            }
            val skip: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.fillMaxWidth(0.75f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {


                    IconButton(onClick = onRewind, enabled = !playerState.isConnecting) {
                        Icon(
                            SoundFlowIcons.Rewind,
                            contentDescription = "Retroceder 10 segundos",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onForward, enabled = !playerState.isConnecting) {
                        Icon(SoundFlowIcons.Forward, contentDescription = "Adelantar 10 segundos",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp))
                    }
                }
            }

            if (wide) {
                Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(Modifier.weight(if (showLyrics && reading) 1.15f else .92f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        header()
                        if (showLyrics) lines()
                        else {
                            val cut = when {
                                hifi -> CircleShape
                                flow -> RoundedCornerShape(26.dp)
                                studio -> MaterialTheme.shapes.medium
                                else -> MaterialTheme.shapes.extraLarge
                            }
                            Box(Modifier.weight(1f).padding(vertical = 6.dp).aspectRatio(1f, matchHeightConstraintsFirst = true)
                                .shadow(if (transparencies) 10.dp else 0.dp, cut, spotColor = backdropColor)
                                .clip(cut), contentAlignment = Alignment.Center) {
                                if (hifi) Canvas(Modifier.fillMaxSize().background(Color(0xff111721))) {
                                    repeat(14) { drawCircle(Color.White.copy(.11f), size.minDimension * (.49f - it * .007f), style = Stroke(.7f)) }
                                }
                                artwork(Modifier.fillMaxSize(if (hifi) .78f else 1f).clip(cut))
                            }
                            if (studio) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                IconButton({ showFileInfo = true }) { Icon(SoundFlowIcons.Info, "Inspector") }
                                Text(listOfNotNull(song.mimeType.substringAfter('/').uppercase(),
                                    song.sampleRate.takeIf { it > 0 }?.let { "$it Hz" },
                                    song.bitrate.takeIf { it > 0 }?.let { "$it kbps" }).joinToString(" · "),
                                    Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelMedium)
                                if (onOpenFx != null) IconButton(onOpenFx) { Icon(PrismIcons.Mix, "Ecualizador") }
                            }
                        }
                    }
                    if (!showLyrics || !reading) Column(Modifier.weight(1.15f).fillMaxHeight()
                        .verticalScroll(rememberScrollState()).padding(horizontal = 4.dp),
                        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        if (playerState.isConnecting || playerState.errorMessage != null) PlaybackStatusBanner(playerState, onRetry)
                        if (hifi) Text(song.album.uppercase(), style = MaterialTheme.typography.labelMedium,
                            letterSpacing = 2.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        titleBlock()
                        transport()
                        actions()
                        skip()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .then(if (showLyrics) Modifier else Modifier.verticalScroll(contentScroll))
                        .padding(horizontal = if (compact) 12.dp else 22.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    header()
                    Spacer(modifier = Modifier.height(if (compact) 0.dp else 4.dp))

                    if (playerState.isConnecting || playerState.errorMessage != null) PlaybackStatusBanner(playerState, onRetry)

                    if (showLyrics) {
                        lines()
                    } else {
                        if (studio) {
                            Column(Modifier.fillMaxWidth().glassPanel().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    artwork(Modifier.size(if (compact) 72.dp else 108.dp).clip(MaterialTheme.shapes.large))
                                    Spacer(Modifier.width(14.dp))
                                    Box(Modifier.weight(1f)) { titleBlock() }
                                }
                                HorizontalDivider()
                                Text("ARCHIVO", style = MaterialTheme.typography.labelSmall, letterSpacing = 2.sp)
                                Text(listOfNotNull(song.mimeType.substringAfter('/').uppercase().ifBlank { "Formato desconocido" },
                                    song.sampleRate.takeIf { it > 0 }?.let { "$it Hz" },
                                    song.bitrate.takeIf { it > 0 }?.let { "$it kbps" }).joinToString("  ·  "),
                                    fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FilledTonalButton(onClick = { showFileInfo = true }, modifier = Modifier.weight(1f)) {
                                        Icon(SoundFlowIcons.Info, null, Modifier.size(18.dp))
                                        Text("  Inspector")
                                    }
                                    if (onOpenFx != null) IconButton(onClick = onOpenFx) { Icon(PrismIcons.Mix, "Ecualizador") }
                                }
                            }
                            val here = remember(queue, song.id) { queue.indexOfFirst { it.id == song.id } }
                            if (here >= 0 && !playerState.isShuffleEnabled && here < queue.lastIndex &&
                                playerState.repeatMode != com.example.comarleyaetheraudio.domain.model.RepeatMode.ONE) {
                                TextButton(onClick = { showQueue = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text("A continuación  ·  ${queue[here + 1].title}", maxLines = 2,
                                        overflow = TextOverflow.Ellipsis, color = textColor)
                                }
                            }
                        } else {
                            if (hifi) Text(song.album.uppercase(), style = MaterialTheme.typography.labelMedium,
                                letterSpacing = 2.sp, textAlign = TextAlign.Center, maxLines = 2,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 10.dp))
                            val shape = if (hifi) CircleShape else if (flow) RoundedCornerShape(26.dp)
                                else MaterialTheme.shapes.large
                            Box(Modifier.widthIn(max = coverSize).fillMaxWidth(if (flow) .96f else .84f).aspectRatio(1f)
                                .shadow(if (transparencies) 14.dp else 0.dp, shape, spotColor = backdropColor)
                                .clip(shape), contentAlignment = Alignment.Center) {
                                if (hifi) {
                                    Canvas(Modifier.fillMaxSize().background(Color(0xff111721))) {
                                        repeat(14) { drawCircle(Color.White.copy(.11f), size.minDimension * (.49f - it * .007f), style = Stroke(.7f)) }
                                    }
                                }
                                artwork(Modifier.fillMaxSize(if (hifi) .78f else 1f).clip(shape))
                            }
                            Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
                            titleBlock()
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    if (showLyrics && compact && !reading) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onTogglePlayPause, enabled = !playerState.isConnecting) {
                                Icon(if (playerState.isPlaying) PrismIcons.Pause else PrismIcons.Play,
                                    if (playerState.isPlaying) "Pausar" else "Reproducir")
                            }
                            Box(Modifier.weight(1f)) {
                                SeekBar(playerState.currentPosition, playerState.duration, actionColor, onSeekTo,
                                    enabled = !playerState.isConnecting && playerState.duration > 0, trackKey = song.id)
                            }
                        }
                    }
                    if (!showLyrics || !reading && !compact) {
                        actions()
                        transport()
                        if (!showLyrics) skip()
                    }
                }
            }
        }

        if (showQueue) {
            ModalBottomSheet(onDismissRequest = { showQueue = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                QueuePanel(queue, library, song, playerState.isShuffleEnabled,
                    onEditQueue, onSaveSession) { track -> onPlayFromQueue(track); showQueue = false }
            }
        }
        if (showFileInfo) {
            AudioInspectorDialog(song, inspectAudio, onDismiss = { showFileInfo = false })
        }
        if (showTagEditor) {
            TagEditorDialog(
                song = song,
                onDismiss = { showTagEditor = false },
                onSave = { newTitle, newArtist, newAlbum ->
                    onEditTags(newTitle, newArtist, newAlbum)
                    showTagEditor = false
                }
            )
        }
        if (showTimerDialog) {
            SleepTimerDialog(
                currentTimerMinutes = currentTimerMinutes,
                sleepTimerState = sleepTimerState,
                onStartTimer = onStartTimer,
                onCancelTimer = onCancelTimer,
                onDismiss = { showTimerDialog = false }
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return String.format(Locale.ROOT, "%02d:%02d", m, s)
}
