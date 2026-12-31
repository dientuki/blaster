package com.dientuki.blaster

import android.bluetooth.BluetoothClass
import android.media.AudioDeviceInfo
import android.os.Build

// Spec 045, REQ-1 NFR-5
enum class OutputKind(val text: Int) {
    Speaker(R.string.output_speaker),
    Wired(R.string.output_wired),
    Usb(R.string.output_usb),
    Bluetooth(R.string.output_bluetooth),
    Other(R.string.output_other),
}

data class SoundOutput(val kind: OutputKind, val name: String? = null)

val PHONE_SPEAKER = SoundOutput(OutputKind.Speaker)

// Spec 045, REQ-9
enum class BluetoothLook { Headphones, Loudspeaker, Car, Unknown }

// Spec 045, REQ-2 REQ-9
data class OutputState(
    val outputs: List<SoundOutput> = listOf(PHONE_SPEAKER),
    val used: SoundOutput = PHONE_SPEAKER,
    val system: SoundOutput = PHONE_SPEAKER,
    val choice: SoundOutput? = null,
    val looks: Map<SoundOutput, BluetoothLook> = emptyMap(),
) {
    val canChoose get() = outputs.size > 1

    fun lookOf(output: SoundOutput) = looks[output] ?: BluetoothLook.Unknown
}

enum class ChoiceFate { Kept, Forgotten, Lost }

private val NOT_FOR_MUSIC = setOf(
    AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
    AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
    AudioDeviceInfo.TYPE_TELEPHONY,
    AudioDeviceInfo.TYPE_BUILTIN_MIC,
    AudioDeviceInfo.TYPE_FM,
    AudioDeviceInfo.TYPE_FM_TUNER,
    AudioDeviceInfo.TYPE_TV_TUNER,
    AudioDeviceInfo.TYPE_IP,
    AudioDeviceInfo.TYPE_BUS,
    AudioDeviceInfo.TYPE_REMOTE_SUBMIX,
)

private val ADDRESS = Regex("([0-9A-Fa-f]{2}[:_-]){5}[0-9A-Fa-f]{2}")

fun countsAsOutput(type: Int) = type !in NOT_FOR_MUSIC

fun soundOutput(type: Int, name: String?, model: String): SoundOutput? {
    if (!countsAsOutput(type)) return null
    val kind = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE -> OutputKind.Speaker
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_LINE_ANALOG,
        AudioDeviceInfo.TYPE_LINE_DIGITAL,
        AudioDeviceInfo.TYPE_AUX_LINE,
        -> OutputKind.Wired
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_ACCESSORY,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        -> OutputKind.Usb
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_HEARING_AID,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLE_SPEAKER,
        AudioDeviceInfo.TYPE_BLE_BROADCAST,
        -> OutputKind.Bluetooth
        else -> OutputKind.Other
    }
    if (kind == OutputKind.Speaker || kind == OutputKind.Wired) return SoundOutput(kind)
    val own = name?.trim()?.takeIf { it.isNotEmpty() && it != model && !ADDRESS.containsMatchIn(it) }
    return SoundOutput(kind, own)
}

fun listedOutputs(connected: List<SoundOutput>): List<SoundOutput> =
    (connected + PHONE_SPEAKER).distinct().sortedBy { it.kind == OutputKind.Speaker }

// Spec 045, REQ-3
fun systemOutput(outputs: List<SoundOutput>, bluetooth: Boolean): SoundOutput =
    outputs.firstOrNull { bluetooth && it.kind == OutputKind.Bluetooth }
        ?: outputs.firstOrNull { it.kind == OutputKind.Wired || it.kind == OutputKind.Usb }
        ?: PHONE_SPEAKER

// Spec 045, NFR-1
fun shownOutput(given: SoundOutput?, playing: Boolean, choice: SoundOutput?, system: SoundOutput): SoundOutput =
    given?.takeIf { playing } ?: choice ?: system

// Spec 045, REQ-4 REQ-6
fun fateOf(choice: SoundOutput?, outputs: List<SoundOutput>): ChoiceFate = when {
    choice == null -> ChoiceFate.Kept
    choice !in outputs -> ChoiceFate.Lost
    choice.kind == OutputKind.Speaker && outputs.size < 2 -> ChoiceFate.Forgotten
    else -> ChoiceFate.Kept
}

fun obeyed(choice: SoundOutput?, given: SoundOutput?) = choice == null || choice == given

// Spec 045, REQ-9
fun lookOfType(type: Int): BluetoothLook? = when (type) {
    AudioDeviceInfo.TYPE_HEARING_AID, AudioDeviceInfo.TYPE_BLE_HEADSET -> BluetoothLook.Headphones
    AudioDeviceInfo.TYPE_BLE_SPEAKER -> BluetoothLook.Loudspeaker
    else -> null
}

fun lookOfClass(deviceClass: Int?): BluetoothLook = when (deviceClass) {
    BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES,
    BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET,
    -> BluetoothLook.Headphones
    BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER,
    BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO,
    BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO,
    -> BluetoothLook.Loudspeaker
    BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO -> BluetoothLook.Car
    else -> BluetoothLook.Unknown
}

// Spec 045, REQ-10
fun asksBluetoothPermission(sdk: Int, allowed: Boolean, asked: Boolean, state: OutputState) =
    sdk >= Build.VERSION_CODES.S && !allowed && !asked &&
        state.outputs.any { it.kind == OutputKind.Bluetooth && state.lookOf(it) == BluetoothLook.Unknown }

// Spec 045, REQ-11
fun widgetOutput(state: OutputState, allowed: Boolean, playing: Boolean): SoundOutput? {
    val connected = state.outputs.filter { it.kind != OutputKind.Speaker }
    val toldWhenClosed = allowed && connected.all { it.kind == OutputKind.Bluetooth }
    return state.used.takeIf { connected.isNotEmpty() && (playing || toldWhenClosed) }
}
