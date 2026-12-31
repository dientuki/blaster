package com.dientuki.blaster

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

private val LARGE = 144.dp
private val SMALL = 56.dp
private val SHRINK = LARGE - SMALL
private val LARGE_COVER = 132.dp
private val SMALL_COVER = 48.dp
private val COVER_STEP = 22.dp
private val EDGE = 2.dp
private val SIDE = 12.dp
private val TEXT_AT = 160.dp
private val BUTTON = 40.dp
private val BUTTONS_TOP = 92.dp
private val GAP = 8.dp
private val LIST_END = 8.dp
private val COVERS_TO_COUNTS = 4.dp
private val PLAY_SIDE = 20.dp
private val PLAY_SIDE_SMALL = 16.dp
private val PLAY_SIDE_ROUND = 12.dp
private val PLAY_SIDE_LEAST = 8.dp
private val GAP_TIGHT = 4.dp
private val PLAY_ICON = 16.dp
private val COUNT_ICON = 14.dp
private val BAR_TITLE_ROOM = 120.dp
private const val MOVING_COVERS = 3
private const val TEXT_GONE = 2.2f
private const val THIRD_LINE_FITS = 1.5f
private const val DIMMED = 0.38f
private const val COME_MS = 240
private const val COME_STAGGER_MS = 35L
private const val COUNTS_AFTER_MS = 70L
private const val BACK_MS = 90
private val ComeEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

// Spec 002, REQ-89
class CollectionTop(
    val title: String,
    val cover: File?,
    val covers: List<File>,
    val albums: Int,
    val songs: Int,
    val line: String?,
    val playable: Boolean,
    val onPlay: () -> Unit,
    val onShuffle: () -> Unit,
    val onOptions: () -> Unit,
)

@Composable
fun rememberCollectionTop(
    title: String,
    group: Group,
    line: String?,
    toPlay: ToPlay,
    play: PlayQueue,
    shuffle: ShuffleQueue,
    onOptions: () -> Unit,
): CollectionTop {
    val covers = remember(group) { headerCovers(group.coverOrder) }
    return CollectionTop(
        title = title,
        cover = group.cover,
        covers = covers,
        albums = group.albums.size,
        songs = group.songCount,
        line = line,
        playable = group.available,
        onPlay = { toPlay.songs.firstOrNull { it.available }?.let { play(toPlay.songs, it, toPlay.name) } },
        onShuffle = { shuffle(toPlay.songs, toPlay.name) },
        onOptions = onOptions,
    )
}

// Spec 048, REQ-2
@Composable
fun yearsLine(albums: List<Album>): String? {
    val years = remember(albums) { yearsOf(albums) } ?: return null
    return if (years.first == years.last) years.first.toString() else stringResource(R.string.year_range, years.first, years.last)
}

// Spec 048, REQ-13
@Composable
fun isLandscape(): Boolean = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

class ListFrame(val lead: Dp, val beyond: Dp)

val StillFrame = ListFrame(0.dp, 0.dp)

class HeaderPlace(val state: LazyGridState, private val short: MutableState<Boolean>, private val shrink: Int) {
    fun size(): Float =
        if (short.value) 0f else headerSize(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset, shrink)

    // Spec 048, REQ-6
    val isShort: Boolean get() = short.value
    val frame: ListFrame get() = if (isShort) ListFrame(0.dp, SHRINK * 2) else ListFrame(SHRINK, SHRINK)
    val drop: Dp get() = if (isShort) 0.dp else SHRINK
}

// Spec 048, REQ-4 REQ-5 REQ-6
@Composable
fun rememberHeaderPlace(state: LazyGridState, shown: Boolean): HeaderPlace {
    val short = rememberSaveable { mutableStateOf(false) }
    val density = LocalDensity.current
    val shrink = with(density) { SHRINK.roundToPx() }
    val end = with(density) { LIST_END.roundToPx() }
    LaunchedEffect(state, shown) {
        if (!shown) return@LaunchedEffect
        snapshotFlow { shortnessOf(state, shrink, end) }.filterNotNull().collect { short.value = it }
    }
    LaunchedEffect(state, shown) {
        if (!shown) return@LaunchedEffect
        snapshotFlow { state.isScrollInProgress }.collect { moving ->
            if (moving || short.value) return@collect
            val offset = state.firstVisibleItemScrollOffset
            settleAt(state.firstVisibleItemIndex, offset, shrink)?.let { target ->
                launch { state.animateScrollBy((target - offset).toFloat()) }
            }
        }
    }
    return remember(state, short, shrink) { HeaderPlace(state, short, shrink) }
}

