package com.example.comarleyaetheraudio.domain.playback

import com.example.comarleyaetheraudio.domain.model.RepeatMode
import org.junit.Assert.*
import org.junit.Test

class SavedQueueTest {
    @Test fun orderAndOffsetRoundTripWithoutAutoplay() {
        val queue = SavedQueue(listOf(-3L, Long.MAX_VALUE, 99L), 99L, 4021L, true, RepeatMode.ONE)
        assertEquals(queue, SavedQueue.parse(queue.encode()))
    }
    @Test fun rejectsUnknownVersionsDuplicateMissingOrInvalidIdsAndBadOffsets() {
        for (v in listOf(null, "", "2|4|0|true|ALL|4", "1|4|0|false|ALL|4,4", "1|4|0|true|ALL|8",
            "1|4|-1|true|ALL|4", "1|4|0|true|ALL|", "1|4|0|yes|ALL|4", "1|4|0|true|ALL|4,X")) {
            assertNull(SavedQueue.parse(v))
        }
    }
}
