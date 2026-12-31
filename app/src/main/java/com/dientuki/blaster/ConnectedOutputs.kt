package com.dientuki.blaster

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRouter
import android.os.Build
import android.util.Log

// Spec 045, REQ-1 REQ-3 REQ-9 REQ-10 REQ-11 NFR-5 NFR-6
class ConnectedOutputs(private val context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val router = context.getSystemService(MediaRouter::class.java)
    private val read = mutableMapOf<String, BluetoothLook>()
    private val told = mutableMapOf<String, Int?>()

    val allowed: Boolean
        get() {
            val needed =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Manifest.permission.BLUETOOTH_CONNECT else Manifest.permission.BLUETOOTH
            return context.checkSelfPermission(needed) == PackageManager.PERMISSION_GRANTED
        }

    fun connected(): List<Pair<SoundOutput, AudioDeviceInfo>> =
        audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .filter { it.isSink }
            .mapNotNull { device -> outputOf(device)?.let { it to device } }

    fun outputOf(device: AudioDeviceInfo) = soundOutput(device.type, device.productName?.toString(), Build.MODEL)

    fun bluetoothSelected() =
        router.getSelectedRoute(MediaRouter.ROUTE_TYPE_LIVE_AUDIO)?.deviceType == MediaRouter.RouteInfo.DEVICE_TYPE_BLUETOOTH

    fun looksOf(connected: List<Pair<SoundOutput, AudioDeviceInfo>>): Map<SoundOutput, BluetoothLook> {
        val allowed = allowed
        return connected
            .filter { it.first.kind == OutputKind.Bluetooth }
            .associate { (output, device) -> output to lookOf(device, allowed) }
    }

    fun state(): OutputState {
        val connected = connected()
        val outputs = listedOutputs(connected.map { it.first })
        val system = systemOutput(outputs, bluetoothSelected())
        return OutputState(outputs, system, system, looks = looksOf(connected))
    }

    private fun lookOf(device: AudioDeviceInfo, allowed: Boolean): BluetoothLook {
        lookOfType(device.type)?.let { return it }
        if (!allowed) return BluetoothLook.Unknown
        val address = device.address
        read[address]?.let { return it }
        val number = classOf(address)
        if (address !in told || told[address] != number) {
            told[address] = number
            Log.i(PLAYBACK_LOG, "Output: Bluetooth device says it is ${number ?: "not read"}")
        }
        val look = lookOfClass(number)
        if (look != BluetoothLook.Unknown) read[address] = look
        return look
    }

    private fun classOf(address: String): Int? {
        if (!BluetoothAdapter.checkBluetoothAddress(address)) return null
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter ?: return null
        return try {
            adapter.getRemoteDevice(address).bluetoothClass?.deviceClass
        } catch (refused: SecurityException) {
            Log.w(PLAYBACK_LOG, "Output: Bluetooth device not read", refused)
            null
        }
    }
}
