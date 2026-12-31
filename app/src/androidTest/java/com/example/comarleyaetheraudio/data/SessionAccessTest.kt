package com.example.comarleyaetheraudio.data

import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.example.comarleyaetheraudio.data.player.AudioEffectsProtocol
import com.example.comarleyaetheraudio.data.player.sessionAccess
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(UnstableApi::class)
class SessionAccessTest {
    @Test fun untrustedExternalControllerHasNoSession() {
        assertFalse(sessionAccess(sameUid = false, trusted = false).isAccepted)
    }

    @Test fun trustedSystemControlsCanNavigateButCannotReplaceTheQueueOrApplyEffects() {
        val access = sessionAccess(sameUid = false, trusted = true)
        assertTrue(access.isAccepted)
        assertTrue(access.availablePlayerCommands.contains(Player.COMMAND_PLAY_PAUSE))
        assertTrue(access.availablePlayerCommands.contains(Player.COMMAND_SEEK_TO_NEXT))
        assertTrue(access.availablePlayerCommands.contains(Player.COMMAND_SEEK_TO_PREVIOUS))
        assertFalse(access.availablePlayerCommands.contains(Player.COMMAND_CHANGE_MEDIA_ITEMS))
        assertFalse(access.availablePlayerCommands.contains(Player.COMMAND_SET_MEDIA_ITEM))
        assertFalse(access.availableSessionCommands.contains(AudioEffectsProtocol.command))
    }

    @Test fun localControllerCanStillEditQueueAndUseEffects() {
        for (trusted in listOf(false, true)) {
            val access = sessionAccess(sameUid = true, trusted = trusted)
            assertTrue(access.isAccepted)
            assertTrue(access.availablePlayerCommands.contains(Player.COMMAND_SET_MEDIA_ITEM))
            assertTrue(access.availablePlayerCommands.contains(Player.COMMAND_CHANGE_MEDIA_ITEMS))
            assertTrue(access.availableSessionCommands.contains(AudioEffectsProtocol.command))
        }
    }
}
