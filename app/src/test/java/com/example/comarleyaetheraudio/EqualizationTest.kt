package com.example.comarleyaetheraudio

import com.example.comarleyaetheraudio.data.player.*
import org.junit.Assert.*
import org.junit.Test

class EqualizationTest {
    @Test fun everyFilterAndParameterSurvivesReopen() {
        val profile = EqProfile(Filter.entries.map {
            EqBand(250 + it.id * 100, if (it.hasGain) 4 else 0, it.maxQ, it, it.id % 2 == 0)
        }, 5, true)
        assertEquals(profile, EqProfile.parse(profile.encode()))
        assertFalse(MusicDsp(true).request.enabled)
        EqProfile.stock.values.forEach { assertEquals(it, EqProfile.parse(it.encode())) }
    }

    @Test fun rejectCorruptionAndFutureVersions() {
        for (v in listOf("2|0|false|1,200,1,1,true", "1|0|false|1,200,2,NaN,true",
            "1|0|bad|1,200,2,1,true", "1|0|true|9,200,0,1,true", "1|8|true|1,200,0,1,true",
            "1|0|true" + "|0,20,0,1,true".repeat(9), "", null)) assertNull(EqProfile.parse(v))
    }

    @Test fun rejectInvalidParameters() {
        for (b in listOf({ EqBand(19) }, { EqBand(20001) }, { EqBand(50,13) },
            { EqBand(50,2,1.2f,Filter.HIGH) }, { EqBand(50,1,1f,Filter.NOTCH) })) {
            assertTrue(runCatching { b() }.isFailure)
        }
    }
}
