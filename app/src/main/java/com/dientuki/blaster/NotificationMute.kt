package com.dientuki.blaster

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.PowerManager
import android.service.notification.Condition
import android.service.notification.ZenPolicy
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val muteKey = booleanPreferencesKey("mute_notifications")

private const val AWAKE_LIMIT_MS = MUTE_AFTER_MUSIC_MS + 5_000L

// Spec 050, REQ-1 REQ-5 REQ-6 REQ-9 REQ-10 NFR-1 NFR-4 NFR-7
class NotificationMute(
    private val context: Context,
    private val scope: CoroutineScope,
    playing: Flow<Boolean>,
    read: Flow<Preferences> = context.settings.data,
    pause: suspend () -> Unit = { delay(MUTE_AFTER_MUSIC_MS) },
) : MuteRule {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val condition = Uri.parse("condition://${context.packageName}/mute")
    private val awake = context.getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "blaster:mute")
        .apply { setReferenceCounted(false) }
    private val chosen = MutableStateFlow<Boolean?>(null)
    private val looks = MutableStateFlow(0)
    private val granted = MutableStateFlow(manager.isNotificationPolicyAccessGranted)
    val access: StateFlow<Boolean> = granted

    private val saved = read
        .map { it[muteKey] ?: false }
        .catch {
            Log.w(PLAYBACK_LOG, "Mute: choice not read", it)
            emit(false)
        }

    val current: StateFlow<Boolean?> = combine(saved, chosen) { saved, chosen -> chosen ?: saved }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private val turns = MuteTurns(scope, this, pause) { hold ->
        if (hold) awake.acquire(AWAKE_LIMIT_MS) else awake.release()
    }

    init {
        context.registerReceiver(
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = look()
            },
            IntentFilter().apply {
                addAction(NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED)
                addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            },
        )
        scope.launch {
            combine(current, playing, looks) { chosen, playing, _ ->
                MuteInput(chosen, manager.isNotificationPolicyAccessGranted, playing, quiet())
            }.collect(turns::heard)
        }
    }

    fun look() {
        granted.value = manager.isNotificationPolicyAccessGranted
        looks.value++
    }

    fun choose(on: Boolean) {
        chosen.value = on
        scope.launch {
            try {
                context.settings.edit { it[muteKey] = on }
            } catch (error: IOException) {
                Log.w(PLAYBACK_LOG, "Mute: choice not saved", error)
            }
        }
    }

    // Spec 050, NFR-1
    fun serviceEnded() = turns.end("playback ended")

    private fun quiet(): Boolean = manager.currentInterruptionFilter.let {
        it != NotificationManager.INTERRUPTION_FILTER_ALL && it != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }

    override fun start(): Boolean = guarded("not started") {
        val id = ownRule()?.also(::rename) ?: manager.addAutomaticZenRule(rule())
        manager.setAutomaticZenRuleState(id, state(Condition.STATE_TRUE))
        Log.i(PLAYBACK_LOG, "Mute: on, music plays")
    }

    // Spec 050, NFR-7
    override fun refused(why: String) {
        Log.i(PLAYBACK_LOG, "Mute: not started, $why")
    }

    override fun stop(why: String) {
        guarded("not ended") {
            val id = ownRule() ?: return@guarded
            manager.setAutomaticZenRuleState(id, state(Condition.STATE_FALSE))
            Log.i(PLAYBACK_LOG, "Mute: off, $why")
        }
    }

    override fun remove() {
        guarded("rule not removed") { ownRule()?.let(manager::removeAutomaticZenRule) }
    }

    // Spec 050, NFR-4
    private fun guarded(failure: String, call: () -> Unit): Boolean {
        if (!manager.isNotificationPolicyAccessGranted) return false
        return try {
            call()
            true
        } catch (error: RuntimeException) {
            Log.w(PLAYBACK_LOG, "Mute: $failure", error)
            false
        }
    }

    // Spec 050, NFR-5
    private fun ownRule(): String? {
        val ids = manager.automaticZenRules.keys.toList()
        ids.drop(1).forEach(manager::removeAutomaticZenRule)
        return ids.firstOrNull()
    }

    private fun rename(id: String) {
        val saved = manager.getAutomaticZenRule(id)
        if (saved.name != context.getString(R.string.mute_rule)) {
            saved.name = context.getString(R.string.mute_rule)
            manager.updateAutomaticZenRule(id, saved)
        }
    }

    private fun state(state: Int) = Condition(condition, context.getString(R.string.mute_rule), state)

    // Spec 050, REQ-7 REQ-8 NFR-2 NFR-5
    private fun rule() = AutomaticZenRule(
        context.getString(R.string.mute_rule),
        null,
        ComponentName(context, MainActivity::class.java),
        condition,
        ZenPolicy.Builder()
            .allowCalls(ZenPolicy.PEOPLE_TYPE_ANYONE)
            .allowRepeatCallers(true)
            .allowAlarms(true)
            .allowMedia(true)
            .allowSystem(true)
            .allowMessages(ZenPolicy.PEOPLE_TYPE_NONE)
            .allowConversations(ZenPolicy.CONVERSATION_SENDERS_NONE)
            .allowReminders(false)
            .allowEvents(false)
            .showAllVisualEffects()
            .build(),
        NotificationManager.INTERRUPTION_FILTER_PRIORITY,
        true,
    )
}
