// Defends against music that keeps going unheard, starts by itself or stays quiet after the phone was silent.
package com.dientuki.blaster

import android.media.AudioManager
import android.os.Looper
import android.view.KeyEvent
import androidx.media3.common.Player
import androidx.media3.common.util.Util
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf

private val one = Made("one")
private val two = Made("two")
private val three = Made("three")

private const val SETTLED_MS = 1_000L

class PlaybackSoundTest : PlaybackBench() {
    @Test
    fun `volume to zero pauses and volume back goes on from the same place`() {
        sounding()
        setVolume(0)
        assertWaiting()
        val at = first.currentPosition
        advance(5_000)
        assertEquals(at, first.currentPosition)

        setVolume(3)
        advance(SETTLED_MS)

        assertEquals(listOf("one"), soundingSongs())
        assertTrue(first.currentPosition >= at)
        assertEquals(true, app.nowPlaying.value?.playing)
    }

    @Test
    fun `muting pauses as volume zero does`() {
        sounding()
        mute(true)
        assertWaiting()
        mute(false)
        advance(SETTLED_MS)
        assertEquals(listOf("one"), soundingSongs())
    }

    @Test
    fun `music that the user paused stays paused`() {
        sounding()
        controller.pause()
        idle()
        setVolume(0)
        setVolume(3)
        advance(SETTLED_MS)

        assertEquals(emptyList<String>(), soundingSongs())
        assertFalse(controller.playWhenReady)
        assertEquals(emptyList<Notice>(), notices)
    }

    @Test
    fun `a queue that waits brings back the mini player that a long pause took away`() {
        sounding()
        controller.pause()
        idle()
        shadowOf(Looper.getMainLooper()).idleFor(61, TimeUnit.SECONDS)
        assertFalse(app.miniPlayerVisible.value)

        setVolume(0)
        controller.playQueue(listOf(song(two), song(three)), song(two), false, QueueKind.Ordinary, name = null)
        await("the wait") { controller.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE }
        advance(100)

        assertTrue(app.miniPlayerVisible.value)
    }

    @Test
    fun `play without sound waits, says why each time, and starts with sound`() {
        start(one, two)
        setVolume(0)
        controller.playQueue(listOf(song(one), song(two)), song(one), false, QueueKind.Ordinary, name = null)
        await("the wait") { controller.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE }
        advance(1_000)
        assertWaiting()
        assertEquals(listOf<Notice>(Notice.NoSound), notices)

        Util.handlePlayPauseButtonAction(controller)
        advance(500)
        assertWaiting()
        assertEquals(listOf<Notice>(Notice.NoSound, Notice.NoSound), notices)

        setVolume(3)
        advance(SETTLED_MS)
        assertEquals(listOf("one"), soundingSongs())
    }

    @Test
    fun `next without sound changes the song and waits`() {
        sounding()
        setVolume(0)
        controller.seekToNext()
        advance(500)

        assertEquals("two", current())
        assertWaiting()
        assertEquals(listOf<Notice>(Notice.NoSound), notices)

        setVolume(3)
        advance(SETTLED_MS)
        assertEquals(listOf("two"), soundingSongs())
    }

    @Test
    fun `a pause ends the wait`() {
        sounding()
        setVolume(0)
        controller.pause()
        advance(500)
        setVolume(3)
        advance(SETTLED_MS)

        assertFalse(controller.playWhenReady)
        assertEquals(Player.PLAYBACK_SUPPRESSION_REASON_NONE, controller.playbackSuppressionReason)
        assertEquals(emptyList<String>(), soundingSongs())
    }

    @Test
    fun `the play and pause button of headphones plays while waiting`() {
        sounding()
        setVolume(0)
        for (key in listOf(KeyEvent.KEYCODE_HEADSETHOOK, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)) {
            running.press(key)
            advance(1_000)
            assertWaiting()
        }

        setVolume(3)
        advance(SETTLED_MS)
        assertEquals(listOf("one"), soundingSongs())
    }

    @Test
    fun `the pause key ends the wait`() {
        sounding()
        setVolume(0)
        running.press(KeyEvent.KEYCODE_MEDIA_PAUSE)
        advance(1_000)

        assertFalse(controller.playWhenReady)
    }

    @Test
    fun `headphones with volume make waiting music go on, and start nothing paused`() {
        sounding()
        setVolume(0)
        volumeWithoutNotice(4)
        connect()
        advance(SETTLED_MS)
        assertEquals(listOf("one"), soundingSongs())

        controller.pause()
        idle()
        connect()
        advance(3_000)
        assertEquals(emptyList<String>(), soundingSongs())
    }

