package com.dientuki.blaster

import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

// Spec 002, REQ-48
const val SONG_TITLE_LINES = 2

val LocalLibrary = compositionLocalOf<Library> { error("No library provided") }

val LocalPlayer = compositionLocalOf<Player?> { null }

class RadioActions(val play: (RadioOrigin) -> Unit, val similar: () -> Unit)

val LocalRadio = compositionLocalOf<RadioActions> { error("No radio provided") }

fun formatTime(seconds: Long): String =
    String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60)

@Composable
fun joinedArtists(song: Song): String = song.artists.joinToString(stringResource(R.string.detail_separator))

private val NoColour = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

// Spec 002, REQ-43
fun Modifier.greyedWhen(greyed: Boolean): Modifier = if (greyed) alpha(0.38f) else this

// Spec 002, REQ-43
@Composable
fun Modifier.spokenAsUnavailable(greyed: Boolean): Modifier {
    if (!greyed) return this
    val spoken = stringResource(R.string.song_unavailable)
    return semantics(mergeDescendants = true) { stateDescription = spoken }
}

// Spec 007, REQ-13 NFR-2
@Composable
fun Cover(
    cover: File?,
    modifier: Modifier = Modifier,
    radius: Dp = 8.dp,
    empty: Boolean = false,
    greyed: Boolean = false,
) {
    if (empty) {
        val spoken = stringResource(R.string.player_empty)
        MissingShape(modifier.semantics { contentDescription = spoken }, radius)
    } else {
        val missing = painterResource(R.drawable.cover_missing)
        AsyncImage(
            model = cover,
            contentDescription = null,
            modifier = modifier.clip(RoundedCornerShape(radius)),
            placeholder = missing,
            error = missing,
            fallback = missing,
            contentScale = ContentScale.Crop,
            colorFilter = if (greyed) NoColour else null,
        )
    }
}

// Spec 002, REQ-40
@Composable
private fun MissingShape(modifier: Modifier, radius: Dp = 5.dp) {
    Box(modifier.background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(radius)))
}

// Spec 002, REQ-40
@Composable
fun TextOrShape(
    text: String?,
    shapeWidth: Dp,
    style: TextStyle,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
) {
    Box(contentAlignment = Alignment.CenterStart) {
        Text(text.orEmpty(), style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
        if (text == null) {
            val height = with(LocalDensity.current) { (style.fontSize * 0.9f).toDp() }
            MissingShape(Modifier.size(shapeWidth, height))
        }
    }
}

@Composable
fun IconAction(
    @DrawableRes icon: Int,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    enabled: Boolean = true,
    onClick: () -> Unit = {},
) {
    IconButton(onClick, Modifier.alpha(if (enabled) 1f else 0.38f).then(modifier).size(size), enabled) {
        Icon(painterResource(icon), description, Modifier.size(iconSize), tint)
    }
}

// Spec 002, REQ-29
@Composable
fun PlayButtons(enabled: Boolean, onPlay: () -> Unit, onShuffle: () -> Unit) {
    Button(onClick = onPlay, enabled = enabled) {
        Icon(painterResource(R.drawable.ic_play), contentDescription = null, Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.action_play))
    }
    IconAction(
        icon = R.drawable.ic_shuffle,
        description = stringResource(R.string.action_shuffle),
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        size = 40.dp,
        iconSize = 20.dp,
        enabled = enabled,
        onClick = onShuffle,
    )
}

@Composable
fun TitleBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(start = if (onBack == null) 20.dp else 8.dp, end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconAction(R.drawable.ic_back, stringResource(R.string.action_back), onClick = onBack)
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = if (onBack == null) {
                MaterialTheme.typography.headlineMedium
            } else {
                MaterialTheme.typography.titleLarge
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        actions()
    }
}

@Composable
fun TwoLines(
    title: String?,
    subtitle: String?,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    subtitleLines: Int = 1,
    titleLines: Int = 1,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        TextOrShape(
            text = title,
            shapeWidth = 130.dp,
            style = MaterialTheme.typography.bodyLarge,
            color = if (highlighted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
            maxLines = titleLines,
        )
        if (subtitle != null || title == null) {
            TextOrShape(
                text = subtitle,
                shapeWidth = 100.dp,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = subtitleLines,
            )
        }
    }
}

