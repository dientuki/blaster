// Defends against an edit of the queue that changes what sounds, its order or what comes back, with no error anywhere.
package com.dientuki.blaster

import java.time.Duration
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf

private val one = Made("one", album = "First", artist = "Nina")
private val two = Made("two", album = "First", artist = "Nina")
private val three = Made("three", album = "First", artist = "Nina")
private val four = Made("four", album = "First", artist = "Nina")
private val five = Made("five", album = "First", artist = "Nina")
private val other = Made("other", album = "Second", artist = "Nina")
private val another = Made("another", album = "Second", artist = "Nina")
private val gone = Made("gone", volume = BENCH_CARD)
private val many = (1..12).map { Made("song $it") }.toTypedArray()

class PlaybackEditTest : PlaybackBench() {
    private val editor get() = app.queueEditor.value!!

    private fun takeOut(title: String) {
        val playing = app.nowPlaying.value!!
        val turn = playing.queue.indexOfFirst { it.title == title }
        editor.takeOut(playing.order[turn], playing.queue[turn].id)
        idle()
    }

    private fun clear() {
        editor.clear()
        idle()
    }

    private fun undo() {
        editor.undo()
        idle()
    }

    private fun shuffle(on: Boolean) {
        controller.shuffleModeEnabled = on
        await("shuffle $on") { app.nowPlaying.value!!.shuffled == on }
    }

    @Test
    fun `a song taken out is gone from both orders, and undoing puts it back in both`() {
        start(one, two, three, four, five)
        play(one, two, three, four, five, shuffled = true)
        advance(500)
        val shuffled = queued()
        val gone = shuffled[2]

        takeOut(gone)
        advance(500)

        assertEquals(shuffled - gone, queued())
        assertEquals(listOf("one"), soundingSongs())
        undo()
        advance(500)
        assertEquals(shuffled, queued())
        takeOut(gone)
        shuffle(false)
        assertEquals(listOf("one", "two", "three", "four", "five") - gone, queued())
    }

    @Test
    fun `without shuffle the music goes on and next skips the song taken out`() {
        start(one, two, three)
        play(one, two, three)
        advance(3_000)

        takeOut("two")
        advance(500)

        assertTrue(controller.currentPosition >= 3_000)
        assertEquals(listOf("one", "three"), queued())
        controller.seekToNext()
        await("three") { current() == "three" }
    }

    @Test
    fun `the current song and a song that is no longer at that place are not taken out`() {
        start(one, two, three)
        play(one, two, three)

        editor.takeOut(0, song(one).id)
        editor.takeOut(1, song(three).id)
        idle()

        assertEquals(listOf("one", "two", "three"), queued())
        assertNull(editor.offer.value)
    }

    @Test
    fun `of a song that is twice only the one swiped goes`() {
        start(one, two, three)
        play(one, two, three)
        controller.addToQueue(listOf(song(two)))
        await("the second two") { queued().size == 4 }

        editor.takeOut(3, song(two).id)
        idle()

        assertEquals(listOf("one", "two", "three"), queued())
    }

    @Test
    fun `a song the music has passed comes back right after the current one`() {
        start(one, two, three, four)
        play(one, two, three, four)
        takeOut("two")
        controller.seekToNext()
        await("three") { current() == "three" }

        undo()

        assertEquals(listOf("one", "three", "two", "four"), queued())
    }

    @Test
    fun `a greyed song is taken out and the rest stay`() {
        start(one, gone, two)
        play(one, two)
        controller.addToQueue(listOf(song(gone)))
        await("three songs") { queued().size == 3 }

        takeOut("gone")

        assertEquals(listOf("one", "two"), queued())
    }

    @Test
    fun `taking out the next song before a crossfade fades into the one after`() {
        start(one, two, three)
        setCrossfade(6)
        play(one, two, three)
        advance(20_000)

        takeOut("two")

        advanceUntil("the fade to end") { current() == "three" && soundsAlone("three") }
    }

    @Test
    fun `taking out a song in the middle of a crossfade does not cut it`() {
        start(one, two, three)
        setCrossfade(6)
        play(one, two, three)
        advanceUntil("the fade") { app.crossfading.value != null }

        takeOut("three")
        advance(200)

        assertEquals(2, soundingSongs().size)
        assertEquals(listOf("one", "two"), queued())
    }

