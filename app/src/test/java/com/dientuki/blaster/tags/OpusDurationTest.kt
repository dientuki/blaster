// Defends against a wrong length shown with no error anywhere: the pre-skip counted as music, a page
// with no position taken as the end, or a file that is not Opus given a length.
package com.dientuki.blaster.tags

import java.io.File
import java.io.RandomAccessFile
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

    private fun fixture(name: String): ByteArray = javaClass.getResourceAsStream("/$name")!!.readBytes()

    private fun duration(bytes: ByteArray): Long? {
        val file: File = folder.newFile()
        file.writeBytes(bytes)
        return RandomAccessFile(file, "r").use { readOpusDurationMs(it.channel) }
    }
}