    @Test
    fun `disconnecting headphones ends the wait with nothing through the speaker`() {
        sounding()
        val headphones = connect()
        setVolume(0)
        volumeWithoutNotice(5)
        disconnect(headphones)
        advance(3_000)

        assertEquals(emptyList<String>(), soundingSongs())
        assertFalse(controller.playWhenReady)
    }

    @Test
    fun `another app sounding when the sound comes back keeps it`() {
        sounding()
        setVolume(0)
        otherAppPlays(true)
        setVolume(3)
        advance(SETTLED_MS)
        otherAppPlays(false)
        setVolume(4)
        advance(SETTLED_MS)

        assertEquals(emptyList<String>(), soundingSongs())
        assertFalse(controller.playWhenReady)
    }

    @Test
    fun `during a call the music waits until the call ends`() {
        sounding()
        setVolume(0)
        call(true)
        setVolume(3)
        advance(5_000)
        assertEquals(emptyList<String>(), soundingSongs())
        assertTrue(controller.playWhenReady)

        call(false)
        advance(2_000)
        assertEquals(listOf("one"), soundingSongs())
    }

    @Test
    fun `waiting keeps the service beyond the time a pause would and when the app is swiped away`() {
        sounding()
        setVolume(0)
        advance(500)
        shadowOf(Looper.getMainLooper()).idleFor(11, TimeUnit.MINUTES)
        assertFalse(shadowOf(running).isForegroundStopped)

        running.onTaskRemoved(null)
        idle()
        assertFalse(shadowOf(running).isStoppedBySelf)
        assertWaiting()
    }

    @Test
    fun `a pause by the user still lets the service go after its time`() {
        sounding()
        controller.pause()
        idle()
        shadowOf(Looper.getMainLooper()).idleFor(11, TimeUnit.MINUTES)
        assertTrue(shadowOf(running).isForegroundStopped)
    }

    @Test
    fun `a play key with Blaster closed waits too`() {
        library(one)
        save(SavedQueue(listOf(one.path), listOf(0), 0, 0, false, QueueKind.Ordinary))
        volumeWithoutNotice(0)
        val service = startService()

        service.press(KeyEvent.KEYCODE_MEDIA_PLAY)
        await("the queue") { Bench.players.firstOrNull()?.playbackState == Player.STATE_READY }
        advance(2_000)
        assertEquals(emptyList<String>(), soundingSongs())
        assertEquals(false, app.nowPlaying.value?.playing)

        setVolume(3)
        advance(SETTLED_MS)
        assertEquals(listOf("one"), soundingSongs())
    }

    @Test
    fun `the fade out shows the pause at once and takes its time`() {
        sounding()
        setFades(out = true, into = false, onOutput = false)
        controller.pause()
        advance(200)

        assertFalse(controller.playWhenReady)
        assertEquals(false, app.nowPlaying.value?.playing)
        assertEquals(listOf("one"), soundingSongs())
        assertTrue(level() in 0.3f..0.7f)

        advance(400)
        assertEquals(emptyList<String>(), soundingSongs())
    }

    @Test
    fun `the fade in takes twice as long and ends at the level of the song`() {
        sounding()
        setFades(out = false, into = true, onOutput = false)
        controller.pause()
        advance(100)
        controller.play()
        advance(400)
        assertTrue(level() in 0.3f..0.7f)

        advance(600)
        assertEquals(1f, level(), 0f)
    }

    @Test
    fun `play during a fade out goes on from the level heard`() {
        sounding()
        setFades(out = true, into = false, onOutput = false)
        controller.pause()
        advance(200)
        controller.play()
        advance(40)

        assertTrue(level() in 0.3f..0.8f)
        advance(1_000)
        assertEquals(1f, level(), 0f)
        assertEquals(listOf("one"), soundingSongs())
    }

    @Test
    fun `pause during a fade in goes down from the level heard`() {
        sounding()
        setFades(out = true, into = true, onOutput = false)
        controller.pause()
        advance(600)
        controller.play()
        advance(300)
        val heard = level()
        controller.pause()
        advance(40)

        assertTrue(level() <= heard)
        assertTrue(level() > 0f)
        advance(600)
        controller.play()
        advance(1_500)
        assertEquals(1f, level(), 0f)
    }

