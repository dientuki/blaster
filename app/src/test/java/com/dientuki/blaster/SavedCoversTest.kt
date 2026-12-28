// Defends against a playlist shown with the cover of another, or a picture in use deleted, with no error anywhere.
package com.dientuki.blaster

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedCoversTest {
    private fun covers(vararg names: String) = names.map { File(it.repeat(64)) }

    private fun name(vararg names: String, side: Int = 400) = pictureName(side, covers(*names))

    // Spec 036, AC-13 AC-18
    @Test
    fun `gives the same covers in the same order one name`() {
        assertEquals(name("a", "b", "c", "d"), name("a", "b", "c", "d"))
    }

    // Spec 036, AC-18
    @Test
    fun `gives another name to another order, another cover or another side`() {
        val first = name("a", "b", "c")

        assertNotEquals(first, name("b", "a", "c"))
        assertNotEquals(first, name("a", "b", "d"))
        assertNotEquals(first, name("a", "b"))
        assertNotEquals(first, name("a", "b", "c", side = 401))
    }

    // Spec 036, AC-18
    @Test
    fun `gives no name to one cover or none`() {
        assertNull(name("a"))
        assertNull(name())
    }

    // Spec 036, AC-18
    @Test
    fun `fits the name of four covers in a file name`() {
        assertTrue(name("a", "b", "c", "d")!!.length <= 255)
    }

    // Spec 036, AC-20
    @Test
    fun `makes those out of sight first and in order, then those in sight`() {
        val names = listOf("a", "b", "c", "d")
        val inSight = setOf(0, 1)
        val done = mutableSetOf<String>()
        val order = generateSequence { nextToMake(names, inSight, done)?.also { done += names[it] } }.toList()

        assertEquals(listOf(2, 3, 0, 1), order)
    }

    // Spec 036, AC-12 AC-20
    @Test
    fun `passes over what has no picture, is saved or failed, and repeats none`() {
        val names = listOf(null, "a", "b", "a")

        assertEquals(1, nextToMake(names, emptySet(), setOf("b")))
        assertNull(nextToMake(names, emptySet(), setOf("a", "b")))
        assertNull(nextToMake(emptyList(), emptySet(), emptySet()))
    }

    // Spec 036, AC-14 AC-18
    @Test
    fun `never counts a picture in use as unused, also when two share it`() {
        val shared = name("a", "b")!!
        val old = name("c", "d")!!
        val used = listOf(covers("a", "b"), covers("a", "b"), covers("e"))

        assertEquals(setOf(old, "x.partial"), unusedPictures(setOf(shared, old, "x.partial"), used, 400))
    }
}
