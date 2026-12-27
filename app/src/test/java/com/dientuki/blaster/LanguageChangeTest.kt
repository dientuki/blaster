// Defends against a change of language that, without an error, leaves the queue in two languages, restarts the song or
// loses its order, a radio, or a channel's new name.
package com.dientuki.blaster

import android.app.NotificationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.RuntimeEnvironment

private val one = Made("one")
private val unnamed = Made("unnamed", artist = null)
private val three = Made("three")

class LanguageChangeTest : PlaybackBench() {
    @Test
    fun `a shuffled queue that sounds takes the new name in place`() {
        start(one, unnamed, three)
        play(one, unnamed, three, shuffled = true)
        advance(3_000)
        val order = queued()
        val song = current()
        val position = first.currentPosition

        toSpanish()

        await("the new name in the player") { artistsInPlayer().contains("Artista desconocido") }
        assertEquals(order, queued())
        assertEquals(song, current())
        assertEquals(listOf(one.name), soundingSongs())
        assertTrue(first.currentPosition >= position)
        assertEquals(listOf("Artista desconocido"), app.nowPlaying.value!!.queue.single { it.title == "unnamed" }.artists)
    }

    @Test
    fun `the paused queue takes the new name with the service stopped`() {
        start(one, unnamed)
        play(one, unnamed)
        stopService()

        toSpanish()

        await("the new name") {
            app.nowPlaying.value!!.queue.last().artists == listOf("Artista desconocido")
        }
        assertEquals(false, app.nowPlaying.value!!.playing)
    }

    @Test
    fun `a radio of the unknown artist saved in English comes back as a radio`() {
        start(one, unnamed)
        toSpanish()
        await("the library in Spanish") { app.library.value!!.artists.any { it.name == "Artista desconocido" } }

        val saved = SavedQueue(listOf(unnamed.path), listOf(0), 0, 0, false, QueueKind.ArtistRadio, "Unknown artist")
        val back = restored(saved, QueueSources(app.library.value!!, emptySet()))!!

        assertEquals(RadioOrigin.OfArtist("Artista desconocido"), back.radio)
    }

    @Test
    fun `both channels are renamed`() {
        val manager = app.getSystemService(NotificationManager::class.java)
        assertNotNull(manager.getNotificationChannel("default_channel_id"))

        toSpanish()

        await("the channel names") {
            manager.getNotificationChannel("default_channel_id").name.toString() == "Reproducción"
        }
        assertEquals("Pantalla de bloqueo", manager.getNotificationChannel(LOCK_CHANNEL).name.toString())
    }

    private fun toSpanish() {
        RuntimeEnvironment.setQualifiers("+es-rAR")
        app.onConfigurationChanged(app.resources.configuration)
    }

    private fun artistsInPlayer(): List<String> =
        (0 until first.mediaItemCount).map { first.getMediaItemAt(it).mediaMetadata.artist.toString() }
}
