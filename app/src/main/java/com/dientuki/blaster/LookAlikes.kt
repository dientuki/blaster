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
    val area = side.toLong() * side
    val print = ByteArray(PRINT_SIDE * PRINT_SIDE * CHANNELS)
    val sums = LongArray(CHANNELS)
    for (row in 0 until PRINT_SIDE) {
        for (column in 0 until PRINT_SIDE) {
            sums.fill(0)
            for (y in under(row, side)) {
                for (x in under(column, side)) {
                    val weight = overlap(row, y, side) * overlap(column, x, side)
                    val pixel = pixels[(top + y) * width + left + x]
                    repeat(CHANNELS) { sums[it] += weight.toLong() * (pixel shr (8 * it) and 0xFF) }
                }
            }
            repeat(CHANNELS) { print[(row * PRINT_SIDE + column) * CHANNELS + it] = (sums[it] / area).toByte() }
        }
    }
    return print
}

private fun under(cell: Int, side: Int): IntRange =
    cell * side / PRINT_SIDE until ((cell + 1) * side + PRINT_SIDE - 1) / PRINT_SIDE

private fun overlap(cell: Int, pixel: Int, side: Int): Int =
    minOf((pixel + 1) * PRINT_SIDE, (cell + 1) * side) - maxOf(pixel * PRINT_SIDE, cell * side)

private fun alike(a: ByteArray, b: ByteArray): Boolean =
    a.indices.sumOf { abs((a[it].toInt() and 0xFF) - (b[it].toInt() and 0xFF)) } <= ALIKE * a.size

// Spec 036, REQ-2
fun lookAlikes(prints: Map<String, ByteArray>): Map<String, String> {
    val firsts = mutableListOf<String>()
    return prints.keys.sorted().associateWith { cover ->
        firsts.firstOrNull { alike(prints.getValue(it), prints.getValue(cover)) } ?: cover.also(firsts::add)
    }
}
