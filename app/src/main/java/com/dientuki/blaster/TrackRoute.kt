package com.dientuki.blaster

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioRouting
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioOutput
import androidx.media3.exoplayer.audio.AudioOutputProvider
import androidx.media3.exoplayer.audio.AudioTrackAudioOutput
import androidx.media3.exoplayer.audio.AudioTrackAudioOutputProvider
import androidx.media3.exoplayer.audio.ForwardingAudioOutputProvider

// Spec 045, REQ-1 NFR-1
@OptIn(UnstableApi::class)
class TrackRoute {
    private val main = Handler(Looper.getMainLooper())
    private var track: AudioTrack? = null
    private var told: AudioDeviceInfo? = null
    var onChange: () -> Unit = {}

    val device: AudioDeviceInfo? get() = track?.routedDevice ?: told

    fun report(given: AudioDeviceInfo?) {
        told = given
        onChange()
    }

    fun provider(context: Context): AudioOutputProvider =
        object : ForwardingAudioOutputProvider(AudioTrackAudioOutputProvider.Builder(context).build()) {
            override fun getAudioOutput(config: AudioOutputProvider.OutputConfig): AudioOutput {
                val output = super.getAudioOutput(config)
                (output as? AudioTrackAudioOutput)?.audioTrack?.let(::listen)
                return output
            }
        }

    private fun listen(made: AudioTrack) {
        main.post {
            track = made
            told = null
            made.addOnRoutingChangedListener(
                AudioRouting.OnRoutingChangedListener { routing -> if (routing === track) report(routing.routedDevice) },
                main,
            )
            onChange()
        }
    }
}
