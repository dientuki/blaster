package com.dientuki.blaster

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

private val artistKey = stringPreferencesKey("daily_artist")
private val dayKey = longPreferencesKey("daily_artist_day")

// Spec 016, REQ-7
class DailyArtistSetting(private val context: Context) {
    suspend fun saved(): DailyArtist? {
        val settings = context.settings.data.first()
        val name = settings[artistKey] ?: return null
        val day = settings[dayKey] ?: return null
        return DailyArtist(name, day)
    }

    suspend fun save(artist: DailyArtist) {
        context.settings.edit {
            it[artistKey] = artist.name
            it[dayKey] = artist.day
        }
    }
}