    @Test
    fun `a pause during a crossfade takes both songs down and the level comes back whole`() {
        start(one, two)
        setFades(out = true, into = false, onOutput = false)
        setCrossfade(6)
        play(one, two)
        advanceUntil("both to sound") { soundingSongs().size == 2 }
        advance(3_000)
        controller.pause()
        advance(200)
        assertEquals(2, soundingSongs().size)
        advance(600)
        assertEquals(emptyList<String>(), soundingSongs())

        controller.play()
        advance(1_000)
        assertEquals(listOf("two"), soundingSongs())
        assertEquals(1f, outputs[1].volume, 0f)
    }

    @Test
    fun `unplugged headphones cut at once`() {
        sounding()
        setFades(out = true, into = false, onOutput = false)
        val headphones = connect()
        disconnect(headphones)
        advance(100)

        assertEquals(emptyList<String>(), soundingSongs())
        assertEquals(1f, level(), 0f)
    }

    @Test
    fun `a song that ends has no fade with every switch on`() {
        start(one, two)
        setFades(out = true, into = true, onOutput = true)
        play(one, two)
        advance(1_500)
        advanceUntil("the next song") { current() == "two" }
        advance(100)

        assertEquals(1f, level(), 0f)
        assertEquals(listOf("two"), soundingSongs())
    }

    @Test
    fun `a loss of focus cuts at once`() {
        sounding()
        setFades(out = true, into = false, onOutput = false)
        loseFocus(AudioManager.AUDIOFOCUS_LOSS)

        assertEquals(emptyList<String>(), soundingSongs())
        assertEquals(1f, level(), 0f)
    }

    @Test
    fun `music rises from silence on another output, waiting or playing`() {
        sounding()
        setFades(out = false, into = false, onOutput = true)
        connect()
        advance(100)
        assertTrue(level() < 0.5f)
        advance(1_000)
        assertEquals(1f, level(), 0f)

        setVolume(0)
        volumeWithoutNotice(4)
        connect()
        advance(400)
        assertTrue(level() < 0.8f)
        advance(1_500)
        assertEquals(1f, level(), 0f)
    }

    @Test
    fun `with the switches off no volume is set in between`() {
        sounding()
        setFades(out = false, into = false, onOutput = false)
        connect()
        advance(40)
        assertEquals(1f, level(), 0f)
        controller.pause()
        advance(40)
        assertEquals(emptyList<String>(), soundingSongs())
        assertEquals(1f, level(), 0f)
        controller.play()
        advance(40)
        assertEquals(1f, level(), 0f)
    }

    @Test
    fun `next has no fade`() {
        sounding()
        setFades(out = true, into = true, onOutput = true)
        advance(1_000)
        controller.seekToNext()
        advance(40)

        assertEquals(1f, level(), 0f)
    }

    private fun level() = outputs[0].volume

    private fun sounding() {
        start(one, two, three)
        play(one, two, three)
        advanceUntil("the song to sound") { soundingSongs() == listOf("one") }
        advance(1_000)
    }

    private fun assertWaiting() {
        advance(100)
        assertEquals(emptyList<String>(), soundingSongs())
        assertTrue(controller.playWhenReady)
        assertEquals(Player.PLAYBACK_SUPPRESSION_REASON_UNSUITABLE_AUDIO_OUTPUT, controller.playbackSuppressionReason)
        assertFalse(controller.isPlaying)
        assertTrue(Util.shouldShowPlayButton(controller))
        assertEquals(false, app.nowPlaying.value?.playing)
    }

    @Test
    fun `the phone announces each change of its sound`() {
        var changes = 0
        var outputs = 0
        var unplugged = 0
        val scope = MainScope()
        val phone = PhoneSound(app, scope, { changes++ }, { outputs++ }, { unplugged++ })

        setVolume(0)
        assertFalse(phone.heard)
        setVolume(3)
        assertTrue(phone.heard)
        assertEquals(2, changes)
        mute(true)
        assertFalse(phone.heard)
        mute(false)
        assertTrue(phone.heard)
        val headphones = connect()
        assertEquals(1, outputs)
        disconnect(headphones)
        assertEquals(2, outputs)
        assertEquals(1, unplugged)

        phone.release()
        scope.cancel()
    }

    @Test
    fun `every callback of a player reaches the listeners of the session`() {
        val declared = { type: Class<*> ->
            type.declaredMethods.filterNot { it.isSynthetic }.map { it.name to it.parameterTypes.toList() }.toSet()
        }
        assertEquals(emptySet<Any>(), declared(Player.Listener::class.java) - declared(Forwarded::class.java))
    }
}
