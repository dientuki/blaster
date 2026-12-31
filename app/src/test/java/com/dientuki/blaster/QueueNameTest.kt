// Defends against a queue that comes back under another name, or under none, with no error anywhere.
package com.dientuki.blaster

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class QueueNameTest {
    private val names = listOf(
        QueueName.Own("Iron Tide"),
        QueueName.Own("Re: 宇多田ヒカル:光"),
        QueueName.Radio("Pier 3: live"),
        QueueName.Favorites,
        QueueName.Tracks,
        QueueName.History,
        QueueName.OfDecade("1990"),
        QueueName.DecadeRadio(NO_DECADE),
    ) + MixKind.entries.map { QueueName.OfMix(it, "Doom: Metal", 1990) }

    @Test
    fun `every name is written as text and read back`() {
        names.forEach { assertEquals(it, queueNameOf(it.text)) }
    }

    @Test
    fun `a text that is no name is none`() {
        listOf(null, "", "own:", "radio", "mix:Nothing:0:x", "mix:Genre:x:y", "playlist:Road").forEach {
            assertNull(it, queueNameOf(it))
        }
    }

    @Test
    fun `is said in the words of the phone`() {
        assertEquals(
            listOf("Queue", "Pier 3 radio", "Favorites", "Tracks", "History", "Iron Tide", "90s", "90s radio", "No year"),
            said(),
        )
    }

    @Test
    @Config(qualifiers = "es")
    fun `is said in Spanish on a phone in Spanish`() {
        assertEquals(
            listOf("Cola", "Radio de Pier 3", "Favoritos", "Canciones", "Historial", "Iron Tide", "Años 90", "Radio de Años 90", "Sin año"),
            said(),
        )
    }

    private fun said() = listOf(
        null,
        QueueName.Radio("Pier 3"),
        QueueName.Favorites,
        QueueName.Tracks,
        QueueName.History,
        QueueName.Own("Iron Tide"),
        QueueName.OfDecade("1990"),
        QueueName.DecadeRadio("1990"),
        QueueName.OfDecade(NO_DECADE),
    ).map { queueTitle(it, RuntimeEnvironment.getApplication().resources) }
}
