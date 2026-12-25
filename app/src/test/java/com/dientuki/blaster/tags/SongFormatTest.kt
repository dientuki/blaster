// Defends against songs that vanish with no error anywhere: a file left out of the scan because of
// how its extension is written, or one read by the reader of another format.
package com.dientuki.blaster.tags

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SongFormatTest {
    @Test
    fun `knows a format whatever the case of the extension`() {
        assertEquals(SongFormat.MP3, songFormatOf("song.mp3"))
        assertEquals(SongFormat.MP3, songFormatOf("SONG.MP3"))
        assertEquals(SongFormat.OPUS, songFormatOf("primary:Music/song.Opus"))
        assertEquals(SongFormat.FLAC, songFormatOf("song.flac"))
        assertEquals(SongFormat.FLAC, songFormatOf("SONG.FLAC"))
        assertEquals(SongFormat.M4A, songFormatOf("song.m4a"))
        assertEquals(SongFormat.M4A, songFormatOf("SONG.M4A"))
        assertNull(songFormatOf("book.m4b"))
        assertNull(songFormatOf("notes.txt"))
        assertNull(songFormatOf("mp3"))
    }

    @Test
    fun `reads a path that names no format as Opus`() {
        assertEquals(SongFormat.OPUS, formatOfPath("msf:1234"))
    }
}
