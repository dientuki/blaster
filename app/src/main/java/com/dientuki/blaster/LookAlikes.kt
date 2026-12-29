package com.dientuki.blaster

import kotlin.math.abs

const val PRINT_SIDE = 16
private const val ALIKE = 5
private const val CHANNELS = 3

// Spec 036, REQ-2
fun printOf(pixels: IntArray, width: Int, height: Int): ByteArray {
    val side = minOf(width, height)
    val left = (width - side) / 2
    val top = (height - side) / 2
    val print = ByteArray(PRINT_SIDE * PRINT_SIDE * CHANNELS)
    for (row in 0 until PRINT_SIDE) {
        for (column in 0 until PRINT_SIDE) {
            val xs = cell(column, side)
            val ys = cell(row, side)
            repeat(CHANNELS) { channel ->
                var sum = 0
                for (y in ys) for (x in xs) sum += pixels[(top + y) * width + left + x] shr (8 * channel) and 0xFF
                print[(row * PRINT_SIDE + column) * CHANNELS + channel] = (sum / (xs.count() * ys.count())).toByte()
            }
        }
    }
    return print
}

private fun cell(at: Int, side: Int): IntRange {
    val start = at * side / PRINT_SIDE
    return start until maxOf((at + 1) * side / PRINT_SIDE, start + 1)
}

private fun alike(a: ByteArray, b: ByteArray): Boolean =
    a.indices.sumOf { abs((a[it].toInt() and 0xFF) - (b[it].toInt() and 0xFF)) } <= ALIKE * a.size

// Spec 036, REQ-2
fun lookAlikes(prints: Map<String, ByteArray>): Map<String, String> {
    val firsts = mutableListOf<String>()
    return prints.keys.sorted().associateWith { cover ->
        firsts.firstOrNull { alike(prints.getValue(it), prints.getValue(cover)) } ?: cover.also(firsts::add)
    }
}
