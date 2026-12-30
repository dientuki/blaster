/*
 * Defends against a song played at the wrong level with no error anywhere: a gain applied with its
 * sign changed, decibels taken as a plain factor, a missing gain taken as silence, or a positive
 * gain that raises a song until it distorts. Also the album's gain used outside its album played in
 * order, or the track's inside it.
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

    // Spec 020, AC-3
    @Test
    fun `levels a song by its album gain only in its album played in order`() {
        val tags = javaClass.getResourceAsStream("/r128.opus")!!.use { readOpusTags(it) }!!
        val song = Song("1", "Song", listOf("Nina"), albumId = "7", trackGainDb = tags.trackGainDb, albumGainDb = tags.albumGainDb)

        assertEquals(1f, volumeFor(gainOf(song, "7").db), 0f)
        assertEquals(0.30f, volumeFor(gainOf(song, null).db), 0.005f)
        assertEquals(0.30f, volumeFor(gainOf(song, "8").db), 0.005f)
    }

    @Test
    fun `keeps the track gain in an album without album gain`() {
        val song = Song("1", "Song", listOf("Nina"), albumId = "7", trackGainDb = -6.0)

        assertEquals(SongGain(-6.0, fromAlbum = false), gainOf(song, "7"))
    }

    // Spec 004, REQ-10
    @Test
    fun `levels by the measured gain only what the file does not level`() {
        val measured = MeasuredGains(songs = mapOf("1" to -8.0), albums = mapOf("7" to -5.0))
        val song = Song("1", "Song", listOf("Nina"), albumId = "7")

        assertEquals(SongGain(-8.0, fromAlbum = false, measured = true), gainOf(song, null, measured))
        assertEquals(SongGain(-5.0, fromAlbum = true, measured = true), gainOf(song, "7", measured))
        assertEquals(SongGain(-6.0, fromAlbum = false), gainOf(song.copy(trackGainDb = -6.0), null, measured))
        assertEquals(SongGain(-2.0, fromAlbum = true), gainOf(song.copy(albumGainDb = -2.0), "7", measured))
    }

    // Spec 004, NFR-5
    @Test
    fun `gives no gain to a song that could not be measured`() {
        val song = Song("2", "Song", listOf("Nina"), albumId = "8")

        assertEquals(SongGain(null, fromAlbum = false), gainOf(song, "8", MeasuredGains(tried = setOf("2"))))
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
