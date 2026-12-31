// Defends against music that goes on in the wrong place, or stops, with no error when the output changes.
package com.dientuki.blaster

import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf

private val one = Made("one")
private val two = Made("two")
private val long = Made("long", seconds = 20)
private val after = Made("after", seconds = 20)

private const val SETTLED_MS = 1_500L
private const val GIVEN_UP_MS = 7_500L

private val wired = SoundOutput(OutputKind.Wired)

class PlaybackOutputTest : PlaybackBench() {
    private val state get() = app.output.value

    private fun give(device: AudioDeviceInfo?, player: Int = 0) {
        Bench.routes[player].report(device)
        idle()
    }

    private fun sounding(vararg songs: Made = arrayOf(one, two)) {
        start(*songs)
        play(*songs)
        advance(SETTLED_MS)
    }

    private fun choose(output: SoundOutput?) {
        app.outputChoice.value = output
        advance(100)
    }

    private fun asked() = Bench.renderers.map { it.asked?.type }

    @Test
    fun `headphones connected and disconnected while playing change what is shown`() {
        sounding()
        assertEquals(listOf(PHONE_SPEAKER), state.outputs)
        assertEquals(false, state.canChoose)

        val headphones = connect()
        give(headphones)
        assertEquals(wired, state.used)
        assertEquals(listOf(wired, PHONE_SPEAKER), state.outputs)

        disconnect(headphones)
        advance(SETTLED_MS)
        assertEquals(PHONE_SPEAKER, state.used)
        assertEquals(false, state.canChoose)
        assertEquals(false, controller.playWhenReady)
    }

    @Test
    fun `paused, it shows where the music would sound`() {
        sounding()
        controller.pause()
        idle()
        val headphones = connect()
        assertEquals(wired, state.used)
        assertEquals(wired, state.system)

        disconnect(headphones)
        assertEquals(PHONE_SPEAKER, state.used)
    }

    @Test
    fun `the route of the player that does not sound is ignored`() {
        setCrossfade(5, offForAlbums = false)
        sounding(long, after)
        advanceUntil("the second player") { Bench.routes.size == 2 }
        val headphones = connect()
        give(speakerListed(), player = 0)
        assertEquals(PHONE_SPEAKER, state.used)

        give(headphones, player = 1)

        assertEquals(PHONE_SPEAKER, state.used)
    }

    @Test
    fun `a choice goes to both players, also to the one of a crossfade made later`() {
        setCrossfade(5, offForAlbums = false)
        sounding(long, after)
        val headphones = connect()
        give(headphones)

        choose(PHONE_SPEAKER)
        give(speakerListed())
        advanceUntil("the second player") { Bench.renderers.size == 2 }
        advance(100)

        assertEquals(listOf<Int?>(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BUILTIN_SPEAKER), asked())
        choose(null)
        advance(500)
        assertEquals(listOf<Int?>(null, null), asked())
    }

    @Test
    fun `a choice not obeyed while playing goes back, with a notice`() {
        sounding()
        val headphones = connect()
        give(headphones)

        choose(PHONE_SPEAKER)
        assertEquals(wired, state.used)
        advance(GIVEN_UP_MS)

        assertNull(app.outputChoice.value)
        assertNull(state.choice)
        assertEquals(1f, level(), 0f)
        assertEquals(listOf<Int?>(null), asked())
        assertEquals(listOf<Notice>(Notice.OutputFailed), notices)
        assertEquals(listOf("one"), soundingSongs())
    }

    @Test
    fun `a choice made while paused is asked about on the next play`() {
        sounding()
        val headphones = connect()
        give(headphones)
        controller.pause()
        idle()

        choose(PHONE_SPEAKER)
        advance(SETTLED_MS)
        assertEquals(PHONE_SPEAKER, state.used)
        assertEquals(emptyList<Notice>(), notices)

        controller.play()
        advance(3_500)
        assertEquals(PHONE_SPEAKER, app.outputChoice.value)
        assertEquals(1f, level(), 0f)
        advance(800)

        assertNull(app.outputChoice.value)
        assertEquals(listOf<Notice>(Notice.OutputFailed), notices)
        assertTrue("it is undone at ${level()}", level() < 1f)
        advance(GIVEN_UP_MS)
        assertEquals(1f, level(), 0f)
        assertEquals(listOf<Int?>(null), asked())
    }

