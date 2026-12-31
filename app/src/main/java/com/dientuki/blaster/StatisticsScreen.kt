package com.dientuki.blaster

import android.icu.text.SimpleDateFormat
import android.os.SystemClock
import android.text.format.DateUtils
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

private class Moments(val moments: LongArray?)

private class Shown(val period: Period, val statistics: Statistics?)

// Spec 043, REQ-1
private val STATISTICS_TABS = listOf(Tab.Artists, Tab.Albums, Tab.Genres, Tab.Tracks)

// Spec 002, REQ-84
// Spec 043, REQ-1 REQ-5 REQ-7 REQ-8 NFR-1 NFR-4
@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun StatisticsScreen(onBack: () -> Unit, navigate: (Route, String) -> Unit, play: (List<Song>, Song) -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val zone = remember { ZoneId.systemDefault() }
    var span by rememberSaveable { mutableStateOf(Span.Month) }
    var year by rememberSaveable { mutableStateOf(YearMonth.now(zone).year) }
    var month by rememberSaveable { mutableStateOf(YearMonth.now(zone).monthValue) }
    var tab by rememberSaveable { mutableStateOf(Tab.Artists) }
    val period = Period(span, YearMonth.of(year, month))
    val choose: (Period) -> Unit = {
        span = it.span
        year = it.month.year
        month = it.month.monthValue
    }
    val (asChart, toggle) = rememberGrid(GridView.Statistics)
    val unknownArtist = stringResource(R.string.unknown_artist)

    val moments by remember { app.listens.moments().map { Moments(it) } }.collectAsStateWithLifecycle(null)
    val asked = rememberUpdatedState(period)
    val shown by remember(unknownArtist) {
        snapshotFlow { asked.value }.flatMapLatest { wanted ->
            var started: Long? = SystemClock.elapsedRealtime()
            combine(app.listens.between(wanted.from(zone), wanted.until(zone)), app.library.filterNotNull()) { heard, library ->
                val statistics = heard?.let { statisticsOf(it, library, unknownArtist) }
                started?.let {
                    Log.i(PLAYBACK_LOG, "Statistics: ${wanted.span}, ${statistics?.total} times, ${SystemClock.elapsedRealtime() - it} ms")
                }
                started = null
                Shown(wanted, statistics)
            }.flowOn(Dispatchers.Default)
        }
    }.collectAsStateWithLifecycle(null)

    val list = rememberLazyListState()
    val heard = shown
    val read = moments
    val failed = (read != null && read.moments == null) || (heard != null && heard.statistics == null)

    // Spec 046, REQ-6
    val ranked = remember(heard) { heard?.statistics?.songs.orEmpty().map { it.item } }
    val (picks, chosen) = rememberSelecting(Tab.Tracks, ranked, { it.path }, { it.available }, ready = heard?.statistics != null)

    Column(Modifier.fillMaxSize()) {
        if (picks.active) {
            SelectionBar(Tab.Tracks, ranked, chosen, { it.path }, { it.available }, { listOf(it) })
        } else {
            TitleBar(stringResource(R.string.stats_title), onBack) {
                if (!failed) {
                    IconAction(
                        icon = if (asChart) R.drawable.ic_list else R.drawable.ic_statistics,
                        description = stringResource(if (asChart) R.string.action_show_list else R.string.stats_show_chart),
                        onClick = toggle,
                    )
                }
            }
        }
        if (failed) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyText(R.string.smart_heard_failed, Modifier.padding(horizontal = 40.dp))
            }
            return@Column
        }
        val times = read?.moments ?: return@Column
        val statistics = heard?.statistics ?: return@Column
        val limits = remember(times) { limitsOf(times, System.currentTimeMillis(), zone) }
        LazyColumn(state = list, modifier = Modifier.fillMaxSize()) {
            item(key = "top") {
                Box(Modifier.padding(bottom = 12.dp)) {
                    if (asChart) {
                        Chart(times, period, heard.period, statistics.total, limits, zone, choose)
                    } else {
                        Choices(period, heard.period, statistics.total, limits, choose)
                    }
                }
            }
            stickyHeader(key = "tabs") {
                Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                    Tabs(STATISTICS_TABS, tab, enabled = !picks.active, title = Tab::title) { tab = it }
                }
            }
            if (statistics.songs.isEmpty()) {
                item(key = "empty") {
                    Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                        EmptyText(R.string.stats_empty, Modifier.padding(horizontal = 40.dp))
                    }
                }
            } else {
                when (tab) {
                    Tab.Artists -> groups(statistics.artists) { navigate(Route.ArtistAlbums, it) }
                    Tab.Genres -> groups(statistics.genres) { navigate(Route.GenreAlbums, it) }
                    Tab.Albums -> albums(statistics.albums) { navigate(Route.AlbumDetail, it) }
                    Tab.Tracks -> songs(statistics.songs, play, picks)
                    Tab.Decades -> Unit
                }
            }
        }
    }
}

