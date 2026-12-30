package com.dientuki.blaster

import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

private const val TARGET_LUFS = -23.0
private const val ABSOLUTE_GATE = -70.0
private const val RELATIVE_GATE = 10.0
private const val BINS_PER_LU = 10
private const val BINS = 80 * BINS_PER_LU + 1
private const val STEPS_PER_BLOCK = 4
private const val STEPS_PER_SECOND = 10

private fun loudnessOfEnergy(energy: Double) = -0.691 + 10 * log10(energy)

private fun energyOfLoudness(loudness: Double) = 10.0.pow((loudness + 0.691) / 10)

// Spec 004, REQ-5
fun gainFor(loudness: Double): Double = TARGET_LUFS - loudness

// Spec 004, REQ-5 REQ-9
class BlockHistogram(private val counts: IntArray = IntArray(BINS)) {
    fun add(loudness: Double) {
        if (!(loudness >= ABSOLUTE_GATE)) return
        counts[((loudness - ABSOLUTE_GATE) * BINS_PER_LU).roundToInt().coerceAtMost(BINS - 1)]++
    }

    operator fun plus(other: BlockHistogram) = BlockHistogram(IntArray(BINS) { counts[it] + other.counts[it] })

    fun loudness(): Double? {
        val overall = meanFrom(0) ?: return null
        val gate = loudnessOfEnergy(overall) - RELATIVE_GATE
        val first = ((gate - ABSOLUTE_GATE) * BINS_PER_LU).toInt() + 1
        return meanFrom(first.coerceAtLeast(0))?.let(::loudnessOfEnergy)
    }

    private fun meanFrom(first: Int): Double? {
        var energy = 0.0
        var blocks = 0L
        for (bin in first until BINS) {
            if (counts[bin] == 0) continue
            energy += counts[bin] * energyOfLoudness(ABSOLUTE_GATE + bin.toDouble() / BINS_PER_LU)
            blocks += counts[bin]
        }
        return if (blocks == 0L) null else energy / blocks
    }

    fun toBytes(): ByteArray {
        val used = counts.indices.filter { counts[it] != 0 }
        val bytes = ByteBuffer.allocate(used.size * (Short.SIZE_BYTES + Int.SIZE_BYTES))
        used.forEach { bytes.putShort(it.toShort()).putInt(counts[it]) }
        return bytes.array()
    }

    companion object {
        fun of(bytes: ByteArray): BlockHistogram {
            val counts = IntArray(BINS)
            val stored = ByteBuffer.wrap(bytes)
            while (stored.hasRemaining()) counts[stored.short.toInt()] = stored.int
            return BlockHistogram(counts)
        }
    }
}

private class Biquad(
    private val b0: Double,
    private val b1: Double,
    private val b2: Double,
    private val a1: Double,
    private val a2: Double,
    channels: Int,
) {
    private val first = DoubleArray(channels)
    private val second = DoubleArray(channels)

    fun pass(input: Double, channel: Int): Double {
        val output = b0 * input + first[channel]
        first[channel] = b1 * input - a1 * output + second[channel]
        second[channel] = b2 * input - a2 * output
        return output
    }
}

// https://www.itu.int/rec/R-REC-BS.1770
private fun shelf(sampleRate: Int, channels: Int): Biquad {
    val quality = 0.7071752369554196
    val k = tan(PI * 1681.974450955533 / sampleRate)
    val high = 10.0.pow(3.999843853973347 / 20)
    val band = high.pow(0.4996667741545416)
    val a0 = 1 + k / quality + k * k
    return Biquad(
        (high + band * k / quality + k * k) / a0,
        2 * (k * k - high) / a0,
        (high - band * k / quality + k * k) / a0,
        2 * (k * k - 1) / a0,
        (1 - k / quality + k * k) / a0,
        channels,
    )
}

private fun highPass(sampleRate: Int, channels: Int): Biquad {
    val quality = 0.5003270373238773
    val k = tan(PI * 38.13547087602444 / sampleRate)
    val a0 = 1 + k / quality + k * k
    return Biquad(1.0, -2.0, 1.0, 2 * (k * k - 1) / a0, (1 - k / quality + k * k) / a0, channels)
}

// Spec 004, REQ-5
class LoudnessMeter(val sampleRate: Int, private val channels: Int) {
    private val shelf = shelf(sampleRate, channels)
    private val highPass = highPass(sampleRate, channels)
    private val stepFrames = sampleRate / STEPS_PER_SECOND
    private val steps = DoubleArray(STEPS_PER_BLOCK)
    private var inStep = 0
    private var energy = 0.0
    private var full = 0
    val blocks = BlockHistogram()

    var frames = 0L
        private set

    val durationMs: Long get() = frames * 1000 / sampleRate

    fun add(sound: ByteBuffer, float: Boolean = false) {
        val width = if (float) Float.SIZE_BYTES else Short.SIZE_BYTES
        var at = sound.position()
        while (at + channels * width <= sound.limit()) {
            for (channel in 0 until channels) {
                val sample = if (float) sound.getFloat(at).toDouble() else sound.getShort(at) / 32_768.0
                val weighted = highPass.pass(shelf.pass(sample, channel), channel)
                energy += weighted * weighted
                at += width
            }
            frames++
            if (++inStep == stepFrames) endStep()
        }
    }

    private fun endStep() {
        steps[full % STEPS_PER_BLOCK] = energy
        full++
        energy = 0.0
        inStep = 0
        if (full >= STEPS_PER_BLOCK) blocks.add(loudnessOfEnergy(steps.sum() / (STEPS_PER_BLOCK * stepFrames)))
    }
}
