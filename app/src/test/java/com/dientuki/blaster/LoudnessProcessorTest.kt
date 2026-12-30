/*
 * Defends against measuring what was not heard whole, with no error anywhere: a song skipped, sought
 * through or started in its middle taken as whole, or a failure of the measuring that alters the music.
 */
package com.dientuki.blaster

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class LoudnessProcessorTest {
    private val song = Song("1", "Song", listOf("Nina"))
    private val heard = mutableListOf<Long>()

    private fun processor(pending: Boolean = true, song: () -> Song = { this.song }) =
        LoudnessProcessor({ pending }, { _, meter -> heard.add(meter.frames) }, { song() }, {}).apply {
            configure(AudioProcessor.AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT))
            flush(AudioProcessor.StreamMetadata.DEFAULT)
        }

    private fun sound(frames: Int = 4_800) = ByteArray(frames * 4) { (it * 31).toByte() }

    private fun LoudnessProcessor.pass(bytes: ByteArray): ByteArray {
        val input = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
        input.put(bytes).flip()
        queueInput(input)
        val output = getOutput()
        return ByteArray(output.remaining()).also { output.get(it) }
    }

    private fun at(positionUs: Long) = AudioProcessor.StreamMetadata.Builder().setPositionOffsetUs(positionUs).build()

    @Test
    fun `hands over a song heard from its start to its end, unaltered`() {
        val tap = processor()
        assertArrayEquals(sound(), tap.pass(sound()))
        assertArrayEquals(sound(), tap.pass(sound()))
        tap.queueEndOfStream()

        assertEquals(listOf(9_600L), heard)
    }

    @Test
    fun `discards a song that was skipped or sought through`() {
        val tap = processor()
        tap.pass(sound())
        tap.flush(at(1_000_000))
        tap.pass(sound())
        tap.queueEndOfStream()

        assertEquals(emptyList<Long>(), heard)
    }

    @Test
    fun `counts only the song that starts after a skip`() {
        val tap = processor()
        tap.pass(sound())
        tap.flush(AudioProcessor.StreamMetadata.DEFAULT)
        tap.pass(sound(100))
        tap.queueEndOfStream()

        assertEquals(listOf(100L), heard)
    }

    @Test
    fun `measures no song that is not pending`() {
        val tap = processor(pending = false)
        assertArrayEquals(sound(), tap.pass(sound()))
        tap.queueEndOfStream()

        assertEquals(emptyList<Long>(), heard)
    }

    @Test
    fun `lets the sound through untouched when measuring fails`() {
        val tap = processor(song = { error("broken") })
        assertArrayEquals(sound(), tap.pass(sound()))
        tap.queueEndOfStream()

        assertEquals(emptyList<Long>(), heard)
    }
}
