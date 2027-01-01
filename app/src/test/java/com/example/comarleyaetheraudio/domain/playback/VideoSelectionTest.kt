package com.example.comarleyaetheraudio.domain.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoSelectionTest {
    private val es = VideoAudio("es", "Original", 1, "5")
    private val en = VideoAudio("en", "Original", 1, "6")

    @Test fun reorderingDoesNotChangeLanguage() {
        assertEquals(1, restoredAudioIndex(es, listOf(en, es)))
        assertEquals(0, restoredAudioIndex(es, listOf(es.copy(id = "8"), en)))
    }

    @Test fun unavailableOrAmbiguousTracksUsePlayerDefault() {
        assertNull(restoredAudioIndex(es, emptyList()))
        assertNull(restoredAudioIndex(es, listOf(en.copy(id = es.id))))
        assertNull(restoredAudioIndex(es, listOf(es.copy(role = 2))))
        assertNull(restoredAudioIndex(es, listOf(es.copy(id = "7"), es.copy(id = "8"))))
        assertEquals(1, restoredAudioIndex(es, listOf(es.copy(id = "7"), es)))
    }

    @Test fun speedMustBeAValidChoice() {
        assertEquals(1.25f, restoredSpeed(1.25f))
        for (invalid in listOf(Float.NaN, Float.POSITIVE_INFINITY, 0f, -2f, 50f)) {
            assertEquals(1f, restoredSpeed(invalid))
        }
    }
}
