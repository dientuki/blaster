package com.dientuki.blaster

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val QUEUE_WAIT_MS = 5_000L
private const val QUEUE_CHECK_MS = 50L
private const val COVER_PIXELS = 300
private const val ARTIST_SIZE = 12f
private const val DIMMED = 0.38f
private val CONTENT_ON_DARK = Color(0xFFE2E6EE)
private val ARTIST_COLOR = Color(0xFFC3C9D6)

private enum class Command { Previous, PlayPause, Next }

private val commandKey = ActionParameters.Key<String>("command")

private data class Painted(val song: Song, val layout: WidgetLayout, val picture: Bitmap?)

// Spec 002, REQ-24 NFR-4
// Spec 011, REQ-2 REQ-3 REQ-4
// Spec 032, REQ-3
class PlayerWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as BlasterApplication
        val song = app.nowPlaying.value?.song
        val first: Map<DpSize, Painted> = song?.let {
            GlanceAppWidgetManager(context).getAppWidgetSizes(id).associateWith { size -> painted(context, song, size) }
        }.orEmpty()
        provideContent {
            val nowPlaying by app.nowPlaying.collectAsState()
            // Spec 030, REQ-5
            val language by app.languages.collectAsState()
            val effects by app.effects.collectAsState()
            // Spec 045, REQ-11
            val output by app.output.collectAsState()
            val size = LocalSize.current
            val current = nowPlaying?.song
            val painted by produceState(first[size], current, size) {
                if (current != null && value?.let { it.song == current && it.layout == layoutOf(size) } != true) {
                    value = painted(context, current, size)
                }
            }
            val drawn = painted
            key(language) {
                if (nowPlaying == null || drawn == null) {
                    EmptyWidget(layoutOf(size))
                } else {
                    val playing = nowPlaying?.playing == true
                    SongWidget(drawn, playing, moves = effects.others, outputIcon = app.widgetIcon(output, playing))
                }
            }
        }
    }
}

class PlayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PlayerWidget()
}

private fun layoutOf(size: DpSize): WidgetLayout = widgetLayout(size.width.value, size.height.value)

// Spec 002, NFR-3
private suspend fun painted(context: Context, song: Song, size: DpSize): Painted {
    val layout = layoutOf(size)
    val picture = if (layout.coverSide == 0f) {
        null
    } else {
        withContext(Dispatchers.Default) { widgetPicture(coverBitmap(context, song.cover, COVER_PIXELS), layout) }
    }
    return Painted(song, layout, picture)
}

@Composable
private fun SongWidget(painted: Painted, playing: Boolean, moves: Boolean, outputIcon: Int?) {
    val context = LocalContext.current
    val layout = painted.layout
    val open = actionStartActivity(openAppIntent(context))
    Box(modifier = GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.widget_background))) {
        if (painted.picture == null) {
            Box(GlanceModifier.fillMaxSize().clickable(open)) {}
        } else {
            Image(
                provider = ImageProvider(painted.picture),
                contentDescription = context.getString(R.string.app_name),
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize().clickable(open),
            )
        }
        if (layout.oneRow) {
            RowSong(painted, playing, moves, outputIcon)
        } else {
            StackedSong(painted, playing, moves, narrowed = outputIcon != null)
        }
        if (outputIcon != null && (layout.outputPlace == OutputPlace.Corner || layout.outputPlace == OutputPlace.Cover)) {
            OutputDisc(layout, outputIcon)
        }
    }
}

// Spec 002, REQ-24
@Composable
private fun OutputDisc(layout: WidgetLayout, icon: Int) {
    Box(GlanceModifier.fillMaxSize().padding(start = layout.outputLeft.dp, top = layout.outputTop.dp)) {
        Box(
            modifier = GlanceModifier.size(WidgetLayout.OUTPUT_DISC.dp).background(ImageProvider(R.drawable.widget_output)),
            contentAlignment = Alignment.Center,
        ) {
            OutputImage(icon, Color.White)
        }
    }
}

@Composable
private fun OutputImage(icon: Int, color: Color) {
    Image(
        provider = ImageProvider(icon),
        contentDescription = null,
        modifier = GlanceModifier.size(WidgetLayout.OUTPUT_ICON.dp),
        colorFilter = ColorFilter.tint(ColorProvider(color)),
    )
}

@Composable
private fun RowSong(painted: Painted, playing: Boolean, moves: Boolean, outputIcon: Int?) {
    val layout = painted.layout
    val song = painted.song
    val beside = layout.shape == WidgetShape.RowWithText
    Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Spacer(GlanceModifier.width(layout.coverSide.dp))
        Column(
            modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(
                start = if (beside) WidgetLayout.ROW_START.dp else 0.dp,
                end = if (beside) WidgetLayout.ROW_END.dp else 0.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (layout.hasText) {
                if (outputIcon != null && layout.outputPlace == OutputPlace.TitleLine) {
                    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(GlanceModifier.defaultWeight()) {
                            MovingText(song.title, layout.textSize, (layout.textWidth - layout.titleRoom).dp, moves, atStart = true)
                        }
                        Spacer(GlanceModifier.width(WidgetLayout.OUTPUT_GAP.dp))
                        OutputImage(outputIcon, CONTENT_ON_DARK)
                    }
                } else {
                    MovingText(song.title, layout.textSize, layout.textWidth.dp, moves, atStart = true)
                }
                Text(
                    text = artistsOf(LocalContext.current, song),
                    maxLines = 1,
                    style = TextStyle(color = ColorProvider(ARTIST_COLOR), fontSize = ARTIST_SIZE.sp),
                    modifier = GlanceModifier.fillMaxWidth(),
                )
            }
            Controls(layout, enabled = true, playing)
        }
    }
}

