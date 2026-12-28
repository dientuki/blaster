// An effect that goes on when it was turned off, or that never comes back, and a choice that is forgotten give no
// error anywhere.
package com.dientuki.blaster

import android.app.Application
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.test.core.app.ApplicationProvider
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class EyeCandyTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @After
    fun close() = scope.cancel()

    private fun read(setting: EyeCandySetting, wanted: (EyeCandyChoices) -> Boolean = { true }) = runBlocking {
        withTimeout(5_000) { setting.current.first { it != null && wanted(it) }!! }
    }

    @Test
    fun everyCombinationOfTheSwitchesAndTheBatterySaver() {
        val both = listOf(true, false)
        for (on in both) for (saver in both) for (visualizer in both) for (comet in both) for (saving in both) {
            val choices = EyeCandyChoices(on, saver, visualizer, comet)
            val moving = on && !(saver && saving)
            assertEquals("$choices $saving", Effects(moving && visualizer, moving && comet, moving), effectsOf(choices, saving))
        }
    }

    @Test
    fun everythingIsStillUntilTheChoicesAreRead() {
        assertEquals(Effects(), effectsOf(null, saving = false))
    }

    @Test
    fun theRowCountsTheVisualizerAndTheComet() {
        assertEquals(2, EyeCandyChoices().effectsOn)
        assertEquals(1, EyeCandyChoices(comet = false).effectsOn)
        assertEquals(0, EyeCandyChoices(visualizer = false, comet = false).effectsOn)
        assertEquals(0, EyeCandyChoices(on = false).effectsOn)
    }

    @Test
    fun nothingSavedGivesTheChoicesAtFirst() {
        assertEquals(EyeCandyChoices(), read(EyeCandySetting(context, scope, flowOf(emptyPreferences()))))
    }

    @Test
    fun aFailureToReadGivesTheChoicesAtFirst() {
        val broken: Flow<Preferences> = flow { throw IOException("broken") }
        assertEquals(EyeCandyChoices(), read(EyeCandySetting(context, scope, broken)))
    }

    @Test
    fun theChoicesAreSavedAndReadAgain() {
        val left = EyeCandyChoices(on = false, saver = false, visualizer = false, comet = false, restSeconds = 7)
        val setting = EyeCandySetting(context, scope)
        read(setting)
        setting.change { left }
        assertEquals(left, read(setting) { it == left })
        assertEquals(left, read(EyeCandySetting(context, scope)) { it == left })
    }
}
