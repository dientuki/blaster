package com.dientuki.blaster

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LockStyle(@param:StringRes val label: Int) {
    Blaster(R.string.lock_style_blaster),
    System(R.string.lock_style_system),
}

internal val Context.settings by preferencesDataStore("settings")
private val lockStyleKey = stringPreferencesKey("lock_style")

// Spec 002, REQ-33
class LockStyleSetting(private val context: Context, private val scope: CoroutineScope) {
    val current: StateFlow<LockStyle> = context.settings.data
        .map { saved -> saved[lockStyleKey]?.let(LockStyle::valueOf) ?: LockStyle.Blaster }
        .stateIn(scope, SharingStarted.Eagerly, LockStyle.Blaster)

    fun choose(style: LockStyle) {
        scope.launch { context.settings.edit { it[lockStyleKey] = style.name } }
    }
}