@Composable
private fun StackedSong(painted: Painted, playing: Boolean, moves: Boolean, narrowed: Boolean) {
    val context = LocalContext.current
    val layout = painted.layout
    val song = painted.song
    val room = if (narrowed) layout.titleRoom else 0f
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(bottom = WidgetLayout.BOTTOM.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(GlanceModifier.fillMaxWidth().padding(start = WidgetLayout.SIDE.dp, end = (WidgetLayout.SIDE + room).dp)) {
            MovingText(
                context.getString(R.string.widget_song, song.title, artistsOf(context, song)),
                layout.textSize,
                (layout.textWidth - room).dp,
                moves,
            )
        }
        Spacer(GlanceModifier.height(WidgetLayout.TEXT_GAP.dp))
        Controls(layout, enabled = true, playing)
    }
}

private fun artistsOf(context: Context, song: Song): String =
    song.artists.joinToString(context.getString(R.string.detail_separator))

// Spec 002, REQ-24
// Spec 011, REQ-4
@Composable
private fun EmptyWidget(layout: WidgetLayout) {
    val context = LocalContext.current
    Box(modifier = GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.widget_background_empty))) {
        Box(modifier = GlanceModifier.fillMaxSize()) {
            if (layout.coverSide > 0f) {
                Box(GlanceModifier.fillMaxSize().padding(start = layout.coverLeft.dp, top = layout.coverTop.dp)) {
                    val plate = when (layout.plate) {
                        Plate.Left -> R.drawable.widget_plate_left
                        Plate.Round -> R.drawable.widget_plate_round
                        Plate.Square -> R.drawable.widget_plate
                    }
                    Box(GlanceModifier.size(layout.coverSide.dp).background(ImageProvider(plate))) {}
                }
                Box(GlanceModifier.fillMaxSize().padding(start = layout.iconLeft.dp, top = layout.iconTop.dp)) {
                    Image(
                        provider = ImageProvider(R.mipmap.ic_launcher),
                        contentDescription = context.getString(R.string.app_name),
                        modifier = GlanceModifier
                            .size(layout.iconSide.dp)
                            .clickable(actionStartActivity(openAppIntent(context))),
                    )
                }
            }
            if (layout.oneRow) {
                Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(GlanceModifier.width(layout.coverSide.dp))
                    Box(GlanceModifier.defaultWeight()) { Controls(layout, enabled = false, playing = false) }
                }
            } else {
                Column(
                    modifier = GlanceModifier.fillMaxSize().padding(bottom = WidgetLayout.BOTTOM.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Controls(layout, enabled = false, playing = false)
                }
            }
        }
    }
}

@Composable
private fun Controls(layout: WidgetLayout, enabled: Boolean, playing: Boolean) {
    Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        WidgetButton(Command.Previous, R.drawable.ic_previous, R.string.action_previous, layout, enabled)
        Spacer(GlanceModifier.width(layout.buttonGap.dp))
        WidgetButton(
            command = Command.PlayPause,
            icon = if (playing) R.drawable.ic_pause else R.drawable.ic_play,
            description = if (playing) R.string.action_pause else R.string.action_play,
            layout = layout,
            enabled = enabled,
            filled = true,
        )
        Spacer(GlanceModifier.width(layout.buttonGap.dp))
        WidgetButton(Command.Next, R.drawable.ic_next, R.string.action_next, layout, enabled)
    }
}

@Composable
private fun WidgetButton(
    command: Command,
    icon: Int,
    description: Int,
    layout: WidgetLayout,
    enabled: Boolean,
    filled: Boolean = false,
) {
    val alpha = if (enabled) 1f else DIMMED
    val side = layout.button.dp
    val tap = GlanceModifier.size(side, layout.tapHeight.dp)
    val area = if (enabled) {
        tap.clickable(actionRunCallback<PlayerAction>(actionParametersOf(commandKey to command.name)))
    } else {
        tap
    }
    val circle = GlanceModifier.size(side)
    Box(modifier = area, contentAlignment = Alignment.Center) {
        Box(
            modifier = if (filled) circle.background(ImageProvider(R.drawable.widget_button), alpha = alpha) else circle,
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(icon),
                contentDescription = LocalContext.current.getString(description),
                alpha = alpha,
                modifier = GlanceModifier.size(side / 2),
                colorFilter = if (enabled && !filled) ColorFilter.tint(ColorProvider(CONTENT_ON_DARK)) else null,
            )
        }
    }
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
