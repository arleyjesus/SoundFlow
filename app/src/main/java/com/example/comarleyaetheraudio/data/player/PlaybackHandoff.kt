package com.example.comarleyaetheraudio.data.player

import androidx.media3.common.Player

/**
 * Music, PiP and video can all live in this process. Android audio focus still
 * handles other apps. A new local play intent explicitly pauses the previous
 * owner, even if it was buffering. Both ExoPlayers use the main looper.
 */
internal object PlaybackHandoff : Player.Listener {
    private var owner: Player? = null

    fun attach(player: Player) {
        player.addListener(this)
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (!events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED)) return
        if (player.playWhenReady) {
            val previous = owner
            owner = player
            if (previous !== player) previous?.pause()
        } else if (owner === player) owner = null
    }

    fun detach(player: Player) {
        player.removeListener(this)
        if (owner === player) owner = null
    }
}