private fun shortnessOf(state: LazyGridState, shrink: Int, end: Int): Boolean? {
    val info = state.layoutInfo
    val first = info.visibleItemsInfo.firstOrNull()
    if (first == null || state.canScrollBackward) return null
    if (info.visibleItemsInfo.last().index < info.totalItemsCount - 1) return false
    val bottom = info.visibleItemsInfo.maxOf { it.offset.y + it.size.height }
    return isShortList(bottom, lead = first.size.height, end = end, seen = info.viewportSize.height - shrink)
}

@Composable
fun UnderHeader(
    top: CollectionTop,
    place: HeaderPlace,
    dimmed: Boolean,
    modifier: Modifier = Modifier,
    tabs: @Composable () -> Unit = {},
    list: @Composable () -> Unit,
) {
    val short = place.isShort
    val background = MaterialTheme.colorScheme.background
    Layout(
        contents = listOf(
            { Header(top, place, dimmed) },
            { Column(Modifier.background(background)) { tabs() } },
            { Box { list() } },
        ),
        modifier = modifier.fillMaxSize().clipToBounds(),
    ) { (headers, rows, lists), constraints ->
        val width = constraints.maxWidth
        val large = LARGE.roundToPx()
        val small = SMALL.roundToPx()
        val shrink = large - small
        val header = headers.first().measure(Constraints.fixed(width, large))
        val row = rows.first().measure(Constraints(minWidth = width, maxWidth = width))
        val seen = (constraints.maxHeight - small - row.height).coerceAtLeast(0)
        val body = lists.first().measure(Constraints.fixed(width, seen + shrink))
        layout(width, constraints.maxHeight) {
            body.place(0, (if (short) large else small) + row.height)
            header.place(0, 0)
            row.placeWithLayer(0, large) { translationY = -shrink * place.size() }
        }
    }
}

@Composable
private fun Header(top: CollectionTop, place: HeaderPlace, dimmed: Boolean) {
    val size = place::size
    val small by remember(place) { derivedStateOf { place.size() >= 1f } }
    val faded by remember(place) { derivedStateOf { place.size() * TEXT_GONE >= 1f } }
    val coming = rememberComing(place.state, small)
    val background = MaterialTheme.colorScheme.background
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(background, size = Size(this.size.width, (LARGE - SHRINK * size()).toPx()))
            }
            .greyedWhen(dimmed),
    ) {
        val row = rowFor(top, maxWidth - SIDE - SMALL_COVER - COVERS_TO_COUNTS - GAP * 3 - BUTTON * 2 - SIDE / 3)
        Covers(top, top.covers.take(row.covers), coming, size, Modifier.offset(x = SIDE))
        Column(
            Modifier
                .offset(x = TEXT_AT)
                .width(maxWidth - TEXT_AT - SIDE / 3)
                .graphicsLayer { alpha = (1f - TEXT_GONE * size()).coerceAtLeast(0f) }
                .then(if (faded) Modifier.clearAndSetSemantics {} else Modifier),
        ) {
            val main = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurface)
            OneLine(pluralStringResource(R.plurals.song_count, top.songs, top.songs), main)
            OneLine(pluralStringResource(R.plurals.album_count, top.albums, top.albums), main)
            if (top.line != null && LocalDensity.current.fontScale <= THIRD_LINE_FITS) {
                OneLine(top.line, main.copy(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant))
            }
        }
        val large = largeRowFor(maxWidth - SIDE - LARGE_COVER - GAP - SIDE / 3)
        Actions(
            top = top,
            large = large,
            word = row.word,
            dimmed = dimmed,
            small = small,
            counts = coming.counts,
            size = size,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = SIDE / 3)
                .graphicsLayer { translationY = (BUTTONS_TOP - SHRINK * size()).toPx() },
        )
    }
}

