package com.dientuki.blaster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.widget.RemoteViews
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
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
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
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
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.unit.ColorProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val QUEUE_WAIT_MS = 5_000L
private const val QUEUE_CHECK_MS = 50L
private const val COVER_PIXELS = 300
private const val EMPTY_ICON_PIXELS = 120
private val EMPTY_COVER_COLOR = 0xFF17141F.toInt()
private val COVER_CORNER = 24.dp
private val TWO_ROWS = 110.dp
private val THREE_COLUMNS = 180.dp
private val FOUR_COLUMNS = 250.dp

private enum class Command { Previous, PlayPause, Next }

private val commandKey = ActionParameters.Key<String>("command")

// Spec 002, REQ-24 NFR-4
// Spec 011, REQ-2 REQ-3 REQ-4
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
    val size = LocalSize.current
    Box(
        modifier = GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.widget_background)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        when {
            size.height < TWO_ROWS -> RowLayout(cover, nowPlaying)
            size.width < FOUR_COLUMNS -> SquareLayout(cover, nowPlaying)
            else -> WideLayout(cover, nowPlaying)
        }
    }
}

@Composable
private fun SquareLayout(cover: Bitmap, nowPlaying: NowPlaying?) {
    val size = LocalSize.current
    Cover(cover, size.width, size.height, roundedRight = true)
    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(ImageProvider(R.drawable.widget_shade))
            .padding(top = 24.dp, bottom = 8.dp),
    ) {
        Controls(nowPlaying, min(44.dp, (size.width - 12.dp) / 3))
    }
}

@Composable
private fun WideLayout(cover: Bitmap, nowPlaying: NowPlaying?) {
    val size = LocalSize.current
    val side = min(size.height, size.width / 2)
    Row(modifier = GlanceModifier.fillMaxSize()) {
        Box(modifier = GlanceModifier.width(side).fillMaxHeight(), contentAlignment = Alignment.Center) {
            val tall = if (nowPlaying == null) size.height else side
            val corner = max(0.dp, COVER_CORNER - (size.height - tall) / 2)
            Cover(cover, side, tall, roundedRight = false, corner = corner)
        }
        Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(12.dp)) {
            if (nowPlaying != null) {
                val title = RemoteViews(LocalContext.current.packageName, R.layout.widget_title)
                title.setTextViewText(R.id.widget_title, nowPlaying.song.title)
                AndroidRemoteViews(title, GlanceModifier.fillMaxWidth())
            }
            Spacer(GlanceModifier.defaultWeight())
            Controls(nowPlaying, min(48.dp, (size.width - side - 24.dp) / 3))
        }
    }
}

@Composable
private fun RowLayout(cover: Bitmap, nowPlaying: NowPlaying?) {
    val size = LocalSize.current
    val covered = size.width >= THREE_COLUMNS
    val side = if (covered) size.height else 0.dp
    Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        if (covered) Cover(cover, side, size.height, roundedRight = false)
        Box(modifier = GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
            Controls(nowPlaying, min(min(48.dp, size.height), (size.width - side) / 3))
        }
    }
}

@Composable
private fun Cover(square: Bitmap, width: Dp, height: Dp, roundedRight: Boolean, corner: Dp = COVER_CORNER) {
    val picture = remember(square, width, height, corner) { clipped(square, width, height, roundedRight, corner) }
    Image(
        provider = ImageProvider(picture),
        contentDescription = LocalContext.current.getString(R.string.app_name),
        modifier = GlanceModifier.size(width, height).clickable(actionStartActivity(openAppIntent(LocalContext.current))),
    )
}

@Composable
private fun Controls(nowPlaying: NowPlaying?, side: Dp) {
    val enabled = nowPlaying != null
    val playing = nowPlaying?.playing == true
    Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        WidgetButton(Command.Previous, R.drawable.ic_previous, R.string.action_previous, side, enabled)
        WidgetButton(
            command = Command.PlayPause,
            icon = if (playing) R.drawable.ic_pause else R.drawable.ic_play,
            description = if (playing) R.string.action_pause else R.string.action_play,
            side = side,
            enabled = enabled,
            filled = true,
        )
        WidgetButton(Command.Next, R.drawable.ic_next, R.string.action_next, side, enabled)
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
            colorFilter = ColorFilter.tint(ColorProvider(if (filled) Color(0xFFFFFFFF) else Color(0xFFE2E6EE))),
        )
    }
}

// Spec 002, NFR-3
private suspend fun widgetCover(context: Context, nowPlaying: NowPlaying?): Bitmap =
    if (nowPlaying == null) {
        emptyCover(context)
    } else {
        coverBitmap(context, nowPlaying.song.cover, COVER_PIXELS)
    }

// Spec 002, REQ-24
private fun emptyCover(context: Context): Bitmap {
    val icon = drawableBitmap(context, R.mipmap.ic_launcher, EMPTY_ICON_PIXELS)
    val square = createBitmap(COVER_PIXELS, COVER_PIXELS)
    val margin = (COVER_PIXELS - EMPTY_ICON_PIXELS) / 2f
    Canvas(square).apply {
        drawColor(EMPTY_COVER_COLOR)
        drawBitmap(icon, margin, margin, null)
    }
    return square
}

// Spec 002, REQ-24 NFR-3 NFR-4
private fun clipped(square: Bitmap, width: Dp, height: Dp, roundedRight: Boolean, corner: Dp): Bitmap {
    val unit = COVER_PIXELS / max(width, height).value
    val across = (width.value * unit).roundToInt().coerceAtLeast(1)
    val down = (height.value * unit).roundToInt().coerceAtLeast(1)
    val left = corner.value * unit
    val right = if (roundedRight) left else 0f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setTranslate((across - COVER_PIXELS) / 2f, (down - COVER_PIXELS) / 2f) })
        }
    }
    val outline = Path().apply {
        addRoundRect(
            0f, 0f, across.toFloat(), down.toFloat(),
            floatArrayOf(left, left, right, right, right, right, left, left),
            Path.Direction.CW,
        )
    }
    val picture = createBitmap(across, down)
    Canvas(picture).drawPath(outline, paint)
    return picture
}

class PlayerAction : ActionCallback {
    @OptIn(UnstableApi::class)
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val command = parameters[commandKey]?.let(Command::valueOf) ?: return
        withContext(Dispatchers.Main) {
            val controller = connectController(context.applicationContext)
            try {
                // Spec 018, REQ-5
                withTimeoutOrNull(QUEUE_WAIT_MS) {
                    while (controller.mediaItemCount == 0) delay(QUEUE_CHECK_MS)
                }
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