    @Test
    fun `chosen while paused with the switch off, neither play nor giving up fades`() {
        onHeadphones(fades = false)
        controller.pause()
        idle()
        choose(PHONE_SPEAKER)
        controller.play()

        val levels = levelsDuring(GIVEN_UP_MS)

        assertEquals(setOf(1f), levels)
        assertEquals(listOf<Notice>(Notice.OutputFailed), notices)
        assertNull(app.outputChoice.value)
    }

    @Test
    fun `chosen while paused and given once it sounds, it fades in there`() {
        onHeadphones()
        controller.pause()
        idle()
        choose(PHONE_SPEAKER)
        controller.play()
        advance(1_400)
        assertEquals(1f, level(), 0f)

        give(speakerListed())
        advance(40)
        assertTrue("it is heard at ${level()}", level() < 0.2f)
        advance(GIVEN_UP_MS)

        assertEquals(1f, level(), 0f)
        assertEquals(PHONE_SPEAKER, app.outputChoice.value)
        assertEquals(emptyList<Notice>(), notices)
    }

    @Test
    fun `the music fades out before asking, stays silent for as long as the phone takes, and fades in there`() {
        onHeadphones()
        app.outputChoice.value = PHONE_SPEAKER
        advance(200)
        assertTrue("it is at ${level()}", level() > 0f && level() < 1f)
        assertEquals(listOf<Int?>(null), asked())

        advance(300)
        assertEquals(listOf<Int?>(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER), asked())
        assertEquals(setOf(0f), levelsDuring(1_400))
        assertEquals(listOf("one"), soundingSongs())

        give(speakerListed())
        advance(400)
        assertTrue("it is at ${level()}", level() > 0f && level() < 1f)
        advance(GIVEN_UP_MS)
        assertEquals(1f, level(), 0f)
        assertEquals(PHONE_SPEAKER, app.outputChoice.value)
        assertEquals(PHONE_SPEAKER, state.used)
        assertEquals(emptyList<Notice>(), notices)

        app.outputChoice.value = null
        advance(500)
        assertEquals(setOf(0f), levelsDuring(1_000))
        give(headphones)
        advance(SETTLED_MS)
        assertEquals(1f, level(), 0f)
        assertEquals(emptyList<Notice>(), notices)
    }

    @Test
    fun `with the switch off a slow phone is waited for too, with no fade`() {
        onHeadphones(fades = false)
        app.outputChoice.value = PHONE_SPEAKER
        idle()
        assertEquals(listOf<Int?>(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER), asked())
        val levels = levelsDuring(1_400)
        give(speakerListed())

        assertEquals(setOf(1f), levels + levelsDuring(GIVEN_UP_MS))
        assertEquals(PHONE_SPEAKER, app.outputChoice.value)
        assertEquals(emptyList<Notice>(), notices)
    }

    @Test
    fun `with the switch off a choice never given goes back with no fade`() {
        onHeadphones(fades = false)
        choose(PHONE_SPEAKER)

        assertEquals(setOf(1f), levelsDuring(GIVEN_UP_MS))
        assertNull(app.outputChoice.value)
        assertEquals(listOf<Notice>(Notice.OutputFailed), notices)
    }

    @Test
    fun `a change given while it is being undone is not heard`() {
        onHeadphones()
        choose(PHONE_SPEAKER)
        advanceUntil("the notice") { notices.isNotEmpty() }
        advance(400)

        give(speakerListed())
        assertEquals(setOf(0f), levelsDuring(700))
        give(headphones)
        assertEquals(setOf(0f), levelsDuring(700))
        advance(SETTLED_MS)

        assertEquals(1f, level(), 0f)
        assertEquals(wired, state.used)
        assertEquals(1, notices.size)
    }

    @Test
    fun `changing one's mind before Android answers is not heard on the output left`() {
        onHeadphones()
        choose(PHONE_SPEAKER)
        advance(600)
        choose(null)

        give(speakerListed())
        assertEquals(setOf(0f), levelsDuring(500))
        give(headphones)
        advance(3_000)

        assertEquals(1f, level(), 0f)
        assertEquals(emptyList<Notice>(), notices)
        assertEquals(listOf<Int?>(null), asked())
    }

