package com.dientuki.blaster

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.res.Configuration
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import java.util.Locale

const val LOCK_CHANNEL = "lock_screen"

private val blasterLanguages = listOf(Locale.ENGLISH, Locale.forLanguageTag("es"))

// Spec 030, REQ-3 NFR-2
fun Context.inEveryLanguage(@StringRes text: Int): Set<String> =
    blasterLanguages.mapTo(LinkedHashSet()) { language ->
        val configuration = Configuration(resources.configuration).apply { setLocale(language) }
        createConfigurationContext(configuration).getString(text)
    }

// Spec 030, REQ-5
fun Song.named(unknownArtists: Set<String>, unknownArtist: String): Song {
    val name = artists.singleOrNull()
    return if (name != null && name != unknownArtist && name in unknownArtists) copy(artists = listOf(unknownArtist)) else this
}

// Spec 030, REQ-2 REQ-5
@OptIn(UnstableApi::class)
fun nameChannels(context: Context) {
    val lock = NotificationChannel(
        LOCK_CHANNEL,
        context.getString(R.string.lock_channel_name),
        NotificationManager.IMPORTANCE_HIGH,
    )
    lock.setSound(null, null)
    lock.enableVibration(false)
    val playback = NotificationChannel(
        DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID,
        context.getString(R.string.playback_channel_name),
        NotificationManager.IMPORTANCE_LOW,
    )
    context.getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(lock, playback))
}
