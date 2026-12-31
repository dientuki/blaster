package com.dientuki.blaster

import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.launch

// Spec 045, REQ-11
class BluetoothOutputReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED) return
        val there = when (intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)) {
            BluetoothProfile.STATE_CONNECTED -> true
            BluetoothProfile.STATE_DISCONNECTED -> false
            else -> return
        }
        val app = context.applicationContext as BlasterApplication
        val pending = goAsync()
        app.scope.launch {
            try {
                app.bluetoothChanged(there)
            } finally {
                pending?.finish()
            }
        }
    }
}
