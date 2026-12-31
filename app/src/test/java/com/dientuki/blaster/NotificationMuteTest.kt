// A Do Not Disturb rule that silences calls, or lets messages sound, gives no error anywhere.
package com.dientuki.blaster

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.os.Looper
import android.service.notification.ZenPolicy
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowPowerManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], application = Application::class)
class NotificationMuteTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val scope = MainScope()
    private val playing = MutableStateFlow(false)
    private var wait = CompletableDeferred<Unit>()

    @After
    fun close() = scope.cancel()

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun access(given: Boolean) {
        shadowOf(manager).setNotificationPolicyAccessGranted(given)
        context.sendBroadcast(Intent(NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED))
        idle()
    }

    private fun mute(on: Boolean): NotificationMute {
        val saved = preferencesOf(booleanPreferencesKey("mute_notifications") to on)
        val mute = NotificationMute(context, scope, playing, flowOf(saved), pause = { CompletableDeferred<Unit>().also { wait = it }.await() })
        idle()
        return mute
    }

    private fun play(on: Boolean) {
        playing.value = on
        idle()
    }

    private fun rules() = manager.automaticZenRules.values

    @Test
    fun theRuleLetsCallsAlarmsAndMusicThroughAndSilencesTheRestWhileSeen() {
        access(true)
        mute(on = true)
        play(true)
        val rule = rules().single()
        val policy = rule.zenPolicy!!
        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, rule.interruptionFilter)
        assertEquals(ZenPolicy.PEOPLE_TYPE_ANYONE, policy.priorityCallSenders)
        listOf(
            policy.priorityCategoryCalls,
            policy.priorityCategoryRepeatCallers,
            policy.priorityCategoryAlarms,
            policy.priorityCategoryMedia,
            policy.priorityCategorySystem,
            policy.visualEffectFullScreenIntent,
            policy.visualEffectStatusBar,
            policy.visualEffectPeek,
            policy.visualEffectNotificationList,
        ).forEach { assertEquals(ZenPolicy.STATE_ALLOW, it) }
        listOf(
            policy.priorityCategoryMessages,
            policy.priorityCategoryConversations,
            policy.priorityCategoryReminders,
            policy.priorityCategoryEvents,
        ).forEach { assertEquals(ZenPolicy.STATE_DISALLOW, it) }
        assertEquals(MainActivity::class.java.name, rule.configurationActivity!!.className)
    }

    @Test
    fun thereIsOneRuleHoweverOftenItIsUsedAndNoneWithTheSwitchOff() {
        access(true)
        val mute = mute(on = true)
        repeat(3) {
            play(true)
            play(false)
            wait.complete(Unit)
            idle()
        }
        assertEquals(1, rules().size)
        mute.choose(false)
        idle()
        assertTrue(rules().isEmpty())
        play(true)
        assertTrue(rules().isEmpty())
    }

    @Test
    fun theWaitKeepsThePhoneAwakeAndReleasesIt() {
        access(true)
        mute(on = true)
        play(true)
        play(false)
        val lock = ShadowPowerManager.getLatestWakeLock()
        assertTrue(lock.isHeld)
        wait.complete(Unit)
        idle()
        assertFalse(lock.isHeld)
    }

    @Test
    fun withNoAccessNothingIsMadeAndGivingItStartsTheMute() {
        mute(on = true)
        play(true)
        access(true)
        assertEquals(1, rules().size)
    }

    @Test
    fun aLeftoverRuleIsRemovedWhenTheSwitchIsOffAtTheStart() {
        access(true)
        mute(on = true)
        play(true)
        scope.coroutineContext.cancelChildren()
        playing.value = false
        NotificationMute(context, MainScope(), playing, flowOf(preferencesOf()))
        idle()
        assertTrue(rules().isEmpty())
    }
}
