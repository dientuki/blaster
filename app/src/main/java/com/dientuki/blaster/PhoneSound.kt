package com.dientuki.blaster

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
private const val MUTE_CHANGED = "android.media.STREAM_MUTE_CHANGED_ACTION"
private const val STREAM_EXTRA = "android.media.EXTRA_VOLUME_STREAM_TYPE"

private val READ_AGAIN_AFTER_MS = listOf(250L, 750L, 1_000L)

private val OTHER_PLAYERS =
    setOf(AudioAttributes.USAGE_UNKNOWN, AudioAttributes.USAGE_MEDIA, AudioAttributes.USAGE_GAME)

private val NOT_FOR_MUSIC = setOf(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_TELEPHONY)

// Spec 040, REQ-1 REQ-4 REQ-7 NFR-2 NFR-6
class PhoneSound(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onChange: () -> Unit,
    private val onOutput: () -> Unit,
    private val onUnplugged: () -> Unit,
) {
    private val audio = context.getSystemService(AudioManager::class.java)

    val heard: Boolean
        get() = audio.getStreamVolume(AudioManager.STREAM_MUSIC) > 0 && !audio.isStreamMute(AudioManager.STREAM_MUSIC)

    val inCall: Boolean get() = audio.mode != AudioManager.MODE_NORMAL

    val otherSounding: Boolean
        get() = audio.activePlaybackConfigurations.any { it.audioAttributes.usage in OTHER_PLAYERS }

    private val outputs = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).mapTo(HashSet()) { it.id }
    private var readingAgain: Job? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                onUnplugged()
                return
            }
            if (intent.getIntExtra(STREAM_EXTRA, AudioManager.STREAM_MUSIC) == AudioManager.STREAM_MUSIC) onChange()
        }
    }

    private val devices = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) {
            val new = added.filter { it.isSink && it.type !in NOT_FOR_MUSIC && outputs.add(it.id) }
            if (new.isEmpty()) return
            Log.i(PLAYBACK_LOG, "Output: connected, type ${new.joinToString { it.type.toString() }}")
            onOutput()
            onChange()
            readingAgain?.cancel()
            readingAgain = scope.launch {
                for (wait in READ_AGAIN_AFTER_MS) {
                    delay(wait)
                    onChange()
                }
            }
        }

        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) {
            val gone = removed.filter { outputs.remove(it.id) }
            if (gone.isEmpty()) return
            Log.i(PLAYBACK_LOG, "Output: disconnected, type ${gone.joinToString { it.type.toString() }}")
            onOutput()
            onChange()
        }
    }

    init {
        val filter = IntentFilter(VOLUME_CHANGED)
        filter.addAction(MUTE_CHANGED)
        filter.addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        context.registerReceiver(receiver, filter)
        audio.registerAudioDeviceCallback(devices, Handler(Looper.getMainLooper()))
    }

    fun release() {
        readingAgain?.cancel()
        context.unregisterReceiver(receiver)
        audio.unregisterAudioDeviceCallback(devices)
    }
}
