// Defends against a long queue that starts without the chosen song, or in parts too big or too small for the phone.
package com.dientuki.blaster

import androidx.media3.common.MediaItem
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

    // Spec 044, NFR-3
    @Test
    fun `says what is still to load and brings it in parts with the order set at the end`() {
        val order = listOf(2, 0, 1, 3, 4)
        var done = false
        val rest = QueueRest(listOf("a", "b"), listOf("d", "e"), 1, { MediaItem.Builder().setMediaId(it).build() }, order) {
            done = true
        }

        assertEquals(listOf("a", "b") to listOf("d", "e"), rest.idsBefore to rest.idsAfter)
        assertEquals(listOf("d"), rest.next(1).second.map { it.mediaId })
        assertEquals(listOf("e"), rest.next(2).second.map { it.mediaId })
        assertEquals(listOf("a", "b") to emptyList<String>(), rest.idsBefore to rest.idsAfter)
        assertEquals(0, rest.next(3).first)
        assertEquals(listOf("a"), rest.idsBefore)
        rest.next(4)
        assertEquals(true, rest.isEmpty)
        assertEquals(order, rest.order)
        rest.whenDone()
        assertEquals(true, done)
    }
}
