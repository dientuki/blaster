// Defends against a gain taken from half a song with no error anywhere: a file cut short that decodes
// as far as it goes and is measured as if it were whole.
package com.dientuki.blaster.tags

import java.io.RandomAccessFile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CutFileTest {
    @get:Rule val folder = TemporaryFolder()

    private fun cut(name: String, bytes: ByteArray, heardMs: Long): Boolean {
        val file = folder.newFile().apply { writeBytes(bytes) }
        return RandomAccessFile(file, "r").use { songFormatOf(name)!!.isCut(it.channel, heardMs) }
    }

    private fun resource(name: String) = javaClass.getResourceAsStream("/$name")!!.use { it.readBytes() }

    @Test
    fun `takes a whole file as whole`() {
        listOf("compilation", "second_disc").forEach { song ->
            listOf("opus", "mp3", "flac", "m4a").forEach { extension ->
                val name = "$song.$extension"
                assertFalse(name, cut(name, resource(name), 4_990))
            }
        }
        assertFalse(cut("real_end.opus", resource("real_end.opus"), 5_200))
    }

    @Test
    fun `finds a file cut short`() {
        listOf("compilation", "second_disc").forEach { song ->
            listOf("opus", "mp3", "flac", "m4a").forEach { extension ->
                val name = "$song.$extension"
                val bytes = resource(name)
                assertTrue(name, cut(name, bytes.copyOf(bytes.size * 6 / 10), 2_000))
            }
        }
    }

    @Test
    fun `finds an Opus file cut inside the header of a page`() {
        val bytes = resource("compilation.opus")
        val last = (bytes.size - 4 downTo 0).first { String(bytes, it, 4, Charsets.US_ASCII) == "OggS" }
        assertTrue(cut("a.opus", bytes.copyOf(last + 10), 4_000))
    }
}