private fun LazyListScope.groups(found: List<Ranked<Group>>, open: (String) -> Unit) {
    itemsIndexed(found, key = { _, it -> "group:${it.item.name}" }) { at, entry ->
        val group = entry.item
        HeardRow(at, entry.times, found.first().times, group.name, null, greyed = !group.available, onClick = { open(group.name) }) {
            Cover(group.cover, Modifier.size(48.dp), greyed = !group.available, missing = R.drawable.cover_missing_album)
        }
    }
}

private fun LazyListScope.albums(found: List<Ranked<Album>>, open: (String) -> Unit) {
    itemsIndexed(found, key = { _, it -> "album:${it.item.id}" }) { at, entry ->
        val album = entry.item
        val artists = album.artists.joinToString(stringResource(R.string.detail_separator))
        HeardRow(at, entry.times, found.first().times, album.title, artists, greyed = !album.available, onClick = { open(album.id) }) {
            Cover(album.cover, Modifier.size(48.dp), greyed = !album.available, missing = R.drawable.cover_missing_album)
        }
    }
}

private fun LazyListScope.songs(found: List<Ranked<Song>>, play: (List<Song>, Song) -> Unit, picks: Selecting<Song>) {
    val all = found.map { it.item }
    itemsIndexed(found, key = { _, it -> "song:${it.item.path}" }) { at, entry ->
        val song = entry.item
        // Spec 043, REQ-13
        val artists = if (LocalLibrary.current.songAt(song.path) == null) null else joinedArtists(song)
        SwipeRow(enabled = !picks.active, onFavorite = favoriteSwipe(song)) { actions ->
            HeardRow(
                at,
                entry.times,
                found.first().times,
                song.title,
                artists,
                greyed = !song.available,
                onClick = if (picks.active) picks.tap(song) else { { play(all, song) }.takeIf { song.available } },
                onHold = picks.start(song),
                selected = picks.selected(song),
                actions = actions,
            ) {
                Cover(song.cover, Modifier.size(48.dp), greyed = !song.available)
            }
        }
    }
}

