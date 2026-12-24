package com.dientuki.blaster

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat

private const val LOCK_CHANNEL = "lock_screen"
private const val LOCK_NOTIFICATION = 2

// Spec 002, REQ-22 NFR-2
class LockScreenNotifier(private val context: Context) {
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val power = context.getSystemService(PowerManager::class.java)
    private var current: NowPlaying? = null

    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            current?.takeIf { it.playing }?.let { show(it.song) }
        }
    }

    init {
        val channel = NotificationChannel(
            LOCK_CHANNEL,
            context.getString(R.string.lock_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        )
        channel.setSound(null, null)
        channel.enableVibration(false)
        notifications.createNotificationChannel(channel)
        context.registerReceiver(screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF))
    }

    fun update(nowPlaying: NowPlaying) {
        val started = nowPlaying.playing && current?.playing != true
        current = nowPlaying
        if (!nowPlaying.playing) cancel(context) else if (started && !power.isInteractive) show(nowPlaying.song)
    }

    fun release() {
        context.unregisterReceiver(screenOff)
        cancel(context)
    }

    private fun show(song: Song) {
        if ((context.applicationContext as BlasterApplication).lockStyle.current.value != LockStyle.Blaster) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !notifications.canUseFullScreenIntent()) {
            return
        }
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, LockScreenActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, LOCK_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(song.title)
            .setContentText(song.artists.joinToString(context.getString(R.string.detail_separator)))
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(open, true)
            .build()
        notifications.notify(LOCK_NOTIFICATION, notification)
    }

    companion object {
        fun cancel(context: Context) {
            context.getSystemService(NotificationManager::class.java).cancel(LOCK_NOTIFICATION)
        }
    }
}