    @Test
    fun `a pause in the middle of a change does not leave the next play silent`() {
        for (wait in listOf(200L, 800L)) {
            onHeadphones()
            app.outputChoice.value = PHONE_SPEAKER
            advance(wait)
            controller.pause()
            advance(600)
            assertEquals(listOf<Int?>(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER), asked())

            controller.play()
            give(speakerListed())
            advance(SETTLED_MS)
            assertEquals(1f, level(), 0f)
            assertEquals(PHONE_SPEAKER, app.outputChoice.value)

            app.outputChoice.value = null
            give(headphones)
            advance(GIVEN_UP_MS)
        }
    }

    @Test
    fun `a song sought in the middle of a change does not leave it silent`() {
        onHeadphones()
        choose(PHONE_SPEAKER)
        advance(600)
        controller.seekToNext()
        advance(200)
        give(speakerListed())
        advance(GIVEN_UP_MS)

        assertEquals(1f, level(), 0f)
        assertEquals(PHONE_SPEAKER, app.outputChoice.value)
    }

    @Test
    fun `a crossfade in the middle of a change does not leave it silent`() {
        setCrossfade(5, offForAlbums = false)
        sounding(long, after)
        give(connect())
        speakerListed()
        advanceUntil("just before the crossfade") { controller.currentPosition > 14_300 }
        choose(PHONE_SPEAKER)
        advanceUntil("the crossfade") { app.crossfading.value != null }
        give(speakerListed(), player = 1)
        give(speakerListed(), player = 0)
        advance(6_000)

        assertEquals(PHONE_SPEAKER, app.outputChoice.value)
        assertEquals(1f, outputs[1].volume, 0f)
    }

    @Test
    fun `headphones turned off in the middle of a change to the speaker do not leave it silent`() {
        onHeadphones()
        choose(PHONE_SPEAKER)
        advance(600)
        disconnect(headphones)
        give(speakerListed())
        advance(GIVEN_UP_MS)

        assertEquals(listOf("one"), soundingSongs())
        assertEquals(1f, level(), 0f)
        assertEquals(emptyList<Notice>(), notices)
    }

    @Test
    fun `Android moving the music, told before, fades out and then in`() {
        sounding()
        give(speakerListed())
        val new = connect()
        advance(200)
        assertTrue("it is at ${level()}", level() > 0f && level() < 1f)
        advance(300)
        assertEquals(0f, level(), 0f)

        give(new)
        advance(400)
        assertTrue("it is at ${level()}", level() > 0f && level() < 1f)
        advance(SETTLED_MS)
        assertEquals(1f, level(), 0f)
        assertEquals(emptyList<Notice>(), notices)
    }

    @Test
    fun `Android moving the music in the middle of the fade out is not heard going down there`() {
        sounding()
        give(speakerListed())
        val new = connect()
        advance(100)
        give(new)
        advance(40)
        assertTrue("it is at ${level()}", level() < 0.2f)
        val after = level()
        advance(200)
        assertTrue("it went from $after to ${level()}", level() > after)
        advance(SETTLED_MS)
        assertEquals(1f, level(), 0f)
    }

    @Test
    fun `Android moving the music, told after, fades in there`() {
        sounding()
        give(speakerListed())
        val usb = connect(AudioDeviceInfo.TYPE_USB_HEADSET)
        give(usb)
        advance(GIVEN_UP_MS)
        assertEquals(1f, level(), 0f)

        give(speakerListed())
        advance(40)
        assertTrue("it is at ${level()}", level() < 0.2f)
        advance(SETTLED_MS)
        assertEquals(1f, level(), 0f)
    }

    @Test
    fun `with the switch off Android moves the music with no fade`() {
        sounding()
        setFades(out = false, into = false, onOutput = false)
        give(speakerListed())
        val new = connect()
        val before = levelsDuring(500)
        give(new)

        assertEquals(setOf(1f), before + levelsDuring(SETTLED_MS))
    }

    @Test
    fun `an output connected that Android does not use does not leave it silent`() {
        sounding()
        give(speakerListed())
        connect()
        advance(GIVEN_UP_MS)

        assertEquals(1f, level(), 0f)
        assertEquals(emptyList<Notice>(), notices)
    }

    private lateinit var headphones: AudioDeviceInfo

    private fun onHeadphones(fades: Boolean = true) {
        if (Bench.players.isEmpty()) {
            sounding()
            setFades(out = false, into = false, onOutput = fades)
            headphones = connect()
            speakerListed()
        }
        give(headphones)
        advance(GIVEN_UP_MS)
        assertEquals(1f, level(), 0f)
        assertEquals(wired, state.used)
    }

