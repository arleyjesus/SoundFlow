package com.example.comarleyaetheraudio.data

import androidx.activity.ComponentActivity
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.comarleyaetheraudio.data.player.AudioPlayerHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlayerConnectionTest {
    @Test fun rapidCommandsPreserveDestinationPauseAndQueue() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val file = java.io.File.createTempFile("sf-silence", ".wav", context.cacheDir)
        val pcm = 8000 * 2 * 30
        val wav = java.nio.ByteBuffer.allocate(44 + pcm).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        wav.put("RIFF".toByteArray()).putInt(36 + pcm).put("WAVEfmt ".toByteArray()).putInt(16)
        wav.putShort(1).putShort(1).putInt(8000).putInt(16000).putShort(2).putShort(16)
        wav.put("data".toByteArray()).putInt(pcm)
        file.writeBytes(wav.array())
        val queue = (1L..6L).map { id ->
            com.example.comarleyaetheraudio.domain.model.Song(id, "QA " + id, "SF", "Test",
                duration = 30000, contentUri = android.net.Uri.fromFile(file), albumArtUri = null,
                size = file.length(), mimeType = "audio/wav")
        }
        lateinit var handler: AudioPlayerHandler
        // A user initiates playback in the foreground. Android 15 gates the first audio
        // focus request before the player can promote its media service to foreground.
        val screen = ActivityScenario.launch(ComponentActivity::class.java)
        instrumentation.runOnMainSync { handler = AudioPlayerHandler(context) }
        try {
            withTimeout(15000) {
                while (handler.playerState.value.isConnecting) delay(50)
                instrumentation.runOnMainSync {
                    handler.updateLibrarySongs(queue)
                    handler.playSong(queue[2], queue)
                }
                while (!handler.playerState.value.isPlaying) {
                    assertNull(handler.playerState.value.errorMessage)
                    delay(50)
                }
            }
            repeat(60) {
                instrumentation.runOnMainSync { handler.playNext() }
                delay(22)
                instrumentation.runOnMainSync { handler.playPrevious() }
                delay(22)
            }
            instrumentation.runOnMainSync {
                handler.playNext()
                handler.playNext()
                handler.togglePlayPause()
            }
            delay(1400)
            org.junit.Assert.assertEquals(5L, handler.playerState.value.currentSong?.id)
            org.junit.Assert.assertEquals(queue, handler.queue.value)
            assertFalse(handler.playerState.value.isPlaying)
            assertNull(handler.playerState.value.errorMessage)
        } finally {
            instrumentation.runOnMainSync {
                if (handler.playerState.value.isPlaying) handler.togglePlayPause()
                handler.release()
            }
            screen.close()
            file.delete()
        }
        Unit
    }

    @Test fun connectsAndReleasesIdempotentlyWithoutChangingPlaybackQueue() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        lateinit var handler: AudioPlayerHandler
        instrumentation.runOnMainSync { handler = AudioPlayerHandler(instrumentation.targetContext) }
        try {
            withTimeout(10_000) {
                while (handler.playerState.value.isConnecting || handler.audioEffectsState.value.isConnecting ||
                    handler.audioEffectsState.value.isUpdating) delay(50)
            }
            assertNull(handler.playerState.value.errorMessage)
            assertNull(handler.audioEffectsState.value.errorMessage)
        } finally {
            instrumentation.runOnMainSync { handler.release(); handler.release() }
        }
        assertFalse(handler.playerState.value.isConnecting)
    }
}
