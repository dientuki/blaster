// A mix of covers that lets the background show through, that jumps when the song changes half way, a pile
// that grows with every change or a fade that lasts the wrong time give no error anywhere: the picture is
// only wrong to the eye, for a moment.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverFadeTest {
    private fun CoverPile<String?>.pictures() = layers.map { it.picture }

    private fun CoverPile<String?>.sum() = weights().sum()

    private fun CoverPile<String?>.rise(share: Float) {
        layers.last().share = share
    }

    @Test
    fun weightsAddUpToOneWithOneTwoAndFourLayers() {
        val pile = CoverPile<String?>("a")
        assertEquals(1f, pile.sum(), 0.0001f)
        pile.show("b")
        pile.rise(0.3f)
        assertEquals(listOf(0.7f, 0.3f), pile.weights().map { (it * 10).toInt() / 10f })
        assertEquals(1f, pile.sum(), 0.0001f)
        pile.show("c")
        pile.rise(0.5f)
        pile.show("d")
        pile.rise(0.25f)
        assertEquals(4, pile.layers.size)
        assertEquals(1f, pile.sum(), 0.0001f)
    }

    @Test
    fun aChangeHalfWayLeavesWhatIsOnScreenAsItWas() {
        val pile = CoverPile<String?>("a")
        pile.show("b")
        pile.rise(0.5f)
        val before = pile.weights().toList()
        pile.show("c")
        assertEquals(before + 0f, pile.weights().toList())
    }

    @Test
    fun theSamePictureAddsNothing() {
        val pile = CoverPile<String?>("a")
        pile.show("a")
        assertEquals(listOf("a"), pile.pictures())
    }

    @Test
    fun aLayerNotYetSeenIsReplacedByANewerOne() {
        val pile = CoverPile<String?>("a")
        pile.show("b")
        pile.show("c")
        assertEquals(listOf("a", "c"), pile.pictures())
        pile.show("a")
        assertEquals(listOf("a"), pile.pictures())
    }

    @Test
    fun withAFifthPictureThereAreFourAndTheyStillAddUpToOne() {
        val pile = CoverPile<String?>("a")
        listOf("b", "c", "d", "e").forEach {
            pile.show(it)
            pile.rise(0.5f)
        }
        assertEquals(listOf("b", "c", "d", "e"), pile.pictures())
        assertEquals(1f, pile.sum(), 0.0001f)
        assertEquals(1f, pile.layers.first().share, 0f)
    }

    @Test
    fun whenTheTopOneArrivesOnlyItIsLeft() {
        val pile = CoverPile<String?>("a")
        pile.show(null)
        pile.rise(1f)
        pile.arrive()
        assertEquals(listOf<String?>(null), pile.pictures())
        assertEquals(1f, pile.sum(), 0f)
    }

    @Test
    fun aFadeTakesWhatIsLeftOfTheCrossfade() {
        assertEquals(4_000L, fadeMs(Crossfading(startedAt = 10_000, ms = 6_000), now = 12_000, batterySaver = false))
    }

    @Test
    fun aFadeTakesFourTenthsOfASecondWithNoCrossfadeUnderWay() {
        assertEquals(400L, fadeMs(null, now = 12_000, batterySaver = false))
        assertEquals(400L, fadeMs(Crossfading(startedAt = 1_000, ms = 6_000), now = 12_000, batterySaver = false))
    }

    @Test
    fun aFadeTakesNothingWithTheBatterySaverOn() {
        assertEquals(0L, fadeMs(null, now = 12_000, batterySaver = true))
        assertEquals(0L, fadeMs(Crossfading(startedAt = 10_000, ms = 6_000), now = 12_000, batterySaver = true))
    }
}
