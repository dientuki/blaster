// Defends against a fade that ends low, so the music stays quiet, or that jumps when it is reversed.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FadesTest {
    @Test
    fun `the fade out starts at the level of the song and ends in silence`() {
        assertEquals(1f, levelAt(1f, 0f, 0), 0f)
        assertEquals(0.5f, levelAt(1f, 0f, FADE_OUT_MS / 2), 0.001f)
        assertEquals(0f, levelAt(1f, 0f, FADE_OUT_MS), 0f)
        assertEquals(0f, levelAt(1f, 0f, FADE_OUT_MS * 3), 0f)
    }

    @Test
    fun `the fade in starts in silence and ends exactly at the level of the song`() {
        assertEquals(0f, levelAt(0f, 1f, 0), 0f)
        assertEquals(0.5f, levelAt(0f, 1f, FADE_IN_MS / 2), 0.001f)
        assertEquals(1f, levelAt(0f, 1f, FADE_IN_MS), 0f)
        assertEquals(1f, levelAt(0f, 1f, FADE_IN_MS * 3), 0f)
    }

    @Test
    fun `a fade reversed halfway goes on from the level heard`() {
        val heard = levelAt(1f, 0f, FADE_OUT_MS / 4)
        assertEquals(heard, levelAt(heard, 1f, 0), 0f)
        assertEquals(1f, levelAt(heard, 1f, fadeMs(heard, 1f)), 0.001f)
        assertEquals(FADE_IN_MS / 4, fadeMs(heard, 1f))
    }

    @Test
    fun `the fade out lasts what a bar of the visualizer takes to fall`() {
        val peaks = Peaks(1)
        peaks.step(floatArrayOf(1f), 0f)
        peaks.step(null, (FADE_OUT_MS - 2) / 1_000f)
        assertTrue(peaks.bars[0] > 0f)
        peaks.step(null, 0.004f)
        assertEquals(0f, peaks.bars[0], 0f)
    }

    @Test
    fun `the fade in lasts twice the fade out`() {
        assertEquals(FADE_OUT_MS * 2, FADE_IN_MS)
    }

    @Test
    fun `only the fade on output change is on at first`() {
        val initial = FadeChoices()
        assertFalse(initial.fadeOut)
        assertFalse(initial.fadeIn)
        assertTrue(initial.onOutput)
        assertEquals(1, initial.count)
    }
}
