/*
 * Defends against every song levelled wrong with no error anywhere: a filter computed for the wrong
 * sample rate, a gate left out, channels averaged instead of added, or the loudness of an album taken
 * as the average of its songs.
 */
package com.dientuki.blaster

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LoudnessTest {
    private fun tone(rate: Int, channels: Int, vararg parts: Pair<Int, Int>): ByteBuffer {
        val frames = parts.sumOf { it.second } * rate
        val sound = ByteBuffer.allocate(frames * channels * Short.SIZE_BYTES).order(ByteOrder.nativeOrder())
        var frame = 0
        parts.forEach { (dbfs, seconds) ->
            val amplitude = 10.0.pow(dbfs / 20.0) * 32_768
            repeat(seconds * rate) {
                val sample = (amplitude * sin(2 * PI * 1_000 * frame / rate)).roundToInt().toShort()
                repeat(channels) { sound.putShort(sample) }
                frame++
            }
        }
        sound.flip()
        return sound
    }

    private fun measured(rate: Int, channels: Int, vararg parts: Pair<Int, Int>) =
        LoudnessMeter(rate, channels).apply { add(tone(rate, channels, *parts)) }.blocks

    private val rates = listOf(48_000, 44_100)

    @Test
    fun `measures the reference tones of EBU Tech 3341`() {
        rates.forEach { rate ->
            assertEquals(-23.0, measured(rate, 2, -23 to 20).loudness()!!, 0.1)
            assertEquals(-33.0, measured(rate, 2, -33 to 20).loudness()!!, 0.1)
        }
    }

    @Test
    fun `leaves quieter passages out`() {
        rates.forEach { rate ->
            assertEquals(-23.0, measured(rate, 2, -36 to 10, -23 to 60, -36 to 10).loudness()!!, 0.1)
            assertEquals(-23.0, measured(rate, 2, -72 to 10, -36 to 10, -23 to 60, -36 to 10, -72 to 10).loudness()!!, 0.1)
            assertEquals(-23.0, measured(rate, 2, -26 to 20, -20 to 20, -26 to 20).loudness()!!, 0.1)
        }
    }

    @Test
    fun `measures one channel 3 LU below the same sound in two`() {
        assertEquals(-26.0, measured(48_000, 1, -23 to 20).loudness()!!, 0.1)
    }

    @Test
    fun `has no loudness for silence or for less than a block`() {
        val silence = ByteBuffer.allocate(48_000 * 4).order(ByteOrder.nativeOrder())
        assertNull(LoudnessMeter(48_000, 2).apply { add(silence) }.blocks.loudness())
        val short = tone(48_000, 2, -23 to 1).apply { limit(48_000 * 4 * 3 / 10) }
        assertNull(LoudnessMeter(48_000, 2).apply { add(short) }.blocks.loudness())
    }

    @Test
    fun `gives the same for sound handed over in pieces`() {
        val sound = tone(44_100, 2, -23 to 5)
        val meter = LoudnessMeter(44_100, 2)
        while (sound.position() < sound.capacity()) {
            sound.limit(minOf(sound.position() + 4_004, sound.capacity()))
            meter.add(sound)
            sound.position(sound.limit())
            sound.limit(sound.capacity())
        }
        assertEquals(measured(44_100, 2, -23 to 5).loudness()!!, meter.blocks.loudness()!!, 1e-9)
        assertEquals(5_000L, meter.durationMs)
    }

    @Test
    fun `keeps the blocks through their bytes`() {
        val blocks = measured(48_000, 2, -20 to 3, -30 to 3)
        assertEquals(blocks.loudness()!!, BlockHistogram.of(blocks.toBytes()).loudness()!!, 0.0)
    }

    @Test
    fun `measures an album over the blocks of its songs, not as their average`() {
        val loud = measured(48_000, 2, -10 to 20)
        val quiet = measured(48_000, 2, -30 to 20)

        assertEquals(-10.0, (loud + quiet).loudness()!!, 0.1)
    }

    @Test
    fun `brings a song to -23 LUFS`() {
        assertEquals(-13.0, gainFor(-10.0), 0.0)
        assertEquals(7.0, gainFor(-30.0), 0.0)
    }
}
