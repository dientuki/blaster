// Defends against a crossfade where there should be none, none where there should be one, and one that eats a short song, with no error anywhere.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Test

private const val MINUTES_3 = 180_000L

class CrossfadeTest {
    private val on = CrossfadeChoices(on = true)
    private val six = Transition.Fade(6_000)

    private fun song(albumId: String = "a", durationMs: Long? = MINUTES_3) = Sounding(albumId, durationMs)

    private fun between(
        current: Sounding = song("a"),
        next: Sounding? = song("b"),
        choices: CrossfadeChoices = on,
        positionMs: Long = 0,
        albumInOrder: String? = null,
    ) = transitionBetween(choices, current, positionMs, next, albumInOrder)

    private fun cut(why: NoCrossfade) = Transition.Cut(why)

    // Spec 017, AC-13
    @Test
    fun `does nothing while off, which it is at first`() {
        assertEquals(cut(NoCrossfade.Off), between(choices = CrossfadeChoices()))
    }

    // Spec 017, AC-13
    @Test
    fun `crossfades a mixed queue for the seconds chosen`() {
        assertEquals(six, between())
        assertEquals(Transition.Fade(12_000), between(choices = on.copy(seconds = 12)))
    }

    // Spec 017, AC-13
    @Test
    fun `leaves an album in order alone, unless albums are not left out`() {
        val next = song("a")

        assertEquals(cut(NoCrossfade.SameAlbum), between(next = next, albumInOrder = "a"))
        assertEquals(six, between(next = next, albumInOrder = "a", choices = on.copy(offForAlbums = false)))
    }

    // Spec 017, AC-13
    @Test
    fun `crossfades an album shuffled and two songs of an album in a playlist`() {
        assertEquals(six, between(next = song("a"), albumInOrder = null))
    }

    // Spec 017, AC-13
    @Test
    fun `crossfades into, out of and between songs added to an album's queue`() {
        assertEquals(six, between(song("a"), song("b"), albumInOrder = "a"))
        assertEquals(six, between(song("b"), song("a"), albumInOrder = "a"))
        assertEquals(six, between(song("b"), song("b"), albumInOrder = "a"))
    }

    // Spec 017, AC-13
    @Test
    fun `never lasts more than half of either song`() {
        val short = song("b", durationMs = 8_000)

        assertEquals(Transition.Fade(4_000), between(current = short))
        assertEquals(Transition.Fade(4_000), between(next = short))
    }

    // Spec 017, AC-13
    @Test
    fun `does nothing when a length is not known`() {
        val unknown = song("b", durationMs = null)

        assertEquals(cut(NoCrossfade.UnknownLength), between(current = unknown))
        assertEquals(cut(NoCrossfade.UnknownLength), between(next = unknown))
    }

    // Spec 017, AC-13
    @Test
    fun `lasts what is left after the position is moved near the end`() {
        assertEquals(Transition.Fade(2_500), between(positionMs = MINUTES_3 - 2_500))
        assertEquals(cut(NoCrossfade.NoTime), between(positionMs = MINUTES_3))
    }

    // Spec 017, AC-13
    @Test
    fun `lets the last song end by itself`() {
        assertEquals(cut(NoCrossfade.LastSong), between(next = null))
    }

    // Spec 017, AC-13
    @Test
    fun `crosses the volumes with the same power all the way`() {
        val start = volumesAt(0, 6_000)
        val middle = volumesAt(3_000, 6_000)
        val end = volumesAt(7_000, 6_000)

        assertEquals(1f, start.outgoing, 0.001f)
        assertEquals(0f, start.incoming, 0.001f)
        assertEquals(middle.outgoing, middle.incoming, 0.001f)
        assertEquals(1f, middle.outgoing * middle.outgoing + middle.incoming * middle.incoming, 0.001f)
        assertEquals(0f, end.outgoing, 0.001f)
        assertEquals(1f, end.incoming, 0.001f)
    }
}
