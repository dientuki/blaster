// Defends against a header left half shrunk, a short list that hides its end, and a header with the wrong covers or years, none of which gives an error.
package com.dientuki.blaster

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SHRINK = 88

private const val WIDTH = 393f

class HeaderRulesTest {
    // Spec 048, AC-16
    @Test
    fun `shrinks with the first item and stays small after it`() {
        assertEquals(0f, headerSize(0, 0, SHRINK))
        assertEquals(0.5f, headerSize(0, 44, SHRINK))
        assertEquals(1f, headerSize(0, 88, SHRINK))
        assertEquals(1f, headerSize(0, 100, SHRINK))
        assertEquals(1f, headerSize(3, 0, SHRINK))
    }

    @Test
    fun `settles into the nearer size, and only from between them`() {
        assertEquals(0, settleAt(0, 43, SHRINK))
        assertEquals(88, settleAt(0, 44, SHRINK))
        assertNull(settleAt(0, 0, SHRINK))
        assertNull(settleAt(0, 88, SHRINK))
        assertNull(settleAt(1, 10, SHRINK))
    }

    @Test
    fun `calls a list short when it cannot shrink the header whole`() {
        assertTrue(isShortList(lastBottom = 300, lead = 88, end = 8, seen = 600))
        assertTrue(isShortList(lastBottom = 679, lead = 88, end = 8, seen = 600))
        assertFalse(isShortList(lastBottom = 680, lead = 88, end = 8, seen = 600))
        assertFalse(isShortList(lastBottom = 900, lead = 88, end = 8, seen = 600))
        assertTrue(isShortList(lastBottom = 591, lead = 0, end = 8, seen = 600))
        assertFalse(isShortList(lastBottom = 592, lead = 0, end = 8, seen = 600))
    }

    private fun row(width: Float, playWithWord: Float) = smallRow(
        width,
        SmallMeasures(fixed = 176f, coverStep = 22f, counts = 48f, playWithWord = playWithWord, playRound = 40f),
    )

    @Test
    fun `keeps the word with three covers where it fits, and rounds Play where it does not`() {
        assertEquals(SmallRow(3, word = true), row(WIDTH, playWithWord = 94f))
        assertEquals(SmallRow(3, word = false), row(WIDTH, playWithWord = 140f))
    }

    @Test
    fun `gives up covers one by one with less room`() {
        assertEquals(SmallRow(2, word = false), row(320f, 140f))
        assertEquals(SmallRow(1, word = false), row(300f, 140f))
        assertEquals(SmallRow(0, word = false), row(270f, 140f))
        assertEquals(SmallRow(0, word = false), row(100f, 140f))
    }

    @Test
    fun `says the oldest and newest years, one, or none`() {
        assertNull(yearsOf(emptyList()))
        assertNull(yearsOf(listOf(album("a", null))))
        assertEquals(1997..1997, yearsOf(listOf(album("a", 1997), album("b", null))))
        assertEquals(1997..2019, yearsOf(listOf(album("a", 2019), album("b", 1997), album("c", 2001))))
    }

    private fun covers(vararg albums: Album) = headerCovers(albums.toList()).map { it.name }

    @Test
    fun `brings out nothing with none or one album`() {
        assertEquals(emptyList<String>(), covers())
        assertEquals(emptyList<String>(), covers(album("a", 1, "a")))
    }

    @Test
    fun `brings out the next three, in order, without the large one`() {
        assertEquals(listOf("b"), covers(album("a", 1, "a"), album("b", 1, "b")))
        assertEquals(
            listOf("b", "c", "d"),
            covers(album("a", 1, "a"), album("b", 1, "b"), album("c", 1, "c"), album("d", 1, "d"), album("e", 1, "e")),
        )
    }

    @Test
    fun `brings out no cover that looks like another, and none for an album without`() {
        assertEquals(
            listOf("d"),
            covers(album("a", 1, "a", "x"), album("b", 1, "b", "x"), album("c", 1), album("d", 1, "d")),
        )
    }

    @Test
    fun `takes the large cover from the own album and brings out that of the compilation`() {
        val own = album("own", 2019, "own")
        val compilation = album("compilation", 2021, "compilation")
        val artist = Library(listOf(own, compilation)).artists.single { it.name == "Marea" }

        assertEquals(File("own"), artist.cover)
        assertEquals(listOf("compilation"), covers(*artist.coverOrder.toTypedArray()))
    }

    @Test
    fun `narrows the large Play, and then the gaps, until it fits beside the cover`() {
        fun row(room: Float) = largeRow(room, fixed = 200f, gap = 8f, tight = 4f, side = 20f, least = 8f)

        assertEquals(LargeRow(20f, 8f), row(300f))
        assertEquals(LargeRow(12f, 8f), row(240f))
        assertEquals(LargeRow(8f, 4f), row(225f))
    }

    private fun album(id: String, year: Int?, cover: String? = null, look: String? = null): Album {
        val credit = if (id == "compilation") "Various artists" else "Marea"
        val file = cover?.let(::File)
        val song = Song(id, id, listOf("Marea"), albumId = id, cover = file, look = look)
        return Album(id, id, listOf(credit), year, emptyList(), file, listOf(song))
    }
}
