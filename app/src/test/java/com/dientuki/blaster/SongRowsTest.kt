// Defends against an artist or genre lost, joined or out of order, and an album split or merged, with
// no error anywhere.
package com.dientuki.blaster

import com.dientuki.blaster.tags.SongTags
import com.dientuki.blaster.tags.readOpusDurationMs
import com.dientuki.blaster.tags.readOpusTags
import java.io.File
import java.io.RandomAccessFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SongRowsTest {
    @Test
    fun `keeps both artists apart and in order`() {
        val row = row("compilation.opus")

        assertEquals(listOf("Hagi", "Furukawa Nobuo"), row.artists)
        assertEquals(AlbumKey("Hagi plays J.S.Bach", listOf("Various Artists")), row.album)
        assertEquals(true, row.compilation)
        assertEquals(4994L, row.durationMs)
    }

    @Test
    fun `keeps every genre apart and in order`() {
        val row = row("second_disc.opus")

        assertEquals(listOf("Progressive metal", "Progressive rock", "Rock", "Rock opera"), row.genres)
        assertEquals(2, row.disc)
        assertEquals(4994L, row.durationMs)
    }

    @Test
    fun `keeps both gains`() {
        val row = row("r128.opus")

        assertEquals(-10.5, row.trackGainDb!!, 0.0)
        assertEquals(2.0, row.albumGainDb!!, 0.0)
    }

    @Test
    fun `tells apart equal titles by different album artists`() {
        assertNotEquals(albumOf(albumArtists = listOf("Queen")), albumOf(albumArtists = listOf("ABBA")))
    }

    @Test
    fun `keeps a compilation with a different artist per song in one album`() {
        val various = listOf("Various Artists")

        assertEquals(
            albumOf(listOf("Hagi"), various, compilation = true),
            albumOf(listOf("Furukawa Nobuo"), various, compilation = true),
        )
        assertEquals(
            albumOf(listOf("Hagi"), compilation = true),
            albumOf(listOf("Furukawa Nobuo"), compilation = true),
        )
    }

    @Test
    fun `puts the first artist in place of missing album artists`() {
        assertEquals(AlbumKey("Greatest Hits", listOf("Queen")), albumOf(listOf("Queen", "Bowie")))
    }

    @Test
    fun `gives no album to a song without an album title`() {
        assertNull(songRow(tags(album = null), null).album)
    }

    private fun row(name: String): SongRow {
        val file = File(javaClass.getResource("/$name")!!.toURI())
        val tags = file.inputStream().use { readOpusTags(it)!! }
        return songRow(tags, RandomAccessFile(file, "r").use { readOpusDurationMs(it.channel) })
    }

    private fun albumOf(
        artists: List<String> = emptyList(),
        albumArtists: List<String> = emptyList(),
        compilation: Boolean = false,
    ) = songRow(tags("Greatest Hits", artists, albumArtists, compilation), null).album

    private fun tags(
        album: String?,
        artists: List<String> = emptyList(),
        albumArtists: List<String> = emptyList(),
        compilation: Boolean = false,
    ) = SongTags(null, artists, albumArtists, album, null, null, null, emptyList(), compilation, null, null, null)
}
