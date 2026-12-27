// Defends against the app showing the wrong song, or a song counted twice or never.
package com.dientuki.blaster

import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val one = Made("one")
private val two = Made("two")
private val three = Made("three")

class PlaybackStateTest : PlaybackBench() {
    @Test
    fun `what the app shows comes only from the active player while the other loads and fades`() {
        start(one, two)
        setCrossfade(6)
        play(one, two)
        advance(1_000)
        val shown = mutableListOf(shown())

        advanceUntil("the fade to end") {
            shown += shown()
            current() == "two" && soundingSongs() == listOf("two")
        }
        repeat(20) {
            advance(100)
            shown += shown()
        }

        assertTrue(Bench.players.size == 2)
        assertEquals(listOf("one" to true, "two" to true), shown.distinct())
        assertEquals(listOf("one", "two"), queued())
    }

    @Test
    fun `a song that begins or ends in a crossfade is counted once and the resting player counts nothing`() {
        start(one, two, three)
        setCrossfade(6)
        play(one, two, three)

        advanceUntil("the end") { current() == "three" && soundingSongs().isEmpty() }
        advance(1_000)

        await("three listens") { listens().values.sum() >= 3 }
        assertEquals(mapOf(one.path to 1, two.path to 1, three.path to 1), listens())
    }

    private fun shown(): Pair<String, Boolean> = app.nowPlaying.value!!.let { it.song.title to it.playing }

    private fun listens(): Map<String, Int> = read { database ->
        database.listens().songs().first().associate { it.path to it.times }
    }
}
