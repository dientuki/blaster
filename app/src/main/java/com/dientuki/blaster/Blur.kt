package com.dientuki.blaster

// Spec 002, REQ-34
fun blurred(pixels: IntArray, side: Int, radius: Int, passes: Int): IntArray {
    var from = IntArray(pixels.size) { premultiplied(pixels[it]) }
    var to = IntArray(pixels.size)
    repeat(passes) {
        averaged(from, to, side, radius, step = 1, line = side)
        averaged(to, from, side, radius, step = side, line = 1)
    }
    to = IntArray(pixels.size) { straight(from[it]) }
    return to
}

private fun averaged(from: IntArray, to: IntArray, side: Int, radius: Int, step: Int, line: Int) {
    val span = radius * 2 + 1
    for (row in 0 until side) {
        val first = row * line
        var alpha = 0
        var red = 0
        var green = 0
        var blue = 0
        fun count(at: Int, sign: Int) {
            if (at !in 0 until side) return
            val pixel = from[first + at * step]
            alpha += sign * (pixel ushr 24)
            red += sign * (pixel shr 16 and 0xFF)
            green += sign * (pixel shr 8 and 0xFF)
            blue += sign * (pixel and 0xFF)
        }
        for (at in 0 until radius) count(at, 1)
        for (at in 0 until side) {
            count(at + radius, 1)
            to[first + at * step] = (alpha / span shl 24) or (red / span shl 16) or (green / span shl 8) or (blue / span)
            count(at - radius, -1)
        }
    }
}

private fun premultiplied(pixel: Int): Int {
    val alpha = pixel ushr 24
    fun part(shift: Int) = (pixel shr shift and 0xFF) * alpha / 255
    return (alpha shl 24) or (part(16) shl 16) or (part(8) shl 8) or part(0)
}

private fun straight(pixel: Int): Int {
    val alpha = pixel ushr 24
    if (alpha == 0) return 0
    fun part(shift: Int) = ((pixel shr shift and 0xFF) * 255 / alpha).coerceAtMost(255)
    return (alpha shl 24) or (part(16) shl 16) or (part(8) shl 8) or part(0)
}
