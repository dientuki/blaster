package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/*
 * Defends the pure rules behind the player screen against failures that raise no error: a halo that loses the
 * colour of an edge, and a genre row that drops every genre or lets one be squeezed.
 */
class PlayerScreenTest {
    @Test
    fun theGlowKeepsEachSideItsOwnColour() {
        val side = 16
        val pixels = IntArray(side * side) { at ->
            val x = at % side
            val y = at / side
            when {
                x !in 4..11 || y !in 4..11 -> 0
                y < 8 -> 0xFFFF0000.toInt()
                else -> 0xFF0000FF.toInt()
            }
        }
        val glow = blurred(pixels, side, 2, 3)
        val above = glow[3 * side + 8]
        val below = glow[12 * side + 8]
        assertTrue((above shr 16 and 0xFF) > (above and 0xFF))
        assertTrue((below and 0xFF) > (below shr 16 and 0xFF))
        assertTrue(glow[0] ushr 24 < above ushr 24)
    }

    @Test
    fun onlyWholeGenresFitButAlwaysOne() {
        assertEquals(2, chipsThatFit(listOf(50, 60, 70), room = 118, gap = 8))
        assertEquals(1, chipsThatFit(listOf(50, 60), room = 117, gap = 8))
        assertEquals(1, chipsThatFit(listOf(50), room = 10, gap = 8))
        assertEquals(0, chipsThatFit(emptyList(), room = 10, gap = 8))
    }
}
