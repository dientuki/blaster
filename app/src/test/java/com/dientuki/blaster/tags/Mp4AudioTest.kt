/*
 * Defends against an M4A judged wrong with no error anywhere: a wrong length, a song that plays left
 * out of the library, one that cannot play listed in it, and a broken file taken as a sound one.
 * Fixtures: compilation.m4a, fragmented.m4a and lossless.m4a, the song of compilation.opus converted
 * and tagged by Perceptor's code, never filed by it (Article IX).
 */
package com.dientuki.blaster.tags

import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val AAC = 0x40
private const val MP3 = 0x6B
private const val VORBIS = 0xDD

class Mp4AudioTest {
    @get:Rule val folder = TemporaryFolder()

    // Spec 014, REQ-1 REQ-2
    @Test
    fun `skips ALAC and keeps the AAC fixtures`() {
        assertFalse(skips(fixture("compilation.m4a")))
        assertFalse(skips(fixture("fragmented.m4a")))
        assertTrue(skips(fixture("lossless.m4a")))
    }

    // Spec 014, REQ-1 REQ-2
    @Test
    fun `accepts AAC, MP3, Opus and FLAC and no other audio`() {
        listOf(mp4a(AAC), mp4a(MP3), sampleEntry(".mp3"), sampleEntry("Opus"), sampleEntry("fLaC"))
            .forEach { assertFalse(skips(mp4(it))) }
        listOf(mp4a(VORBIS), sampleEntry("alac"), sampleEntry("ac-3"), sampleEntry("enca"), sampleEntry("drms"))
            .forEach { assertTrue(skips(mp4(it))) }
    }

    @Test
    fun `walks to a description after the audio and through 64 bit sizes`() {
        val audio = largeBox("mdat", ByteArray(5_000))
        val bytes = box("ftyp", ByteArray(8)) + audio + moov(sampleEntry("alac"))

        assertTrue(skips(bytes))
        assertEquals(2_000L, duration(bytes))
    }

    // Spec 014, AC-3
    @Test
    fun `measures a whole file and a fragmented one`() {
        assertEquals(4_993.0, duration(fixture("compilation.m4a"))!!.toDouble(), 100.0)
        assertEquals(5_015.0, duration(fixture("fragmented.m4a"))!!.toDouble(), 100.0)
    }

    // Spec 014, REQ-9
    @Test
    fun `takes the length a fragmented file states`() {
        val bytes = mp4(sampleEntry("Opus"), box("mvex", box("mehd", ints(0, 3_500))))

        assertEquals(3_500L, duration(bytes))
    }

    // Spec 014, REQ-9
    @Test
    fun `adds up fragments that leave the sample length to a default`() {
        val trex = box("trex", ints(0, 1, 1, 100, 0, 0))
        val inherited = fragment(box("tfhd", ints(0, 1)), box("trun", ints(0, 5)))
        val overridden = fragment(box("tfhd", ints(0x8, 1, 200)), box("trun", ints(0, 5)))
        val bytes = mp4(sampleEntry("Opus"), box("mvex", trex)) + inherited + overridden

        assertEquals(1_500L, duration(bytes))
    }

    @Test
    fun `does not take an empty, text, cut or oversized file as sound`() {
        val compilation = fixture("compilation.m4a")
        val moovAt = String(compilation, Charsets.ISO_8859_1).indexOf("moov") - 4
        val huge = compilation.copyOf().also { ints(Int.MAX_VALUE).copyInto(it, moovAt) }
        val damaged = listOf(
            ByteArray(0),
            "this is only text, not an MP4 file".toByteArray(),
            compilation.copyOf(moovAt + 200),
            huge,
        )

        damaged.forEach {
            assertNull(it.inputStream().readMoov())
            assertFalse(skips(it))
            assertNull(duration(it))
        }
        assertNotNull(compilation.inputStream().readMoov())
    }

    @Test
    fun `lets a failed read through instead of calling the file broken`() {
        val removed = object : InputStream() {
            override fun read(): Int = throw IOException("card removed")

            override fun read(b: ByteArray, off: Int, len: Int): Int = read()
        }

        assertThrows(IOException::class.java) { hasOtherAudio(removed) }
        assertThrows(IOException::class.java) { m4aDurationMs { removed } }
    }

    private fun fixture(name: String): ByteArray = javaClass.getResourceAsStream("/$name")!!.use { it.readBytes() }

    private fun skips(bytes: ByteArray): Boolean = channelOf(bytes).use { skipsM4a(it.channel) }

    private fun duration(bytes: ByteArray): Long? = channelOf(bytes).use { readM4aDurationMs(it.channel) }

    private fun channelOf(bytes: ByteArray) =
        RandomAccessFile(folder.newFile().apply { writeBytes(bytes) }, "r")
}

internal fun box(type: String, vararg content: ByteArray): ByteArray {
    val body = content.fold(ByteArray(0), ByteArray::plus)
    return ints(body.size + 8) + type.toByteArray(Charsets.ISO_8859_1) + body
}

internal fun largeBox(type: String, content: ByteArray): ByteArray =
    ints(1) + type.toByteArray(Charsets.ISO_8859_1) +
        ByteBuffer.allocate(Long.SIZE_BYTES).putLong(content.size + 16L).array() + content

internal fun ints(vararg values: Int): ByteArray =
    ByteBuffer.allocate(values.size * Int.SIZE_BYTES).apply { values.forEach { putInt(it) } }.array()

internal fun sampleEntry(type: String, children: ByteArray = ByteArray(0)): ByteArray =
    box(type, ByteArray(28), children)

internal fun mp4a(objectType: Int): ByteArray {
    val descriptor = byteArrayOf(3, 8, 0, 1, 0, 4, 3, objectType.toByte(), 0, 0)
    return sampleEntry("mp4a", box("esds", ints(0), descriptor))
}

internal fun moov(entry: ByteArray, vararg extra: ByteArray): ByteArray {
    val movie = box("mvhd", ints(0, 0, 0, 1_000, 2_000))
    val header = box("tkhd", ints(0, 0, 0, 1, 0))
    val handler = box("hdlr", ints(0, 0), "soun".toByteArray(), ByteArray(12))
    val table = box("stbl", box("stsd", ints(0, 1), entry))
    val media = box("mdia", box("mdhd", ints(0, 0, 0, 1_000, 2_000)), handler, box("minf", table))
    return box("moov", movie, box("trak", header, media), *extra)
}

internal fun mp4(entry: ByteArray, vararg extra: ByteArray): ByteArray =
    box("ftyp", ByteArray(8)) + moov(entry, *extra)

private fun fragment(header: ByteArray, run: ByteArray): ByteArray =
    box("moof", box("traf", header, run)) + box("mdat", ByteArray(16))
