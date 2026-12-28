package com.dientuki.blaster

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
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

    private suspend fun settle() = repeat(5) { yield() }

    private fun watched(test: (SpectrumWatch) -> Unit) = runBlocking {
        val watch = SpectrumWatch()
        val seen = launch { watch.count() }
        settle()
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
        settle()
        assertArrayEquals(sound(), tap.pass(sound()))
        assertTrue(calls > 0)
        seen.cancelAndJoin()
        val analysed = calls
        assertArrayEquals(sound(), tap.pass(sound()))
        assertEquals(analysed, calls)
    }

    @Test
    fun turningTheVisualizerOffStopsTheAnalysisAndLeavesTheSoundAsItWas() = runBlocking {
        var calls = 0
        val changes = mutableListOf<Boolean>()
        val on = MutableStateFlow(false)
        val watch = SpectrumWatch(on) { changes.add(it) }
        val tap = started(SpectrumProcessor(SpectrumFeed(), watch, analyse = { _, _ -> calls++; FloatArray(SPECTRUM_BANDS) }))
        val seen = launch { watch.count() }
        settle()
        assertArrayEquals(sound(), tap.pass(sound()))
        assertEquals(0, calls)
        on.value = true
        settle()
        assertArrayEquals(sound(), tap.pass(sound()))
        assertTrue(calls > 0)
        on.value = false
        settle()
        val analysed = calls
        assertArrayEquals(sound(), tap.pass(sound()))
        assertEquals(analysed, calls)
        seen.cancelAndJoin()
        assertEquals(listOf(true, false), changes)
    }

    @Test
    fun turnedOffTheBarsFallToNothingAndAskForNoMoreFrames() {
        val peaks = Peaks()
        peaks.step(FloatArray(SPECTRUM_BANDS) { 1f }, 0f)
        assertTrue(peaks.moving(sounding = false))
        var frames = 0
        while (peaks.moving(sounding = false) && frames < 600) {
            peaks.step(null, 1f / 60)
            frames++
        }
        assertTrue(frames in 30..599)
        assertTrue(peaks.flat)
        assertTrue(peaks.moving(sounding = true))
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
            assertEquals(31f, feed.at("a", 5_520_000)!![0])
            assertNull(feed.at("a", 6_000_001))
        }
    }

    private fun processorAt(sampleRate: Int, feed: SpectrumFeed, watch: SpectrumWatch, analyse: (FloatArray, Int) -> FloatArray) =
        SpectrumProcessor(feed, watch, analyse = analyse).apply {
            configure(AudioProcessor.AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT))
            flush(AudioProcessor.StreamMetadata.Builder().setPeriodUid("a").build())
        }

    private fun beat(sampleRate: Int, at: Int, frames: Int): ByteArray {
        val buffer = ByteBuffer.allocate(frames * 2 * Short.SIZE_BYTES).order(ByteOrder.nativeOrder())
        repeat(frames) { frame ->
            val inside = frame >= at && frame < at + sampleRate / 500
            val value = if (inside) (30_000 * sin(2 * PI * 1_000 * frame / sampleRate)).toInt().toShort() else 0
            buffer.putShort(value).putShort(value)
        }
        return buffer.array()
    }

    @Test
    fun aShortBeatRaisesTheBarsWhereverItFalls() = watched { watch ->
        for (sampleRate in listOf(44_100, 48_000, 96_000)) {
            val step = sampleRate / SPECTRUM_FRAMES_PER_SECOND
            for (at in sampleRate / 2 until sampleRate / 2 + 2 * step step 97) {
                var loudest = 0f
                val tap = processorAt(sampleRate, SpectrumFeed(), watch) { samples, hertz ->
                    spectrumOf(samples, hertz).also { loudest = maxOf(loudest, it.max()) }
                }
                tap.pass(beat(sampleRate, at, sampleRate))
                assertTrue("$sampleRate Hz, frame $at", loudest > 0.2f)
            }
        }
    }

    @Test
    fun oneSecondGivesSixtyBlocksThatTouch() = watched { watch ->
        val feed = SpectrumFeed()
        var calls = 0
        processorAt(rate, feed, watch) { _, _ -> floatArrayOf((calls++).toFloat()) }.pass(sound(rate))
        assertEquals(60, calls)
        for (block in 1 until 60) {
            val from = block * 735L * 1_000_000 / rate
            assertEquals(block - 1f, feed.at("a", from - 1)!![0])
            assertEquals(block.toFloat(), feed.at("a", from)!![0])
        }
    }

    @Test
    fun nothingHeardBeforeAFlushIsAnalysedAfterIt() = watched { watch ->
        var loudest = 0f
        val tap = processorAt(rate, SpectrumFeed(), watch) { samples, _ ->
            loudest = samples.maxOf { kotlin.math.abs(it) }
            FloatArray(SPECTRUM_BANDS)
        }
        tap.pass(sound(rate))
        assertTrue(loudest > 0f)
        tap.flush(AudioProcessor.StreamMetadata.DEFAULT)
        tap.pass(ByteArray(735 * 2 * Short.SIZE_BYTES))
        assertEquals(0f, loudest)
    }

    @Test
    fun nothingHeardWithNobodyLookingIsAnalysedLater() = runBlocking {
        var loudest = 0f
        val watch = SpectrumWatch()
        val tap = processorAt(rate, SpectrumFeed(), watch) { samples, _ ->
            loudest = samples.maxOf { kotlin.math.abs(it) }
            FloatArray(SPECTRUM_BANDS)
        }
        var seen = launch { watch.count() }
        settle()
        tap.pass(sound(rate))
        seen.cancelAndJoin()
        tap.pass(sound(rate))
        seen = launch { watch.count() }
        settle()
        tap.pass(ByteArray(735 * 2 * Short.SIZE_BYTES))
        assertEquals(0f, loudest)
        seen.cancelAndJoin()
    }

    @Test
    fun theTablesGiveTheBandsOfTheDirectCalculation() {
        for (size in listOf(1_024, 2_048)) {
            val samples = FloatArray(size) { (0.4 * sin(2 * PI * 300 * it / rate) + 0.1 * sin(2 * PI * 7_000 * it / rate)).toFloat() }
            val real = DoubleArray(size)
            val imaginary = DoubleArray(size)
            for (bin in 0 until size / 2) {
                for (at in 0 until size) {
                    val value = samples[at] * (0.5 - 0.5 * cos(2 * PI * at / (size - 1)))
                    real[bin] += value * cos(-2 * PI * bin * at / size)
                    imaginary[bin] += value * sin(-2 * PI * bin * at / size)
                }
            }
            assertArrayEquals(bandsOf(real, imaginary, rate), spectrumOf(samples, rate), 1e-4f)
        }
    }

    private class Time {
        var ns = 0L
        val clock = HeardClock { ns }

        fun after(millis: Int, song: String, positionUs: Long, sounding: Boolean = true): Long {
            ns += millis * 1_000_000L
            return clock.at(song, positionUs, sounding)
        }
    }

    @Test
    fun theClockGoesOnBetweenTwoEqualPositions() {
        val time = Time()
        assertEquals(1_000_000L, time.after(0, "a", 1_000_000))
        assertEquals(1_016_000L, time.after(16, "a", 1_000_000))
        assertEquals(1_032_000L, time.after(16, "a", 1_000_000))
    }

    @Test
    fun theClockNeverGuessesMoreThanHalfASecond() {
        val time = Time()
        time.after(0, "a", 0)
        repeat(9) { time.after(90, "a", 0) }
        assertEquals(500_000L, time.after(90, "a", 0))
    }

    @Test
    fun theClockRestsWhileNothingSounds() {
        val time = Time()
        time.after(0, "a", 5_000, sounding = false)
        assertEquals(5_000L, time.after(50, "a", 5_000, sounding = false))
        assertEquals(15_000L, time.after(10, "a", 5_000))
    }

    @Test
    fun theClockStartsAgainAtANewPositionOrSong() {
        val time = Time()
        time.after(0, "a", 1_000_000)
        time.after(50, "a", 1_000_000)
        assertEquals(1_300_000L, time.after(10, "a", 1_300_000))
        time.after(50, "a", 1_300_000)
        assertEquals(200_000L, time.after(10, "a", 200_000))
        time.after(50, "a", 200_000)
        assertEquals(200_000L, time.after(10, "b", 200_000))
    }

    @Test
    fun theClockStartsAgainAfterNobodyAsked() {
        val time = Time()
        time.after(0, "a", 1_000_000)
        assertEquals(1_000_000L, time.after(101, "a", 1_000_000))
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
