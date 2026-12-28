// Defends against a permission asked where it does not exist, or a lock screen that never shows with nobody told.
package com.dientuki.blaster

import android.Manifest
import android.app.Application
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class LockPermissionTest {
    private val application: Application = RuntimeEnvironment.getApplication()

    @Test
    @Config(sdk = [30])
    fun `Android 11 lacks no permission`() {
        assertFalse(lacksNotifications(application))
    }

    @Test
    @Config(sdk = [33])
    fun `Android 13 lacks it until it is given`() {
        assertTrue(lacksNotifications(application))

        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        assertFalse(lacksNotifications(application))
    }

    @Test
    fun `the system's lock screen is the one with nothing saved, and a saved choice is kept`() = runBlocking {
        val scope = CoroutineScope(Job())
        val setting = LockStyleSetting(application, scope)

        assertEquals(LockStyle.System, setting.current.value)
        assertEquals(LockStyle.System, setting.current.first())

        application.settings.edit { it[stringPreferencesKey("lock_style")] = LockStyle.Blaster.name }

        assertEquals(LockStyle.Blaster, setting.current.first { it == LockStyle.Blaster })
        scope.cancel()
    }
}
