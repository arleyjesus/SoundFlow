package com.example.comarleyaetheraudio.data.player

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.SessionError
import com.example.comarleyaetheraudio.domain.model.AudioEffectsState
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import java.util.concurrent.Executors
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import com.example.comarleyaetheraudio.domain.library.ListeningTracker
import com.example.comarleyaetheraudio.data.repository.SettingsRepository

/**
 * Servicio en segundo plano para mantener la reproducción activa y vincular
 * el reproductor con el panel de notificaciones nativo de Android.
 */
@OptIn(UnstableApi::class)
class SoundFlowMediaService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private val dsp by lazy { MusicDsp(sf.SignalCore.available) }
    private val effects = AudioEffectsEngine(AndroidAudioEffectsFactory(::refreshEffectsFromDevice))
    private val effectsWorker = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var destroyed = false
    private var effectsRevision = 0L
    private val historyScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var journal: SessionJournal? = null
    private val listeningTracker = ListeningTracker()

    private val audioPrefs by lazy { getSharedPreferences("audio_profiles", MODE_PRIVATE) }
    private fun attachAudio(id: Int, force: Boolean = false) {
        if (!force && effects.state.sessionId == id) return
        effects.attach(id, force)
        val profile = AudioProfile.parse(audioPrefs.getString("active", null))
        if (profile != null && (!profile.enabled || dsp.reserveAndroid())) effects.restore(profile)
        dsp.confirmAndroid(effects.state.enabled)
    }

    private fun refreshEffectsFromDevice() {
        if (destroyed) return
        runCatching {
            effectsWorker.execute {
                effects.reconcile()
                dsp.confirmAndroid(effects.state.enabled)
                val state = effects.state
                mainHandler.post { if (!destroyed) publishEffects(state) }
            }
        }
    }

    private fun publishEffects(state: AudioEffectsState): Bundle {
        val bundle = AudioEffectsProtocol.encode(state.copy(revision = ++effectsRevision))
        mediaSession?.let { session ->
            session.connectedControllers.filter { it.uid == Process.myUid() }.forEach {
                session.sendCustomCommand(it, AudioEffectsProtocol.command, bundle)
            }
        }
        return bundle
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
            return sessionAccess(controller.uid == Process.myUid(), controller.isTrusted)
        }

        override fun onCustomCommand(session: MediaSession, controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand, args: Bundle): ListenableFuture<SessionResult> {
            if (customCommand.customAction != AudioEffectsProtocol.ACTION) {
                return super.onCustomCommand(session, controller, customCommand, args)
            }
            if (controller.uid != Process.myUid()) {
                return Futures.immediateFuture(SessionResult(SessionError.ERROR_PERMISSION_DENIED))
            }
            if (destroyed) return Futures.immediateFuture(SessionResult(SessionError.ERROR_SESSION_DISCONNECTED))
            val sessionId = (session.player as ExoPlayer).audioSessionId
            val future = SettableFuture.create<SessionResult>()
            effectsWorker.execute {
                val code = try {
                    when (args.getString(AudioEffectsProtocol.OP)) {
                        AudioEffectsProtocol.GET -> Unit
                        AudioEffectsProtocol.ENABLE -> {
                            require(args.containsKey(AudioEffectsProtocol.VALUE))
                            val enable = args.getBoolean(AudioEffectsProtocol.VALUE)
                            require(!enable || dsp.reserveAndroid())
                            effects.setEnabled(enable)
                        }
                        AudioEffectsProtocol.BAND -> {
                            require(args.containsKey(AudioEffectsProtocol.INDEX) && args.containsKey(AudioEffectsProtocol.VALUE))
                            require(args.getInt(AudioEffectsProtocol.INDEX) in effects.state.bands.indices)
                            effects.setBandLevel(args.getInt(AudioEffectsProtocol.INDEX), args.getInt(AudioEffectsProtocol.VALUE))
                        }
                        AudioEffectsProtocol.BASS -> {
                            require(args.containsKey(AudioEffectsProtocol.VALUE))
                            effects.setBassStrength(args.getInt(AudioEffectsProtocol.VALUE))
                        }
                        AudioEffectsProtocol.VIRTUALIZER -> {
                            require(args.containsKey(AudioEffectsProtocol.VALUE))
                            effects.setVirtualizerStrength(args.getInt(AudioEffectsProtocol.VALUE))
                        }
                        AudioEffectsProtocol.RESET -> effects.reset()
                        AudioEffectsProtocol.RETRY -> attachAudio(sessionId, force = true)
                        AudioEffectsProtocol.LOAD -> {
                            val profile = requireNotNull(AudioProfile.parse(args.getString("profile")))
                            require(!profile.enabled || dsp.reserveAndroid())
                            require(effects.restore(profile))
                        }
                        else -> throw IllegalArgumentException("Unknown audio effect operation")
                    }
                    val applied = effects.state
                    if (args.getString(AudioEffectsProtocol.OP) !in listOf(AudioEffectsProtocol.GET, AudioEffectsProtocol.RETRY)
                        && applied.hasEffects && applied.errorMessage == null) {
                        audioPrefs.edit().putString("active", AudioProfile.from(applied).encode()).apply()
                    }
                    SessionResult.RESULT_SUCCESS
                } catch (_: Exception) { SessionError.ERROR_BAD_VALUE }
                finally { dsp.confirmAndroid(effects.state.enabled) }
                val state = effects.state
                mainHandler.post {
                    if (destroyed) future.set(SessionResult(SessionError.ERROR_SESSION_DISCONNECTED))
                    else future.set(SessionResult(code, publishEffects(state)))
                }
            }
            return future
        }
    }

    override fun onCreate() {
        super.onCreate()
        MusicDsp.current = dsp
        val player = ExoPlayer.Builder(this, MusicRenderers(this, dsp))
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        val settings = SettingsRepository(applicationContext)
        var revision = 0L
        PlaybackHandoff.attach(player)
        player.addAnalyticsListener(object : androidx.media3.exoplayer.analytics.AnalyticsListener {
            override fun onAudioUnderrun(eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                bufferSize: Int, bufferSizeMs: Long, elapsedSinceLastFeedMs: Long) { dsp.underruns++ }
        })
        journal = SessionJournal(applicationContext, player, historyScope)
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { dsp.playing = isPlaying }
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                val tail = listeningTracker.takeTime(flush = true)
                val epoch = revision
                listeningTracker.reset()
                if (tail > 0) historyScope.launch(Dispatchers.IO) { try {
                    settings.recordActivity(null, tail, epoch)
                } catch (_: java.io.IOException) { android.util.Log.w("SoundFlow", "No se pudo guardar el intervalo") } }
            }
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (destroyed) return
                effectsWorker.execute {
                    attachAudio(audioSessionId)
                    val state = effects.state
                    mainHandler.post { if (!destroyed) publishEffects(state) }
                }
            }
        })
        mediaSession = MediaSession.Builder(this, player).setCallback(sessionCallback).build()
        historyScope.launch {
            try {
                settings.recording.collectLatest { (enabled, epoch) ->
                    revision = epoch
                    listeningTracker.reset()
                    if (enabled) while (isActive) {
                        delay(1000)
                        val credited = listeningTracker.sample(player.currentMediaItem?.mediaId?.toLongOrNull(),
                            player.currentPosition, player.duration, player.isPlaying, android.os.SystemClock.elapsedRealtime())
                        val ms = listeningTracker.takeTime(credited != null || !player.isPlaying)
                        if (ms > 0) withContext(Dispatchers.IO) { settings.recordActivity(credited, ms, epoch) }
                    }
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { android.util.Log.w("SoundFlow", "Listening history unavailable", e) }
        }
        val initialSessionId = player.audioSessionId
        effectsWorker.execute {
            attachAudio(initialSessionId)
            val state = effects.state
            mainHandler.post { if (!destroyed) publishEffects(state) }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        destroyed = true
        if (MusicDsp.current === dsp) MusicDsp.current = null
        dsp.close()
        journal?.close()
        historyScope.cancel()
        effectsWorker.execute { effects.release() }
        effectsWorker.shutdown()
        mediaSession?.run {
            PlaybackHandoff.detach(player)
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}

/** The service is discoverable for Android media controls. Only the app owns queue edits and DSP. */
@OptIn(UnstableApi::class)
internal fun sessionAccess(sameUid: Boolean, trusted: Boolean): MediaSession.ConnectionResult {
    if (!sameUid && !trusted) return MediaSession.ConnectionResult.reject()
    val players = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
    val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
    return MediaSession.ConnectionResult.accept(
        if (sameUid) commands.buildUpon().add(AudioEffectsProtocol.command).build() else commands,
        if (sameUid) players else players.buildUpon()
            .remove(Player.COMMAND_CHANGE_MEDIA_ITEMS)
            .remove(Player.COMMAND_SET_MEDIA_ITEM)
            .build()
    )
}