// Spec 048, REQ-13
@Composable
fun BarHeader(top: CollectionTop, dimmed: Boolean) {
    BoxWithConstraints {
        val row = rowFor(top, maxWidth - BAR_TITLE_ROOM - SIDE * 2 - SMALL_COVER - GAP * 3 - BUTTON * 2)
        val coming = rememberComing(Unit, true)
        Row(Modifier.padding(start = SIDE * 2).greyedWhen(dimmed), verticalAlignment = Alignment.CenterVertically) {
            val out = minOf(row.covers, top.covers.size)
            Box(Modifier.padding(end = GAP).width(SMALL_COVER + COVER_STEP * out).height(SMALL_COVER)) {
                Covers(top, top.covers.take(row.covers), coming, { 1f }, Modifier)
            }
            Actions(top, LargeRow(PLAY_SIDE.value, GAP.value), row.word, dimmed, small = true, counts = coming.counts, size = { 1f })
        }
    }
}

@Composable
private fun OneLine(text: String, style: TextStyle) {
    Text(text, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun countsStyle(): TextStyle =
    TextStyle(fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun playStyle(): TextStyle = TextStyle(fontSize = 15.sp, color = MaterialTheme.colorScheme.onPrimary)

private fun formatted(count: Int): String = String.format(Locale.getDefault(), "%,d", count)

// Spec 048, REQ-10 NFR-5
@Composable
private fun largeRowFor(room: Dp): LargeRow {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val play = playStyle()
    val word = stringResource(R.string.action_play)
    return remember(measurer, density, play, word, room) {
        val wordWidth = with(density) { measurer.measure(word, play).size.width.toDp() }
        largeRow(
            room = room.value,
            fixed = (PLAY_ICON + GAP + wordWidth + BUTTON * 2).value,
            gap = GAP.value,
            tight = GAP_TIGHT.value,
            side = PLAY_SIDE.value,
            least = PLAY_SIDE_LEAST.value,
        )
    }
}

@Composable
private fun rowFor(top: CollectionTop, room: Dp): SmallRow {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val counts = countsStyle()
    val play = playStyle()
    val word = stringResource(R.string.action_play)
    return remember(measurer, density, counts, play, word, top.albums, top.songs, room) {
        with(density) {
            val widest = listOf(top.albums, top.songs).maxOf { measurer.measure(formatted(it), counts).size.width }
            val wordWidth = measurer.measure(word, play).size.width
            smallRow(
                room.toPx(),
                SmallMeasures(
                    fixed = 0f,
                    coverStep = COVER_STEP.toPx(),
                    counts = widest + (COUNT_ICON + 4.dp).toPx(),
                    playWithWord = (PLAY_SIDE_SMALL * 2 + 16.dp + GAP).toPx() + wordWidth,
                    playRound = BUTTON.toPx(),
                ),
            )
        }
    }
}

private class Coming(start: Float) {
    val covers: List<Animatable<Float, AnimationVector1D>> = List(MOVING_COVERS) { Animatable(start) }
    val counts = Animatable(start)
}

// Spec 048, REQ-7 REQ-9 NFR-2
@Composable
private fun rememberComing(key: Any, out: Boolean): Coming {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val effects by app.effects.collectAsState()
    val coming = remember(key) { Coming(if (out) 1f else 0f) }
    LaunchedEffect(coming, out) {
        val target = if (out) 1f else 0f
        val still = !effects.others || coroutineContext[MotionDurationScale]?.scaleFactor == 0f
        val all = coming.covers.mapIndexed { index, it -> it to index * COME_STAGGER_MS } + (coming.counts to COUNTS_AFTER_MS)
        all.forEach { (moving, wait) ->
            launch {
                if (moving.targetValue == target && moving.value == target) return@launch
                if (still) {
                    moving.snapTo(target)
                } else if (out) {
                    delay(wait)
                    moving.animateTo(target, tween(COME_MS, easing = ComeEasing))
                } else {
                    moving.animateTo(target, tween(BACK_MS, easing = FastOutLinearInEasing))
                }
            }
        }
    }
    return coming
}

@Composable
private fun Covers(
    top: CollectionTop,
    others: List<File>,
    coming: Coming,
    size: () -> Float,
    modifier: Modifier,
    @DrawableRes missing: Int = R.drawable.cover_missing_album,
) {
    val background = MaterialTheme.colorScheme.background
    val greyed = !top.playable
    Box(modifier) {
        others.indices.reversed().forEach { index ->
            Box(
                Modifier
                    .offset(x = -EDGE, y = -EDGE)
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .graphicsLayer { translationX = (COVER_STEP * (index + 1)).toPx() * coming.covers[index].value }
                    .background(background, RoundedCornerShape(10.dp))
                    .padding(EDGE),
            ) {
                Cover(others[index], Modifier.size(SMALL_COVER), greyed = greyed, missing = missing)
            }
        }
        Cover(
            top.cover,
            Modifier
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .drawBehind {
                    val edge = EDGE.toPx()
                    val side = (LARGE_COVER + (SMALL_COVER - LARGE_COVER) * size()).toPx()
                    drawRoundRect(
                        background,
                        topLeft = Offset(-edge, -edge),
                        size = Size(side + edge * 2, side + edge * 2),
                        cornerRadius = CornerRadius((10.dp - 2.dp * size()).toPx() + edge),
                    )
                }
                .size(LARGE_COVER)
                .graphicsLayer {
                    val scale = (LARGE_COVER + (SMALL_COVER - LARGE_COVER) * size()) / LARGE_COVER
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0f)
                    shape = RoundedCornerShape((10.dp - 2.dp * size()) / scale)
                    clip = true
                },
            radius = 0.dp,
            greyed = greyed,
            missing = missing,
        )
    }
}

@Composable
private fun Actions(
    top: CollectionTop,
    large: LargeRow,
    word: Boolean,
    dimmed: Boolean,
    small: Boolean,
    counts: Animatable<Float, AnimationVector1D>,
    size: () -> Float,
    modifier: Modifier = Modifier,
) {
    val enabled = top.playable && !dimmed
    val shade = if (top.playable) 1f else DIMMED
    val gap = if (small) GAP else large.gap.dp
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
        Counts(top, small, counts)
        Play(word, large.side.dp, enabled, shade, size, top.onPlay)
        Box(
            Modifier
                .alpha(shade)
                .size(BUTTON)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = top.onShuffle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_shuffle),
                stringResource(R.string.action_shuffle),
                Modifier.size(20.dp),
                MaterialTheme.colorScheme.onSurface,
            )
        }
        IconButton(onClick = top.onOptions, modifier = Modifier.alpha(shade).size(BUTTON), enabled = enabled) {
            Icon(
                painterResource(R.drawable.ic_options),
                stringResource(R.string.action_collection_options, top.title),
                Modifier.size(24.dp),
                MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

// Spec 048, REQ-9 NFR-6
@Composable
private fun Counts(top: CollectionTop, small: Boolean, shown: Animatable<Float, AnimationVector1D>) {
    val albums = pluralStringResource(R.plurals.album_count, top.albums, top.albums)
    val songs = pluralStringResource(R.plurals.song_count, top.songs, top.songs)
    Column(
        Modifier
            .graphicsLayer { alpha = shown.value }
            .clearAndSetSemantics { if (small) contentDescription = "$albums, $songs" },
        horizontalAlignment = Alignment.End,
    ) {
        Count(top.albums, R.drawable.ic_album)
        Count(top.songs, R.drawable.ic_song)
    }
}

@Composable
private fun Count(count: Int, @DrawableRes icon: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(formatted(count), style = countsStyle(), maxLines = 1, softWrap = false)
        Icon(painterResource(icon), null, Modifier.size(COUNT_ICON), MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// Spec 048, REQ-10 NFR-6
@Composable
private fun Play(word: Boolean, largeSide: Dp, enabled: Boolean, shade: Float, size: () -> Float, onClick: () -> Unit) {
    val label = stringResource(R.string.action_play)
    val round = { if (word) 0f else size() }
    val side: Modifier = Modifier.layout { measurable, _ ->
        val placeable = measurable.measure(Constraints())
        val narrowed = if (word) minOf(largeSide, PLAY_SIDE_SMALL) else PLAY_SIDE_ROUND
        layout((largeSide - (largeSide - narrowed) * size()).roundToPx(), placeable.height) {}
    }
    Row(
        Modifier
            .alpha(shade)
            .height(BUTTON)
            .clip(RoundedCornerShape(BUTTON / 2))
            .background(MaterialTheme.colorScheme.primary)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(side)
        Icon(painterResource(R.drawable.ic_play), null, Modifier.size(PLAY_ICON), MaterialTheme.colorScheme.onPrimary)
        Box(
            Modifier.clipToBounds().layout { measurable, _ ->
                val placeable = measurable.measure(Constraints())
                layout((placeable.width * (1f - round())).roundToInt(), placeable.height) { placeable.place(0, 0) }
            },
        ) {
            Text(label, Modifier.padding(start = GAP).clearAndSetSemantics {}, style = playStyle(), maxLines = 1, softWrap = false)
        }
        Box(side)
    }
}
