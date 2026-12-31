/*
 * Defends against MP3 tags that are read wrong with no error anywhere: a joined artist cut in two, a
 * separate one lost, garbled text, a gain with the wrong reference, a genre left as a number, and a
 * file that is not MP3 taken as a song with no tags.
 */
package com.dientuki.blaster.tags

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

private const val FRAME_LENGTH = 417

class Mp3TagReaderTest {
    @Test
    fun `reads every tag of a compilation song and leaves its joined artists whole`() {
        val tags = read(fixture("compilation.mp3"))

        assertEquals("Prelude", tags.title)
        assertEquals(listOf("Hagi/Furukawa Nobuo"), tags.artists)
        assertEquals(listOf("Various Artists"), tags.albumArtists)
        assertEquals("Hagi plays J.S.Bach", tags.album)
        assertEquals(1, tags.track)
        assertEquals(1, tags.disc)
        assertEquals(2006, tags.year)
        assertEquals(listOf("Classical"), tags.genres)
        assertEquals(true, tags.compilation)
        assertNull(tags.trackGainDb)
        assertNull(tags.albumGainDb)
    }

    @Test
    fun `reads the cover byte for byte`() {
        val cover = read(fixture("compilation.mp3")).cover!!

        assertEquals("image/jpeg", cover.mimeType)
        assertEquals(
            "53f9fba44211c2c5f745ee0681a805a6b85c0ee4938d895c1d3a3bfc5dd74a31",
            MessageDigest.getInstance("SHA-256").digest(cover.bytes).joinToString("") { "%02x".format(it) },
        )
    }

    @Test
    fun `reads a ReplayGain track gain 5 dB lower`() {
        val tags = read(fixture("second_disc.mp3"))

        assertEquals("2285 Entr’acte", tags.title)
        assertEquals(listOf("Dream Theater"), tags.artists)
        assertEquals(1, tags.track)
        assertEquals(2, tags.disc)
        assertEquals(2016, tags.year)
        assertEquals(listOf("Progressive metal"), tags.genres)
        assertEquals(false, tags.compilation)
        assertEquals(-11.52, tags.trackGainDb!!, 0.001)
        assertNull(tags.albumGainDb)
    }

    @Test
    fun `keeps every value of an ID3v2_4 file apart and in order`() {
        val tags = read(fixture("id3v24.mp3"))

        assertEquals(listOf("Hagi", "Furukawa Nobuo"), tags.artists)
        assertEquals(listOf("Classical", "Baroque"), tags.genres)
        assertEquals(2006, tags.year)
        assertEquals(-9.0, tags.albumGainDb!!, 0.001)
        assertNull(tags.trackGainDb)
        assertNull(tags.cover)
    }

    @Test
    fun `lists the tags under the names Opus uses`() {
        val fields = readMp3Comments(ByteArrayInputStream(fixture("compilation.mp3")))!!
            .fields.associate { it.name to it.values }

        assertEquals(listOf("1"), fields["TRACKNUMBER"])
        assertEquals(listOf("7"), fields["TRACKTOTAL"])
        assertEquals(listOf("1"), fields["DISCTOTAL"])
        assertEquals(listOf("youtube"), fields["PERCEPTOR_PROVIDER"])
        assertEquals(listOf("a4ffa0fb-8343-4958-83d0-6189052bff57"), fields["MUSICBRAINZ_ALBUMID"])
        assertEquals(listOf("7f38ae59-2c25-499c-8c71-30066138c02d"), fields["MUSICBRAINZ_TRACKID"])
    }

    @Test
    fun `gives every renamed frame the name Opus uses`() {
        val fields = readMp3Comments(ByteArrayInputStream(fixture("frame_names.mp3")))!!
            .fields.associate { it.name to it.values }

        mapOf(
            "GROUPING" to "Cello suites",
            "SUBTITLE" to "BWV 1007",
            "CONDUCTOR" to "Ashkenazy",
            "REMIXER" to "Yoshimura",
            "COMPOSER" to "Bach",
            "LYRICIST" to "Picander",
            "LABEL" to "Aniplex",
            "ISRC" to "JPSR00600001",
            "BPM" to "72",
            "COPYRIGHT" to "2006 Aniplex",
            "ENCODEDBY" to "Haji",
            "LANGUAGE" to "zxx",
            "MEDIA" to "CD",
            "TITLESORT" to "Prelude 1",
            "ARTISTSORT" to "Hagi, Saya",
            "ALBUMSORT" to "Bach, Hagi plays",
            "ALBUMARTISTSORT" to "Various",
        ).forEach { (name, value) -> assertEquals(name, listOf(value), fields[name]) }
    }

