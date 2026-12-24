package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Test

class QueueOrderTest {
    // Spec 002, REQ-51
    @Test
    fun aSongPlayedNextFollowsTheCurrentOneInAShuffledQueue() {
        assertEquals(listOf(2, 3, 0, 1), orderWith(listOf(2, 0, 1), at = 3, count = 1, after = 2))
        assertEquals(listOf(3, 1, 0, 2), orderWith(listOf(2, 0, 1), at = 1, count = 1, after = 2))
    }

    // Spec 002, REQ-53
    @Test
    fun anAlbumPlayedNextKeepsItsOrderAfterTheCurrentSong() {
        assertEquals(listOf(1, 2, 3, 4, 0), orderWith(listOf(1, 0), at = 2, count = 3, after = 1))
    }

    @Test
    fun aSongAddedToTheQueueIsTheLastOfAShuffledQueue() {
        assertEquals(listOf(2, 0, 1, 3), orderWith(listOf(2, 0, 1), at = 3, count = 1, after = null))
    }
}
