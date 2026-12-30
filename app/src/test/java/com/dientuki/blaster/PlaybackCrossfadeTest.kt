// Defends against two songs left sounding, one left quiet, or a song nobody chose.
package com.dientuki.blaster

import android.media.AudioManager
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val one = Made("one")
private val two = Made("two")
private val three = Made("three")
private val four = Made("four")

private const val BEFORE_THE_FADE_MS = 18_000L

class PlaybackCrossfadeTest : PlaybackBench() {
    @Test
    fun `a crossfade hands over once and leaves the outgoing player stopped and empty`() {
        start(one, two)
        setCrossfade(6)
        play(one, two)
        val changes = mutableListOf<String?>()
        advanceUntil("both to sound") { soundingSongs().size == 2 }
        assertTrue(first.currentPosition >= 23_900)
        assertEquals("two", current())
        advanceUntil("the fade to end") {
            changes += current()
            !first.isPlaying
        }
        advance(500)

        assertEquals(listOf("two"), changes.distinct())
        assertEquals(listOf("two"), soundingSongs())
        assertEquals(1f, second.volume, 0f)
        assertEquals(0, first.mediaItemCount)
    }

    @Test
    fun `no second song starts with the crossfade off`() {
        start(one, two)
        play(one, two)
        neverTwoUntil("two") { current() == "two" }
    }

    @Test
    fun `no second song starts on the last song`() {
        start(one)
        setCrossfade(6)
        play(one)
        neverTwoUntil("the end") { controller.playbackState == Player.STATE_ENDED }
    }

    @Test
    fun `no second song starts between songs of an album played in order`() {
        val first = Made("first", album = "Album", artist = "Band")
        val next = Made("next", album = "Album", artist = "Band")
        start(first, next)
        setCrossfade(6)
        play(first, next, kind = QueueKind.Album)
        neverTwoUntil("the next song") { current() == "next" }
    }

    @Test
    fun `no second song starts when the length of the current song is not known`() {
        val endless = Made("endless", seconds = null)
        start(endless, two)
        setCrossfade(6)
        play(endless, two)
        repeat(400) {
            advance(100)
            assertEquals(listOf("endless"), soundingSongs())
        }
    }

    @Test
    fun `no second song starts when the length of the next song is not known`() {
        val endless = Made("endless", seconds = null)
        start(one, endless)
        setCrossfade(6)
        play(one, endless)
        neverTwoUntil("the next song") { current() == "endless" }
    }

    @Test
    fun `next leaves only the song after it, at full volume`() =
        changedByHand({ controller.seekToNext() }, before = "three", during = "four")

    @Test
    fun `previous leaves only the song before it, at full volume`() =
        changedByHand({ controller.seekToPrevious() }, before = "one", during = "two")

    @Test
    fun `a new position leaves only the current song, at full volume`() =
        changedByHand({ controller.seekTo(5_000) }, before = "two", during = "three")

    @Test
    fun `another queue leaves only the chosen song, at full volume`() =
        changedByHand({ controller.playQueue(listOf(song(four)), song(four), name = null) }, before = "four", during = "four")

    private fun changedByHand(act: () -> Unit, before: String, during: String) {
        start(one, two, three, four)
        setCrossfade(6)
        listOf(false to before, true to during).forEach { (fading, expected) ->
            play(one, two, three, four, from = two)
            if (fading) intoTheFade() else untilTheNextIsLoaded()

            act()
            advance(1_000)

            assertOnly(expected)
        }
    }

    @Test
    fun `a pause during a crossfade stops both and only the incoming song goes on`() {
        start(one, two)
        setCrossfade(6)
        play(one, two)
        intoTheFade()

        controller.pause()
        advance(500)
        assertEquals(emptyList<String>(), soundingSongs())
        controller.play()
        advance(1_000)

        assertOnly("two")
    }