    @Test
    fun `reads text in every encoding`() {
        val accents = "Canción"
        val encodings = listOf(
            0 to accents.toByteArray(Charsets.ISO_8859_1),
            1 to byteArrayOf(-1, -2) + accents.toByteArray(Charsets.UTF_16LE),
            1 to byteArrayOf(-2, -1) + accents.toByteArray(Charsets.UTF_16BE),
            2 to accents.toByteArray(Charsets.UTF_16BE),
            3 to accents.toByteArray(),
        )

        encodings.forEach { (encoding, bytes) ->
            val tags = read(mp3(frame("TIT2", byteArrayOf(encoding.toByte()) + bytes)))

            assertEquals("encoding $encoding", accents, tags.title)
        }
    }

    @Test
    fun `reads several values whether or not each repeats the byte order mark`() {
        val mark = byteArrayOf(-1, -2)
        val gap = byteArrayOf(0, 0)
        val first = mark + "A".toByteArray(Charsets.UTF_16LE)
        val second = "B".toByteArray(Charsets.UTF_16LE)

        listOf(first + gap + mark + second + gap, first + gap + second).forEach {
            assertEquals(listOf("A", "B"), read(mp3(frame("TPE1", byteArrayOf(1) + it))).artists)
        }
    }

    @Test
    fun `reads frames longer than 127 bytes, also with the plain sizes of old iTunes`() {
        val long = "a".repeat(300)

        listOf(true, false).forEach { syncsafe ->
            val frames = frame("TIT2", text(long), version = 4, syncsafe = syncsafe) +
                frame("TALB", text("After"), version = 4)

            val tags = read(mp3(frames, version = 4))

            assertEquals(long, tags.title)
            assertEquals("After", tags.album)
        }
    }

    @Test
    fun `undoes unsynchronisation`() {
        val written = byteArrayOf(0, -1, 0, -32, 'x'.code.toByte())
        val v3 = frame("TIT2", written).also { it[7] = 4 }
        val v4 = frame("TIT2", written, version = 4, frameFlags = 2)

        assertEquals("\u00ff\u00e0x", read(mp3(v3, flags = 0x80)).title)
        assertEquals("\u00ff\u00e0x", read(mp3(v4, version = 4)).title)
    }

    @Test
    fun `skips an extended header`() {
        val v3 = byteArrayOf(0, 0, 0, 6, 0, 0, 0, 0, 0, 0) + frame("TIT2", text("Three"))
        val v4 = byteArrayOf(0, 0, 0, 6, 1, 0) + frame("TIT2", text("Four"), version = 4)

        assertEquals("Three", read(mp3(v3, flags = 0x40)).title)
        assertEquals("Four", read(mp3(v4, version = 4, flags = 0x40)).title)
    }

    @Test
    fun `lets a standard frame win over a user text of the same name`() {
        val frames = frame("TXXX", text("DATE\u00001999")) + frame("TYER", text("2001"))

        val fields = readMp3Comments(ByteArrayInputStream(mp3(frames)))!!.fields

        assertEquals(listOf("2001"), fields.single().values)
    }

    @Test
    fun `lists comments, links and a frame with no name of its own`() {
        val frames = frame("COMM", byteArrayOf(0) + "eng".toByteArray() + "\u0000Nice".toByteArray()) +
            frame("WOAR", "https://example.com".toByteArray()) +
            frame("WXXX", text("HOME\u0000https://example.org")) +
            frame("TSSE", text("LAME"))

        val fields = readMp3Comments(ByteArrayInputStream(mp3(frames)))!!.fields.associate { it.name to it.values }

        assertEquals(listOf("Nice"), fields["COMMENT"])
        assertEquals(listOf("https://example.com"), fields["WOAR"])
        assertEquals(listOf("https://example.org"), fields["HOME"])
        assertEquals(listOf("LAME"), fields["TSSE"])
    }

    @Test
    fun `gives numbered genres their names`() {
        mapOf(
            "(17)" to listOf("Rock"),
            "17" to listOf("Rock"),
            "(17)Rock" to listOf("Rock"),
            "(17)(20)" to listOf("Rock", "Alternative"),
            "(999)" to listOf("(999)"),
            "999" to listOf("999"),
        ).forEach { (written, expected) ->
            assertEquals(written, expected, read(mp3(frame("TCON", text(written)))).genres)
        }
        assertEquals(192, id3GenreCount)
    }

