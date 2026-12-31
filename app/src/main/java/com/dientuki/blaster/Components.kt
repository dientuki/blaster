package com.dientuki.blaster

import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import coil3.compose.AsyncImage
import java.io.File
import java.util.Locale
import kotlinx.coroutines.delay

// Spec 002, REQ-48
const val SONG_TITLE_LINES = 2

private const val LONGEST_SECONDS = 99L * 60 + 59

val LocalLibrary = compositionLocalOf<Library> { error("No library provided") }

val LocalPlayer = compositionLocalOf<Player?> { null }

val LocalCurrentSong = compositionLocalOf<Song?> { null }

class RadioActions(val play: (RadioOrigin) -> Unit)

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
    @DrawableRes missing: Int = R.drawable.cover_missing,
    onReady: () -> Unit = {},
    onFailed: () -> Unit = {},
) {
    if (empty) {
        val spoken = stringResource(R.string.player_empty)
        MissingShape(modifier.semantics { contentDescription = spoken }, radius)
    } else {
        val drawn = painterResource(missing)
        AsyncImage(
            model = cover,
            contentDescription = null,
            modifier = modifier.clip(RoundedCornerShape(radius)),
            placeholder = drawn,
            error = drawn,
            fallback = drawn,
            onSuccess = { onReady() },
            onError = {
                onFailed()
                onReady()
            },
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

// Spec 002, REQ-11 REQ-29
@Composable
fun RowScope.PlayButtons(enabled: Boolean, onPlay: () -> Unit, onShuffle: () -> Unit) {
    val label = stringResource(R.string.action_play)
    Button(
        onClick = onPlay,
        modifier = Modifier.weight(1f, fill = false).widthIn(min = 40.dp).semantics { contentDescription = label },
        enabled = enabled,
        contentPadding = PaddingValues(),
    ) {
        PlayFace(label)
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

// Spec 002, REQ-11
@Composable
private fun PlayFace(word: String) {
    Layout(
        content = {
            Icon(painterResource(R.drawable.ic_play), contentDescription = null, Modifier.size(16.dp))
            Text(word, Modifier.padding(start = 8.dp).clearAndSetSemantics {}, maxLines = 1, softWrap = false)
        },
    ) { measurables, constraints ->
        val (icon, text) = measurables.map { it.measure(Constraints()) }
        val worded = icon.width + text.width + 4.dp.roundToPx() * 2 <= constraints.maxWidth
        val content = if (worded) icon.width + text.width else icon.width
        val side = if (worded) {
            ((constraints.maxWidth - content) / 2).coerceAtMost(24.dp.roundToPx())
        } else {
            12.dp.roundToPx()
        }
        val height = maxOf(icon.height, text.height)
        layout(content + side * 2, height) {
            icon.placeRelative(side, (height - icon.height) / 2)
            if (worded) text.placeRelative(side + icon.width, (height - text.height) / 2)
        }
    }
}

// Spec 002, REQ-62
@Composable
fun TitleBar(
    title: String,
    onBack: (() -> Unit)? = null,
    under: (@Composable () -> Unit)? = null,
    // Spec 048, REQ-13
    beside: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            if (onBack == null) {
                AppIcon(40.dp)
            } else {
                IconAction(R.drawable.ic_back, stringResource(R.string.action_back), onClick = onBack)
            }
        }
        Column(Modifier.weight(1f)) {
            val name: @Composable (Modifier) -> Unit = {
                Text(
                    text = title,
                    modifier = it,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (beside == null) {
                name(Modifier)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    name(Modifier.weight(1f, fill = false))
                    beside()
                }
            }
            under?.invoke()
        }
        actions()
    }
}

@Composable
fun AppIcon(size: Dp) {
    Box(Modifier.size(size).clip(CircleShape).background(colorResource(R.color.ic_launcher_background))) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().scale(1.5f),
        )
    }
}

val LocalFavorites = compositionLocalOf<Set<String>> { emptySet() }

// Spec 002, REQ-56
@Composable
fun isFavorite(songs: List<Song>): Boolean {
    val saved = LocalFavorites.current
    return songs.isNotEmpty() && songs.all { it.path in saved }
}

@Composable
fun FavoriteMark(song: Song) {
    if (!isFavorite(listOf(song))) return
    Icon(
        painterResource(R.drawable.ic_favorite_filled),
        contentDescription = stringResource(R.string.playlist_favorites),
        modifier = Modifier.size(16.dp),
        tint = MaterialTheme.colorScheme.primary,
    )
}

// Spec 002, REQ-56
@Composable
fun FavoriteCover(
    favorite: Boolean,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    cover: @Composable () -> Unit,
) {
    Box(modifier) {
        cover()
        if (favorite) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(if (small) 4.dp else 8.dp)
                    .size(if (small) 22.dp else 26.dp)
                    .background(MaterialTheme.colorScheme.background, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_favorite_filled),
                    contentDescription = stringResource(R.string.playlist_favorites),
                    modifier = Modifier.size(if (small) 13.dp else 15.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

// Spec 002, REQ-11 REQ-57
@Composable
fun CollectionHeader(
    title: String,
    cover: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        cover()
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                modifier = Modifier.basicMarquee(),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
            )
            content()
        }
    }
}

// Spec 002, REQ-18
class Mark(val icon: Int, val spoken: Int)

fun markOf(kind: PlaylistKind): Mark? = when (kind) {
    PlaylistKind.Manual -> Mark(R.drawable.ic_hand, R.string.smart_mark_manual)
    PlaylistKind.Smart -> Mark(R.drawable.ic_smart, R.string.smart_kind_smart)
    PlaylistKind.Favorites -> null
}

@Composable
fun SecondLine(text: String?, mark: Mark?, maxLines: Int = 1) {
    val style = MaterialTheme.typography.bodySmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    if (mark == null) {
        TextOrShape(text = text, shapeWidth = 100.dp, style = style, color = color, maxLines = maxLines)
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(mark.icon), stringResource(mark.spoken), Modifier.size(14.dp), color)
        Text(text.orEmpty(), style = style, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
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
    mark: Mark? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        TextOrShape(
            text = title,
            shapeWidth = 130.dp,
            style = MaterialTheme.typography.bodyLarge,
            color = if (highlighted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
            maxLines = titleLines,
        )
        if (subtitle != null || title == null) SecondLine(subtitle, mark, subtitleLines)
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
    sounding: Boolean = false,
    mark: Mark? = null,
    selected: Boolean? = null,
    numbered: Boolean = false,
    actions: List<CustomAccessibilityAction> = emptyList(),
    trailing: @Composable RowScope.() -> Unit = {},
    leading: @Composable () -> Unit,
) {
    // Spec 046, REQ-6 NFR-6
    val select = stringResource(R.string.selection_start)
    Box(
        if (selected != true) {
            modifier
        } else {
            modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
        },
    ) {
        // Spec 002, REQ-63
        // Spec 028, REQ-2
        if (sounding) {
            Visualizer(Modifier.matchParentSize().padding(top = 14.dp).alpha(BEHIND_TEXT_ALPHA), behindText = true)
        }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).greyedWhen(greyed),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (onClick == null && onLongClick == null) {
                            Modifier
                        } else {
                            Modifier.combinedClickable(
                                onClick = onClick ?: {},
                                onLongClickLabel = select.takeIf { onLongClick != null },
                                onLongClick = onLongClick,
                            )
                        },
                    )
                    .spokenAsUnavailable(greyed)
                    .then(
                        if (selected == null && actions.isEmpty()) {
                            Modifier
                        } else {
                            Modifier.semantics(mergeDescendants = true) {
                                if (selected != null) this.selected = selected
                                if (actions.isNotEmpty()) customActions = actions
                            }
                        },
                    ),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selected == true && numbered) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(Modifier.alpha(0f).clearAndSetSemantics {}) { leading() }
                        NumberTick()
                    }
                } else if (selected == true) {
                    Box {
                        leading()
                        DarkTick()
                    }
                } else {
                    leading()
                }
                TwoLines(title, subtitle, Modifier.weight(1f), highlighted, subtitleLines, titleLines, mark)
            }
            trailing()
        }
    }
}

// Spec 002, REQ-74
// Spec 036, REQ-7
@Composable
fun Duration(seconds: Int?) {
    val style = MaterialTheme.typography.bodySmall
    Box(contentAlignment = Alignment.CenterEnd) {
        Text(formatTime(LONGEST_SECONDS), Modifier.alpha(0f).clearAndSetSemantics {}, style = style)
        if (seconds != null) {
            Text(formatTime(seconds.toLong()), style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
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
                Modifier
                    .heightIn(max = 80.dp)
                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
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
fun PositionBar(player: Player?, empty: Boolean = false, seconds: Int? = null, onTop: Boolean = false) {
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
            .padding(top = if (onTop) 0.dp else 8.dp, bottom = if (onTop) 0.dp else 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (onTop) 4.dp else 8.dp),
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