@Composable
private fun HeardRow(
    at: Int,
    times: Int,
    top: Int,
    title: String,
    subtitle: String?,
    greyed: Boolean,
    onClick: (() -> Unit)?,
    onHold: (() -> Unit)? = null,
    selected: Boolean? = null,
    actions: List<CustomAccessibilityAction> = emptyList(),
    cover: @Composable () -> Unit,
) {
    val bar = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    val spoken = pluralStringResource(R.plurals.stats_times, times, times)
    ListRow(
        title = title,
        subtitle = subtitle,
        modifier = Modifier
            .drawBehind {
                val inset = 3.dp.toPx()
                val corner = CornerRadius(8.dp.toPx())
                val length = size.width * times / top
                val shape = RoundRect(
                    left = 0f,
                    top = inset,
                    right = length,
                    bottom = size.height - inset,
                    topRightCornerRadius = corner,
                    bottomRightCornerRadius = corner,
                )
                drawPath(Path().apply { addRoundRect(shape) }, bar)
            }
            .padding(horizontal = 12.dp),
        greyed = greyed,
        onClick = onClick,
        onLongClick = onHold,
        selected = selected,
        actions = actions,
        trailing = {
            Text(
                text = String.format(LocalConfiguration.current.locales[0], "%,d", times),
                modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
                style = MaterialTheme.typography.bodyLarge,
            )
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${at + 1}",
                modifier = Modifier.width(20.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            cover()
        }
    }
}

// Spec 043, REQ-1
@Composable
private fun wordsOf(period: Period): String = when (period.span) {
    Span.Month -> {
        val context = LocalContext.current
        val day = period.month.atDay(15).atTime(LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val format = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_NO_MONTH_DAY or DateUtils.FORMAT_SHOW_YEAR
        DateUtils.formatDateTime(context, day, format)
    }
    Span.Year -> period.month.year.toString()
    Span.All -> stringResource(R.string.stats_all)
}

@Composable
private fun Stepper(text: String, earlier: Period?, later: Period?, choose: (Period) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.height(48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(
            icon = R.drawable.ic_back,
            description = stringResource(R.string.stats_earlier),
            enabled = earlier != null,
        ) { earlier?.let(choose) }
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp),
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
        )
        IconAction(
            icon = R.drawable.ic_back,
            description = stringResource(R.string.stats_later),
            modifier = Modifier.scale(scaleX = -1f, scaleY = 1f),
            enabled = later != null,
        ) { later?.let(choose) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Choices(period: Period, shown: Period, total: Int, limits: Limits, choose: (Period) -> Unit) {
    val spans = listOf(Span.Month to R.string.stats_month, Span.Year to R.string.stats_year, Span.All to R.string.stats_all)
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            spans.forEachIndexed { at, (span, name) ->
                SegmentedButton(
                    selected = period.span == span,
                    onClick = { choose(period.spanned(span, limits)) },
                    shape = SegmentedButtonDefaults.itemShape(at, spans.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        activeContentColor = MaterialTheme.colorScheme.primary,
                    ),
                    icon = {},
                ) {
                    Text(stringResource(name), maxLines = 1)
                }
            }
        }
        if (period.span != Span.All) {
            Stepper(wordsOf(shown), period.stepped(-1, limits), period.stepped(1, limits), choose, Modifier.fillMaxWidth())
        }
        val count = pluralStringResource(R.plurals.stats_heard, total, total)
        val number = String.format(LocalConfiguration.current.locales[0], "%,d", total)
        Text(
            text = buildAnnotatedString {
                val at = count.indexOf(number)
                append(count)
                if (at >= 0) {
                    addStyle(
                        SpanStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        at,
                        at + number.length,
                    )
                }
            },
            modifier = Modifier
                .padding(top = if (period.span == Span.All) 12.dp else 0.dp)
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// Spec 043, REQ-6
@Composable
private fun Chart(
    moments: LongArray,
    period: Period,
    shown: Period,
    total: Int,
    limits: Limits,
    zone: ZoneId,
    choose: (Period) -> Unit,
) {
    val columns = remember(moments, shown, limits) { columnsOf(moments, shown, limits, zone) }
    val all = shown.span == Span.All
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (all) {
                Text(
                    text = stringResource(R.string.stats_by_year),
                    modifier = Modifier.padding(start = 12.dp),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                )
            } else {
                val year = period.copy(span = Span.Year)
                Stepper(period.month.year.toString(), year.stepped(-1, limits), year.stepped(1, limits), choose)
            }
            AllTimeButton(all) { choose(period.allTimeTapped()) }
        }
        Columns(columns, shown, limits, choose)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(wordsOf(shown), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = pluralStringResource(R.plurals.stats_heard, total, total),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AllTimeButton(on: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .border(1.dp, if (on) accent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant, shape)
            .background(if (on) accent.copy(alpha = 0.12f) else Color.Transparent, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                selected = on
                role = Role.Button
                onClick {
                    onClick()
                    true
                }
            }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.stats_all), fontSize = 15.sp, color = if (on) accent else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun Columns(columns: List<Column>, shown: Period, limits: Limits, choose: (Period) -> Unit) {
    val all = shown.span == Span.All
    val top = columns.maxOf { it.times }
    val locale = LocalConfiguration.current.locales[0]
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .then(if (all) Modifier.horizontalScroll(scroll) else Modifier)
            .padding(horizontal = 12.dp),
    ) {
        for (column in columns) {
            val name = if (all) column.month.year.toString() else monthName(column.month, locale)
            val times = column.times
            val on = column.chosen && times > 0
            val labelled = times > 0 && (all || if (shown.span == Span.Year) times == top else column.chosen)
            val spoken = "$name, ${pluralStringResource(R.plurals.stats_times, times, times)}"
            val tap = { choose(shown.tapped(column.month, limits)) }
            Column(
                modifier = (if (all) Modifier.width(72.dp) else Modifier.weight(1f))
                    .height(132.dp)
                    .clickable(enabled = times > 0, role = Role.Button, onClick = tap)
                    .clearAndSetSemantics {
                        contentDescription = spoken
                        selected = on
                        if (times > 0) {
                            onClick {
                                tap()
                                true
                            }
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (labelled) {
                    Text(String.format(locale, "%,d", times), fontSize = 12.sp, maxLines = 1)
                }
                Box(
                    Modifier
                        .width(if (all) 24.dp else 16.dp)
                        .height(if (times > 0) max(3f, times * 88f / top).dp else 1.dp)
                        .background(
                            if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                        ),
                )
                Text(
                    text = if (all) name else name.take(1).uppercase(locale),
                    fontSize = 12.sp,
                    color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun monthName(month: YearMonth, locale: Locale): String {
    val day = month.atDay(15).atTime(LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    return SimpleDateFormat("LLLL", locale).format(Date(day))
}