    @Test
    fun `the offer to undo ends in 8 seconds, with another change and with another queue`() {
        start(*many)
        play(*many)

        takeOut("song 2")
        later(UNDO_MS - 100)
        assertTrue(editor.offer.value != null)
        later(200)
        assertNull(editor.offer.value)
        takeOut("song 3")
        controller.addToQueue(listOf(song(many[1])))
        await("the offer to end") { editor.offer.value == null }
        takeOut("song 4")
        play(many[0], many[1])
        assertNull(editor.offer.value)
    }

    private fun later(ms: Long) {
        shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
    }

    @Test
    fun `a radio goes on after a song is taken out with five left, and never brings it back`() {
        start(*many)
        controller.playRadio(many.take(7).map(::song), RadioOrigin.OfSong(song(many[0]).id), name = QueueName.Radio("song 1"))
        await("the radio") { app.nowPlaying.value?.radio == true && soundingSongs().size == 1 }

        takeOut("song 3")

        await("more songs") { controller.mediaItemCount > 6 }
        assertFalse("song 3" in queued())
        assertEquals(setOf(many[2].path), editor.takenOut)
        assertTrue(editor.offer.value != null)
        await("the radio to be saved") { savedQueue()?.takenOut == setOf(many[2].path) }
        controller.pause()
        advance(500)
        stopService()
        app.nowPlaying.value = null

        start()
        await("the queue") { app.nowPlaying.value != null && controller.mediaItemCount > 0 }

        assertEquals(setOf(many[2].path), editor.takenOut)
        assertEquals(QueueName.Radio("song 1"), app.nowPlaying.value!!.name)
    }

    @Test
    fun `a brought song taken out is not brought again, and undoing keeps the count of brought songs`() {
        start(one, two, other, another)
        play(one, two)
        app.afterQueue.value = AfterQueue.RandomAlbum
        controller.seekToNext()
        await("the other album") { queued().size == 4 }

        takeOut("another")
        advance(500)
        assertEquals(listOf("one", "two", "other"), queued())
        undo()
        advance(500)

        assertEquals(listOf("one", "two", "other", "another"), queued())
        assertEquals(listOf(one.path, two.path), savedQueue()!!.paths)
    }

    @Test
    fun `another queue empties the songs taken out`() {
        start(*many)
        controller.playRadio(many.take(7).map(::song), RadioOrigin.OfSong(song(many[0]).id), name = null)
        await("the radio") { app.nowPlaying.value?.radio == true }
        takeOut("song 3")

        play(many[0], many[1])

        assertEquals(emptySet<String>(), editor.takenOut)
    }

    @Test
    fun `clearing leaves the current song, chooses Stop and can be undone`() {
        start(one, two, three, four)
        play(one, two, three, four, from = two, name = QueueName.Own("First"))
        app.afterQueue.value = AfterQueue.Repeat
        advance(3_000)

        clear()
        advance(500)

        assertEquals(listOf("one", "two"), queued())
        assertEquals(AfterQueue.Stop, app.afterQueue.value)
        assertEquals(listOf("two"), soundingSongs())
        assertEquals(QueueName.Own("First"), app.nowPlaying.value!!.name)
        assertTrue(editor.offer.value!!.cleared)
        undo()
        advance(500)
        assertEquals(listOf("one", "two", "three", "four"), queued())
        assertEquals("two", current())
        assertEquals(AfterQueue.Repeat, app.afterQueue.value)
        assertEquals(listOf("two"), soundingSongs())
        assertTrue(controller.currentPosition >= 3_000)
    }

    @Test
    fun `clearing a shuffled queue keeps what was heard, and undoing brings back the order`() {
        start(*many)
        play(*many, shuffled = true)
        controller.seekToNext()
        controller.seekToNext()
        await("the third song") { app.nowPlaying.value!!.index == 2 }
        val before = queued()

        clear()

        assertEquals(before.take(3), queued())
        undo()
        assertEquals(before, queued())
        assertEquals(before[2], current())
        assertTrue(app.nowPlaying.value!!.shuffled)
    }

    @Test
    fun `clearing a radio stops it, and undoing brings the radio back`() {
        start(*many)
        val origin = RadioOrigin.OfSong(song(many[0]).id)
        controller.playRadio(many.take(7).map(::song), origin, name = QueueName.Radio("song 1"))
        await("the radio") { app.nowPlaying.value?.radio == true && soundingSongs().size == 1 }

        clear()
        advance(2_000)

        assertEquals(listOf("song 1"), queued())
        assertFalse(app.nowPlaying.value!!.radio)
        assertEquals(QueueName.Radio("song 1"), app.nowPlaying.value!!.name)
        undo()
        await("the radio again") { app.nowPlaying.value!!.radio && queued().size >= 7 }
        assertEquals(origin, controller.radio)
    }