@Composable
fun ListRow(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    subtitleLines: Int = 1,
    onClick: (() -> Unit)? = null,
    greyed: Boolean = false,
    titleLines: Int = 1,
    onLongClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
    leading: @Composable () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 60.dp).greyedWhen(greyed),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (onClick == null) Modifier else Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick),
                )
                .spokenAsUnavailable(greyed),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            TwoLines(title, subtitle, Modifier.weight(1f), highlighted, subtitleLines, titleLines)
        }
        trailing()
    }
}

@Composable
fun Duration(seconds: Int?) {
    if (seconds == null) return
    Text(
        text = formatTime(seconds.toLong()),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(UnstableApi::class)
@Composable
fun TransportButtons(
    player: Player?,
    nowPlaying: NowPlaying?,
    large: Boolean,
    spacing: Dp = if (large) 28.dp else 2.dp,
) {
    val side = if (large) 56.dp else 44.dp
    val sideIcon = if (large) 30.dp else 24.dp
    val enabled = nowPlaying != null
    val playing = nowPlaying?.playing == true
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(
            icon = R.drawable.ic_previous,
            description = stringResource(R.string.action_previous),
            size = side,
            iconSize = sideIcon,
            enabled = enabled,
        ) {
            player?.seekToPrevious()
        }
        IconAction(
            icon = if (playing) R.drawable.ic_pause else R.drawable.ic_play,
            description = stringResource(if (playing) R.string.action_pause else R.string.action_play),
            modifier = if (large) {
                Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
            } else {
                Modifier
            },
            size = if (large) 80.dp else 44.dp,
            iconSize = if (large) 32.dp else 24.dp,
            tint = if (large) MaterialTheme.colorScheme.onPrimary else LocalContentColor.current,
            enabled = enabled,
        ) {
            Util.handlePlayPauseButtonAction(player)
        }
        IconAction(
            icon = R.drawable.ic_next,
            description = stringResource(R.string.action_next),
            size = side,
            iconSize = sideIcon,
            enabled = enabled,
        ) {
            player?.seekToNext()
        }
    }
}

// Spec 002, REQ-13 REQ-42
@Composable
fun PositionBar(player: Player?, empty: Boolean = false, seconds: Int? = null) {
    // Spec 018, REQ-5
    val known by rememberUpdatedState((seconds ?: 0) * 1000L)
    var position by remember { mutableLongStateOf(0L) }
    var length by remember { mutableLongStateOf(0L) }
    var dragged by remember { mutableStateOf<Float?>(null) }
    val seekable = player != null && !empty && length > 0L
    LaunchedEffect(player) {
        while (player != null) {
            length = player.duration.takeIf { it != C.TIME_UNSET } ?: known
            position = player.currentPosition.coerceIn(0L, length)
            delay(200)
        }
    }
    val seekTo: (Float) -> Unit = { fraction ->
        position = (fraction * length).toLong()
        player?.seekTo(position)
    }
    val shown = dragged?.let { (it * length).toLong() } ?: position
    val elapsed = formatTime(shown / 1000)
    val total = formatTime(length / 1000)
    val spoken = stringResource(R.string.playback_position, elapsed, total)
    val played = if (empty || length == 0L) 0f else shown.toFloat() / length
    Column(
        modifier = Modifier
            .clearAndSetSemantics {
                if (!empty) contentDescription = spoken
                if (seekable) {
                    progressBarRangeInfo = ProgressBarRangeInfo(played, 0f..1f)
                    setProgress { target ->
                        seekTo(target.coerceIn(0f, 1f))
                        true
                    }
                }
            }
            .pointerInput(player, seekable) {
                if (seekable) detectTapGestures { seekTo((it.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(player, seekable) {
                if (!seekable) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { dragged = (it.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = {
                        dragged?.let(seekTo)
                        dragged = null
                    },
                    onDragCancel = { dragged = null },
                ) { change, _ -> dragged = (change.position.x / size.width).coerceIn(0f, 1f) }
            }
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.outlineVariant),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(played)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.secondary),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(elapsed, total).forEach {
                TextOrShape(
                    text = it.takeUnless { empty },
                    shapeWidth = 26.dp,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
