package com.example.comarleyaetheraudio.presentation.player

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
import androidx.compose.ui.draw.blur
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
    onPlayFromQueue: (Song) -> Unit = {}
) {
    val song = playerState.currentSong ?: return
    var sliderPosition by remember(song.id) { mutableStateOf<Float?>(null) }

    var showLyrics by remember { mutableStateOf(false) }
    var showTagEditor by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showMenuOptions by remember { mutableStateOf(false) }
    var showFileInfo by remember(song.id) { mutableStateOf(false) }

    val onlineLyrics = com.example.comarleyaetheraudio.presentation.settings.LocalNetworkSettings.current.lyrics
    var fetchedLyrics by remember(song, onlineLyrics) { mutableStateOf<List<LyricLine>?>(null) }
    val resolver = androidx.compose.ui.platform.LocalContext.current.contentResolver
    var localError by remember(song) { mutableStateOf<String?>(null) }
    var isLoadingLyrics by remember { mutableStateOf(false) }

    LaunchedEffect(showLyrics, song, onlineLyrics) {
        if (showLyrics && fetchedLyrics == null) {
            isLoadingLyrics = true
            try {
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
            } catch (_: Exception) {
                fetchedLyrics = emptyList()
            } finally {
                isLoadingLyrics = false
            }
        }
    }

    val artworkData = playerState.artworkData
    val bitmapState = produceState<Bitmap?>(null, artworkData) {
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
    val compact = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 590 ||
        androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.4f
    var showQueue by remember { mutableStateOf(false) }
    val transparencies = settings.transparenciesEnabled && !(settings.oled && isDarkMode)
    val dominantColor = MaterialTheme.colorScheme.primary
    val artworkAccent by produceState(dominantColor, bitmap, dominantColor) {
        value = withContext(Dispatchers.Default) {
            DynamicThemeExtractor.extractDominantColor(bitmap, dominantColor)
        }
    }
    val backdropColor = if (transparencies) artworkAccent else dominantColor
    val actionColor = com.example.comarleyaetheraudio.ui.theme.playerAccent(
        artworkAccent, MaterialTheme.colorScheme.background, dominantColor)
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
        shape = RectangleShape,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(baseBgColor)
                .then(if (transparencies && style != PrismaStyle.ORIGINAL)
                    Modifier.prismaLight(isDarkMode, backdropColor, style) else Modifier)
        ) {
            if (transparencies && bitmap != null && !hifi) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(40.dp)
                        .background(baseBgColor.copy(alpha = if (isDarkMode) 0.50f else 0.88f)),
                    contentScale = ContentScale.Crop,
                    alpha = if (isDarkMode) 0.20f else 0.10f
                )
            }

            if (transparencies && style == PrismaStyle.ORIGINAL) Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                backdropColor.copy(alpha = if (isDarkMode) 0.35f else 0.08f),
                                baseBgColor.copy(alpha = 0.90f),
                                baseBgColor
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .then(if (showLyrics) Modifier else Modifier.verticalScroll(contentScroll))
                    .padding(horizontal = if (compact) 12.dp else 22.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onDismiss,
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

                    Text(when { showLyrics -> "Letras"; studio -> "Prisma Studio"; hifi -> "Prisma Hi-Fi"; style == PrismaStyle.FLOW -> "Prisma Flow"; else -> "Ahora suena" }, style = MaterialTheme.typography.titleMedium, color = textColor,
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp), textAlign = TextAlign.Center)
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

                Spacer(modifier = Modifier.height(12.dp))

                PlaybackStatusBanner(playerState, onRetry)

                if (showLyrics) {
                    if (!compact) Box(
                        modifier = Modifier
                            .fillMaxWidth(0.35f)
                            .aspectRatio(1f)
                            .shadow(16.dp, CircleShape, spotColor = dominantColor)
                            .clip(CircleShape)
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Icon(SoundFlowIcons.Music, contentDescription = null, modifier = Modifier.padding(24.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isLoadingLyrics) {
                        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = dominantColor)
                        }
                    } else if (!fetchedLyrics.isNullOrEmpty()) {
                        if (fetchedLyrics?.firstOrNull()?.timeMs == -1L) {
                            Text("Texto sin sincronizar", style = MaterialTheme.typography.labelMedium)
                        }
                        LyricsView(
                            lyrics = fetchedLyrics!!,
                            currentPositionMs = playerState.currentPosition,
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            Text(localError ?: if (onlineLyrics) "No se encontraron letras." else "No hay letras locales. La búsqueda en línea está desactivada en Ajustes.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    val shape = when {
                        hifi -> CircleShape
                        studio -> RoundedCornerShape(14.dp)
                        style == PrismaStyle.FLOW -> RoundedCornerShape(38.dp, 14.dp, 38.dp, 14.dp)
                        else -> RoundedCornerShape(24.dp)
                    }
                    Box(
                        modifier = Modifier
                            .widthIn(max = if (compact) 182.dp else if (studio) 214.dp else 360.dp)
                            .fillMaxWidth(if (hifi) 0.74f else if (style == PrismaStyle.FLOW) 0.89f else 0.82f)
                            .aspectRatio(1f)
                            .shadow(18.dp, shape, spotColor = backdropColor)
                            .clip(shape)
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Carátula",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Icon(SoundFlowIcons.Music, contentDescription = null, modifier = Modifier.padding(52.dp))
                            }
                        }
                    }

                    if (studio) {
                        TextButton(onClick = { showFileInfo = true }) {
                            Text(listOfNotNull(song.mimeType.substringAfter('/').uppercase(),
                                song.sampleRate.takeIf { it > 0 }?.let { "$it Hz" },
                                song.bitrate.takeIf { it > 0 }?.let { "$it kbps" }).joinToString("  ·  "))
                        }
                    } else Spacer(modifier = Modifier.height(16.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }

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
                            onClick = { showLyrics = !showLyrics },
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

                Column(modifier = Modifier.fillMaxWidth()) {
                    if (!showLyrics && !hifi && !studio) AudioVisualizerView(
                        isPlaying = playerState.isPlaying,
                        primaryColor = actionColor,
                        secondaryColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .padding(horizontal = 4.dp)
                    )

                    SeekBar(playerState.currentPosition, playerState.duration, actionColor, onSeekTo,
                        enabled = !playerState.isConnecting && playerState.duration > 0,
                        trackKey = song.id)

                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!showLyrics) Row(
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

                Spacer(modifier = Modifier.height(6.dp))

                if (!showLyrics || !compact) PlayerControls(playerState.isPlaying, playerState.isShuffleEnabled, playerState.repeatMode,
                    actionColor, playContentColor, onTogglePlayPause, onPrevious, onNext,
                    onToggleShuffle, onCycleRepeat, enabled = !playerState.isConnecting,
                    modifier = Modifier.padding(bottom = 20.dp))
            }
        }

        if (showQueue) {
            ModalBottomSheet(onDismissRequest = { showQueue = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                Text("Cola de reproducción", style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 20.dp))
                if (playerState.isShuffleEnabled) Text("Orden de origen · aleatorio activo", Modifier.padding(16.dp))
                LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                    items(queue) { track ->
                        com.example.comarleyaetheraudio.presentation.components.items.SongItem(
                            song = track, isActive = track.id == song.id, onClick = {
                                onPlayFromQueue(track)
                                showQueue = false
                            })
                    }
                }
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
