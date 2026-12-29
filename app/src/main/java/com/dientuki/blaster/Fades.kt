package com.dientuki.blaster

// Spec 040, REQ-10
data class FadeChoices(val fadeOut: Boolean = false, val fadeIn: Boolean = false, val onOutput: Boolean = true) {
    val count get() = listOf(fadeOut, fadeIn, onOutput).count { it }
}

// Spec 040, REQ-9
val FADE_OUT_MS = (1_000 / FALL_PER_SECOND).toLong()
val FADE_IN_MS = FADE_OUT_MS * 2

// Spec 040, REQ-16
fun levelAt(from: Float, to: Float, elapsedMs: Long): Float =
    if (to > from) {
        (from + elapsedMs.toFloat() / FADE_IN_MS).coerceAtMost(to)
    } else {
        (from - elapsedMs.toFloat() / FADE_OUT_MS).coerceAtLeast(to)
    }

fun fadeMs(from: Float, to: Float): Long =
    if (to > from) ((to - from) * FADE_IN_MS).toLong() else ((from - to) * FADE_OUT_MS).toLong()
