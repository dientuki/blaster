// Defends against playback that stops, skips or turns round with no reason when a song or the card fails.
package com.dientuki.blaster

import android.content.Intent
import android.net.Uri
import androidx.media3.common.Player
import androidx.media3.common.util.Util
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private val one = Made("one")
private val two = Made("two")
private val three = Made("three")
private val four = Made("four")
private val onCard = Made("carded", volume = BENCH_CARD)
private val secondOnCard = Made("second carded", volume = BENCH_CARD)

private val failed: Notice = Notice.SongFailed
private val cardGone: Notice = Notice.FolderUnavailable(FolderPath(BENCH_CARD, "Music"))

class PlaybackFailureTest : PlaybackBench() {
    @Test
    fun `a missing song is skipped with one notice`() {
        Bench.bad += two.path
        start(one, two, three)
        play(one, two, three)

        advanceUntil("the third song") { soundingSongs() == listOf("three") }

        assertEquals(listOf(failed), notices)
    }

    @Test
    fun `a song that breaks while it sounds is skipped with one notice`() {
        start(one, two)
        play(one, two)
        advance(2_000)

        Bench.renderers[0].breaking = one.path
        advanceUntil("the next song") { soundingSongs() == listOf("two") }

        assertEquals(listOf(failed), notices)
    }

    @Test
    fun `a queue where every song fails tries each once and ends`() {
        Bench.bad += listOf(one, two, three, four).map { it.path }
        start(one, two, three, four)

        choose(one, two, three, four)
        advanceUntil("four notices") { notices.size == 4 }
        advance(5_000)

        assertEquals(List(4) { failed }, notices)
        assertStoppedAt("four")
    }

    @Test
    fun `the last song failing stops playback`() {
        Bench.bad += two.path
        start(one, two)
        play(one, two)

        advanceUntil("the notice") { notices.isNotEmpty() }
        advance(5_000)

        assertEquals(listOf(failed), notices)
        assertStoppedAt("two")
    }

    @Test
    fun `a folder out of reach pauses and keeps the song and the queue`() {
        start(one, two)
        play(one, two)
        advance(2_000)

        FakeDocuments.gone += BENCH_PHONE
        Bench.renderers[0].breaking = one.path
        advanceUntil("the notice") { notices.isNotEmpty() }
        advance(5_000)

        assertEquals(listOf<Notice>(Notice.FolderUnavailable(FolderPath(BENCH_PHONE, "Music"))), notices)
        assertFalse(controller.playWhenReady)
        assertStoppedAt("one")
        assertEquals(listOf("one", "two"), queued())
    }

    @Test
    fun `ejecting the card with the current song on it pauses and keeps the song and the queue`() {
        start(onCard, one)
        play(onCard, one)
        advance(2_000)

        eject()
        advance(2_000)

        assertEquals(listOf(cardGone), notices)
        assertStoppedAt("carded")
        assertEquals(listOf("carded", "one"), queued())
    }

    @Test
    fun `ejecting the card with only the next song on it leaves the current one whole`() {
        start(one, onCard)
        setCrossfade(6)
        play(one, onCard)
        advance(18_000)
        assertTrue(Bench.players[1].mediaItemCount > 0)

        eject()
        Bench.renderers[0].breaking = onCard.path
        advance(1_000)

        assertEquals(listOf("one"), soundingSongs())
        assertEquals(0, Bench.players[1].mediaItemCount)
        assertEquals(emptyList<Notice>(), notices)
        advanceUntil("the notice") {
            assertTrue(soundingSongs().size <= 1)
            notices.isNotEmpty()
        }
        assertEquals(listOf(cardGone), notices)
        assertStoppedAt("carded")
    }

    @Test
    fun `ejecting the card during a crossfade out of a song on it leaves the incoming one`() {
        start(onCard, one)
        setCrossfade(6)
        play(onCard, one)
        advanceUntil("two songs to sound") { soundingSongs().size == 2 }

        eject()
        advance(1_000)

        assertEquals(listOf("one"), soundingSongs())
        assertEquals(1f, second.volume, 0f)
        assertEquals(emptyList<Notice>(), notices)
    }

    @Test
    fun `ejecting the card during a crossfade into a song on it pauses on that song`() {
        start(one, onCard)
        setCrossfade(6)
        play(one, onCard)
        advanceUntil("two songs to sound") { soundingSongs().size == 2 }

        eject()
        advance(1_000)

        assertEquals(listOf(cardGone), notices)
        assertStoppedAt("carded")
    }

    @Test
    fun `ejecting the card during a crossfade between two songs on it pauses`() {
        start(onCard, secondOnCard)
        setCrossfade(6)
        play(onCard, secondOnCard)
        advanceUntil("two songs to sound") { soundingSongs().size == 2 }

        eject()
        advance(1_000)

        assertEquals(listOf(cardGone), notices)
        assertStoppedAt("second carded")
    }

    // Spec 026, REQ-18
    @Test
    fun `previous over a song that fails goes on to the one before it`() {
        Bench.bad += two.path
        start(one, two, three)
        play(one, two, three, from = three)

        controller.seekToPrevious()
        advance(2_000)

        assertEquals(listOf("one"), soundingSongs())
        assertEquals(listOf(failed), notices)
    }

    @Test
    fun `previous goes back over several songs that fail with a notice for each`() {
        Bench.bad += listOf(two, three).map { it.path }
        start(one, two, three, four)
        play(one, two, three, four, from = four)

        controller.seekToPrevious()
        advance(3_000)

        assertEquals(listOf("one"), soundingSongs())
        assertEquals(List(2) { failed }, notices)
    }

    @Test
    fun `previous with no good song before it stops there`() {
        Bench.bad += one.path
        start(one, two)
        play(one, two, from = two)

        controller.seekToPrevious()
        advance(5_000)

        assertStoppedAt("one")
        assertEquals(listOf(failed), notices)
    }

    @Test
    fun `play over the song where previous stopped skips forward`() {
        Bench.bad += one.path
        start(one, two)
        play(one, two, from = two)
        controller.seekToPrevious()
        advance(2_000)

        Util.handlePlayButtonAction(controller)
        advance(2_000)

        assertEquals(listOf("two"), soundingSongs())
        assertEquals(List(2) { failed }, notices)
    }

    @Test
    fun `next over a song that fails goes forward after having gone back`() {
        Bench.bad += two.path
        start(one, two, three)
        play(one, two, three, from = three)
        controller.seekToPrevious()
        advance(2_000)

        controller.seekToNext()
        advance(2_000)

        assertEquals(listOf("three"), soundingSongs())
        assertEquals(List(2) { failed }, notices)
    }

    @Test
    fun `a queue where every song fails ends in both directions`() {
        Bench.bad += listOf(one, two, three, four).map { it.path }
        start(one, two, three, four)
        choose(one, two, three, four, from = three)
        advanceUntil("two notices") { notices.size == 2 }
        advance(2_000)
        assertStoppedAt("four")

        controller.seekToPrevious()
        advance(5_000)

        assertStoppedAt("one")
        assertEquals(List(5) { failed }, notices)
    }

    private fun choose(vararg songs: Made, from: Made = songs.first()) {
        controller.playQueue(songs.map(::song), song(from), name = null)
        idle()
    }

    private fun eject() {
        FakeDocuments.gone += BENCH_CARD
        app.sendBroadcast(Intent(Intent.ACTION_MEDIA_EJECT, Uri.parse("file:///storage/$BENCH_CARD")))
        idle()
    }

    private fun assertStoppedAt(title: String) {
        assertEquals(emptyList<String>(), soundingSongs())
        assertEquals(title, current())
    }
}
