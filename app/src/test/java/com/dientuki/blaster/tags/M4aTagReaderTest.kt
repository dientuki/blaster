/*
 * Defends against tags of an M4A read wrong with no error anywhere: an artist or a genre lost, a
 * number taken from the wrong bytes, a gain with the wrong reference, the audio read to find the
 * tags, and a damaged file taken as a complete song. Fixtures: compilation.m4a, second_disc.m4a and
 * fragmented.m4a, the songs of the Opus fixtures converted and tagged by Perceptor's code, never
 * filed by it (Article IX).
 */
package com.dientuki.blaster.tags

import java.io.ByteArrayInputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val UTF_8 = 1

class M4aTagReaderTest {
    // Spec 014, AC-1
    @Test
    fun `reads every tag of a compilation song`() {
        val tags = read(fixture("compilation.m4a"))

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

    // Spec 014, AC-2
    @Test
    fun `keeps every genre in order and matches both gains to R128`() {
        val tags = read(fixture("second_disc.m4a"))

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

    // Spec 014, AC-3
    @Test
    fun `reads the few tags of a fragmented file`() {
        val tags = read(fixture("fragmented.m4a"))

        assertEquals("Prelude", tags.title)
        assertEquals(listOf("Hagi"), tags.artists)
        assertNull(tags.album)
        assertNull(tags.cover)
    }

    // Spec 014, AC-4
    @Test
    fun `takes no byte of the audio to learn the codec, the tags and the length`() {
        listOf("compilation.m4a", "second_disc.m4a", "fragmented.m4a").forEach { name ->
            val bytes = fixture(name)
            val audio = audioOf(bytes)
            val read = mutableListOf<IntRange>()

            hasOtherAudio(Recording(bytes, read))
            readM4aTags(Recording(bytes, read))
            m4aDurationMs { Recording(bytes, read) }

            assertTrue(name, read.isNotEmpty())
            assertTrue(name, read.none { range -> audio.any { range.first <= it.last && it.first <= range.last } })
        }
    }

    // Spec 014, AC-10
    @Test
    fun `calls an empty, text, cut or soundless file unreadable`() {
        val compilation = fixture("compilation.m4a")
        val moovAt = String(compilation, Charsets.ISO_8859_1).indexOf("moov") - 4

        assertNull(unreadable(ByteArray(0)))
        assertNull(unreadable("this is only text, not an MP4 file".toByteArray()))
        assertNull(unreadable(compilation.copyOf(moovAt + 200)))
        assertNull(unreadable(compilation.copyOf().also { ints(Int.MAX_VALUE).copyInto(it, moovAt) }))
        assertNull(unreadable(box("ftyp", ByteArray(8)) + box("moov", box("mvhd", ByteArray(20)))))
    }

    // Spec 014, AC-10
    @Test
    fun `keeps every other tag of a file with a broken cover`() {
        val original = fixture("compilation.m4a")
        val damaged = original.copyOf()
        val dataAt = String(original, Charsets.ISO_8859_1).indexOf("covr") + 4
        ints(Int.MAX_VALUE).copyInto(damaged, dataAt)

        val tags = read(damaged)

        assertNull(tags.cover)
        assertEquals(read(original).copy(cover = null), tags)
    }

    // Spec 014, AC-10 REQ-8
    @Test
    fun `reads a file with no tags with every tag missing`() {
        val tags = read(mp4(sampleEntry("Opus")))

        assertNull(tags.title)
        assertNull(tags.album)
        assertNull(tags.track)
        assertNull(tags.cover)
        assertEquals(emptyList<String>(), tags.artists)
        assertEquals(emptyList<String>(), tags.genres)
    }

    // Spec 014, REQ-4 NFR-4
    @Test
    fun `keeps the values of a tag that holds one that is not text`() {
        val bytes = tagged(
            box("©ART", data(UTF_8, "A".toByteArray()), data(UTF_8, byteArrayOf(-1)), data(UTF_8, "B".toByteArray())),
            box("©nam", data(UTF_8, "Title".toByteArray())),
        )

        assertEquals(listOf("A", "B"), read(bytes).artists)
        assertEquals("Title", read(bytes).title)
    }

    // Spec 014, REQ-7
    @Test
    fun `names a genre stored as its number, counting from one`() {
        fun genres(number: Int) =
            read(tagged(box("gnre", data(0, byteArrayOf(0, number.toByte()))))).genres

        assertEquals(listOf("Rock"), genres(18))
        assertEquals(listOf("Blues"), genres(1))
        assertEquals(emptyList<String>(), genres(0))
        assertEquals(emptyList<String>(), genres(255))
    }

    private fun fixture(name: String): ByteArray = javaClass.getResourceAsStream("/$name")!!.use { it.readBytes() }

    private fun read(bytes: ByteArray): SongTags = readM4aTags(ByteArrayInputStream(bytes))!!

    private fun unreadable(bytes: ByteArray): SongTags? = readM4aTags(ByteArrayInputStream(bytes))

    private fun data(type: Int, payload: ByteArray): ByteArray = box("data", ints(type, 0), payload)

    private fun tagged(vararg items: ByteArray): ByteArray =
        mp4(sampleEntry("Opus"), box("udta", box("meta", ints(0), box("ilst", *items))))

    private fun audioOf(bytes: ByteArray): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        var at = 0
        while (at < bytes.size) {
            val size = java.nio.ByteBuffer.wrap(bytes, at, 4).int
            if (String(bytes, at + 4, 4, Charsets.ISO_8859_1) == "mdat") ranges += at + 8 until at + size
            at += size
        }
        return ranges
    }

    private class Recording(bytes: ByteArray, private val read: MutableList<IntRange>) :
        FilterInputStream(ByteArrayInputStream(bytes) as InputStream) {
        private var position = 0

        override fun read(): Int = super.read().also { if (it >= 0) record(1) }

        override fun read(b: ByteArray, off: Int, len: Int): Int =
            super.read(b, off, len).also { if (it > 0) record(it) }

        override fun skip(n: Long): Long = super.skip(n).also { position += it.toInt() }

        private fun record(count: Int) {
            read += position until position + count
            position += count
        }
    }
}
