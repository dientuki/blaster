// Defends against a timer that never acts, acts twice or starts music, all with no error.
package com.dientuki.blaster

import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowSystemClock

private val one = Made("one", genre = "Rock")
private val two = Made("two", genre = "Rock")
private val three = Made("three", genre = "Rock")
private val four = Made("four", genre = "Rock")
private val five = Made("five", album = "A", artist = "Band", genre = "Rock")
private val six = Made("six", album = "A", artist = "Band", genre = "Rock")
private val seven = Made("seven", album = "B", artist = "Other", genre = "Rock")

class PlaybackSleepTest : PlaybackBench() {
    private val timer get() = app.sleep.value
    private val card get() = controller.mediaMetadata.artist?.toString()

    private fun choose(sleep: Sleep?) {
        app.sleep.value = sleep
        idle()
    }

    private fun until(ms: Long) = Sleep.Until(15, SystemClock.elapsedRealtime() + ms)

    private fun sounding(vararg songs: Made = arrayOf(one, two, three, four), crossfade: Int = 0) {
        start(*songs)
        if (crossfade > 0) setCrossfade(crossfade)
        play(*songs)
        advanceUntil("the song to sound") { soundingSongs() == listOf(songs.first().name) }
        advance(500)
    }

    private fun assertSilent() {
        assertEquals(emptyList<String>(), soundingSongs())
        assertFalse(controller.playWhenReady)
    }

    private fun assertStaysSilent() {
        advance(3_000)
        assertSilent()
    }

    private fun level() = outputs[0].volume

    @Test
    fun `a time pauses with the fade out, and play sounds at its level`() {
        sounding()
        setFades(out = true, into = false, onOutput = false)
        choose(until(2_000))
        advance(1_900)
        assertEquals(listOf("one"), soundingSongs())

        advance(400)
        assertTrue(level() < 1f)
        advance(1_000)
        assertSilent()
        assertNull(timer)

        controller.play()
        advance(1_000)
        assertEquals(listOf("one"), soundingSongs())
        assertEquals(1f, level(), 0f)
    }

    @Test
    fun `a time with the fade out off cuts at once`() {
        sounding()
        setFades(out = false, into = false, onOutput = false)
        choose(until(2_000))
        advance(2_100)

        assertSilent()
        assertEquals(1f, level(), 0f)
    }

    @Test
    fun `a time pauses both songs of a crossfade`() {
        sounding(one, two, crossfade = 6)
        advanceUntil("both to sound") { soundingSongs().size == 2 }
        choose(until(1_000))
        advance(2_000)

        assertSilent()
    }

    @Test
    fun `a time that ends during a call leaves the music paused after it`() {
        sounding()
        setVolume(0)
        call(true)
        setVolume(3)
        choose(until(2_000))
        advance(3_000)
        call(false)
        advance(3_000)

        assertSilent()
        assertNull(timer)
    }

    @Test
    fun `the time goes on while paused and leaves the music paused`() {
        sounding()
        choose(until(2_000))
        controller.pause()
        advance(3_000)

        assertSilent()
        assertNull(timer)
    }

    @Test
    fun `a time that ends while waiting for sound ends the wait`() {
        sounding()
        setVolume(0)
        choose(until(2_000))
        advance(3_000)
        assertNull(timer)

        setVolume(3)
        advance(3_000)

        assertSilent()
        assertEquals(Player.PLAYBACK_SUPPRESSION_REASON_NONE, controller.playbackSuppressionReason)
    }

    @Test
    fun `a time over while the phone slept is closed before a play`() {
        sounding()
        controller.pause()
        idle()
        choose(until(600_000))
        ShadowSystemClock.simulateDeepSleep(Duration.ofHours(8))

        controller.play()
        idle()
        assertNull(timer)
        advance(3_000)

        assertEquals(listOf("one"), soundingSongs())
    }

    @Test
    fun `a time over while the phone slept ends a wait before it goes on`() {
        sounding()
        setVolume(0)
        choose(until(600_000))
        ShadowSystemClock.simulateDeepSleep(Duration.ofHours(8))

        setVolume(3)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
        idle()

        assertNull(timer)
        advance(3_000)
        assertSilent()
    }

    @Test
    fun `a time pauses a radio and a repeated queue`() {
        start(one, two, three, four)
        controller.playRadio(listOf(song(one), song(two)), RadioOrigin.OfSong(song(one).id), name = null)
        await("the radio") { current() == "one" }
        advance(500)
        choose(until(1_000))
        advance(2_000)
        assertSilent()

        app.afterQueue.value = AfterQueue.Repeat
        controller.stopRadio()
        controller.play()
        advance(500)
        choose(until(1_000))
        advance(2_000)
        assertSilent()
    }

    @Test
    fun `turned off or replaced, only the choice that stands acts`() {
        sounding()
        choose(until(1_000))
        choose(until(5_000))
        advance(2_000)
        assertEquals(listOf("one"), soundingSongs())

        choose(null)
        advance(5_000)
        assertEquals(listOf("one"), soundingSongs())
    }

    @Test
    fun `the timer ends with the music`() {
        sounding(one, two)
        choose(until(600_000))
        advanceUntil("the end") { controller.playbackState == Player.STATE_ENDED }
        idle()

        assertNull(timer)
    }

    @Test
    fun `the timer ends when the player is left with no song`() {
        sounding()
        choose(until(600_000))
        controller.clearMediaItems()
        advance(500)

        assertNull(timer)
    }

    private fun endOfSong(crossfade: Int) {
        sounding(crossfade = crossfade)
        choose(Sleep.SongEnd)
        advanceUntil("the pause") { !controller.playWhenReady }
        advance(500)

        assertSilent()
        assertNull(timer)
        assertEquals("one", current())
        assertTrue(first.currentPosition > 29_000)
        assertStaysSilent()

        controller.play()
        advanceUntil("the third song") { current() == "three" }
        advanceUntil("the fourth song") { current() == "four" }
        assertTrue(controller.playWhenReady)
    }

