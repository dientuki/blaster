package com.dientuki.blaster

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/*
 * Defends the visualizer against failures that raise no error: one that silences or alters the music, that stays
 * flat or moves on silence, that works with nobody looking, or that shows the bands of another moment.
 */
class SpectrumTest {
    private val rate = 44_100

    private fun tone(hertz: Int) = FloatArray(SPECTRUM_WINDOW) { (0.5 * sin(2 * PI * hertz * it / rate)).toFloat() }

    private fun started(tap: SpectrumProcessor) = tap.apply {
        configure(AudioProcessor.AudioFormat(rate, 2, C.ENCODING_PCM_16BIT))
        flush(AudioProcessor.StreamMetadata.DEFAULT)
    }

    private fun sound(frames: Int = rate / 10) = ByteArray(frames * 2 * Short.SIZE_BYTES) { (it * 31).toByte() }

    private fun watched(test: (SpectrumWatch) -> Unit) = runBlocking {
        val watch = SpectrumWatch()
        val seen = launch { watch.count() }
        yield()
        test(watch)
        seen.cancelAndJoin()
    }

    private fun SpectrumProcessor.pass(bytes: ByteArray): ByteArray {
        val input = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
        input.put(bytes).flip()
        queueInput(input)
        val output = getOutput()
        return ByteArray(output.remaining()).also { output.get(it) }
    }

    @Test
    fun silenceMovesNoBand() {
        assertTrue(spectrumOf(FloatArray(SPECTRUM_WINDOW), rate).all { it == 0f })
    }

    @Test
    fun anEmptyBlockAndThenAFullOneLeaveTheSoundAsItWas() = watched { watch ->
        val tap = started(SpectrumProcessor(SpectrumFeed(), watch))
        tap.queueInput(AudioProcessor.EMPTY_BUFFER)
        assertArrayEquals(sound(), tap.pass(sound()))
    }

    @Test
    fun anAnalysisThatFailsLeavesTheSoundAndRestsUntilTheNextFlush() = watched { watch ->
        var calls = 0
        var failures = 0
        val tap = started(
            SpectrumProcessor(SpectrumFeed(), watch, analyse = { _, _ -> calls++; error("broken") }, onFailure = { failures++ }),
        )
        assertArrayEquals(sound(), tap.pass(sound()))
        assertArrayEquals(sound(), tap.pass(sound()))
        assertEquals(1, calls)
        assertEquals(1, failures)
        tap.flush(AudioProcessor.StreamMetadata.DEFAULT)
        assertArrayEquals(sound(), tap.pass(sound()))
        assertEquals(2, calls)
    }

    @Test
    fun nothingIsAnalysedUntilAVisualizerIsInSight() = runBlocking {
        var calls = 0
        val watch = SpectrumWatch()
        val tap = started(SpectrumProcessor(SpectrumFeed(), watch, analyse = { _, _ -> calls++; FloatArray(SPECTRUM_BANDS) }))
        assertArrayEquals(sound(), tap.pass(sound()))
        assertEquals(0, calls)
        val seen = launch { watch.count() }
        yield()
        assertArrayEquals(sound(), tap.pass(sound()))
        assertTrue(calls > 0)
        seen.cancelAndJoin()
        val analysed = calls
        assertArrayEquals(sound(), tap.pass(sound()))
        assertEquals(analysed, calls)
    }

    @Test
    fun theFeedGivesTheBlockOfThatSongAtThatPosition() {
        val feed = SpectrumFeed()
        val first = floatArrayOf(1f)
        val second = floatArrayOf(2f)
        assertNull(feed.at("a", 0))
        feed.add("a", 1_000, 2_000, first)
        feed.add("a", 2_000, 3_000, second)
        assertSame(first, feed.at("a", 1_999))
        assertSame(second, feed.at("a", 2_000))
        assertNull(feed.at("a", 999))
        assertNull(feed.at("a", 3_000))
        assertNull(feed.at("b", 1_500))
        val again = floatArrayOf(3f)
        feed.add("a", 1_000, 2_000, again)
        assertSame(again, feed.at("a", 1_500))
    }

    @Test
    fun aBlockSitsWhereItsSoundIsWhateverTheSampleRate() = watched { watch ->
        for (sampleRate in listOf(44_100, 48_000)) {
            val feed = SpectrumFeed()
            var calls = 0
            val tap = SpectrumProcessor(feed, watch, analyse = { _, _ -> floatArrayOf((calls++).toFloat()) })
            tap.configure(AudioProcessor.AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT))
            tap.flush(AudioProcessor.StreamMetadata.Builder().setPeriodUid("a").setPositionOffsetUs(5_000_000).build())
            tap.pass(sound(sampleRate))
            assertNull(feed.at("a", 4_999_999))
            assertEquals(0f, feed.at("a", 5_000_000)!![0])
            assertEquals(10f, feed.at("a", 5_520_000)!![0])
            assertNull(feed.at("a", 6_000_001))
        }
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
}
