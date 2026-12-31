package com.dientuki.blaster

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRouter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val OBEYED_WITHIN_MS = 4_000L
private const val STEADY_MS = 1_000L
private const val NOISY_HANDLED_AFTER_MS = 1_000L

private class Unchecked(val before: SoundOutput?)

// Spec 045, REQ-1 REQ-3 REQ-4 REQ-6 REQ-8 NFR-1 NFR-3 NFR-4 NFR-6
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
    private val arrived = MutableStateFlow(false)
    private var target = choice.value
    private var applied = target
    private var pending: Unchecked? = null
    private var fadingOut: Job? = null
    private var asking: Job? = null
    private var steady = false
    private var leftFrom: SoundOutput? = null
    private var heardOn: SoundOutput? = null
    private var handlesNoisy = true
    private var handlingNoisy: Job? = null
    private var told: String? = null

    val followsAndroid get() = target == null || target == state.value.system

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
        fadingOut?.cancel()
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
        when (fateOf(target, outputs)) {
            ChoiceFate.Kept -> Unit
            ChoiceFate.Forgotten -> forget()
            ChoiceFate.Lost -> {
                stopChange()
                forget()
                gate()?.lost()
            }
        }
        val active = active()
        val playing = active?.first?.isPlaying == true
        val sounding = active?.second?.device?.let(::outputOf)
        val given = sounding?.takeIf { it in outputs }
        val systemChanged = system != state.value.system
        val moved = playing && given != null && heardOn != null && given != heardOn
        state.value = OutputState(outputs, shownOutput(given, playing, target, system), system, target)
        arrived.value = playing && given != null && (obeyed(target ?: system, given) || leftFrom.let { it != null && it != given })
        heardOn = if (playing) given ?: heardOn else null
        if (fadingOut != null && moved && arrived.value) {
            stopJobs()
            gate()?.goSilent(atOnce = true)
        }
        if (fadingOut == null) apply() else handleNoisy(followsAndroid)
        if (moved) gate()?.landed()
        if (systemChanged && playing && target == null && fadingOut == null && asking == null) {
            if (sounding == null) gate()?.landed() else if (sounding != system) movedByAndroid(sounding, gone = given == null)
        }
        awaitArrival(playing)
        log(given, playing)
    }

    private fun chosen(wanted: SoundOutput?) {
        if (wanted == target) return
        val elsewhere = asking != null || fadingOut != null || (wanted ?: state.value.system) != state.value.used
        steady = steady || asking != null
        leftFrom = heardOn.takeIf { wanted == null && !steady }
        pending = wanted?.let { Unchecked(pending?.before ?: target) }
        target = wanted
        stopJobs()
        state.value = state.value.copy(choice = wanted)
        if (elsewhere) change() else refresh()
        gate()?.chosen(elsewhere)
    }

    private fun movedByAndroid(from: SoundOutput, gone: Boolean) {
        leftFrom = from
        change(atOnce = gone)
    }

    // Spec 045, REQ-8
    private fun change(atOnce: Boolean = false) {
        val silentIn = gate()?.goSilent(atOnce)
        if (silentIn == null) {
            refresh()
            return
        }
        handleNoisy(followsAndroid)
        fadingOut = scope.launch {
            delay(silentIn)
            fadingOut = null
            refresh()
        }
    }

    // Spec 045, REQ-4
    private fun awaitArrival(playing: Boolean) {
        if (!playing) {
            asking?.cancel()
            asking = null
            steady = false
            return
        }
        if (fadingOut != null || asking != null || (pending == null && gate()?.changing != true)) return
        asking = scope.launch {
            val started = SystemClock.elapsedRealtime()
            val came = withTimeoutOrNull(OBEYED_WITHIN_MS) { arrive() } != null
            val asked = pending
            asking = null
            pending = null
            steady = false
            leftFrom = null
            if (came || asked == null) {
                val after = SystemClock.elapsedRealtime() - started
                Log.i(PLAYBACK_LOG, "Output: ${if (came) "arrived" else "not seen to arrive"} after $after ms")
                gate()?.settled()
            } else {
                giveUp(asked.before)
            }
        }
    }

    private suspend fun arrive() {
        do {
            arrived.first { it }
        } while (steady && withTimeoutOrNull(STEADY_MS) { arrived.first { !it } } != null)
    }

    private fun giveUp(before: SoundOutput?) {
        val now = active()?.second?.device?.let(::outputOf)
        Log.i(PLAYBACK_LOG, "Output: not obeyed, asked ${nameOf(target)}, given ${nameOf(now)}")
        target = before
        choice.value = before
        state.value = state.value.copy(choice = before)
        steady = true
        onFailed()
        if (gate()?.changing == true) refresh() else change()
    }

    private fun forget() {
        target = null
        pending = null
        choice.value = null
    }

    private fun stopJobs() {
        fadingOut?.cancel()
        fadingOut = null
        asking?.cancel()
        asking = null
    }

    private fun stopChange() {
        stopJobs()
        steady = false
        leftFrom = null
    }

    private fun apply() {
        applied = target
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