    private fun level() = outputs[0].volume

    private fun levelsDuring(ms: Long) = buildSet {
        repeat((ms / 10).toInt()) {
            advance(10)
            add(level())
        }
    }

    @Test
    fun `with Android's output chosen or Automatic, unplugging pauses`() {
        sounding()
        val headphones = connect()
        give(headphones)
        choose(wired)

        disconnect(headphones)
        advance(SETTLED_MS)

        assertEquals(false, controller.playWhenReady)
        assertNull(app.outputChoice.value)
        assertEquals(emptyList<Notice>(), notices)
    }

    @Test
    fun `with the speaker chosen, unplugging the headphones lets the music go on`() =
        unpluggingWithTheSpeakerChosen { disconnect(it) }

    @Test
    fun `it goes on also when the headphones leave before Android says so`() =
        unpluggingWithTheSpeakerChosen(::removedBeforeNoisy)

    private fun unpluggingWithTheSpeakerChosen(unplug: (AudioDeviceInfo) -> Unit) {
        sounding()
        val headphones = connect()
        give(headphones)
        speakerListed()
        choose(PHONE_SPEAKER)
        give(speakerListed())
        advance(SETTLED_MS)

        unplug(headphones)
        advance(SETTLED_MS)

        assertEquals(listOf("one"), soundingSongs())
        assertNull(app.outputChoice.value)
        assertEquals(listOf<Int?>(null), asked())
    }

    @Test
    fun `once the choice is Automatic again, the next unplugging pauses`() {
        sounding()
        val headphones = connect()
        give(headphones)
        choose(PHONE_SPEAKER)
        give(speakerListed())
        disconnect(headphones)
        advance(SETTLED_MS)

        val again = connect()
        give(again)
        disconnect(again)
        advance(SETTLED_MS)

        assertEquals(false, controller.playWhenReady)
    }

    @Test
    fun `the chosen output gone pauses, also when Android was using another`() {
        sounding()
        val usb = connect(AudioDeviceInfo.TYPE_USB_HEADSET)
        val headphones = connect()
        give(headphones)
        val other = state.outputs.first { it.kind != state.system.kind && it.kind != OutputKind.Speaker }
        val chosen = if (other.kind == OutputKind.Usb) usb else headphones
        choose(other)
        give(chosen)

        shadowOf(app.getSystemService(AudioManager::class.java)).removeOutputDevice(chosen, true)
        advance(SETTLED_MS)

        assertEquals(false, controller.playWhenReady)
        assertNull(app.outputChoice.value)
    }

    @Test
    fun `a choice of something not there is forgotten when the service starts`() {
        app.outputChoice.value = wired
        sounding()

        assertNull(app.outputChoice.value)
        assertEquals(listOf("one"), soundingSongs())
    }

    @Test
    fun `a choice outlives the service`() {
        sounding()
        connect()
        speakerListed()
        choose(PHONE_SPEAKER)
        stopService()
        start()
        advance(SETTLED_MS)

        assertEquals(PHONE_SPEAKER, app.outputChoice.value)
        assertEquals(listOf<Int?>(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER), asked())
    }

    @Test
    fun `choosing fades in and waits when the volume is at zero`() {
        sounding()
        setFades(out = false, into = false, onOutput = true)
        val headphones = connect()
        give(headphones)
        advance(5_000)

        volumeWithoutNotice(0)
        choose(PHONE_SPEAKER)
        give(speakerListed())
        advance(SETTLED_MS)

        assertNotEquals(Player.PLAYBACK_SUPPRESSION_REASON_NONE, controller.playbackSuppressionReason)
        assertEquals(emptyList<String>(), soundingSongs())

        setVolume(BENCH_VOLUME)
        advance(100)
        assert(outputs[0].volume < 1f) { "it came back at ${outputs[0].volume}" }
    }

    private fun speakerListed() = speaker ?: connect(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER).also { speaker = it }

    private var speaker: AudioDeviceInfo? = null

    private fun removedBeforeNoisy(device: AudioDeviceInfo) {
        shadowOf(app.getSystemService(AudioManager::class.java)).removeOutputDevice(device, true)
        idle()
        app.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        idle()
    }
}
