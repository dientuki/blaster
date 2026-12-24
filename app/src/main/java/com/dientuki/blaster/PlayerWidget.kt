package com.dientuki.blaster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.core.graphics.createBitmap
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.unit.ColorProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val COVER_PIXELS = 300
private const val COVER_CORNER_PIXELS = 34f

private enum class Command { Previous, PlayPause, Next }

private val commandKey = ActionParameters.Key<String>("command")

// Spec 002, REQ-24 NFR-4
class PlayerWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as BlasterApplication
        val first = widgetCover(context, app.nowPlaying.value)
        provideContent {
            val nowPlaying by app.nowPlaying.collectAsState()
            val cover by produceState(first, nowPlaying?.song) { value = widgetCover(context, nowPlaying) }
            WidgetContent(cover, nowPlaying)
        }
    }
}

class PlayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlayerWidget()
}

@Composable
private fun WidgetContent(cover: Bitmap, nowPlaying: NowPlaying?) {
    val enabled = nowPlaying != null
    val playing = nowPlaying?.playing == true
    val context = LocalContext.current
    val button = min(48.dp, (LocalSize.current.width - 20.dp) / 3)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_background))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            provider = ImageProvider(cover),
            contentDescription = context.getString(R.string.app_name),
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxWidth()
                .clickable(actionStartActivity<MainActivity>()),
        )
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(top = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WidgetButton(Command.Previous, R.drawable.ic_previous, R.string.action_previous, button, enabled)
            WidgetButton(
                command = Command.PlayPause,
                icon = if (playing) R.drawable.ic_pause else R.drawable.ic_play,
                description = if (playing) R.string.action_pause else R.string.action_play,
                side = button,
                enabled = enabled,
                filled = true,
            )
            WidgetButton(Command.Next, R.drawable.ic_next, R.string.action_next, button, enabled)
        }
    }
}

@Composable
private fun WidgetButton(
    command: Command,
    icon: Int,
    description: Int,
    side: Dp,
    enabled: Boolean,
    filled: Boolean = false,
) {
    val alpha = if (enabled) 1f else 0.38f
    val sized = GlanceModifier.size(side)
    val base = if (enabled) {
        sized.clickable(actionRunCallback<PlayerAction>(actionParametersOf(commandKey to command.name)))
    } else {
        sized
    }
    Box(
        modifier = if (filled) base.background(ImageProvider(R.drawable.widget_button), alpha = alpha) else base,
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = LocalContext.current.getString(description),
            alpha = alpha,
            modifier = GlanceModifier.size(side / 2),
            colorFilter = ColorFilter.tint(ColorProvider(if (filled) Color(0xFF17141F) else Color(0xFFF3F0FA))),
        )
    }
}

// Spec 002, NFR-3 NFR-4
private suspend fun widgetCover(context: Context, nowPlaying: NowPlaying?): Bitmap {
    val square = if (nowPlaying == null) {
        drawableBitmap(context, R.mipmap.ic_launcher, COVER_PIXELS)
    } else {
        coverBitmap(context, nowPlaying.song.cover, COVER_PIXELS)
    }
    val rounded = createBitmap(COVER_PIXELS, COVER_PIXELS)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }
    val side = COVER_PIXELS.toFloat()
    Canvas(rounded).drawRoundRect(0f, 0f, side, side, COVER_CORNER_PIXELS, COVER_CORNER_PIXELS, paint)
    return rounded
}

class PlayerAction : ActionCallback {
    @OptIn(UnstableApi::class)
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val command = parameters[commandKey]?.let(Command::valueOf) ?: return
        withContext(Dispatchers.Main) {
            val controller = connectController(context)
            try {
                when (command) {
                    Command.Previous -> controller.seekToPrevious()
                    Command.PlayPause -> Util.handlePlayPauseButtonAction(controller)
                    Command.Next -> controller.seekToNext()
                }
                delay(3_000)
            } finally {
                controller.release()
            }
        }
    }
}
