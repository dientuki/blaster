/*
 * Defends against a FLAC read wrong with no error anywhere: an artist lost or doubled, a gain taken
 * with the wrong reference, a wrong length, audio read to find the tags, and a damaged file taken as
 * a complete song. Fixtures: compilation.flac and second_disc.flac, the songs of the Opus fixtures
 * converted and tagged by Perceptor's code, never filed by it (Article IX).
 */
package com.dientuki.blaster.tags

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val AUDIO_START = 179_369
private const val VORBIS_COMMENT = 4
private const val PICTURE = 6
private const val PADDING = 1

class FlacTagReaderTest {
    @get:Rule val folder = TemporaryFolder()

    // Spec 013, AC-1
    @Test
    fun `reads every tag of a compilation song`() {
        val tags = read(fixture("compilation.flac"))

        assertEquals("Prelude", tags.title)
        assertEquals(listOf("Hagi", "Furukawa Nobuo"), tags.artists)
        assertEquals(listOf("Various Artists"), tags.albumArtists)
        assertEquals("Hagi plays J.S.Bach", tags.album)
        assertEquals(1, tags.track)
        assertEquals(1, tags.disc)
        assertEquals(2006, tags.year)
        assertEquals(listOf("Classical"), tags.genres)
        assertEquals(true, tags.compilation)
        assertNull(tags.trackGainDb)
        assertNull(tags.albumGainDb)
        assertEquals("image/jpeg", tags.cover!!.mimeType)
        assertEquals(
            "53f9fba44211c2c5f745ee0681a805a6b85c0ee4938d895c1d3a3bfc5dd74a31",
            MessageDigest.getInstance("SHA-256").digest(tags.cover.bytes)
                .joinToString("") { "%02x".format(it) },
        )
    }

    // Spec 013, AC-2
    @Test
    fun `keeps every genre in order and matches both gains to R128`() {
        val tags = read(fixture("second_disc.flac"))

        assertEquals("2285 Entr’acte", tags.title)
        assertEquals(listOf("Dream Theater"), tags.artists)
        assertEquals(1, tags.track)
        assertEquals(2, tags.disc)
        assertEquals(2016, tags.year)
        assertEquals(listOf("Progressive metal", "Progressive rock", "Rock", "Rock opera"), tags.genres)
        assertEquals(false, tags.compilation)
        assertEquals(-11.52, tags.trackGainDb!!, 0.001)
        assertEquals(-12.10, tags.albumGainDb!!, 0.001)
    }

    // Spec 013, AC-3
    @Test
    fun `takes no byte of the audio to read the tags`() {
        val bytes = fixture("second_disc.flac")
        val stream = ByteArrayInputStream(bytes)

        val comments = readFlacComments(stream)!!

        assertEquals(bytes.size - AUDIO_START, stream.available())
        assertEquals(AUDIO_START.toLong(), comments.headerBytes)
        assertEquals(0xFF.toByte(), bytes[AUDIO_START])
    }

    // Spec 013, AC-3
    @Test
    fun `reads the length with or without the audio`() {
        val bytes = fixture("second_disc.flac")

        assertEquals(4_993.0, duration(bytes)!!.toDouble(), 100.0)
        assertEquals(duration(bytes), duration(bytes.copyOf(AUDIO_START)))
    }

    @Test
    fun `gives no length to a file that leaves it unstated or is not FLAC`() {
        val unstated = fixture("second_disc.flac")
        unstated[21] = (unstated[21].toInt() and 0xF0).toByte()
        unstated.fill(0, 22, 26)

        assertNull(duration(unstated))
        assertNull(duration("not a FLAC file, only text".repeat(10).toByteArray()))
        assertNull(duration(ByteArray(0)))
    }

    // Spec 013, AC-10
    @Test
    fun `ignores an ID3 tag in front`() {
        val original = fixture("compilation.flac")
        val tagged = "ID3".toByteArray() + byteArrayOf(4, 0, 0, 0, 0, 0, 20) + ByteArray(20) + original

        assertEquals(read(original).copy(cover = null), read(tagged).copy(cover = null))
        assertEquals(duration(original), duration(tagged))
        assertEquals(readFlacComments(original.stream())!!.headerBytes + 30, readFlacComments(tagged.stream())!!.headerBytes)
    }

    // Spec 013, AC-10
    @Test
    fun `reads a file with no Vorbis comments with every tag missing`() {
        val tags = read(flac())

        assertNull(tags.title)
        assertNull(tags.album)
        assertNull(tags.cover)
        assertEquals(emptyList<String>(), tags.artists)
        assertEquals(emptyList<String>(), tags.genres)
    }

