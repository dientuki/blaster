// Defends against a queue saved by halves, brought back wrong or replaced without being asked.
package com.dientuki.blaster

import androidx.media3.common.MediaItem
import java.util.concurrent.CountDownLatch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val one = Made("one")
private val two = Made("two")
private val three = Made("three")
private val four = Made("four")
private val five = Made("five")
private val many = (1..10).map { Made("song $it") }.toTypedArray()

class PlaybackQueueTest : PlaybackBench() {
    @Test
    fun `the last queue is brought back paused with its order, song, position and mark`() {
        start(one, two, three, four)
        play(one, two, three, four, from = two, shuffled = true, kind = QueueKind.Playlist)
        advance(6_000)
        controller.pause()
        await("the pause to be saved") { savedQueue()?.positionMs?.let { it >= 5_900 } == true }
        val before = app.nowPlaying.value!!
        val saved = savedQueue()!!
        stopService()
        app.nowPlaying.value = null

        start()
        await("the queue") { app.nowPlaying.value?.queue?.size == 4 }
        advance(3_000)

        assertEquals(before.copy(playing = false), app.nowPlaying.value)
        assertEquals(emptyList<String>(), soundingSongs())
        assertEquals(saved.positionMs, controller.currentPosition)
        assertEquals(saved, savedQueue())
        controller.play()
        advance(1_000)
        assertEquals(listOf("two"), soundingSongs())
    }

    @Test
    fun `a radio is brought back as a radio`() {
        start(*many)
        controller.playRadio(many.take(7).map(::song), RadioOrigin.OfSong(song(many[0]).id), name = null)
        await("the radio to be saved") { savedQueue()?.kind == QueueKind.SongRadio }
        controller.pause()
        advance(500)
        stopService()
        app.nowPlaying.value = null

        start()
        await("the queue") { app.nowPlaying.value != null && controller.mediaItemCount == 7 }

        assertTrue(app.nowPlaying.value!!.radio)
        assertEquals(RadioOrigin.OfSong(song(many[0]).id), controller.radio)
    }

    @Test
    fun `a queue chosen while the last one is being read is kept`() {
        library(one, two, three)
        save(SavedQueue(listOf(one.path, "$BENCH_PHONE:Music/lost.opus"), listOf(0, 1), 0, 4_000, false, QueueKind.Ordinary))
        val listing = CountDownLatch(1)
        FakeDocuments.listing = listing
        app.scanner.request()
        await("the scan") { app.scanner.status.value !is ScanStatus.Idle }
        start()

        play(two, three)
        listing.countDown()
        await("the scan to end") { app.scanner.status.value is ScanStatus.Idle }
        advance(1_000)

        assertEquals(listOf("two", "three"), queued())
        assertEquals(listOf("two"), soundingSongs())
    }

    @Test
    fun `play with nothing to remember ends without a crash`() {
        start(one)

        controller.play()
        advance(2_000)

        assertNull(app.nowPlaying.value)
        assertEquals(0, controller.mediaItemCount)
        assertEquals(emptyList<String>(), soundingSongs())
    }

    @Test
    fun `a whole queue is what is saved, also while another is loaded`() {
        start(one, two, three, four, five)
        play(one, two)
        await("the first queue") { savedQueue()?.paths?.size == 2 }

        controller.playQueue(listOf(song(three), song(four), song(five)), song(three), name = null)
        repeat(50) {
            advance(10)
            val saved = savedQueue()!!
            assertTrue(saved.paths in listOf(listOf(one.path, two.path), listOf(three.path, four.path, five.path)))
        }
        await("the second queue") { savedQueue()?.paths?.size == 3 }
    }

    @Test
    fun `the position is saved while a song plays`() {
        start(one, two)
        play(one, two)

        advance(6_000)
        await("a position") { savedQueue()!!.positionMs >= 5_000 }
        advance(5_000)
        await("a later position") { savedQueue()!!.positionMs >= 10_000 }
    }

    @Test
    fun `after a crossfade the incoming song is the one kept`() {
        start(one, two)
        setCrossfade(6)
        play(one, two)

        advanceUntil("the fade to end") { current() == "two" && soundsAlone("two") }

        await("the incoming song") { savedQueue()?.place == 1 }
        assertEquals(listOf(one.path, two.path), savedQueue()!!.paths)
    }

    @Test
    fun `a radio adds songs when five are left`() {
        start(*many)
        startRadio()
        advance(1_000)
        assertEquals(7, controller.mediaItemCount)

        controller.seekToNext()

        await("more songs") { controller.mediaItemCount > 7 }
    }

    @Test
    fun `a radio adds songs after a crossfade`() {
        start(*many)
        setCrossfade(6)
        startRadio()

        advanceUntil("the fade to end") { app.crossfading.value == null && app.nowPlaying.value!!.index == 1 }

        await("more songs") { controller.mediaItemCount > 7 }
    }

