/*
 * Defends against a song played at the wrong level with no error anywhere: a gain applied with its
 * sign changed, decibels taken as a plain factor, a missing gain taken as silence, or a positive
 * gain that raises a song until it distorts.
 */
package com.dientuki.blaster

import com.dientuki.blaster.tags.readOpusTags
import org.junit.Assert.assertEquals
import org.junit.Test

class TrackGainTest {
    @Test
    fun `lowers a song by the track gain of its file`() {
        val tags = javaClass.getResourceAsStream("/r128.opus")!!.use { readOpusTags(it) }!!

        assertEquals(0.30f, volumeFor(tags.trackGainDb), 0.005f)
    }

    @Test
    fun `keeps the original level without a gain`() {
        assertEquals(1f, volumeFor(null), 0f)
    }

    @Test
    fun `keeps the original level with a gain of zero`() {
        assertEquals(1f, volumeFor(0.0), 0f)
    }

    @Test
    fun `never raises a song`() {
        assertEquals(1f, volumeFor(2.0), 0f)
    }
}
