package com.example.comarleyaetheraudio.domain.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class SkipTimingTest {
    @Test fun isolatedTapHasNoExtraDelay() = assertEquals(150L, skipDelayMs(false, 0))

    @Test fun sustainedTapsSettleBeforeStarvation() {
        assertEquals(250L, skipDelayMs(true, 0))
        assertEquals(250L, skipDelayMs(true, 200))
        assertEquals(160L, skipDelayMs(true, 400))
        assertEquals(1L, skipDelayMs(true, 650))
    }
}
