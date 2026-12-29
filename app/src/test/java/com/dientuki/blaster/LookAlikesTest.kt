// Defends against one artwork seen twice in the cover of a playlist, or two different ones counted as one, with no error anywhere.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Test

class LookAlikesTest {
    private fun picture(side: Int, noise: Int = 0, colour: (x: Double, y: Double) -> Int): ByteArray {
        val pixels = IntArray(side * side) { at ->
            val grey = colour((at % side + 0.5) / side, (at / side + 0.5) / side) + if (at % 2 == 0) noise else -noise
            grey.coerceIn(0, 255) * 0x010101
        }
        return printOf(pixels, side, side)
    }

    private val halves = { x: Double, _: Double -> if (x < 0.5) 40 else 200 }

    // Spec 036, AC-21
    @Test
    fun `knows an artwork saved at another size and compressed again`() {
        val prints = mapOf("big" to picture(125, colour = halves), "small" to picture(83, noise = 6, colour = halves))

        assertEquals(mapOf("big" to "big", "small" to "big"), lookAlikes(prints))
    }

    // Spec 036, AC-21
    @Test
    fun `knows a finely drawn artwork at a size its squares do not divide`() {
        val checks = { x: Double, y: Double -> if (((x * 9).toInt() + (y * 9).toInt()) % 2 == 0) 0 else 255 }
        val prints = mapOf("big" to picture(510, colour = checks), "small" to picture(257, colour = checks))

        assertEquals(mapOf("big" to "big", "small" to "big"), lookAlikes(prints))
    }

    // Spec 036, AC-21
    @Test
    fun `keeps two artworks apart`() {
        val prints = mapOf(
            "across" to picture(100) { _, y -> if (y < 0.5) 40 else 200 },
            "down" to picture(100, colour = halves),
        )

        assertEquals(mapOf("across" to "across", "down" to "down"), lookAlikes(prints))
    }

    // Spec 036, AC-21
    @Test
    fun `looks at the centre of a picture that is not square`() {
        val wide = IntArray(200 * 100) { if (it % 200 in 50 until 150) 0x808080 else 0 }

        assertEquals(
            mapOf("square" to "square", "wide" to "square"),
            lookAlikes(mapOf("wide" to printOf(wide, 200, 100), "square" to printOf(IntArray(100 * 100) { 0x808080 }, 100, 100))),
        )
    }
}
