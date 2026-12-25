package com.dientuki.blaster

import com.dientuki.blaster.tags.SongFormat
import com.dientuki.blaster.tags.TagField
import com.dientuki.blaster.tags.readFlacComments
import com.dientuki.blaster.tags.readM4aComments
import com.dientuki.blaster.tags.readMp3Comments
import com.dientuki.blaster.tags.readOpusComments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Fixture: compilation.opus, five seconds of a song as Perceptor filed it (Article IX); compilation.mp3,
// the same song tagged by Perceptor's code, and compilation.flac and compilation.m4a, converted and tagged
// the same way.
class InfoRowsTest {
    private val comments = javaClass.getResourceAsStream("/compilation.opus")!!.use { readOpusComments(it) }!!
    private val fields = comments.fields
    private val rows = infoRows(fields, listOf("Hagi", "Furukawa Nobuo"))
    private val all = rows.shown + rows.folded
    private val names = all.map { row -> row.map { it?.name } }

    // Spec 002, REQ-52
    @Test
    fun theHeaderTagsAreNotListedAndTheNumbersShareARow() {
        assertEquals(listOf("TRACKNUMBER", "TRACKTOTAL"), names[0])
        assertEquals(listOf("DISCNUMBER", "DISCTOTAL"), names[1])
        assertEquals(listOf("ALBUMARTIST"), names[2])
        val listed = names.flatten()
        listOf("TITLE", "ARTIST", "ARTISTS", "ALBUM", "DATE", "GENRE", "METADATA_BLOCK_PICTURE").forEach {
            assertFalse(it, it in listed)
        }
    }

    @Test
    fun aRepeatedTagKeepsEveryValue() {
        val artistIds = all.flatten().first { it?.name == "MUSICBRAINZ_ARTISTID" }!!
        assertEquals(2, artistIds.values.size)
    }

    @Test
    fun anAlbumArtistShownInTheHeaderIsNotListed() {
        val listed = infoRows(fields, listOf("Various Artists")).let { it.shown + it.folded }.flatten()
        assertFalse(listed.any { it?.name == "ALBUMARTIST" })
    }

    @Test
    fun aNumberWithoutItsTotalKeepsItsColumn() {
        val row = infoRows(listOf(TagField("tracktotal", listOf("7"))), emptyList()).shown.single()
        assertNull(row[0])
        assertEquals("tracktotal", row[1]!!.name)
    }

    @Test
    fun onlyTheNumbersAreShownUnfolded() {
        assertEquals(
            listOf(listOf("TRACKNUMBER", "TRACKTOTAL"), listOf("DISCNUMBER", "DISCTOTAL")),
            rows.shown.map { row -> row.map { it?.name } },
        )
        assertFalse(rows.folded.isEmpty())
    }

    @Test
    fun theBitrateLeavesTheCoverAndTheTagsOut() {
        val size = javaClass.getResource("/compilation.opus")!!.openConnection().contentLengthLong
        val whole = averageKbps(size, 5)!!
        val audio = averageKbps(size - comments.headerBytes, 5)!!
        assertTrue("$audio of $whole", audio in 60..200 && audio < whole)
        assertNull(averageKbps(size, null))
    }

    // Spec 002, REQ-54
    @Test
    fun anAlbumAddsItsFilesAndSaysNothingWhenOneCannotBeRead() {
        val size = javaClass.getResource("/compilation.opus")!!.openConnection().contentLengthLong
        val file = SongFile(size, comments.headerBytes, SongFormat.OPUS)
        val album = albumFiles(listOf(file, file), listOf(5, 5))!!
        assertEquals(size * 2, album.bytes)
        assertEquals(averageKbps(size - comments.headerBytes, 5), album.kbps)
        assertNull(albumFiles(listOf(file, null), listOf(5, 5)))
    }

    // Spec 002, REQ-54
    @Test
    fun anAlbumListsEachFormatOnce() {
        val opus = SongFile(1, 0, SongFormat.OPUS)
        val mp3 = SongFile(1, 0, SongFormat.MP3)
        val album = albumFiles(listOf(opus, mp3, opus), listOf(5, 5, 5))!!
        assertEquals(listOf(SongFormat.MP3, SongFormat.OPUS), album.formats)
    }

    // Spec 002, REQ-52
    @Test
    fun anMp3ListsItsNumbersUnderTheNamesOfOpus() {
        val mp3 = javaClass.getResourceAsStream("/compilation.mp3")!!.use { readMp3Comments(it) }!!
        val listed = infoRows(mp3.fields, listOf("Hagi/Furukawa Nobuo"))
        assertEquals(
            listOf(listOf("TRACKNUMBER", "TRACKTOTAL"), listOf("DISCNUMBER", "DISCTOTAL")),
            listed.shown.map { row -> row.map { it?.name } },
        )
        val folded = listed.folded.flatten().map { it?.name }
        assertTrue("$folded", "PERCEPTOR_SOURCE" in folded && "ARTISTS" !in folded)
    }

    // Spec 014, AC-6
    @Test
    fun anM4aListsItsTagsUnderTheNamesOfOpus() {
        val m4a = javaClass.getResourceAsStream("/compilation.m4a")!!.use { readM4aComments(it) }!!
        val listed = infoRows(m4a.fields, listOf("Hagi", "Furukawa Nobuo"))
        assertEquals(
            rows.shown.map { row -> row.map { it?.name } },
            listed.shown.map { row -> row.map { it?.name } },
        )
        val folded = listed.folded.flatten().map { it?.name }
        assertTrue("$folded", "PERCEPTOR_SOURCE" in folded && "MUSICBRAINZ_TRACKID" in folded)
        assertFalse("$folded", "ARTISTS" in folded || "covr" in folded)
        assertTrue(m4a.headerBytes > 0)
    }

    // Spec 013, AC-6
    @Test
    fun aFlacListsItsTagsUnderTheirOwnNames() {
        val flac = javaClass.getResourceAsStream("/compilation.flac")!!.use { readFlacComments(it) }!!
        val listed = infoRows(flac.fields, listOf("Hagi", "Furukawa Nobuo"))
        assertEquals(
            rows.shown.map { row -> row.map { it?.name } },
            listed.shown.map { row -> row.map { it?.name } },
        )
        val folded = listed.folded.flatten().map { it?.name }
        assertTrue("$folded", "PERCEPTOR_SOURCE" in folded && "ARTISTS" !in folded)
    }

    // Spec 013, AC-6
    @Test
    fun anAlbumWithFlacAndOpusListsFlacFirst() {
        val opus = SongFile(1, 0, SongFormat.OPUS)
        val flac = SongFile(1, 0, SongFormat.FLAC)
        val album = albumFiles(listOf(opus, flac), listOf(5, 5))!!
        assertEquals(listOf(SongFormat.FLAC, SongFormat.OPUS), album.formats)
    }
}