    @Test
    fun `clearing with Random album takes back what was brought and undoing brings the choice back`() {
        start(one, two, other)
        play(one, two)
        app.afterQueue.value = AfterQueue.RandomAlbum
        advance(500)

        clear()

        assertEquals(listOf("one"), queued())
        assertEquals(AfterQueue.Stop, app.afterQueue.value)
        undo()
        assertEquals(listOf("one", "two"), queued())
        assertEquals(AfterQueue.RandomAlbum, app.afterQueue.value)
    }

    @Test
    fun `on the last song with Repeat clearing only chooses Stop`() {
        start(one, two)
        play(one, two, from = two)
        app.afterQueue.value = AfterQueue.Repeat
        advance(500)

        clear()

        assertEquals(listOf("one", "two"), queued())
        assertEquals(AfterQueue.Stop, app.afterQueue.value)
    }

    @Test
    fun `the total is the same while the queue loads, and clearing and undoing bring all of it`() {
        val songs = (1..700).map { Made("part $it") }.toTypedArray()
        start(*songs)
        setVolume(0)
        controller.playQueue(songs.map(::song), song(songs[0]), name = QueueName.Tracks)
        await("the first part") { app.nowPlaying.value != null }
        val playing = app.nowPlaying.value!!
        assertTrue(playing.missing > 0)
        assertEquals(700, playing.queue.size + playing.missing)

        clear()
        advance(2_000)
        assertEquals(1, controller.mediaItemCount)
        undo()
        await("the whole queue") { queued().size == 700 }

        assertEquals(songs.map { it.name }, queued())
        assertEquals(0, app.nowPlaying.value!!.missing)
    }

    @Test
    fun `the name stays after the radio stops, a move, a crossfade and ending the service`() {
        start(*many)
        setCrossfade(6)
        controller.playRadio(many.take(7).map(::song), RadioOrigin.OfSong(song(many[0]).id), name = QueueName.Radio("song 1"))
        await("the radio") { app.nowPlaying.value?.radio == true && soundingSongs().size == 1 }

        controller.stopRadio()
        controller.moveMediaItem(3, 4)
        advanceUntil("the fade to end") { app.nowPlaying.value!!.index == 1 && app.crossfading.value == null }
        assertEquals(QueueName.Radio("song 1"), app.nowPlaying.value!!.name)
        await("the name to be saved") { savedQueue()?.name == QueueName.Radio("song 1") && savedQueue()?.place == 1 }
        controller.pause()
        advance(500)
        stopService()
        app.nowPlaying.value = null

        start()
        await("the queue") { app.nowPlaying.value != null && controller.mediaItemCount == 7 }

        assertEquals(QueueName.Radio("song 1"), app.nowPlaying.value!!.name)
        play(many[0], many[1])
        assertNull(app.nowPlaying.value!!.name)
    }

    @Test
    fun `saving keeps the order it sounds in, a greyed song, and each song once`() {
        start(one, gone, two, three)
        play(one, two, three)
        controller.addToQueue(listOf(song(gone), song(two)))
        controller.moveMediaItem(2, 1)
        controller.seekToNext()
        controller.seekToNext()
        await("the third song") { app.nowPlaying.value!!.index == 2 }

        val saved = app.scope.async { editor.save("Kept") }
        await("the save") { saved.isCompleted }
        await("the notice") { Notice.QueueSaved("Kept") in notices }
        await("the playlist") { app.playlists.all.value?.size == 1 }

        assertEquals(listOf(one.path, three.path, two.path, gone.path), app.playlists.all.value!!.single().paths)
        assertEquals(listOf("one", "three", "two", "gone", "two"), queued())
    }

    @Test
    fun `a save that fails says so and leaves no playlist and the same queue`() {
        start(one, two)
        play(one, two)
        val first = app.scope.async { editor.save("Kept") }
        await("the first save") { first.isCompleted }
        await("the playlist") { app.playlists.all.value?.size == 1 }

        val second = app.scope.async { editor.save("KEPT") }
        await("the second save") { second.isCompleted }

        assertEquals(false, second.getCompleted())
        await("the notice") { Notice.PlaylistSaveFailed in notices }
        assertEquals(listOf("Kept"), app.playlists.all.value!!.map { it.name })
        assertEquals(listOf("one", "two"), queued())
    }
}
