package com.dientuki.blaster

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.PowerManager
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private const val FADE = 0.08f

private val darkLockBackground = ComposeColor(0xFF0B0E13)

// Spec 002, REQ-22 REQ-23 NFR-5
class LockScreenActivity : ComponentActivity() {
    private val keyguard get() = getSystemService(KeyguardManager::class.java)

    private val unlocked = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableThemedEdgeToEdge()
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

// Spec 002, REQ-34 NFR-5
@Composable
fun lockBackground(): ComposeColor =
    if (isSystemInDarkTheme()) darkLockBackground else MaterialTheme.colorScheme.background

// Spec 002, REQ-34
private fun Modifier.fadedEdges(): Modifier =
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen).drawWithContent {
        val stops = arrayOf(
            0f to ComposeColor.Transparent,
            FADE * 0.35f to ComposeColor.Black.copy(alpha = 0.4f),
            FADE * 0.65f to ComposeColor.Black.copy(alpha = 0.8f),
            FADE to ComposeColor.Black,
            1f - FADE to ComposeColor.Black,
            1f - FADE * 0.65f to ComposeColor.Black.copy(alpha = 0.8f),
            1f - FADE * 0.35f to ComposeColor.Black.copy(alpha = 0.4f),
            1f to ComposeColor.Transparent,
        )
        drawContent()
        drawRect(Brush.horizontalGradient(*stops), blendMode = BlendMode.DstIn)
        drawRect(Brush.verticalGradient(*stops), blendMode = BlendMode.DstIn)
    }

// Spec 002, REQ-22
@Composable
private fun LockScreen(nowPlaying: NowPlaying, onUnlock: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val player = rememberController()
    val song = nowPlaying.song
    val library by app.library.collectAsStateWithLifecycle()
    val saved by app.favorites.paths.collectAsState()


    Surface(color = lockBackground(), contentColor = MaterialTheme.colorScheme.onBackground) {
        val comet = rememberComet()
        Ambilight(song.cover, comet)
        CompositionLocalProvider(LocalComet provides comet, LocalLibrary provides (library ?: Library(emptyList()))) {
            PlayerLayout(
                nowPlaying = nowPlaying,
                player = player,
                title = stringResource(R.string.app_name),
                // Spec 041, REQ-6
                barEnd = {
                    // Spec 045, REQ-7
                    OutputButton(nowPlaying, asks = false)
                    SleepNote(nowPlaying)
                    Clock()
                },
                songEnd = {
                    if (allIn(listOf(song), saved.orEmpty())) {
                        Icon(
                            painter = painterResource(R.drawable.ic_favorite_filled),
                            contentDescription = stringResource(R.string.playlist_favorites),
                            modifier = Modifier.padding(12.dp).size(26.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                modifier = Modifier
                    .pointerInput(Unit) {
                        var dragged = 0f
                        detectVerticalDragGestures(
                            onDragStart = { dragged = 0f },
                            onDragEnd = { if (dragged < -80.dp.toPx()) onUnlock() },
                        ) { _, amount -> dragged += amount }
                    }
                    .safeDrawingPadding(),
                coverEdges = Modifier.fadedEdges(),
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TransportButtons(player, nowPlaying, large = true)
                }
                Text(
                    text = stringResource(R.string.lock_swipe),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .semantics {
                            onClick {
                                onUnlock()
                                true
                            }
                        }
                        .padding(top = 14.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// Spec 002, REQ-22
@Composable
private fun Clock() {
    val context = LocalContext.current
    val time by produceState("") {
        while (true) {
            val pattern = if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm"
            value = DateFormat.format(pattern, System.currentTimeMillis()).toString()
            delay(1_000)
        }
    }
    Text(time, modifier = Modifier.padding(end = 4.dp), fontSize = 22.sp, fontWeight = FontWeight.Medium)
}
