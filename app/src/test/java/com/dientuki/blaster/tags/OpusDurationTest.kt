// Defends against a wrong length shown with no error anywhere: the pre-skip counted as music, a page
// with no position taken as the end, or a file that is not Opus given a length. Also music cut from the
// end of a song, or filler left there, because the end it declares was counted wrong or wrongly believed.
package com.dientuki.blaster.tags

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OpusDurationTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `measures the two songs of five seconds`() {
        assertEquals(4994L, duration(fixture("compilation.opus")))
        assertEquals(4994L, duration(fixture("second_disc.opus")))
    }

    @Test
    fun `gives a copy cut short the length it still has`() {
        val whole = fixture("compilation.opus")

        val cut = duration(whole.copyOf(whole.size - 20_000))!!

        assertTrue("was $cut", cut in 1..3999)
    }

    @Test
    fun `gives no length to bytes that are not Opus`() {
        assertNull(duration("not an Opus file".toByteArray()))
        assertNull(duration(ByteArray(0)))
    }

    @Test
    fun `gives no length to a file that ends before its audio`() {
        assertNull(duration(fixture("compilation.opus").copyOf(4_000)))
    }

    // Spec 020, AC-1
    @Test
    fun `finds the filler that ffmpeg counts at the end of a real file`() {
        assertEquals(669, readOpusFiller(fixture("real_end.opus")))
    }

    // Spec 020, AC-1
    @Test
    fun `finds no filler in files that declare none`() {
        listOf("compilation.opus", "second_disc.opus", "r128.opus").forEach { name ->
            assertEquals(name, 0, readOpusFiller(fixture(name)))
        }
    }

    // Spec 020, AC-2
    @Test
    fun `removes nothing from a file cut short`() {
        val whole = fixture("real_end.opus")

        assertNull(readOpusFiller(whole.copyOf(whole.size - 100)))
    }

    // Spec 020, AC-2
    @Test
    fun `removes nothing when the end is not declared`() {
        val bytes = fixture("real_end.opus")
        bytes[lastPageAt(bytes) + 5] = 0

        assertNull(readOpusFiller(bytes))
    }

    // Spec 020, AC-2
    @Test
    fun `removes nothing when the end would take the whole last page`() {
        val bytes = fixture("real_end.opus")
        val last = lastPageAt(bytes)
        val before = (last - 1 downTo 0).first { isPageAt(bytes, it) }
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putLong(last + 6, buffer.getLong(before + 6))

        assertNull(readOpusFiller(bytes))
    }

    @Test
    fun `counts a packet split between the last two pages from its first byte`() {
        val twentyMs = 0xF8.toByte()
        val start = ByteArray(255) { if (it == 0) twentyMs else 0 }
        val before = page(0, 960, listOf(3, 255), byteArrayOf(twentyMs, 0, 0) + start)
        val last = page(5, 960 + 2 * 960 - 100, listOf(45, 3), ByteArray(45) + byteArrayOf(twentyMs, 0, 0))

        assertEquals(100, readOpusFiller(before + last))
    }

    private fun isPageAt(bytes: ByteArray, at: Int) = at + 4 <= bytes.size && String(bytes, at, 4) == "OggS"

    private fun lastPageAt(bytes: ByteArray) = (bytes.size - 4 downTo 0).first { isPageAt(bytes, it) }

    private fun page(flags: Int, position: Long, lacing: List<Int>, data: ByteArray): ByteArray {
        val header = ByteBuffer.allocate(27).order(ByteOrder.LITTLE_ENDIAN)
        header.put("OggS".toByteArray()).put(0).put(flags.toByte()).putLong(position)
        header.putInt(1).putInt(0).putInt(0).put(lacing.size.toByte())
        return header.array() + ByteArray(lacing.size) { lacing[it].toByte() } + data
    }

    private fun fixture(name: String): ByteArray = javaClass.getResourceAsStream("/$name")!!.readBytes()

    private fun duration(bytes: ByteArray): Long? {
        val file: File = folder.newFile()
        file.writeBytes(bytes)
        return RandomAccessFile(file, "r").use { readOpusDurationMs(it.channel) }
    }
}