    @Test
    fun `counts a gain that is not a number of decibels as missing`() {
        val frames = frame("TXXX", text("REPLAYGAIN_TRACK_GAIN\u0000loud")) +
            frame("TXXX", text("REPLAYGAIN_ALBUM_GAIN\u0000-6,5 dB"))

        val tags = read(mp3(frames))

        assertNull(tags.trackGainDb)
        assertNull(tags.albumGainDb)
    }

    @Test
    fun `reads a file with no tag, an ID3v1 one or an ID3v2_2 one with every tag missing`() {
        val id3v1 = "TAG".toByteArray() + "Old title".toByteArray().copyOf(125)
        val id3v22 = mp3("TT2".toByteArray() + byteArrayOf(0, 0, 2, 0, 'x'.code.toByte()), version = 2)

        listOf(audio(), audio() + id3v1, id3v22).forEach {
            val tags = read(it)

            assertNull(tags.title)
            assertEquals(emptyList<String>(), tags.artists)
        }
    }

    @Test
    fun `keeps every other tag of a file with a broken cover`() {
        val original = fixture("compilation.mp3")
        val damaged = original.copyOf()
        damaged[String(original, Charsets.ISO_8859_1).indexOf("APIC") + 10] = 9

        val tags = read(damaged)

        assertNull(tags.cover)
        assertEquals(read(original).copy(cover = null), tags)
    }

    @Test
    fun `calls an empty file, a text file and a tag with no audio unreadable`() {
        assertNull(unreadable(ByteArray(0)))
        assertNull(unreadable("this is only a text file, renamed".repeat(50).toByteArray()))
        assertNull(unreadable(mp3(frame("TIT2", text("x")), audio = ByteArray(0))))
    }

    @Test
    fun `calls a file cut inside its tag unreadable`() {
        assertNull(unreadable(fixture("compilation.mp3").copyOf(30_000)))
    }

    @Test
    fun `calls a length larger than the file unreadable`() {
        val hugeTag = mp3(frame("TIT2", text("x"))).also { file -> file.fill(0x7F, 6, 10) }
        val hugeFrame = mp3(frame("TIT2", text("x")).also { it.fill(0x7F, 4, 8) })

        assertNull(unreadable(hugeTag))
        assertNull(unreadable(hugeFrame))
    }

    @Test
    fun `lets a failed read through instead of calling the file unreadable`() {
        val removed = object : InputStream() {
            override fun read(): Int = throw IOException("card removed")

            override fun read(b: ByteArray, off: Int, len: Int): Int = read()
        }

        assertThrows(IOException::class.java) { readMp3Tags(removed) }
    }

    private fun fixture(name: String): ByteArray = javaClass.getResourceAsStream("/$name")!!.use { it.readBytes() }

    private fun read(bytes: ByteArray): SongTags = readMp3Tags(ByteArrayInputStream(bytes))!!

    private fun unreadable(bytes: ByteArray): SongTags? = readMp3Tags(ByteArrayInputStream(bytes))

    private fun text(value: String): ByteArray = byteArrayOf(3) + value.toByteArray()

    private fun frame(
        id: String,
        content: ByteArray,
        version: Int = 3,
        syncsafe: Boolean = version == 4,
        frameFlags: Int = 0,
    ): ByteArray {
        val size = if (syncsafe) syncsafe(content.size) else ByteBuffer.allocate(4).putInt(content.size).array()
        return id.toByteArray() + size + byteArrayOf(0, frameFlags.toByte()) + content
    }

    private fun mp3(frames: ByteArray, version: Int = 3, flags: Int = 0, audio: ByteArray = audio()): ByteArray {
        val file = ByteArrayOutputStream()
        file.write("ID3".toByteArray())
        file.write(byteArrayOf(version.toByte(), 0, flags.toByte()))
        file.write(syncsafe(frames.size))
        file.write(frames)
        file.write(audio)
        return file.toByteArray()
    }

    private fun syncsafe(value: Int): ByteArray =
        ByteArray(4) { (value shr (7 * (3 - it)) and 0x7F).toByte() }

    private fun audio(): ByteArray {
        val frame = ByteArray(FRAME_LENGTH)
        byteArrayOf(-1, -5, -112, 0).copyInto(frame)
        return frame + frame
    }
}
