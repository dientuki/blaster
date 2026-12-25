package com.dientuki.blaster

import android.os.Handler
import android.os.Looper
import android.util.Log

private const val UNNAMED_SENDER = "packageName should be nonempty"

fun isFromUnnamedSender(error: Throwable): Boolean =
    error is IllegalArgumentException && error.message == UNNAMED_SENDER

// https://github.com/androidx/media/issues/3563
fun ignoreUnnamedSenders() {
    Handler(Looper.getMainLooper()).post {
        while (true) {
            try {
                Looper.loop()
            } catch (error: IllegalArgumentException) {
                if (!isFromUnnamedSender(error)) throw error
                Log.w(PLAYBACK_LOG, "Ignored an order from a sender with no name", error)
            }
        }
    }
}
