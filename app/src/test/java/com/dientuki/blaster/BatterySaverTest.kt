// Effects that go on with the battery saver on, or that never come back, because nobody heard the change give
// no error anywhere.
package com.dientuki.blaster

import android.app.Application
import android.content.Intent
import android.os.Looper
import android.os.PowerManager
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class BatterySaverTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val power = shadowOf(context.getSystemService(PowerManager::class.java))
    private val scope = MainScope()

    @After
    fun close() = scope.cancel()

    private fun turn(on: Boolean) {
        power.setIsPowerSaveMode(on)
        context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun itStartsAsAndroidSaysAndFollowsBothWays() {
        power.setIsPowerSaveMode(true)
        val saving = batterySaverOf(context, scope)
        assertTrue(saving.value)
        shadowOf(Looper.getMainLooper()).idle()
        turn(false)
        assertFalse(saving.value)
        turn(true)
        assertTrue(saving.value)
    }

    @Test
    fun aChangeBeforeItListensIsNotLost() {
        val saving = batterySaverOf(context, scope)
        assertFalse(saving.value)
        power.setIsPowerSaveMode(true)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(saving.value)
    }
}
