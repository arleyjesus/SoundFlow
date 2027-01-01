package com.example.comarleyaetheraudio.data.player

import android.content.Context
import android.content.SharedPreferences
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import com.example.comarleyaetheraudio.domain.model.RepeatMode
import com.example.comarleyaetheraudio.domain.playback.SavedQueue
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel

/** Player access stays on the application looper. Only immutable timelines cross to IO. */
internal class SessionJournal(context: Context, private val player: Player, scope: CoroutineScope) :
    Player.Listener, SharedPreferences.OnSharedPreferenceChangeListener {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)
    private data class Frame(val timeline: Timeline, val song: Long, val ms: Long,
                             val shuffle: Boolean, val repeat: RepeatMode)
    private val queue = Channel<Frame>(Channel.CONFLATED)
    private val ticker: Job
    init {
        prefs.registerOnSharedPreferenceChangeListener(this)
        player.addListener(this)
        // Drain the final pause even after service cancellation. Only application prefs survive.
        val storage = prefs
        val frames = queue
        CoroutineScope(Dispatchers.IO).launch {
            var lastWrite = 0L
            for (initial in frames) {
                // Conflate bursts of metadata refreshes and transport events between disk writes.
                val remaining = 300L - (android.os.SystemClock.elapsedRealtime() - lastWrite)
                if (remaining > 0) delay(remaining)
                val f = frames.tryReceive().getOrNull() ?: initial
                val window = Timeline.Window()
                val ids = List(f.timeline.windowCount) { i ->
                    f.timeline.getWindow(i, window).mediaItem.mediaId.toLongOrNull()
                }.filterNotNull()
                if (ids.size != f.timeline.windowCount) continue
                val value = try { SavedQueue(ids, f.song, f.ms, f.shuffle, f.repeat).encode() }
                    catch (_: IllegalArgumentException) { continue }
                synchronized(storage) {
                    if (storage.getBoolean("auto", false) && storage.getString("checkpoint", null) != value) {
                        storage.edit().putString("checkpoint", value).commit()
                        lastWrite = android.os.SystemClock.elapsedRealtime()
                    }
                }
            }
        }
        ticker = scope.launch {
            while (isActive) {
                delay(if (player.mediaItemCount <= 5000) 5000L else 10000L)
                if (player.isPlaying) capture()
            }
        }
    }

    override fun onSharedPreferenceChanged(p: SharedPreferences, key: String?) {
        if (key == "auto" && p.getBoolean("auto", false)) capture()
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_POSITION_DISCONTINUITY,
            Player.EVENT_TIMELINE_CHANGED, Player.EVENT_REPEAT_MODE_CHANGED, Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED)) capture()
    }

    private fun capture() {
        if (!prefs.getBoolean("auto", false) || player.mediaItemCount !in 1..50000) return
        val song = player.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        val repeat = when (player.repeatMode) {
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            else -> RepeatMode.OFF
        }
        queue.trySend(Frame(player.currentTimeline, song, player.currentPosition.coerceAtLeast(0),
            player.shuffleModeEnabled, repeat))
    }

    fun close() {
        capture()
        prefs.unregisterOnSharedPreferenceChangeListener(this)
        player.removeListener(this)
        ticker.cancel()
        queue.close()
    }
}