    @Test
    fun `end of the song pauses there, once`() = endOfSong(0)

    @Test
    fun `end of the song starts no crossfade, once`() = endOfSong(6)

    @Test
    fun `end of the song applies to the song changed to`() {
        sounding(crossfade = 6)
        choose(Sleep.SongEnd)
        controller.seekToNext()
        advanceUntil("the pause") { !controller.playWhenReady }
        advance(500)

        assertEquals("two", current())
        assertSilent()
    }

    @Test
    fun `end of the song turned off pauses nothing`() {
        sounding()
        choose(Sleep.SongEnd)
        choose(null)
        advanceUntil("the next song") { current() == "two" }

        assertTrue(controller.playWhenReady)
    }

    @Test
    fun `end of the song stops a repeated song`() {
        sounding(one)
        app.afterQueue.value = AfterQueue.Repeat
        idle()
        choose(Sleep.SongEnd)
        advanceUntil("the pause") { !controller.playWhenReady }

        assertStaysSilent()
        assertNull(timer)
    }

    private fun endOfQueue(chosen: AfterQueue, crossfade: Int = 0) {
        start(five, six, seven)
        if (crossfade > 0) setCrossfade(crossfade)
        play(five, seven)
        app.afterQueue.value = chosen
        idle()
        choose(Sleep.QueueEnd)
        advanceUntil("the pause") { !controller.playWhenReady }
        idle()

        assertNull(timer)
        assertEquals("seven", current())
        assertEquals(chosen, app.afterQueue.value)
        assertStaysSilent()
    }

    @Test
    fun `end of the queue pauses with Stop`() = endOfQueue(AfterQueue.Stop)

    @Test
    fun `end of the queue repeats nothing`() = endOfQueue(AfterQueue.Repeat, crossfade = 6)

    @Test
    fun `end of the queue adds no album`() = endOfQueue(AfterQueue.Album)

    @Test
    fun `end of the queue adds no random album`() = endOfQueue(AfterQueue.RandomAlbum)

    @Test
    fun `end of the queue takes back an album brought, and brings it again when turned off`() {
        start(five, six, seven)
        play(seven)
        app.afterQueue.value = AfterQueue.RandomAlbum
        advanceUntil("the album") { queued().size == 3 }

        choose(Sleep.QueueEnd)
        advance(500)
        assertEquals(listOf("seven"), queued())

        choose(null)
        advanceUntil("the album again") { queued().size == 3 }
    }

    @Test
    fun `end of the queue adds nothing to a radio, which goes on when turned off`() {
        start(one, two, three, four, five, six, seven)
        choose(Sleep.QueueEnd)
        controller.playRadio(listOf(song(one), song(two)), RadioOrigin.OfSong(song(one).id), name = null)
        await("the radio") { current() == "one" }
        controller.seekToNext()
        advance(1_000)
        Thread.sleep(200)
        idle()
        assertEquals(2, queued().size)

        choose(null)
        await("the radio to grow") { queued().size > 2 }
    }

    @Test
    fun `end of the queue waits for a song added and for another queue`() {
        sounding(one, two)
        choose(Sleep.QueueEnd)
        controller.addToQueue(listOf(song(two)))
        await("the song added") { queued().size == 3 }
        controller.playQueue(listOf(song(two), song(one)), song(two), name = null)
        await("the other queue") { current() == "two" }
        advanceUntil("the pause") { !controller.playWhenReady }
        idle()

        assertEquals("one", current())
        assertNull(timer)
    }

    @Test
    fun `a last song that fails ends the timer and starts nothing`() {
        sounding(one, two)
        app.afterQueue.value = AfterQueue.Repeat
        Bench.bad += two.path
        controller.play()
        choose(Sleep.QueueEnd)
        controller.seekToNext()
        advanceUntil("the timer to end") { timer == null }

        assertStaysSilent()
    }

    @Test
    fun `the card says what is left after the artist, and the screens do not`() {
        sounding(one, two, three)
        choose(until(120_000))
        advance(100)
        assertEquals("Artist one · 2 min", card)
        assertEquals(listOf("Artist one"), app.nowPlaying.value!!.song.artists)

        advance(61_000)
        assertTrue(card!!.endsWith("1 min"))

        choose(null)
        advance(100)
        assertEquals("Artist ${current()}", card)
    }

    @Test
    fun `the card follows the songs left, through a crossfade`() {
        sounding(one, two, three, crossfade = 6)
        choose(Sleep.QueueEnd)
        advance(100)
        assertEquals("Artist one · 3 songs", card)

        controller.seekToNext()
        advance(500)
        assertEquals("Artist two · 2 songs", card)

        advanceUntil("the third song") { current() == "three" }
        advance(500)
        assertEquals("Artist three · This song", card)

        advanceUntil("the pause") { !controller.playWhenReady }
        advance(500)
        assertEquals("Artist three", card)
    }

    @Test
    fun `the card is told only when the text differs`() {
        sounding()
        var told = 0
        controller.addListener(object : Player.Listener {
            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                told++
            }
        })
        choose(until(600_000))
        advance(500)
        val after = told
        advance(5_000)

        assertEquals(after, told)
    }

    @Test
    fun `a play key after the time is over only plays`() {
        sounding()
        choose(until(1_000))
        advance(2_000)
        assertSilent()
        running.press(KeyEvent.KEYCODE_MEDIA_PLAY)
        advance(3_000)

        assertEquals(listOf("one"), soundingSongs())
        assertNull(timer)
    }
}
