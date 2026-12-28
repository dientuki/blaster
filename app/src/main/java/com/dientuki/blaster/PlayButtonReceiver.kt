package com.dientuki.blaster

import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaButtonReceiver
import kotlinx.coroutines.launch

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
                if (app.lastQueue.restored().isReadyToPlay { Log.i(PLAYBACK_LOG, it) }) {
                    app.lastQueue.handOver()
                    handleIntentAndMaybeStartTheService(context, intent)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
