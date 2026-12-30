// Defends against a queue that stops, repeats or goes on otherwise than chosen, with no error anywhere.
package com.dientuki.blaster

import android.os.SystemClock
import androidx.media3.common.Player
import androidx.media3.test.utils.FakeClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private val one = Made("one", genre = "Rock")
private val two = Made("two", genre = "Rock")
private val three = Made("three", album = "A", artist = "Band", genre = "Rock")
private val four = Made("four", album = "A", artist = "Band", genre = "Rock")
private val five = Made("five", album = "A", artist = "Band", genre = "Rock")
private val six = Made("six", album = "B", artist = "Other", genre = "Rock")
private val seven = Made("seven", album = "B", artist = "Other", genre = "Rock")
private val eight = Made("eight", genre = "Rock")
private val nine = Made("nine", genre = "Rock")
private val albumA = listOf("three", "four", "five")
private val albumB = listOf("six", "seven")

class PlaybackEndTest : PlaybackBench() {
    private val nowPlaying get() = app.nowPlaying.value!!
    private val choice get() = app.afterQueue.value

    private fun choose(chosen: AfterQueue) {
        app.afterQueue.value = chosen
        idle()
    }

    private fun toTheLastSong() {
        controller.seekTo(controller.mediaItemCount - 1, 0)
        idle()
    }

    private fun queueSize(size: Int) = advanceUntil("a queue of $size", 5_000) { queued().size == size }

    private fun continued(crossfade: Int) {
        start(one, three, four, five)
        if (crossfade > 0) setCrossfade(crossfade)
        play(one, four)
        choose(AfterQueue.Album)
        controller.seekToNext()
        queueSize(5)

        assertEquals(listOf("one", "four", "three", "four", "five"), queued())
        advanceUntil("the album to start") { current() == "three" }
        advanceUntil("the menu to show Stop", 5_000) { choice == AfterQueue.Stop }
        advanceUntil("the end") { controller.playbackState == Player.STATE_ENDED }
        assertEquals("five", current())
        assertEquals(5, queued().size)
    }

    @Test
    fun `continues with the whole album of the last song and stops at its end`() = continued(0)

    @Test
    fun `continues with the album through a crossfade`() = continued(6)

    private fun atRandom(crossfade: Int) {
        start(three, four, five, six, seven, eight, nine)
        if (crossfade > 0) setCrossfade(crossfade)
        play(three, four, five, from = five)
        choose(AfterQueue.RandomAlbum)
        queueSize(5)

        assertEquals(albumA + albumB, queued())
        advanceUntil("the album to start") { current() == "six" }
        advanceUntil("the radio", 5_000) { nowPlaying.radio && queued().size > 5 }
        assertEquals(AfterQueue.Stop, choice)
        assertEquals(queued().size, queued().toSet().size)
    }

    @Test
    fun `goes on with another album and then with its radio`() = atRandom(0)

    @Test
    fun `goes on with another album through a crossfade`() = atRandom(6)

    @Test
    fun `stops after a last song with no album`() {
        start(one, two, three)
        play(one, two)
        choose(AfterQueue.Album)
        toTheLastSong()

        advanceUntil("the end") { controller.playbackState == Player.STATE_ENDED }

        assertEquals(listOf("one", "two"), queued())
        assertEquals(emptyList<Notice>(), notices)
    }

    @Test
    fun `takes away what a choice brought when another is made, also with the next song loaded`() {
        start(one, three, four, six)
        setCrossfade(6)
        play(one)
        choose(AfterQueue.RandomAlbum)
        advanceUntil("the next song to be loaded") { Bench.players.size == 2 && second.mediaItemCount > 1 }

        choose(AfterQueue.Stop)
        assertEquals(listOf("one"), queued())
        assertEquals(0, second.mediaItemCount)
        advanceUntil("the end") { controller.playbackState == Player.STATE_ENDED }
        assertEquals("one", current())
    }

    @Test
    fun `changes the album at random for the album of the last song`() {
        start(three, four, five, six, seven)
        play(three, from = three)
        choose(AfterQueue.RandomAlbum)
        queueSize(3)
        assertEquals(listOf("three") + albumB, queued())

        choose(AfterQueue.Album)

        queueSize(4)
        assertEquals(listOf("three") + albumA, queued())
    }

    @Test
    fun `plays an added song before the album brought`() {
        start(one, three, four, six, seven)
        play(one)
        choose(AfterQueue.RandomAlbum)
        advanceUntil("the album", 5_000) { queued().size > 1 }
        val brought = queued().drop(1)

        controller.addToQueue(listOf(song(one)))
        advance(500)

        assertEquals(listOf("one", "one"), queued())
        controller.seekToNext()
        advanceUntil("the album again", 5_000) { queued().size == 2 + brought.size }
        assertEquals(brought, queued().drop(2))
    }

