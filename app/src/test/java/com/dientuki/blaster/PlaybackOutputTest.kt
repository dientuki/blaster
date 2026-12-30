// Defends against music that goes on in the wrong place, or stops, with no error when the output changes.
package com.dientuki.blaster

import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.robolectric.Shadows.shadowOf

private val one = Made("one")
private val two = Made("two")
private val long = Made("long", seconds = 20)
private val after = Made("after", seconds = 20)

private const val SETTLED_MS = 1_500L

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
        assertEquals(listOf<Int?>(null, null), asked())
    }

    @Test
    fun `a choice not obeyed while playing goes back, with a notice`() {
        sounding()
        val headphones = connect()
        give(headphones)

        choose(PHONE_SPEAKER)
        assertEquals(wired, state.used)
        advance(SETTLED_MS)

        assertNull(app.outputChoice.value)
        assertNull(state.choice)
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
        advance(SETTLED_MS)

        assertNull(app.outputChoice.value)
        assertEquals(listOf<Notice>(Notice.OutputFailed), notices)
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
