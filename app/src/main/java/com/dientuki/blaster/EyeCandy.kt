package com.dientuki.blaster

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val EYE_CANDY_LOG = "BlasterEyeCandy"

private val onKey = booleanPreferencesKey("eye_candy")
private val saverKey = booleanPreferencesKey("eye_candy_saver")
private val visualizerKey = booleanPreferencesKey("eye_candy_visualizer")
private val cometKey = booleanPreferencesKey("eye_candy_comet")
private val restKey = intPreferencesKey("eye_candy_comet_rest")

val COMET_REST_SECONDS = 2..8

// Spec 037, REQ-1 REQ-11
data class EyeCandyChoices(
    val on: Boolean = true,
    val saver: Boolean = true,
    val visualizer: Boolean = true,
    val comet: Boolean = true,
    val restSeconds: Int = 4,
) {
    val effectsOn: Int get() = if (on) listOf(visualizer, comet).count { it } else 0
}

// Spec 037, REQ-7 REQ-8 REQ-9
data class Effects(val visualizer: Boolean = false, val comet: Boolean = false, val others: Boolean = false)

fun effectsOf(choices: EyeCandyChoices?, saving: Boolean): Effects {
    if (choices == null || !choices.on || (choices.saver && saving)) return Effects()
    return Effects(visualizer = choices.visualizer, comet = choices.comet, others = true)
}

private fun choicesOf(saved: Preferences): EyeCandyChoices {
    val initial = EyeCandyChoices()
    return EyeCandyChoices(
        on = saved[onKey] ?: initial.on,
        saver = saved[saverKey] ?: initial.saver,
        visualizer = saved[visualizerKey] ?: initial.visualizer,
        comet = saved[cometKey] ?: initial.comet,
        restSeconds = (saved[restKey] ?: initial.restSeconds).coerceIn(COMET_REST_SECONDS),
    )
}

// Spec 037, REQ-11 NFR-4
class EyeCandySetting(
    private val context: Context,
    private val scope: CoroutineScope,
    read: Flow<Preferences> = context.settings.data,
) {
    private val chosen = MutableStateFlow<EyeCandyChoices?>(null)

    private val saved = read
        .map(::choicesOf)
        .catch {
            Log.w(EYE_CANDY_LOG, "Eye candy: not read", it)
            emit(EyeCandyChoices())
        }

    val current: StateFlow<EyeCandyChoices?> = combine(saved, chosen) { saved, chosen -> chosen ?: saved }
        .stateIn(scope, SharingStarted.Eagerly, null)

    fun change(change: (EyeCandyChoices) -> EyeCandyChoices) {
        val next = change(chosen.value ?: current.value ?: return)
        chosen.value = next
        scope.launch {
            try {
                context.settings.edit {
                    it[onKey] = next.on
                    it[saverKey] = next.saver
                    it[visualizerKey] = next.visualizer
                    it[cometKey] = next.comet
                    it[restKey] = next.restSeconds
                }
            } catch (error: IOException) {
                Log.w(EYE_CANDY_LOG, "Eye candy: not saved", error)
            }
        }
    }
}
