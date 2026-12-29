package com.dientuki.blaster

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val fadeOutKey = booleanPreferencesKey("fade_out")
private val fadeInKey = booleanPreferencesKey("fade_in")
private val onOutputKey = booleanPreferencesKey("fade_in_on_output")

// Spec 040, REQ-10
class FadesSetting(private val context: Context, private val scope: CoroutineScope) {
    private val initial = FadeChoices()

    val current: StateFlow<FadeChoices> = context.settings.data
        .map { saved ->
            FadeChoices(
                fadeOut = saved[fadeOutKey] ?: initial.fadeOut,
                fadeIn = saved[fadeInKey] ?: initial.fadeIn,
                onOutput = saved[onOutputKey] ?: initial.onOutput,
            )
        }
        .stateIn(scope, SharingStarted.Eagerly, initial)

    fun turnFadeOut(on: Boolean) = save(fadeOutKey, on)

    fun turnFadeIn(on: Boolean) = save(fadeInKey, on)

    fun turnOnOutput(on: Boolean) = save(onOutputKey, on)

    private fun save(key: Preferences.Key<Boolean>, on: Boolean) {
        scope.launch { context.settings.edit { it[key] = on } }
    }
}
