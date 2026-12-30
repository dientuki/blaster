package com.dientuki.blaster

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRouter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private const val OBEYED_WITHIN_MS = 1_000L
private const val NOISY_HANDLED_AFTER_MS = 1_000L

private class Unchecked(val before: SoundOutput?)

// Spec 045, REQ-1 REQ-3 REQ-4 REQ-6 NFR-1 NFR-3 NFR-4 NFR-6
@OptIn(UnstableApi::class)
class OutputWatch(
    context: Context,
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<OutputState>,
    private val choice: MutableStateFlow<SoundOutput?>,
    private val crossfader: () -> Crossfader?,
    private val gate: () -> SoundGate?,
    private val onFailed: () -> Unit,
) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val router = context.getSystemService(MediaRouter::class.java)
    private val players = mutableListOf<Pair<ExoPlayer, TrackRoute>>()
    private var applied = choice.value
    private var pending: Unchecked? = null
    private var asking: Job? = null
    private var handlesNoisy = true
    private var handlingNoisy: Job? = null
    private var told: String? = null

    val followsAndroid get() = applied == null || applied == state.value.system

    private val devices = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) = refresh()

        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) = refresh()
    }

    private val routes = object : MediaRouter.SimpleCallback() {
        override fun onRouteSelected(router: MediaRouter, type: Int, info: MediaRouter.RouteInfo) = refresh()

        override fun onRouteUnselected(router: MediaRouter, type: Int, info: MediaRouter.RouteInfo) = refresh()

        override fun onRouteChanged(router: MediaRouter, info: MediaRouter.RouteInfo) = refresh()
    }

    init {
        audio.registerAudioDeviceCallback(devices, Handler(Looper.getMainLooper()))
        router.addCallback(MediaRouter.ROUTE_TYPE_LIVE_AUDIO, routes)
    }

    fun start() {
        scope.launch { choice.collect(::chosen) }
        refresh()
    }

    fun release() {
        asking?.cancel()
        handlingNoisy?.cancel()
        audio.unregisterAudioDeviceCallback(devices)
        router.removeCallback(routes)
    }

    fun follow(exo: ExoPlayer, route: TrackRoute): Player.Listener {
        players += exo to route
        route.onChange = ::refresh
        exo.setPreferredAudioDevice(deviceOf(applied))
        exo.setHandleAudioBecomingNoisy(handlesNoisy)
        return object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) = refresh()
        }
    }

    fun refresh() {
        val connected = connected()
        val outputs = listedOutputs(connected.map { it.first })
        val system = systemOutput(outputs, bluetoothSelected())
        when (fateOf(applied, outputs)) {
            ChoiceFate.Kept -> Unit
            ChoiceFate.Forgotten -> forget()
            ChoiceFate.Lost -> {
                forget()
                gate()?.lost()
            }
        }
        val active = active()
        val given = active?.second?.device?.let(::outputOf)?.takeIf { it in outputs }
        val playing = active?.first?.isPlaying == true
        state.value = OutputState(outputs, shownOutput(given, playing, applied, system), system, applied)
        apply()
        ask(given, playing)
        log(given, playing)
    }

    private fun chosen(wanted: SoundOutput?) {
        if (wanted == applied) return
        val before = applied
        applied = wanted
        pending = wanted?.let { Unchecked(before) }
        asking?.cancel()
        asking = null
        state.value = state.value.copy(choice = wanted)
        apply()
        gate()?.chosen()
        refresh()
    }

    private fun forget() {
        applied = null
        pending = null
        asking?.cancel()
        asking = null
        choice.value = null
    }

    // Spec 045, REQ-4
    private fun ask(given: SoundOutput?, playing: Boolean) {
        if (pending == null) return
        if (!playing) {
            asking?.cancel()
            asking = null
            return
        }
        if (obeyed(applied, given)) {
            pending = null
            asking?.cancel()
            asking = null
            return
        }
        if (asking != null) return
        asking = scope.launch {
            delay(OBEYED_WITHIN_MS)
            asking = null
            val asked = pending ?: return@launch
            val now = active()?.second?.device?.let(::outputOf)
            pending = null
            if (obeyed(applied, now)) return@launch
            Log.i(PLAYBACK_LOG, "Output: not obeyed, asked ${nameOf(applied)}, given ${nameOf(now)}")
            applied = asked.before
            choice.value = asked.before
            apply()
            onFailed()
            refresh()
        }
    }

    private fun apply() {
        val device = deviceOf(applied)
        players.forEach { (exo, _) -> exo.setPreferredAudioDevice(device) }
        handleNoisy(followsAndroid)
    }

    private fun handleNoisy(wanted: Boolean) {
        if (!wanted) {
            handlingNoisy?.cancel()
            handlingNoisy = null
            setNoisy(false)
        } else if (!handlesNoisy && handlingNoisy == null) {
            handlingNoisy = scope.launch {
                delay(NOISY_HANDLED_AFTER_MS)
                handlingNoisy = null
                setNoisy(true)
            }
        }
    }

    private fun setNoisy(handled: Boolean) {
        if (handlesNoisy == handled) return
        handlesNoisy = handled
        players.forEach { (exo, _) -> exo.setHandleAudioBecomingNoisy(handled) }
    }

    private fun active() = crossfader()?.active?.exo.let { exo -> players.firstOrNull { it.first === exo } } ?: players.firstOrNull()

    private fun connected(): List<Pair<SoundOutput, AudioDeviceInfo>> =
        audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .filter { it.isSink }
            .mapNotNull { device -> outputOf(device)?.let { it to device } }

    private fun outputOf(device: AudioDeviceInfo) = soundOutput(device.type, device.productName?.toString(), Build.MODEL)

    private fun deviceOf(wanted: SoundOutput?) = wanted?.let { output -> connected().firstOrNull { it.first == output }?.second }

    private fun bluetoothSelected() =
        router.getSelectedRoute(MediaRouter.ROUTE_TYPE_LIVE_AUDIO)?.deviceType == MediaRouter.RouteInfo.DEVICE_TYPE_BLUETOOTH

    private fun nameOf(output: SoundOutput?) = output?.kind?.name?.lowercase() ?: "automatic"

    private fun log(given: SoundOutput?, playing: Boolean) {
        val line = "Output: ${nameOf(state.value.used)}, asked ${nameOf(applied)}, " +
            "given ${if (playing) given?.let(::nameOf) ?: "not known" else "nothing, paused"}, " +
            "Android uses ${nameOf(state.value.system)}, ${state.value.outputs.size} to choose"
        if (line == told) return
        told = line
        Log.i(PLAYBACK_LOG, line)
    }
}
