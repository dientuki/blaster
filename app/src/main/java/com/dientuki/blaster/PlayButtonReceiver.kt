package com.dientuki.blaster

import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaButtonReceiver
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val QUEUE_WAIT_MS = 8_000L

// Spec 018, REQ-4 REQ-8 NFR-4 NFR-6
@OptIn(UnstableApi::class)
class PlayButtonReceiver : MediaButtonReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val key = intent?.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT)
        if (key?.action != KeyEvent.ACTION_DOWN) return
        val app = context.applicationContext as BlasterApplication
        val pending = goAsync()
        app.scope.launch {
            try {
                val queue = app.lastQueue.restored()
                when {
                    withTimeoutOrNull(QUEUE_WAIT_MS) { queue.join() } == null ->
                        Log.i(PLAYBACK_LOG, "Play dropped: the last queue is not ready")
                    queue.await() == null -> Log.i(PLAYBACK_LOG, "Play dropped: there is no last queue")
                    else -> {
                        app.lastQueue.handOver()
                        handleIntentAndMaybeStartTheService(context, intent)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
