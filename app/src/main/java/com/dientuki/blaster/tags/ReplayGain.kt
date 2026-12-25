package com.dientuki.blaster.tags

// Spec 012, REQ-10
private const val REPLAY_GAIN_ABOVE_R128_DB = 5.0

private val replayGain = Regex("""\s*([+-]?\d+(\.\d+)?)\s*(dB)?\s*""", RegexOption.IGNORE_CASE)

internal fun String.toR128GainDb(): Double? =
    replayGain.matchEntire(this)?.let { it.groupValues[1].toDouble() - REPLAY_GAIN_ABOVE_R128_DB }