    @Test
    fun `brings the album back after shuffle is turned on and off on the last song`() {
        start(one, three, four)
        play(one, four, from = four)
        choose(AfterQueue.Album)
        queueSize(4)

        controller.shuffleModeEnabled = true
        advance(500)
        controller.shuffleModeEnabled = false
        advance(500)

        assertEquals(listOf("one", "four"), queued().take(2))
        assertEquals(listOf("three", "four"), queued().drop(2))
    }

    private fun similar(crossfade: Int) {
        start(three, four, five, six, seven, eight, nine)
        if (crossfade > 0) setCrossfade(crossfade)
        play(three, four, five, from = four)
        advance(2_000)

        choose(AfterQueue.Similar)
        advance(500)

        assertEquals(albumA, queued())
        assertEquals("four", current())
        assertFalse(nowPlaying.radio)
        advanceUntil("the last song of the queue") { current() == "five" }
        queueSize(7)
        assertEquals(albumA, queued().take(3))
        assertEquals(setOf("six", "seven", "eight", "nine"), queued().drop(3).toSet())
        assertFalse(nowPlaying.radio)
        assertEquals(AfterQueue.Similar, choice)
        advanceUntil("a similar song") { current() !in albumA }
        advanceUntil("the radio", 5_000) { nowPlaying.radio }
        assertEquals(AfterQueue.Stop, choice)
        assertEquals(RadioOrigin.OfSong(song(five).id), controller.radio)
        assertEquals(7, queued().size)
    }

    @Test
    fun `finishes the queue and then goes on with similar songs`() = similar(0)

    @Test
    fun `finishes the queue and then goes on with similar songs through a crossfade`() = similar(6)

    @Test
    fun `finishes a shuffled queue before the similar songs`() {
        start(three, four, five, six, seven, eight, nine)
        play(three, four, five, shuffled = true)
        val order = queued()

        choose(AfterQueue.Similar)
        advanceUntil("the last song of the queue") { current() == order.last() }
        queueSize(7)

        assertEquals(order, queued().take(3))
        advanceUntil("the radio") { nowPlaying.radio }
        assertTrue(current() !in albumA)
    }

    @Test
    fun `takes the similar songs away when another choice is made`() {
        start(three, four, five, six, seven)
        play(three, four, five, from = five)
        choose(AfterQueue.Similar)
        queueSize(5)

        choose(AfterQueue.Stop)

        assertEquals(albumA, queued())
        advanceUntil("the end") { controller.playbackState == Player.STATE_ENDED }
        assertEquals("five", current())
    }

    @Test
    fun `stops after a last song with nothing similar`() {
        val alone = Made("alone", genre = "Polka")
        start(alone, six, seven)
        play(alone)
        choose(AfterQueue.Similar)

        advanceUntil("the end") { controller.playbackState == Player.STATE_ENDED }

        assertEquals(listOf("alone"), queued())
        assertFalse(nowPlaying.radio)
    }

    private fun repeatedTwice(crossfade: Int) {
        start(one, two, eight, nine)
        if (crossfade > 0) setCrossfade(crossfade)
        play(one, two, eight, nine, shuffled = true)
        choose(AfterQueue.Repeat)
        val order = queued()
        val heard = mutableListOf(current())
        advanceUntil("two rounds", 400_000) {
            if (current() != heard.last()) heard += current()
            heard.size == 9
        }

        assertEquals(order + order + order.first(), heard)
        assertEquals(order, queued())
        assertEquals(AfterQueue.Repeat, choice)
    }

    @Test
    fun `repeats a shuffled queue in the same order`() = repeatedTwice(0)

    @Test
    fun `repeats a shuffled queue in the same order through crossfades`() = repeatedTwice(6)

    @Test
    fun `repeats a queue of one song`() {
        start(one)
        setCrossfade(6)
        play(one)
        choose(AfterQueue.Repeat)

        advance(100_000)

        assertEquals(listOf("one"), soundingSongs().distinct())
    }

    @Test
    fun `stops adding songs to a radio that is repeated`() {
        start(one, two, three, four, five, six, seven, eight, nine)
        controller.playRadio(listOf(song(one), song(two)), RadioOrigin.OfSong(song(one).id), name = null)
        await("the radio") { current() == "one" }
        advanceUntil("the radio to grow", 5_000) { queued().size > 2 }

        controller.stopRadio()
        choose(AfterQueue.Repeat)
        val size = queued().size
        val order = queued()
        toTheLastSong()
        controller.seekToNext()
        advance(500)

        assertEquals(size, queued().size)
        assertEquals(order.first(), current())
    }

    @Test
    fun `restarts the first song with previous while repeating`() {
        start(one, two)
        play(one, two)
        choose(AfterQueue.Repeat)
        advance(5_000)

        controller.seekToPrevious()
        advance(500)

        assertEquals("one", current())
        assertTrue(controller.currentPosition < 2_000)
    }

