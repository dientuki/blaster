package com.dientuki.blaster

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/*
 * Defends the pure rules behind the player screen against failures that raise no error: a
 * visualizer that silences playback, stays flat or moves on silence, a halo that loses the colour of an edge, and a
 * genre row that drops every genre or lets one be squeezed.
 */
class PlayerScreenTest {
    private val rate = 44_100

    private fun tone(hertz: Int) = FloatArray(SPECTRUM_WINDOW) { (0.5 * sin(2 * PI * hertz * it / rate)).toFloat() }

    @Test
    fun silenceMovesNoBand() {
        assertTrue(spectrumOf(FloatArray(SPECTRUM_WINDOW), rate).all { it == 0f })
    }

    @Test
    fun theTapPassesTheSoundOnAndTakesAnEmptyBuffer() {
        val tap = SpectrumProcessor(SpectrumFeed())
        tap.configure(AudioProcessor.AudioFormat(rate, 2, C.ENCODING_PCM_16BIT))
        tap.flush(AudioProcessor.StreamMetadata.DEFAULT)
        tap.queueInput(AudioProcessor.EMPTY_BUFFER)
        val sound = ByteBuffer.allocateDirect(8).order(ByteOrder.nativeOrder()).putShort(1).putShort(2).putShort(3).putShort(4)
        sound.flip()
        tap.queueInput(sound)
        assertEquals(8, tap.output.remaining())
    }

    @Test
    fun aHigherToneMovesABandFurtherRight() {
        val low = spectrumOf(tone(200), rate)
        val high = spectrumOf(tone(5_000), rate)
        val loudest = { bands: FloatArray -> bands.indices.maxBy { bands[it] } }
        assertTrue(loudest(low) < loudest(high))
    }

    @Test
    fun aCapStaysUpAfterItsBarFalls() {
        val peaks = Peaks(1)
        peaks.step(floatArrayOf(1f), 0.05f)
        repeat(6) { peaks.step(null, 0.05f) }
        assertEquals(1f, peaks.caps[0])
        assertTrue(peaks.bars[0] < 0.5f)
        repeat(60) { peaks.step(null, 0.05f) }
        assertEquals(0f, peaks.caps[0])
    }

    @Test
    fun theGlowKeepsEachSideItsOwnColour() {
        val side = 16
        val pixels = IntArray(side * side) { at ->
            val x = at % side
            val y = at / side
            when {
                x !in 4..11 || y !in 4..11 -> 0
                y < 8 -> 0xFFFF0000.toInt()
                else -> 0xFF0000FF.toInt()
            }
        }
        val glow = blurred(pixels, side, 2, 3)
        val above = glow[3 * side + 8]
        val below = glow[12 * side + 8]
        assertTrue((above shr 16 and 0xFF) > (above and 0xFF))
        assertTrue((below and 0xFF) > (below shr 16 and 0xFF))
        assertTrue(glow[0] ushr 24 < above ushr 24)
    }

    @Test
    fun onlyWholeGenresFitButAlwaysOne() {
        assertEquals(2, chipsThatFit(listOf(50, 60, 70), room = 118, gap = 8))
        assertEquals(1, chipsThatFit(listOf(50, 60), room = 117, gap = 8))
        assertEquals(1, chipsThatFit(listOf(50), room = 10, gap = 8))
        assertEquals(0, chipsThatFit(emptyList(), room = 10, gap = 8))
    }
}