    // Spec 013, AC-10
    @Test
    fun `calls an empty file and a file that is not FLAC unreadable`() {
        assertNull(unreadable(ByteArray(0)))
        assertNull(unreadable("this is only text, not a FLAC file".toByteArray()))
        assertNull(unreadable("ID3".toByteArray()))
        assertNull(unreadable("fLaC".toByteArray()))
        assertNull(unreadable("fLaC".toByteArray() + block(PADDING, ByteArray(34), last = true)))
    }

    // Spec 013, AC-10
    @Test
    fun `calls a file cut inside its tags or inside a dropped block unreadable`() {
        val bytes = fixture("compilation.flac")

        assertNull(unreadable(bytes.copyOf(500)))
        assertNull(unreadable(flac(PADDING to ByteArray(100)).copyOf(80)))
    }

    // Spec 013, AC-10
    @Test
    fun `calls a block longer than the file unreadable`() {
        val huge = flac(PADDING to ByteArray(8))
        byteArrayOf(-1, -1, -1).copyInto(huge, huge.size - 11)

        assertNull(unreadable(huge))
    }

    // Spec 013, AC-10
    @Test
    fun `keeps every other tag of a file with a broken cover`() {
        val original = fixture("compilation.flac")
        val damaged = original.copyOf()
        val mimeLength = String(original, Charsets.ISO_8859_1).indexOf("image/jpeg") - Int.SIZE_BYTES
        damaged.fill(-1, mimeLength, mimeLength + Int.SIZE_BYTES)

        val tags = read(damaged)

        assertNull(tags.cover)
        assertEquals(read(original).copy(cover = null), tags)
    }

    @Test
    fun `prefers the front cover and counts a link as no cover`() {
        val back = picture(type = 4, image = "back")
        val front = picture(type = 3, image = "front")
        val link = picture(type = 3, image = "https://example.com/a.jpg", mimeType = "-->")

        assertEquals("front", String(read(flac(PICTURE to back, PICTURE to front)).cover!!.bytes))
        assertEquals("back", String(read(flac(PICTURE to link, PICTURE to back)).cover!!.bytes))
        assertNull(read(flac(PICTURE to link)).cover)
    }

    @Test
    fun `reads the comments of a file built by hand`() {
        val tags = read(flac(VORBIS_COMMENT to comments("title=Lower", "ARTIST=A")))

        assertEquals("Lower", tags.title)
        assertEquals(listOf("A"), tags.artists)
    }

    @Test
    fun `lets a failed read through instead of calling the file unreadable`() {
        val removed = object : InputStream() {
            override fun read(): Int = throw IOException("card removed")

            override fun read(b: ByteArray, off: Int, len: Int): Int = read()
        }

        assertThrows(IOException::class.java) { readFlacTags(removed) }
    }

    private fun fixture(name: String): ByteArray = javaClass.getResourceAsStream("/$name")!!.use { it.readBytes() }

    private fun ByteArray.stream() = ByteArrayInputStream(this)

    private fun read(bytes: ByteArray): SongTags = readFlacTags(bytes.stream())!!

    private fun unreadable(bytes: ByteArray): SongTags? = readFlacTags(bytes.stream())

    private fun duration(bytes: ByteArray): Long? {
        val file = folder.newFile().apply { writeBytes(bytes) }
        return RandomAccessFile(file, "r").use { readFlacDurationMs(it.channel) }
    }

    private fun flac(vararg blocks: Pair<Int, ByteArray>): ByteArray {
        val file = ByteArrayOutputStream()
        file.write("fLaC".toByteArray())
        file.write(block(0, ByteArray(34), last = blocks.isEmpty()))
        blocks.forEachIndexed { index, (type, content) ->
            file.write(block(type, content, last = index == blocks.lastIndex))
        }
        return file.toByteArray()
    }

    private fun block(type: Int, content: ByteArray, last: Boolean): ByteArray {
        val flags = if (last) type or 0x80 else type
        return ByteBuffer.allocate(Int.SIZE_BYTES).putInt(flags shl 24 or content.size).array() + content
    }

    private fun comments(vararg fields: String): ByteArray {
        val content = ByteArrayOutputStream()
        content.write(littleEndian(0))
        content.write(littleEndian(fields.size))
        fields.forEach {
            content.write(littleEndian(it.toByteArray().size))
            content.write(it.toByteArray())
        }
        return content.toByteArray()
    }

    private fun littleEndian(value: Int): ByteArray =
        ByteBuffer.allocate(Int.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array()

    private fun picture(type: Int, image: String, mimeType: String = "image/png"): ByteArray {
        val block = ByteBuffer.allocate(32 + mimeType.length + image.length)
        block.putInt(type).putInt(mimeType.length).put(mimeType.toByteArray()).putInt(0)
        repeat(4) { block.putInt(0) }
        block.putInt(image.length).put(image.toByteArray())
        return block.array()
    }
}
