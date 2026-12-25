package com.dientuki.blaster

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val onKey = booleanPreferencesKey("crossfade")
private val secondsKey = intPreferencesKey("crossfade_seconds")
private val offForAlbumsKey = booleanPreferencesKey("crossfade_off_for_albums")

// Spec 017, REQ-1 REQ-2 REQ-3 REQ-4
class CrossfadeSetting(private val context: Context, private val scope: CoroutineScope) {
    private val initial = CrossfadeChoices()

    val current: StateFlow<CrossfadeChoices> = context.settings.data
        .map { saved ->
            CrossfadeChoices(
                on = saved[onKey] ?: initial.on,
                seconds = saved[secondsKey] ?: initial.seconds,
                offForAlbums = saved[offForAlbumsKey] ?: initial.offForAlbums,
            )
        }
        .stateIn(scope, SharingStarted.Eagerly, initial)

    fun turn(on: Boolean) = save { it[onKey] = on }

    fun last(seconds: Int) = save { it[secondsKey] = seconds }

    fun leaveAlbumsOut(out: Boolean) = save { it[offForAlbumsKey] = out }

    private fun save(change: (MutablePreferences) -> Unit) {
        scope.launch { context.settings.edit(change) }
    }
}
