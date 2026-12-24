/*
 * Defends against tags that are read wrong with no error anywhere: a second artist lost, a name
 * split or joined, a cover cut short, a gain with the wrong sign, and a broken file taken as a song
 * with no tags.
 */
package com.dientuki.blaster.tags

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.Base64
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class OpusTagReaderTest {
    @Test
    fun `reads every tag of a compilation song`() {
        val tags = read(fixture("compilation.opus"))

        assertEquals("Prelude", tags.title)
        assertEquals(listOf("Hagi", "Furukawa Nobuo"), tags.artists)
        assertEquals(listOf("Various Artists"), tags.albumArtists)
        assertEquals("Hagi plays J.S.Bach", tags.album)
        assertEquals(1, tags.track)
        assertEquals(1, tags.disc)
        assertEquals(2006, tags.year)
        assertEquals(listOf("Classical"), tags.genres)
        assertEquals(true, tags.compilation)
    }

    @Test
    fun `keeps every genre in order and falls back to ARTIST`() {
        val tags = read(fixture("second_disc.opus"))

        assertEquals("2285 Entr’acte", tags.title)
        assertEquals(listOf("Dream Theater"), tags.artists)
        assertEquals(1, tags.track)
        assertEquals(2, tags.disc)
        assertEquals(2016, tags.year)
        assertEquals(
            listOf("Progressive metal", "Progressive rock", "Rock", "Rock opera"),
            tags.genres,
        )
        assertEquals(false, tags.compilation)
    }

    @Test
    fun `reports no gain for a file without them`() {
        val tags = read(fixture("second_disc.opus"))

        assertNull(tags.trackGainDb)
        assertNull(tags.albumGainDb)
    }

    @Test
    fun `reads both R128 gains in decibels`() {
        val tags = read(fixture("r128.opus"))

        assertEquals(-10.5, tags.trackGainDb!!, 0.0)
        assertEquals(2.0, tags.albumGainDb!!, 0.0)
    }

    @Test
    fun `counts a gain out of range or not whole as missing`() {
        val tags = read(file("R128_TRACK_GAIN=32768", "R128_ALBUM_GAIN=-1.5"))

        assertNull(tags.trackGainDb)
        assertNull(tags.albumGainDb)
    }

    @Test
    fun `reads the cover byte for byte`() {
        val cover = read(fixture("compilation.opus")).cover!!

        assertEquals("image/jpeg", cover.mimeType)
        assertEquals(62_187, cover.bytes.size)
        assertEquals(
            "53f9fba44211c2c5f745ee0681a805a6b85c0ee4938d895c1d3a3bfc5dd74a31",
            MessageDigest.getInstance("SHA-256").digest(cover.bytes)
                .joinToString("") { "%02x".format(it) },
        )
    }

    @Test
    fun `reports no cover and no genre for a file without them`() {
        val tags = read(fixture("r128.opus"))

        assertEquals("Prelude", tags.title)
        assertNull(tags.cover)
        assertEquals(emptyList<String>(), tags.genres)
    }

    @Test
    fun `keeps every other tag of a file with a broken cover`() {
        val original = fixture("compilation.opus")
        val name = "METADATA_BLOCK_PICTURE="
        val damaged = original.copyOf()
        val start = String(original, Charsets.ISO_8859_1).indexOf(name) + name.length
        damaged.fill('!'.code.toByte(), start, start + 8)

        val tags = read(damaged)

        assertNull(tags.cover)
        assertEquals(read(original).copy(cover = null), tags)
    }

    @Test
    fun `prefers the front cover among several pictures`() {
        val tags = read(file(picture(type = 4, image = "back"), picture(type = 3, image = "front")))

        assertEquals("front", String(tags.cover!!.bytes))
    }

    @Test
    fun `takes the first picture when none is the front cover`() {
        val tags = read(file(picture(type = 4, image = "back"), picture(type = 0, image = "other")))

        assertEquals("back", String(tags.cover!!.bytes))
    }

    @Test
    fun `counts a link, a cut picture and an empty one as no cover`() {
        val link = picture(type = 3, image = "https://example.com/a.jpg", mimeType = "-->")
        val cut = picture(type = 3, image = "front").dropLast(4)

        assertNull(read(file(link, cut, picture(type = 3, image = ""))).cover)
    }

    @Test
    fun `takes no bytes past the page where the tags end`() {
        var consumed = 0
        val counting = object : FilterInputStream(ByteArrayInputStream(fixture("compilation.opus"))) {
            override fun read(b: ByteArray, off: Int, len: Int): Int =
                super.read(b, off, len).also { if (it > 0) consumed += it }
        }

        readOpusTags(counting)

        assertEquals(91_470, consumed)
    }

    @Test
    fun `reads track and disc with a total, and the year of a full date`() {
        val tags = read(file("TRACKNUMBER=3/13", "DISCNUMBER=2/2", "DATE=2005-03-01"))

        assertEquals(3, tags.track)
        assertEquals(2, tags.disc)
        assertEquals(2005, tags.year)
    }

    @Test
    fun `counts a value that is not a number as missing`() {
        val tags = read(file("TRACKNUMBER=A1", "DISCNUMBER=-1", "DATE=85"))

        assertNull(tags.track)
        assertNull(tags.disc)
        assertNull(tags.year)
    }

    @Test
    fun `matches names whatever their case and the phone language`() {
        val before = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("tr"))
        try {
            val tags = read(file("title=Lower", "Artist=A; B / C"))

            assertEquals("Lower", tags.title)
            assertEquals(listOf("A; B / C"), tags.artists)
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test
    fun `reports empty, invalid and absent tags as missing and keeps the rest`() {
        val invalid = "ALBUM=".toByteArray() + byteArrayOf(0xC3.toByte(), 0x28)
        val tags = read(
            ogg(idHeader(), comments("TITLE=".toByteArray(), invalid, "GENRE=Rock".toByteArray())),
        )

        assertNull(tags.title)
        assertNull(tags.album)
        assertEquals(emptyList<String>(), tags.artists)
        assertEquals(listOf("Rock"), tags.genres)
        assertEquals(false, tags.compilation)
    }

    @Test
    fun `ends a packet whose last segment is full`() {
        val prefix = comments("TITLE=".toByteArray()).size
        val commentHeader = comments("TITLE=${"a".repeat(510 - prefix)}".toByteArray())

        val tags = read(ogg(idHeader(size = 255), commentHeader))

        assertEquals("a".repeat(510 - prefix), tags.title)
    }

    @Test
    fun `calls an empty file and a file that is not Opus unreadable`() {
        assertNull(unreadable(ByteArray(0)))
        assertNull(unreadable("ID3 this is not an Ogg stream at all".toByteArray()))
        assertNull(unreadable(ogg("\u0001vorbis".toByteArray().copyOf(30), comments())))
        assertNull(unreadable(ogg(idHeader(), "OpusHead".toByteArray().copyOf(30))))
    }

    @Test
    fun `calls a file cut inside its tags unreadable`() {
        assertNull(unreadable(fixture("compilation.opus").copyOf(50_000)))
    }

    @Test
    fun `calls a length larger than the file unreadable`() {
        val huge = comments("TITLE=x".toByteArray())
        littleEndian(-1).copyInto(huge, huge.size - "TITLE=x".length - Int.SIZE_BYTES)
        val tooMany = comments()
        littleEndian(-1).copyInto(tooMany, tooMany.size - Int.SIZE_BYTES)

        assertNull(unreadable(ogg(idHeader(), huge)))
        assertNull(unreadable(ogg(idHeader(), tooMany)))
    }

    @Test
    fun `lets a failed read through instead of calling the file unreadable`() {
        val removed = object : InputStream() {
            override fun read(): Int = throw IOException("card removed")

            override fun read(b: ByteArray, off: Int, len: Int): Int = read()
        }

        assertThrows(IOException::class.java) { readOpusTags(removed) }
    }

    private fun fixture(name: String): ByteArray =
        javaClass.getResourceAsStream("/$name")!!.use { it.readBytes() }

    private fun read(bytes: ByteArray): SongTags = readOpusTags(ByteArrayInputStream(bytes))!!

    private fun unreadable(bytes: ByteArray): SongTags? = readOpusTags(ByteArrayInputStream(bytes))

    private fun file(vararg fields: String): ByteArray =
        ogg(idHeader(), comments(*fields.map { it.toByteArray() }.toTypedArray()))

    private fun picture(type: Int, image: String, mimeType: String = "image/png"): String {
        val block = ByteBuffer.allocate(32 + mimeType.length + image.length)
        block.putInt(type).putInt(mimeType.length).put(mimeType.toByteArray()).putInt(0)
        repeat(4) { block.putInt(0) }
        block.putInt(image.length).put(image.toByteArray())
        return "METADATA_BLOCK_PICTURE=" + Base64.getEncoder().encodeToString(block.array())
    }

    private fun idHeader(size: Int = 19): ByteArray = "OpusHead".toByteArray().copyOf(size)

    private fun comments(vararg fields: ByteArray): ByteArray {
        val packet = ByteArrayOutputStream()
        packet.write("OpusTags".toByteArray())
        packet.write(littleEndian(0))
        packet.write(littleEndian(fields.size))
        fields.forEach {
            packet.write(littleEndian(it.size))
            packet.write(it)
        }
        return packet.toByteArray()
    }

    private fun littleEndian(value: Int): ByteArray =
        ByteBuffer.allocate(Int.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array()

    private fun ogg(vararg packets: ByteArray): ByteArray {
        val file = ByteArrayOutputStream()
        packets.forEach { packet ->
            val lacing = List(packet.size / 255) { 255 } + packet.size % 255
            var offset = 0
            lacing.chunked(255).forEach { segments ->
                val header = "OggS".toByteArray().copyOf(27)
                header[26] = segments.size.toByte()
                file.write(header)
                segments.forEach { file.write(it) }
                file.write(packet, offset, segments.sum())
                offset += segments.sum()
            }
        }
        return file.toByteArray()
    }
}