    @Test
    fun `a call during a crossfade stops both and only the incoming song goes on`() {
        start(one, two)
        setCrossfade(6)
        play(one, two)
        intoTheFade()

        loseFocus(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        advance(500)
        assertEquals(emptyList<String>(), soundingSongs())
        loseFocus(AudioManager.AUDIOFOCUS_GAIN)
        advance(1_000)

        assertOnly("two")
    }

    @Test
    fun `a shuffled playlist keeps its queue, order and mark after a crossfade`() =
        sameAfterwards { play(one, two, three, four, shuffled = true, kind = QueueKind.Playlist) }

    @Test
    fun `an album keeps its queue and mark after a crossfade`() =
        sameAfterwards { play(one, two, three, four, kind = QueueKind.Album) }

    @Test
    fun `a radio keeps its queue and mark after a crossfade`() = sameAfterwards {
        controller.playRadio(listOf(song(one), song(two), song(three), song(four)), RadioOrigin.OfSong(song(one).id), name = null)
        await("the radio") { app.nowPlaying.value?.radio == true }
    }

    private fun sameAfterwards(choose: () -> Unit) {
        start(one, two, three, four)
        setCrossfade(6, offForAlbums = false)
        choose()
        advance(500)
        val before = shape()

        intoTheFade()
        advanceUntil("the fade to end") { soundingSongs().size == 1 }
        advance(500)

        assertEquals(1, app.nowPlaying.value!!.index)
        assertEquals(before, shape())
    }

    private fun shape(): List<Any> = app.nowPlaying.value!!.let {
        listOf(queued(), it.shuffled, it.radio, controller.playlistMetadata)
    }

    @Test
    fun `a next song that does not load leaves the current one whole and is skipped with one notice`() {
        Bench.bad += two.path
        start(one, two, three)
        setCrossfade(6)
        play(one, two, three)

        var heard = 0L
        advanceUntil("the third song") {
            if (current() == "one") {
                assertTrue(soundingSongs().all { it == "one" })
                assertEquals(1f, first.volume, 0f)
                if (first.isPlaying) heard = first.currentPosition
            }
            current() == "three"
        }
        advance(1_000)
        assertTrue("one was cut at $heard ms", heard >= 29_800)

        assertOnly("three")
        assertEquals(listOf<Notice>(Notice.SongFailed), notices)
    }

    @Test
    fun `an incoming song that fails during the crossfade is skipped with one notice`() {
        start(one, two, three)
        setCrossfade(6)
        play(one, two, three)
        intoTheFade()

        Bench.renderers[1].breaking = two.path
        advanceUntil("the third song") { current() == "three" }
        advance(1_000)

        assertOnly("three")
        assertEquals(listOf<Notice>(Notice.SongFailed), notices)
    }

    @Test
    fun `a song added to play next once the next one is loaded is the one that sounds`() =
        changedOnceLoaded { controller.playNext(listOf(song(four))) }

    @Test
    fun `a next song taken out once loaded never sounds`() =
        changedOnceLoaded { controller.removeMediaItem(1) }

    @Test
    fun `shuffling once the next song is loaded makes the shuffled one sound`() =
        changedOnceLoaded { controller.shuffleModeEnabled = true }

    @Test
    fun `turning the crossfade off once the next song is loaded starts no second song`() =
        changedOnceLoaded { app.crossfade.turn(false) }

    @Test
    fun `changing the seconds once the next song is loaded keeps the queue's next song`() =
        changedOnceLoaded { app.crossfade.last(10) }

    @Test
    fun `changing the choice for albums once the next song is loaded keeps the queue's next song`() =
        changedOnceLoaded { app.crossfade.leaveAlbumsOut(false) }

    private fun changedOnceLoaded(change: () -> Unit) {
        start(one, two, three, four)
        setCrossfade(6)
        play(one, two, three)
        untilTheNextIsLoaded()

        change()
        advance(500)
        val expected = controller.getMediaItemAt(controller.nextMediaItemIndex).mediaId
        val title = app.library.value!!.song(expected)!!.title

        val heard = mutableSetOf<String>()
        advanceUntil("$title alone") {
            heard += soundingSongs()
            soundsAlone(title)
        }
        assertEquals(setOf("one", title), heard)
        advance(500)
        assertOnly(title)
    }

    private fun untilTheNextIsLoaded() {
        advance(BEFORE_THE_FADE_MS)
        assertEquals(1, soundingSongs().size)
        assertTrue(Bench.players.size == 2 && Bench.players.all { it.mediaItemCount > 0 })
    }

    private fun intoTheFade() {
        advanceUntil("two songs to sound") { soundingSongs().size == 2 }
        advance(1_000)
        assertEquals(2, soundingSongs().size)
    }

    private fun neverTwoUntil(what: String, condition: () -> Boolean) {
        advanceUntil(what) {
            assertTrue(soundingSongs().size <= 1)
            condition()
        }
    }

    private fun assertOnly(title: String) {
        assertEquals(listOf(title), soundingSongs())
        assertEquals(title, current())
        assertEquals(1f, Bench.players.single { it.isPlaying }.volume, 0f)
    }
}
