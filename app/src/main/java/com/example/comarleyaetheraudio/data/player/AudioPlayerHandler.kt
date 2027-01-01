package com.example.comarleyaetheraudio.data.player

import kotlinx.coroutines.sync.withLock
import com.example.comarleyaetheraudio.domain.playback.SavedQueue
import android.content.ComponentName
import android.content.Context
import com.example.comarleyaetheraudio.domain.playback.SleepTimerState
import android.media.MediaMetadataRetriever
import android.os.Bundle
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.comarleyaetheraudio.domain.model.AudioEffectsState
import com.example.comarleyaetheraudio.domain.model.RepeatMode
import com.example.comarleyaetheraudio.domain.model.AudioPlayerState
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.domain.playback.playbackDuration
import com.example.comarleyaetheraudio.domain.playback.boundedPlaybackPosition
import com.example.comarleyaetheraudio.domain.playback.shiftedPlaybackPosition
import com.example.comarleyaetheraudio.domain.playback.canReusePlaybackQueue
import com.example.comarleyaetheraudio.data.local.util.ArtworkDecoder
import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.Futures
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AudioPlayerHandler(private val context: Context) {

    private var player: Player? = null
    private val _playerState = MutableStateFlow(AudioPlayerState())
    val playerState: StateFlow<AudioPlayerState> = _playerState.asStateFlow()

    private val queueState = MutableStateFlow<List<Song>>(emptyList())
    val queue = queueState.asStateFlow()
    private val currentPlaylist get() = queueState.value
    private var progressJob: Job? = null
    private var uiForeground = true
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var released = false
    private var pendingPlay: Triple<Song, List<Song>, Boolean>? = null
    private var librarySongsById: Map<Long, Song> = emptyMap()
    private var artworkJob: Job? = null
    private var artworkKey: Pair<Long, Uri>? = null
    private var publishedCoverIndex = -1
    private val coverReader = kotlinx.coroutines.sync.Mutex()
    private val covers = android.util.LruCache<Uri, ByteArray>(3)
    private var pendingSkip: Job? = null
    private var targetIndex = -1
    private var burstStarted = 0L
    private var lastSkipAt = 0L
    private var transitionJob: Job? = null
    private var transitionVolume: Float? = null
    private var transitionGeneration = 0L
    private var timerListener: Player.Listener? = null

    private val _audioEffectsState = MutableStateFlow(AudioEffectsState())
    val audioEffectsState: StateFlow<AudioEffectsState> = _audioEffectsState.asStateFlow()
    private var effectsCommandJob: Job? = null
    private var effectsRequestGeneration = 0L

    // Legacy configuration, retained for compatibility; not an implemented two-track crossfade.
    private var crossfadeDurationMs: Long = 2000L

    private fun connect() {
        if (released) return
        effectsRequestGeneration++
        effectsCommandJob?.cancel()
        _audioEffectsState.value = AudioEffectsState()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        _playerState.update { it.copy(isConnecting = true, errorMessage = null) }
        val sessionToken = SessionToken(context, ComponentName(context, SoundFlowMediaService::class.java))
        val future = MediaController.Builder(context, sessionToken)
            .setListener(object : MediaController.Listener {
                override fun onCustomCommand(controller: MediaController, command: SessionCommand,
                    args: Bundle): ListenableFuture<SessionResult> {
                    if (command.customAction != AudioEffectsProtocol.ACTION) {
                        return super.onCustomCommand(controller, command, args)
                    }
                    if (!released && player === controller) {
                        runCatching { applyEffectsState(AudioEffectsProtocol.decode(args)) }
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }

                override fun onDisconnected(controller: MediaController) {
                    if (released || player !== controller) return
                    stopProgressUpdate()
                    artworkJob?.cancel()
                    artworkKey = null
                    cancelTransition()
                    cancelSleepTimer()
                    effectsRequestGeneration++
                    effectsCommandJob?.cancel()
                    _audioEffectsState.value = AudioEffectsState(isConnecting = false,
                        errorMessage = "Sin conexión con el reproductor. Vuelve a conectar desde el reproductor.")
                    player = null
                    _playerState.update { it.copy(isPlaying = false, isConnecting = false,
                        isBuffering = false, errorMessage = "Se perdió la conexión con el reproductor. Vuelve a conectar.") }
                }
            }).buildAsync()
        controllerFuture = future
        future.addListener({
            if (released || controllerFuture !== future) return@addListener
            try {
                val controller = future.get()
                player = controller
                controller.addListener(listener)
                _playerState.update { it.copy(isConnecting = false, repeatMode = controller.repeatMode.toDomainRepeatMode()) }
                requestAudioEffects(AudioEffectsProtocol.GET)
                val request = pendingPlay
                pendingPlay = null
                if (request != null) playSong(request.first, request.second, request.third) else refreshPlayerState()
                if (controller.isPlaying) startProgressUpdate()
                maybeResume()
            } catch (e: Exception) {
                Log.e("SoundFlowPlayer", "No se pudo conectar MediaController", e)
                player = null
                _audioEffectsState.value = AudioEffectsState(isConnecting = false,
                    errorMessage = "No se pudo conectar el panel de audio. Reintenta desde el reproductor.")
                _playerState.update { it.copy(isPlaying = false, isConnecting = false,
                    isBuffering = false, errorMessage = "No se pudo conectar el reproductor. Puedes reintentar.") }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                refreshPlayerState()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _playerState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) startProgressUpdate() else stopProgressUpdate()
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _playerState.update { it.copy(isShuffleEnabled = shuffleModeEnabled) }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _playerState.update { it.copy(repeatMode = repeatMode.toDomainRepeatMode()) }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e("SoundFlowPlayer", "Error de reproduccion ${error.errorCode}", error)
                _playerState.update { it.copy(isPlaying = false, isBuffering = false,
                    errorMessage = playbackMessage(error)) }
            }
        }

    private fun playbackMessage(error: PlaybackException): String = when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NO_PERMISSION -> "No hay permiso para leer esta canción. Restaura el acceso en Carpetas y reintenta."
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> "No se encuentra el archivo. Comprueba que el almacenamiento está disponible."
        else -> "No se pudo reproducir esta canción. Puedes reintentar o elegir otra."
    }

    fun updateLibrarySongs(songs: List<Song>) {
        updateLibrarySongIndex(songs.associateBy { it.id })
    }

    fun updateLibrarySongIndex(songsById: Map<Long, Song>) {
        librarySongsById = songsById
        refreshPlayerState()
        maybeResume()
    }

    // A decoder destination can be briefly current while more skip taps are
    // already queued. Do not publish a transient bitmap, rewrite the timeline
    // or start an adaptive-colour animation for such a destination.
    private suspend fun awaitSettledCover() {
        while (true) {
            val remaining = com.example.comarleyaetheraudio.domain.playback.coverWaitMs(
                pendingSkip != null, android.os.SystemClock.uptimeMillis() - lastSkipAt)
            if (remaining == 0L) return
            delay(remaining)
        }
    }

    private fun refreshPlayerState() {
        val p = player ?: return
        val songId = p.currentMediaItem?.mediaId?.toLongOrNull()
        val song = songId?.let(librarySongsById::get) ?: currentPlaylist.find { it.id == songId }
        val duration = playbackDuration(p.duration, song?.duration ?: 0)
        val key = song?.let { it.id to it.contentUri }
        val changed = key != artworkKey
        _playerState.update { it.copy(currentSong = song, isPlaying = p.isPlaying,
            artworkData = if (changed) null else it.artworkData,
            duration = duration, currentPosition = boundedPlaybackPosition(p.currentPosition, duration),
            isShuffleEnabled = p.shuffleModeEnabled, isBuffering = p.playbackState == Player.STATE_BUFFERING,
            errorMessage = p.playerError?.let(::playbackMessage)) }
        if (changed) {
            artworkJob?.cancel()
            artworkKey = key
            if (song != null) artworkJob = scope.launch {
                // No codec work, queue rewrites or full-timeline scans for intermediate skips.
                delay(220)
                awaitSettledCover()
                val bytes = covers.get(song.contentUri) ?: withContext(Dispatchers.IO) {
                    coverReader.withLock { extractArtworkBytes(song.contentUri) }
                }
                // Input can resume during the provider read on IO.
                awaitSettledCover()
                if (player === p && key == artworkKey && p.currentMediaItem?.mediaId == song.id.toString()) {
                    if (bytes != null) covers.put(song.contentUri, bytes)
                    _playerState.update { it.copy(artworkData = bytes) }
                    val old = publishedCoverIndex
                    if (old == p.currentMediaItemIndex && bytes != null &&
                        p.currentMediaItem?.mediaMetadata?.artworkData?.contentEquals(bytes) == true) return@launch
                    if (old in 0 until p.mediaItemCount && old != p.currentMediaItemIndex) {
                        val item = p.getMediaItemAt(old)
                        if (item.mediaMetadata.artworkData != null) {
                            p.replaceMediaItem(old, item.buildUpon().setMediaMetadata(
                                item.mediaMetadata.buildUpon().setArtworkData(null, null).build()).build())
                        }
                    }
                    publishedCoverIndex = -1
                    // Publish only the bounded current cover to the platform media session.
                    // Keep all other queued items free of embedded image copies.
                    val index = p.currentMediaItemIndex
                    val item = p.currentMediaItem
                    if (bytes != null && item?.mediaId == song.id.toString() && index >= 0) {
                        val metadata = item.mediaMetadata.buildUpon()
                            .setArtworkData(bytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER).build()
                        publishedCoverIndex = index
                        p.replaceMediaItem(index, item.buildUpon().setMediaMetadata(metadata).build())
                    }
                }
            }
        }
    }

    fun retryPlayback() {
        if (released || _playerState.value.isConnecting) return
        cancelTransition()
        val p = player
        if (p == null) {
            connect()
        } else {
            _playerState.update { it.copy(errorMessage = null) }
            p.prepare()
            p.play()
        }
    }

    fun release() {
        if (released) return
        released = true
        pendingPlay = null
        cancelTransition()
        cancelSleepTimer()
        player?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        player = null
        _playerState.update { it.copy(isConnecting = false, isBuffering = false, isPlaying = false) }
        scope.cancel()
        _audioEffectsState.value = AudioEffectsState(isConnecting = false)
    }

    private fun extractArtworkBytes(contentUri: Uri): ByteArray? {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, contentUri)
            val bytes = mmr.embeddedPicture ?: return null
            val bitmap = ArtworkDecoder.decode(bytes, 1024) ?: return null
            try {
                ByteArrayOutputStream().use { output ->
                    if (bitmap.compress(Bitmap.CompressFormat.JPEG, 82, output) && output.size() <= 512 * 1024)
                        output.toByteArray() else null
                }
            } finally {
                bitmap.recycle()
            }
        } catch (_: Exception) {
            null
        } finally {
            try { mmr.release() } catch (_: Exception) {}
        }
    }

    fun playSong(song: Song, playlist: List<Song> = emptyList(), shuffle: Boolean = false) {
        if (released) return
        if (player == null) {
            artworkJob?.cancel()
            artworkKey = null
            pendingPlay = Triple(song, playlist.toList(), shuffle)
            _playerState.update { it.copy(currentSong = song, duration = song.duration,
                currentPosition = 0, artworkData = null) }
            if (!_playerState.value.isConnecting) connect()
            return
        }
        cancelTransition()
        _playerState.update { it.copy(errorMessage = null) }
        // Asignación de la lista exacta como contexto único de reproducción
        val request = com.example.comarleyaetheraudio.domain.playback.playbackRequest(song.id, playlist.map { it.id }, shuffle)
        val byId = playlist.associateBy { it.id } + (song.id to song)
        val requestedPlaylist = request.ids.map { byId.getValue(it) }
        val p = player ?: return
        val reuseQueue = canReusePlaybackQueue(requestedPlaylist, currentPlaylist, p.mediaItemCount,
            Song::id) { index -> p.getMediaItemAt(index).mediaId.toLongOrNull() }
        queueState.value = requestedPlaylist

        if (reuseQueue) {
            p.shuffleModeEnabled = request.shuffle
            p.repeatMode = _playerState.value.repeatMode.toExoRepeatMode()
            p.seekTo(request.startIndex, 0L)
            if (p.playbackState == Player.STATE_IDLE || p.playerError != null) p.prepare()
            p.volume = 1f
            p.play()
            return
        }

        val mediaItems = currentPlaylist.map(MediaCatalog::playable)

        val startIndex = request.startIndex

        player?.let { p ->
            // setMediaItems already replaces the queue; stop/clear added redundant transitions.
            artworkKey = null
            publishedCoverIndex = -1
            p.setMediaItems(mediaItems, startIndex, 0L)
            p.shuffleModeEnabled = request.shuffle

            // ⚡ Mantiene la reproducción cíclica infinita dentro de la playlist
            p.repeatMode = _playerState.value.repeatMode.toExoRepeatMode()

            p.prepare()
            p.volume = 1.0f
            p.play()
        }
    }

    /** Single-item edits keep the current Media3 item, position and play intent. */
    fun editQueue(before: List<Song>, after: List<Song>): Boolean {
        val p = player ?: return false
        val active = p.currentMediaItem?.mediaId ?: return false
        if (released || currentPlaylist != before || before.size != p.mediaItemCount ||
            after.none { it.id.toString() == active } || after.distinctBy { it.id }.size != after.size ||
            before.indices.any { p.getMediaItemAt(it).mediaId != before[it].id.toString() }) return false
        val i = (0 until minOf(before.size, after.size)).firstOrNull { before[it].id != after[it].id }
            ?: minOf(before.size, after.size)
        val action: () -> Unit = when {
            before.size == after.size + 1 && before.toMutableList().apply { removeAt(i) } == after ->
                { { p.removeMediaItem(i) } }
            after.size == before.size + 1 && after.toMutableList().apply { removeAt(i) } == before ->
                { { p.addMediaItem(i, MediaCatalog.playable(after[i])) } }
            before.size == after.size && i < before.size -> {
                val j = before.indexOfFirst { it.id == after[i].id }
                val k = after.indexOfFirst { it.id == before[i].id }
                when {
                    j >= 0 && before.toMutableList().apply { add(i, removeAt(j)) } == after -> { { p.moveMediaItem(j, i) } }
                    k >= 0 && before.toMutableList().apply { add(k, removeAt(i)) } == after -> { { p.moveMediaItem(i, k) } }
                    else -> return false
                }
            }
            else -> return false
        }
        cancelTransition()
        action()
        publishedCoverIndex = p.currentMediaItemIndex
        queueState.value = after.toList()
        return true
    }

    private val revisions = MutableStateFlow(0L)
    val sessionRevision = revisions.asStateFlow()
    private val saved get() = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    private var checkpoint: SavedQueue? = null
    private fun maybeResume() {
        val snapshot = checkpoint ?: return
        val controller = player ?: return
        if (released || pendingPlay != null || controller.mediaItemCount != 0 || controller.playWhenReady ||
            !saved.getBoolean("auto", false)) {
            checkpoint = null
            return
        }
        if (librarySongsById.isNotEmpty() && snapshot.ids.all(librarySongsById::containsKey)) {
            checkpoint = null
            restoreSession(snapshot)
        }
    }

    suspend fun saveSession(): Boolean {
        val p = player ?: return false
        val id = p.currentMediaItem?.mediaId?.toLongOrNull() ?: return false
        val tracks = currentPlaylist
        val offset = p.currentPosition.coerceAtLeast(0)
        val shuffle = p.shuffleModeEnabled
        val repeat = p.repeatMode.toDomainRepeatMode()
        return withContext(Dispatchers.IO) {
            val snapshot = try {
                SavedQueue(tracks.map { it.id }, id, offset, shuffle, repeat)
            } catch (_: IllegalArgumentException) { return@withContext false }
            saved.edit().putString("last", snapshot.encode()).commit().also { if (it) revisions.update { n -> n + 1 } }
        }
    }

    suspend fun savedSession() = withContext(Dispatchers.IO) { SavedQueue.parse(saved.getString("last", null)) }
    suspend fun forgetSession() = withContext(Dispatchers.IO) { saved.edit().remove("last").commit() }

    fun restoreSession(snapshot: SavedQueue): Boolean {
        val p = player ?: return false
        if (released || pendingPlay != null) return false
        val tracks = snapshot.ids.map { librarySongsById[it] ?: return false }
        val index = snapshot.ids.indexOf(snapshot.current)
        val duration = tracks[index].duration
        cancelTransition()
        p.pause()
        queueState.value = tracks
        artworkKey = null
        publishedCoverIndex = -1
        p.setMediaItems(tracks.map(MediaCatalog::playable), index,
            if (duration > 0) snapshot.position.coerceAtMost(duration - 1) else snapshot.position)
        p.shuffleModeEnabled = snapshot.shuffle
        p.repeatMode = snapshot.repeat.toExoRepeatMode()
        p.prepare()
        refreshPlayerState()
        return true
    }

    fun togglePlayPause() {
        cancelFade()
        if (_playerState.value.errorMessage != null) {
            retryPlayback()
            return
        }
        player?.let { if (it.playWhenReady && it.playbackState != Player.STATE_ENDED) it.pause() else it.play() }
    }

    fun seekTo(positionMs: Long) {
        if (pendingSkip != null) cancelTransition()
        val target = boundedPlaybackPosition(positionMs, _playerState.value.duration)
        player?.seekTo(target)
        _playerState.update { it.copy(currentPosition = target) }
    }

    fun seekForward(seconds: Int = 10) {
        player?.let {
            val newPos = shiftedPlaybackPosition(it.currentPosition, seconds.toLong() * 1000, _playerState.value.duration)
            seekTo(newPos)
        }
    }

    fun seekRewind(seconds: Int = 10) {
        player?.let {
            val newPos = shiftedPlaybackPosition(it.currentPosition, -seconds.toLong() * 1000, _playerState.value.duration)
            seekTo(newPos)
        }
    }

    fun toggleShuffle() {
        player?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    /** Alterna OFF → ALL → ONE → OFF. */
    fun cycleRepeatMode() {
        val next = when (_playerState.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        player?.repeatMode = next.toExoRepeatMode()
    }

    private fun RepeatMode.toExoRepeatMode(): Int = when (this) {
        RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }

    private fun Int.toDomainRepeatMode(): RepeatMode = when (this) {
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        else -> RepeatMode.OFF
    }

    fun playNext() = skip(forward = true)
    fun playPrevious() = skip(forward = false)

    /** Resolve input in order against the timeline. Only submit the last destination of
     * each short burst to the decoder, including at queue boundaries and during repeat. */
    private fun skip(forward: Boolean) {
        val p = player ?: return
        if (released || p.mediaItemCount == 0) return
        val timeline = p.currentTimeline
        val now = android.os.SystemClock.uptimeMillis()
        // A controller can still report the pre-seek index during a decoder transition.
        // Chain taps from the logical destination until the burst settles.
        val chaining = pendingSkip != null || now - lastSkipAt < 450
        val from = if (chaining && targetIndex in 0 until timeline.windowCount)
            targetIndex else p.currentMediaItemIndex
        if (from !in 0 until timeline.windowCount) return
        val repeat = if (p.repeatMode == Player.REPEAT_MODE_ONE) Player.REPEAT_MODE_OFF else p.repeatMode
        val index = if (forward) timeline.getNextWindowIndex(from, repeat, p.shuffleModeEnabled)
            else timeline.getPreviousWindowIndex(from, repeat, p.shuffleModeEnabled)
        if (index < 0) return
        if (pendingSkip == null) burstStarted = now
        pendingSkip?.cancel()
        cancelFade()
        lastSkipAt = now
        targetIndex = index
        val expected = p.getMediaItemAt(index).mediaId
        pendingSkip = scope.launch {
            delay(com.example.comarleyaetheraudio.domain.playback.skipDelayMs(chaining, now - burstStarted))
            pendingSkip = null
            if (player !== p || index >= p.mediaItemCount || p.getMediaItemAt(index).mediaId != expected) {
                targetIndex = -1
                return@launch
            }
            p.seekTo(index, 0L)
            if (p.playbackState == Player.STATE_IDLE || p.playerError != null) p.prepare()
        }
    }

    private fun cancelTransition() {
        pendingSkip?.cancel()
        pendingSkip = null
        targetIndex = -1
        cancelFade()
    }

    private fun cancelFade() {
        transitionGeneration++
        transitionJob?.cancel()
        transitionJob = null
        transitionVolume?.let { player?.volume = it }
        transitionVolume = null
    }

    /** Suspend presentation polling only; MediaSession, playback and sleep timer stay active. */
    fun setUiForeground(foreground: Boolean) {
        uiForeground = foreground
        if (!foreground) stopProgressUpdate() else {
            refreshPlayerState()
            if (player?.isPlaying == true) startProgressUpdate()
        }
    }

    private fun startProgressUpdate() {
        if (!uiForeground) return
        stopProgressUpdate()
        progressJob = scope.launch {
            while (true) {
                player?.let { p ->
                    _playerState.update {
                        it.copy(
                            currentPosition = boundedPlaybackPosition(p.currentPosition, playbackDuration(p.duration, it.duration)),
                            duration = playbackDuration(p.duration, it.duration)
                        )
                    }
                }
                delay(500)
            }
        }
    }

    private fun stopProgressUpdate() {
        progressJob?.cancel()
        progressJob = null
    }

    fun loadAudioProfile(encoded: String) = requestAudioEffects(AudioEffectsProtocol.LOAD) {
        putString("profile", encoded)
    }

    fun setAudioEffectsEnabled(enabled: Boolean) = requestAudioEffects(AudioEffectsProtocol.ENABLE) {
        putBoolean(AudioEffectsProtocol.VALUE, enabled)
    }

    fun setEqualizerBandLevelMb(band: Int, levelMb: Int) = requestAudioEffects(AudioEffectsProtocol.BAND) {
        putInt(AudioEffectsProtocol.INDEX, band); putInt(AudioEffectsProtocol.VALUE, levelMb)
    }

    fun setBassBoostStrength(strength: Int) = requestAudioEffects(AudioEffectsProtocol.BASS) {
        putInt(AudioEffectsProtocol.VALUE, strength)
    }

    fun setVirtualizerStrength(strength: Int) = requestAudioEffects(AudioEffectsProtocol.VIRTUALIZER) {
        putInt(AudioEffectsProtocol.VALUE, strength)
    }

    fun resetAudioEffects() = requestAudioEffects(AudioEffectsProtocol.RESET)
    fun refreshAudioEffects() {
        if (released) return
        if (player == null) {
            if (!_playerState.value.isConnecting) connect()
        } else requestAudioEffects(AudioEffectsProtocol.RETRY)
    }

    private fun applyEffectsState(state: AudioEffectsState) {
        if (state.revision >= _audioEffectsState.value.revision) {
            _audioEffectsState.value = state.copy(isUpdating = effectsCommandJob?.isActive == true)
        }
    }

    private fun requestAudioEffects(operation: String, arguments: Bundle.() -> Unit = {}) {
        val controller = player as? MediaController ?: return
        if (released) return
        val generation = ++effectsRequestGeneration
        effectsCommandJob?.cancel()
        _audioEffectsState.update { it.copy(isUpdating = true) }
        effectsCommandJob = scope.launch {
            try {
                check(controller.availableSessionCommands.contains(AudioEffectsProtocol.command))
                val args = Bundle().apply { putString(AudioEffectsProtocol.OP, operation); arguments() }
                val result = withTimeout(5000) {
                    val future = controller.sendCustomCommand(AudioEffectsProtocol.command, args)
                    suspendCancellableCoroutine<SessionResult> { continuation ->
                        future.addListener({
                            try { continuation.resume(future.get()) }
                            catch (e: Exception) { continuation.resumeWithException(e) }
                        }, ContextCompat.getMainExecutor(context))
                        continuation.invokeOnCancellation { future.cancel(false) }
                    }
                }
                if (!released && player === controller && generation == effectsRequestGeneration) {
                    applyEffectsState(AudioEffectsProtocol.decode(result.extras))
                    check(result.resultCode == SessionResult.RESULT_SUCCESS)
                }
            } catch (e: CancellationException) {
                if (e is kotlinx.coroutines.TimeoutCancellationException && player === controller && !released &&
                    generation == effectsRequestGeneration) {
                    _audioEffectsState.update { it.copy(isConnecting = false,
                        errorMessage = "El panel de audio tardó demasiado en responder. Vuelve a comprobarlo.") }
                }
                throw e
            } catch (_: Exception) {
                if (!released && player === controller && generation == effectsRequestGeneration) _audioEffectsState.update {
                    it.copy(isConnecting = false, errorMessage = "No se pudo confirmar el ajuste de audio. Vuelve a comprobarlo.")
                }
            } finally {
                if (!released && player === controller && generation == effectsRequestGeneration) {
                    _audioEffectsState.update { it.copy(isUpdating = false) }
                }
            }
        }
    }

    fun setCrossfadeDuration(durationMs: Long) {
        this.crossfadeDurationMs = durationMs
    }

    fun fadeOutAndPause(durationMs: Long = 1000) {
        cancelTransition()
        val p = player ?: return
        val initialVolume = p.volume
        val steps = 10
        val stepDelay = durationMs.coerceAtLeast(0) / steps
        val volumeStep = initialVolume / steps

        val generation = transitionGeneration
        transitionVolume = initialVolume
        transitionJob = scope.launch {
            try {
                for (i in 1..steps) {
                    p.volume = (initialVolume - (i * volumeStep)).coerceAtLeast(0f)
                    delay(stepDelay)
                }
                p.pause()
            } finally {
                if (generation == transitionGeneration) {
                    p.volume = initialVolume
                    transitionVolume = null
                }
            }
        }
    }

    // =========================================================================
    // TEMPORIZADOR DE APAGADO (Sleep Timer)
    // =========================================================================
    private var sleepTimerJob: Job? = null
    private var timerFadeJob: Job? = null
    private val _sleepTimerMinutes = MutableStateFlow(0)
    val sleepTimerMinutes: StateFlow<Int> = _sleepTimerMinutes.asStateFlow()
    private val _sleepTimerState = MutableStateFlow<SleepTimerState>(SleepTimerState.Off)
    val sleepTimerState: StateFlow<SleepTimerState> = _sleepTimerState.asStateFlow()

    private fun updateTimerState(state: SleepTimerState) {
        _sleepTimerState.value = state
        // Retained for callers using the original minutes-only contract.
        _sleepTimerMinutes.value = state.remainingMinutes
    }

    fun startSleepTimer(minutes: Int, stopAfterCurrentSong: Boolean = false) {
        cancelSleepTimer()
        if (minutes <= 0) return
        updateTimerState(SleepTimerState.CountingDown(minutes.coerceAtMost(1440)))

        fun waitForCurrentSong() {
            val endListener = object : Player.Listener {
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                        reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                        player?.pause()
                        cancelSleepTimer()
                    }
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) cancelSleepTimer()
                }
            }
            timerListener = endListener
            player?.addListener(endListener)
            updateTimerState(SleepTimerState.WaitingForTrackEnd)
        }

        sleepTimerJob = scope.launch {
            var remainingSeconds = minutes.coerceIn(1, 1440) * 60
            while (remainingSeconds > 0) {
                delay(1000)
                remainingSeconds--
                updateTimerState(SleepTimerState.countdown(remainingSeconds))
            }
            if (stopAfterCurrentSong && player?.isPlaying == true) {
                waitForCurrentSong()
            } else {
                fadeOutAndPause(2000)
                timerFadeJob = transitionJob
                timerFadeJob?.join()
                timerFadeJob = null
                cancelSleepTimer()
            }
        }
    }

    fun cancelSleepTimer() {
        if (timerFadeJob != null && timerFadeJob === transitionJob) cancelTransition()
        timerFadeJob = null
        timerListener?.let { player?.removeListener(it) }
        timerListener = null
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        updateTimerState(SleepTimerState.Off)
    }

    init {
        scope.launch {
            checkpoint = withContext(Dispatchers.IO) {
                if (saved.getBoolean("auto", false)) SavedQueue.parse(saved.getString("checkpoint", null)) else null
            }
            maybeResume()
        }
        connect()
    }
}
