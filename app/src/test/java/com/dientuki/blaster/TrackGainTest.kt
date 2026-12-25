/*
 * Defends against a song played at the wrong level with no error anywhere: a gain applied with its
 * sign changed, decibels taken as a plain factor, a missing gain taken as silence, or a positive
 * gain that raises a song until it distorts.
 */
package com.dientuki.blaster

import com.dientuki.blaster.tags.readFlacTags
import com.dientuki.blaster.tags.readM4aTags
import com.dientuki.blaster.tags.readMp3Tags
import com.dientuki.blaster.tags.readOpusTags
import org.junit.Assert.assertEquals
import org.junit.Test

class TrackGainTest {
    @Test
    fun `lowers a song by the track gain of its file`() {
        val tags = javaClass.getResourceAsStream("/r128.opus")!!.use { readOpusTags(it) }!!

        assertEquals(0.30f, volumeFor(tags.trackGainDb), 0.005f)
    }

    // Spec 012, REQ-10
    @Test
    fun `lowers an MP3 by its ReplayGain matched to R128`() {
        val tags = javaClass.getResourceAsStream("/second_disc.mp3")!!.use { readMp3Tags(it) }!!

        assertEquals(0.27f, volumeFor(tags.trackGainDb), 0.01f)
    }

    // Spec 013, REQ-9
    @Test
    fun `lowers a FLAC by its ReplayGain matched to R128`() {
        val tags = javaClass.getResourceAsStream("/second_disc.flac")!!.use { readFlacTags(it) }!!

        assertEquals(0.27f, volumeFor(tags.trackGainDb), 0.01f)
    }

    // Spec 014, REQ-11
    @Test
    fun `lowers an M4A by its ReplayGain matched to R128`() {
        val tags = javaClass.getResourceAsStream("/second_disc.m4a")!!.use { readM4aTags(it) }!!

        assertEquals(0.27f, volumeFor(tags.trackGainDb), 0.01f)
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
