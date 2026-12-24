package com.dientuki.blaster

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale

private val lockBackground = ComposeColor(0xFF0B0910)

// Spec 002, REQ-22 REQ-23
class LockScreenActivity : ComponentActivity() {
    private val keyguard get() = getSystemService(KeyguardManager::class.java)

    private val unlocked = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkBars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = darkBars, navigationBarStyle = darkBars)
        registerReceiver(unlocked, IntentFilter(Intent.ACTION_USER_PRESENT))
        setContent {
            BlasterTheme {
                val nowPlaying by (application as BlasterApplication).nowPlaying.collectAsState()
                val current = nowPlaying
                if (current == null) LaunchedEffect(Unit) { finish() } else LockScreen(current, ::unlock)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        LockScreenNotifier.cancel(this)
    }

    override fun onResume() {
        super.onResume()
        LockScreenNotifier.cancel(this)
        if (!keyguard.isKeyguardLocked && getSystemService(PowerManager::class.java).isInteractive) finish()
    }

    override fun onStop() {
        super.onStop()
        if ((application as BlasterApplication).nowPlaying.value?.playing != true) finish()
    }

    override fun onDestroy() {
        unregisterReceiver(unlocked)
        super.onDestroy()
    }

    private fun unlock() {
        keyguard.requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() = finish()
            },
        )
    }
}

// Spec 002, REQ-34
@Composable
private fun Ambilight(cover: Int) {
    val context = LocalContext.current
    val glow = remember(cover) {
        val colours = coverBitmap(context, cover, 6)
        colours.scale(24, 24).scale(96, 96).asImageBitmap()
    }
    Image(glow, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(lockBackground.copy(alpha = 0.35f), lockBackground.copy(alpha = 0.85f)))),
    )
}

@Composable
private fun LockScreen(nowPlaying: NowPlaying, onUnlock: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val player = rememberController()
    val song = nowPlaying.song

    Surface(color = lockBackground, contentColor = MaterialTheme.colorScheme.onBackground) {
        Ambilight(app.library.albumOf(song).cover)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    var dragged = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dragged = 0f },
                        onDragEnd = { if (dragged < -80.dp.toPx()) onUnlock() },
                    ) { _, amount -> dragged += amount }
                }
                .safeDrawingPadding()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically),
            ) {
                Cover(app.library.albumOf(song).cover, Modifier.weight(1f, fill = false).aspectRatio(1f), radius = 20.dp)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(song.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Text(
                        text = joinedArtists(song),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                PositionBar(player)
                TransportButtons(player, nowPlaying, large = true)
            }
            Text(
                text = stringResource(R.string.lock_swipe),
                modifier = Modifier
                    .semantics {
                        onClick {
                            onUnlock()
                            true
                        }
                    }
                    .padding(bottom = 28.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