    @Test
    fun `stops a repeated queue where every song fails`() {
        Bench.bad += listOf(one, two, three).map { it.path }
        start(one, two, three)
        controller.playQueue(listOf(one, two, three).map(::song), song(one), name = null)
        choose(AfterQueue.Repeat)

        advance(20_000)

        assertEquals(3, notices.size)
        assertEquals(emptyList<String>(), soundingSongs())
    }

    @Test
    fun `stops a repeated song that breaks once it sounds`() {
        start(one)
        play(one)
        choose(AfterQueue.Repeat)

        Bench.renderers[0].breaking = one.path
        advance(10_000)

        assertEquals(1, notices.size)
        assertEquals(emptyList<String>(), soundingSongs())
    }

    @Test
    fun `goes on after a last song that fails`() {
        Bench.bad += five.path
        start(three, four, five, six, seven)
        play(three, five, from = three)
        choose(AfterQueue.RandomAlbum)

        controller.seekToNext()

        advanceUntil("the other album") { current() == "six" }
        assertEquals(1, notices.size)
    }

    @Test
    fun `starts Stop on another queue`() {
        start(one, two)
        play(one)
        choose(AfterQueue.Repeat)

        play(two)

        assertEquals(AfterQueue.Stop, choice)
        assertEquals(Player.REPEAT_MODE_OFF, controller.repeatMode)
    }

    @Test
    fun `brings the choice back with the last queue, without the songs it brought`() {
        start(one, three, four)
        play(four)
        choose(AfterQueue.Album)
        queueSize(3)
        controller.pause()
        await("the choice to be saved") { savedQueue()?.atEnd == AfterQueue.Album }
        assertEquals(listOf(four.path), savedQueue()!!.paths)
        stopService()
        app.nowPlaying.value = null
        app.afterQueue.value = AfterQueue.Stop
        Bench.current = FakeClock(SystemClock.uptimeMillis())

        start()

        await("the album to be brought again") {
            advance(10)
            app.nowPlaying.value?.queue?.size == 3
        }
        assertEquals(AfterQueue.Album, choice)
        assertEquals(listOf("four", "three", "four"), queued())
    }

    private fun moved(shuffled: Boolean) {
        start(three, four, five, six)
        play(three, four, five, six, from = three, shuffled = shuffled)
        advance(3_000)
        val before = queued()
        val order = nowPlaying.order

        controller.moveMediaItem(order[3], order[1])
        advance(500)

        assertEquals(listOf(before[0], before[3], before[1], before[2]), queued())
        assertEquals(listOf("three"), soundingSongs())
        assertTrue(controller.currentPosition >= 3_000)
        controller.shuffleModeEnabled = false
        advance(500)
        if (shuffled) assertEquals(listOf("three", "four", "five", "six"), queued())
    }

    @Test
    fun `moves a song without cutting the one that sounds`() = moved(false)

    @Test
    fun `moves a song of a shuffled queue and keeps the first order behind it`() = moved(true)

    @Test
    fun `jumps to a song and goes back through those jumped over`() {
        start(one, two, eight, nine)
        play(one, two, eight, nine, shuffled = true)
        val order = queued()

        controller.jumpTo(nowPlaying.order[2])
        advance(1_000)
        assertEquals(listOf(order[2]), soundingSongs())

        controller.seekToPrevious()
        advance(500)
        assertEquals(order[1], current())
    }

    private fun long(): Array<Made> {
        val songs = Array(350) { Made("song %03d".format(it)) }
        app.loadSpeeds.measured(100, PART_BUDGET_MS)
        start(*songs)
        return songs
    }

    private fun names(songs: Array<Made>) = songs.map { it.name }

    @Test
    fun `loads a long queue in parts and ends with all of it in its order`() {
        val songs = long()

        play(*songs, from = songs[200])
        advanceUntil("the whole queue") { controller.mediaItemCount == songs.size }

        assertEquals(names(songs), queued())
        assertEquals("song 200", current())
        advanceUntil("the queue to be saved", 30_000) { savedQueue()?.paths == songs.map { it.path } }
    }

    @Test
    fun `shuffles the whole of a long queue`() {
        val songs = long()

        play(*songs, from = songs[5], shuffled = true)
        advanceUntil("the whole queue") { controller.mediaItemCount == songs.size }

        assertEquals("song 005", queued().first())
        assertEquals(names(songs).toSet(), queued().toSet())
        assertEquals(songs.size, queued().size)
        controller.shuffleModeEnabled = false
        advance(500)
        assertEquals(names(songs), queued())
    }

    @Test
    fun `keeps a song added while the queue is loading after all of it`() {
        val songs = long()

        controller.playQueue(songs.map(::song), song(songs[0]), name = null)
        controller.addToQueue(listOf(song(songs[7])))
        advanceUntil("the whole queue") { app.nowPlaying.value?.queue?.size == songs.size + 1 }

        assertEquals(names(songs) + "song 007", queued())
    }
}
