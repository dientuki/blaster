// Defends against a long queue that starts without the chosen song, or in parts too big or too small for the phone.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Test

class QueuePartsTest {
    @Test
    fun `sizes a part by what the phone took the last time`() {
        assertEquals(UNMEASURED_PART, partSize(null))
        assertEquals(1_500, partSize(LoadSpeedEntity(songs = 4_000, millis = 2_000)))
        assertEquals(SMALLEST_PART, partSize(LoadSpeedEntity(songs = 100, millis = 30_000)))
    }

    @Test
    fun `starts the first part a little before the chosen song and inside the queue`() {
        assertEquals(0 until 100, firstPart(1_000, 0, 100))
        assertEquals(490 until 590, firstPart(1_000, 500, 100))
        assertEquals(900 until 1_000, firstPart(1_000, 999, 100))
    }
}