    // Spec 047, REQ-13
    @Test
    fun `a decade radio goes on inside it, from the origin it had at the start`() {
        val songs = listOf("Rock" to 20, "Pop" to 8, "Metal" to 8, "Folk" to 7)
            .flatMap { (genre, count) -> (1..count).map { Made("$genre $it", genre = genre) } }
            .toTypedArray()
        start(*songs)
        controller.playRadio(songs.take(7).map(::song), RadioOrigin.OfDecade("2000"), name = null)
        await("the radio") { app.nowPlaying.value?.radio == true && soundingSongs().size == 1 }
        settle()
        repeat(3) { app.listens.add(songs.last().path) }
        settle()

        controller.seekToNext()

        await("more songs") { controller.mediaItemCount == songs.size }
        assertEquals(songs.takeLast(7).map { it.name }.toSet(), queued().takeLast(7).toSet())
    }

    @Test
    fun `the songs worked out for a radio that has since changed are thrown away`() {
        start(*many)
        startRadio()
        val busy = CountDownLatch(1)
        val workers = List(Runtime.getRuntime().availableProcessors().coerceAtLeast(2)) {
            CoroutineScope(Dispatchers.Default).launch { busy.await() }
        }

        controller.seekToNext()
        settle()
        assertEquals(7, controller.mediaItemCount)
        controller.removeMediaItem(6)
        idle()
        busy.countDown()
        settle()

        assertTrue(workers.all { it.isCompleted })
        assertEquals(6, controller.mediaItemCount)
    }

    private fun settle() = repeat(50) {
        idle()
        Thread.sleep(10)
    }

    @Test
    fun `play next and add to queue without shuffle go after the current song and at the end`() {
        start(one, two, three, four, five)
        play(one, two, three)

        controller.playNext(listOf(song(four)))
        controller.addToQueue(listOf(song(five)))
        advance(500)

        assertEquals(listOf("one", "four", "two", "three", "five"), queued())
    }

    @Test
    fun `play next and add to queue with shuffle go after the current song and at the end`() {
        start(one, two, three, four, five)
        play(one, two, three, shuffled = true)
        val before = queued()

        controller.playNext(listOf(song(four)))
        controller.addToQueue(listOf(song(five)))
        advance(500)

        assertEquals(listOf("one", "four") + before.drop(1) + "five", queued())
        assertTrue(app.nowPlaying.value!!.shuffled)
        assertFalse(app.nowPlaying.value!!.radio)
    }

    // Spec 046, NFR-3
    @Test
    fun `a long list is added at the end in parts, with and without shuffle`() {
        val long = longList()
        library(one, two, three, *long)
        for (shuffled in listOf(false, true)) {
            start()
            play(one, two, three, shuffled = shuffled)
            val before = queued()

            controller.addToQueue(long.map(::song))
            await("the whole queue") { app.nowPlaying.value?.queue?.size == 3 + long.size }

            assertEquals(before + long.map { it.name }, queued())
            assertEquals(0, app.nowPlaying.value!!.missing)
            stopService()
            app.nowPlaying.value = null
        }
    }

    @Test
    fun `a long list is played next in parts, with and without shuffle`() {
        val long = longList()
        library(one, two, three, *long)
        for (shuffled in listOf(false, true)) {
            start()
            play(one, two, three, shuffled = shuffled)
            val before = queued()

            controller.playNext(long.map(::song))
            await("the whole queue") { app.nowPlaying.value?.queue?.size == 3 + long.size }

            assertEquals(before.take(1) + long.map { it.name } + before.drop(1), queued())
            stopService()
            app.nowPlaying.value = null
        }
    }

    @Test
    fun `an edit finishes the adding first and a new queue drops it`() {
        val long = longList()
        start(one, two, three, *long)
        play(one, two, three)
        val player = running.sessions.single().player
        val items = long.map(::song).map { item(it) }

        player.addMediaItems(items)
        player.removeMediaItem(2)
        assertEquals(2 + long.size, player.mediaItemCount)

        player.setMediaItems(items.take(1), true)
        player.addMediaItems(items)
        player.setMediaItems(items.take(2), true)
        advance(500)
        assertEquals(2, player.mediaItemCount)
    }

    private fun longList() = (1..2_300).map { Made("long $it") }.toTypedArray()

    private fun item(song: Song) = MediaItem.Builder()
        .setMediaId(song.id)
        .setUri("content://made/${song.path}")
        .setTag(song)
        .build()

    private fun startRadio() {
        controller.playRadio(many.take(7).map(::song), RadioOrigin.OfSong(song(many[0]).id), name = null)
        await("the radio") { app.nowPlaying.value?.radio == true && soundingSongs().size == 1 }
    }
}
