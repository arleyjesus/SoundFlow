package com.example.comarleyaetheraudio

import com.example.comarleyaetheraudio.data.player.MusicDsp
import org.junit.Assert.*
import org.junit.Test

class MusicDspGateTest {
    @Test fun exclusiveUntilFadeEnds() {
        val d = MusicDsp(true)
        assertTrue(d.reserveAndroid())
        assertFalse(d.update(MusicDsp.Request(true)))
        d.confirmAndroid(false)
        assertTrue(d.update(MusicDsp.Request(true, db = -6)))
        assertFalse(d.reserveAndroid())
        d.returning = true
        assertTrue(d.update(MusicDsp.Request()))
        assertFalse(d.reserveAndroid())
        d.returning = false
        assertTrue(d.reserveAndroid())
    }
    @Test fun failClosed() {
        assertFalse(MusicDsp(false).update(MusicDsp.Request(true)))
        assertEquals(1f, MusicDsp.Request(true, true, 6).gain)
        assertEquals(1f, MusicDsp.Request(false, false, -18).gain)
        assertEquals(0.5011872f, MusicDsp.Request(true, false, -6).gain, 1e-6f)
    }
}
