package com.dientuki.blaster

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf

const val SPECTRUM_BANDS = 38
const val SPECTRUM_WINDOW = 1024
const val SPECTRUM_FRAMES_PER_SECOND = 60

private const val LOWEST_HZ = 40.0
private const val HIGHEST_HZ = 16_000.0
private const val FLOOR_DB = -60.0
private const val CEILING_DB = -8.0
private const val TILT_DB_PER_OCTAVE = 3.0
private const val TILT_FROM_HZ = 500.0
private const val KEPT = 256
private const val UNASKED_FOR_NS = 100_000_000L
private const val LONGEST_GUESS_US = 500_000L

private class Tables(size: Int) {
    val shape = DoubleArray(size) { 0.5 - 0.5 * cos(2 * PI * it / (size - 1)) }
    val cosines = DoubleArray(size / 2) { cos(-2 * PI * it / size) }
    val sines = DoubleArray(size / 2) { sin(-2 * PI * it / size) }
}

private val tables = ConcurrentHashMap<Int, Tables>()

// Spec 002, REQ-63
fun spectrumOf(samples: FloatArray, sampleRate: Int): FloatArray {
    val size = samples.size
    val table = tables.getOrPut(size) { Tables(size) }
    val real = DoubleArray(size) { samples[it] * table.shape[it] }
    val imaginary = DoubleArray(size)
    transform(real, imaginary, table)
    return bandsOf(real, imaginary, sampleRate)
}

internal fun bandsOf(real: DoubleArray, imaginary: DoubleArray, sampleRate: Int): FloatArray {
    val size = real.size
    val perBin = sampleRate.toDouble() / size
    return FloatArray(SPECTRUM_BANDS) { band ->
        fun edge(at: Int) = LOWEST_HZ * (HIGHEST_HZ / LOWEST_HZ).pow(at.toDouble() / SPECTRUM_BANDS)
        val from = (edge(band) / perBin).toInt().coerceIn(1, size / 2 - 1)
        val to = (edge(band + 1) / perBin).toInt().coerceIn(from + 1, size / 2)
        var loudest = 0.0
        for (bin in from until to) loudest = max(loudest, sqrt(real[bin] * real[bin] + imaginary[bin] * imaginary[bin]))
        val tilt = TILT_DB_PER_OCTAVE * max(0.0, log10(edge(band) / TILT_FROM_HZ) / log10(2.0))
        val decibels = 20 * log10(max(loudest / (size / 4.0), 1e-9)) + tilt
        ((decibels - FLOOR_DB) / (CEILING_DB - FLOOR_DB)).toFloat().coerceIn(0f, 1f)
    }
}

private fun transform(real: DoubleArray, imaginary: DoubleArray, table: Tables) {
    val size = real.size
    var swapped = 0
    for (at in 1 until size) {
        var bit = size shr 1
        while (swapped and bit != 0) {
            swapped = swapped xor bit
            bit = bit shr 1
        }
        swapped = swapped or bit
        if (at < swapped) {
            real[at] = real[swapped].also { real[swapped] = real[at] }
            imaginary[at] = imaginary[swapped].also { imaginary[swapped] = imaginary[at] }
        }
    }
    var length = 2
    while (length <= size) {
        val stride = size / length
        for (start in 0 until size step length) {
            for (at in 0 until length / 2) {
                val turnReal = table.cosines[at * stride]
                val turnImaginary = table.sines[at * stride]
                val low = start + at
                val high = low + length / 2
                val movedReal = real[high] * turnReal - imaginary[high] * turnImaginary
                val movedImaginary = real[high] * turnImaginary + imaginary[high] * turnReal
                real[high] = real[low] - movedReal
                imaginary[high] = imaginary[low] - movedImaginary
                real[low] += movedReal
                imaginary[low] += movedImaginary
            }
        }
        length *= 2
    }
}

// Spec 028, NFR-3
// Spec 032, NFR-1
// Spec 037, NFR-3
class SpectrumWatch(
    private val on: Flow<Boolean> = flowOf(true),
    private val onChange: (Boolean) -> Unit = {},
) {
    private val inSight = AtomicInteger()

    val watched: Boolean get() = inSight.get() > 0

    suspend fun count(): Nothing {
        on.distinctUntilChanged().collectLatest { if (it) counted() }
        awaitCancellation()
    }

    private suspend fun counted(): Nothing {
        if (inSight.getAndIncrement() == 0) onChange(true)
        try {
            awaitCancellation()
        } finally {
            if (inSight.decrementAndGet() == 0) onChange(false)
        }
    }
}

// Spec 002, REQ-63
// Spec 028, REQ-1
class SpectrumFeed {
    private class Block(val song: Any?, val fromUs: Long, val toUs: Long, val bands: FloatArray)

    private val blocks = arrayOfNulls<Block>(KEPT)
    private var written = 0L

    @Synchronized
    fun add(song: Any?, fromUs: Long, toUs: Long, bands: FloatArray) {
        blocks[(written % KEPT).toInt()] = Block(song, fromUs, toUs, bands)
        written++
    }

    @Synchronized
    fun at(song: Any?, positionUs: Long): FloatArray? {
        for (at in written - 1 downTo (written - KEPT).coerceAtLeast(0)) {
            val block = blocks[(at % KEPT).toInt()] ?: continue
            if (block.song == song && positionUs >= block.fromUs && positionUs < block.toUs) return block.bands
        }
        return null
    }
}

// Spec 028, REQ-1
class HeardClock(private val now: () -> Long = System::nanoTime) {
    private var song: Any? = null
    private var given = -1L
    private var sinceNs = 0L
    private var askedNs = 0L

    fun at(song: Any?, positionUs: Long, sounding: Boolean): Long {
        val time = now()
        if (!sounding || song != this.song || positionUs != given || time - askedNs > UNASKED_FOR_NS) {
            this.song = song
            given = positionUs
            sinceNs = time
        }
        askedNs = time
        return positionUs + ((time - sinceNs) / 1_000).coerceAtMost(LONGEST_GUESS_US)
    }
}

private const val FALL_PER_SECOND = 2.5f
private const val CAP_HOLDS_SECONDS = 0.5f
private const val CAP_FALL_PER_SECOND = 0.7f

// Spec 002, REQ-63
class Peaks(val bands: Int = SPECTRUM_BANDS) {
    val bars = FloatArray(bands)
    val caps = FloatArray(bands)
    private val held = FloatArray(bands)

    val flat: Boolean get() = bars.all { it == 0f } && caps.all { it == 0f }

    // Spec 037, REQ-10
    fun moving(sounding: Boolean): Boolean = sounding || !flat

    fun step(heard: FloatArray?, seconds: Float) {
        for (band in 0 until bands) {
            val level = heard?.get(band * heard.size / bands) ?: 0f
            bars[band] = max(level, bars[band] - FALL_PER_SECOND * seconds).coerceAtLeast(0f)
            if (bars[band] >= caps[band]) {
                caps[band] = bars[band]
                held[band] = CAP_HOLDS_SECONDS
            } else if (held[band] > 0f) {
                held[band] -= seconds
            } else {
                caps[band] = max(bars[band], caps[band] - CAP_FALL_PER_SECOND * seconds)
            }
        }
    }
}
