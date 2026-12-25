// Defends against a wrong length shown with no error anywhere: a variable rate measured as constant,
// the cover or the tag counted as music, or a file that is not MP3 given a length.
package com.dientuki.blaster.tags

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.channels.ReadableByteChannel
import java.nio.channels.WritableByteChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val FRAME_LENGTH = 417

class Mp3DurationTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `measures a variable rate song without reading all of it`() {
        val bytes = fixture("second_disc.mp3")
        val file = folder.newFile().apply { writeBytes(bytes) }

        RandomAccessFile(file, "r").use {
            val channel = CountingChannel(it.channel)

            val length = readMp3DurationMs(channel)!!

            assertEquals(4_994.0, length.toDouble(), 100.0)
            assertTrue("${channel.consumed} of ${bytes.size}", channel.consumed < bytes.size / 2)
        }
    }

    @Test
    fun `measures a constant rate file by its size`() {
        assertEquals(2_606L, duration(frames(100)))
    }

    @Test
    fun `takes the number of frames a VBRI header states`() {
        val bytes = frames(100)
        "VBRI".toByteArray().copyInto(bytes, 36)
        ByteBuffer.wrap(bytes).putInt(50, 1_000)

        assertEquals(26_122L, duration(bytes))
    }

    @Test
    fun `gives no length to bytes that are not MP3`() {
        assertNull(duration("not an MP3 file, only text".repeat(100).toByteArray()))
        assertNull(duration(ByteArray(0)))
        assertNull(duration(frames(1)))
    }

    private fun frames(count: Int): ByteArray {
        val frame = ByteArray(FRAME_LENGTH)
        byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x00).copyInto(frame)
        return ByteArray(FRAME_LENGTH * count) { frame[it % FRAME_LENGTH] }
    }

    private fun fixture(name: String): ByteArray = javaClass.getResourceAsStream("/$name")!!.use { it.readBytes() }

    private fun duration(bytes: ByteArray): Long? {
        val file: File = folder.newFile()
        file.writeBytes(bytes)
        return RandomAccessFile(file, "r").use { readMp3DurationMs(it.channel) }
    }

    private class CountingChannel(private val channel: FileChannel) : FileChannel() {
        var consumed = 0L

        override fun read(dst: ByteBuffer, position: Long): Int =
            channel.read(dst, position).also { if (it > 0) consumed += it }

        override fun size(): Long = channel.size()

        override fun read(dst: ByteBuffer): Int = unused()

        override fun read(dsts: Array<out ByteBuffer>, offset: Int, length: Int): Long = unused()

        override fun write(src: ByteBuffer): Int = unused()

        override fun write(srcs: Array<out ByteBuffer>, offset: Int, length: Int): Long = unused()

        override fun write(src: ByteBuffer, position: Long): Int = unused()

        override fun position(): Long = unused()

        override fun position(newPosition: Long): FileChannel = unused()

        override fun truncate(size: Long): FileChannel = unused()

        override fun force(metaData: Boolean) = unused()

        override fun transferTo(position: Long, count: Long, target: WritableByteChannel): Long = unused()

        override fun transferFrom(src: ReadableByteChannel, position: Long, count: Long): Long = unused()

        override fun map(mode: MapMode, position: Long, size: Long): MappedByteBuffer = unused()

        override fun lock(position: Long, size: Long, shared: Boolean): FileLock = unused()

        override fun tryLock(position: Long, size: Long, shared: Boolean): FileLock = unused()

        override fun implCloseChannel() = channel.close()

        private fun unused(): Nothing = throw UnsupportedOperationException()
    }
}
