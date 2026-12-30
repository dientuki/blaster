package com.dientuki.blaster

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import java.util.Date
import kotlinx.coroutines.delay

private const val ROWS_BEFORE_NEXT = 3
private const val SWIPE_SHARE = 1f / 3
private const val TICK_MS = 1_000L
private const val SEPARATOR_OF_LINE = " · "

private class Listed(val key: String, val place: Int, val song: Song)

// Spec 002, REQ-15
@Composable
fun QueueScreen(nowPlaying: NowPlaying?, player: Player?, onBack: () -> Unit) {
    var options by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        if (nowPlaying == null) {
            TitleBar(stringResource(R.string.queue_title), onBack)
            return@Column
        }
        val library = LocalLibrary.current
        val greyed: (Song) -> Boolean = { library.song(it.id)?.available != true }
        val app = LocalContext.current.applicationContext as BlasterApplication
        val editor by app.queueEditor.collectAsState()
        val atEnd by app.afterQueue.collectAsState()
        val ahead = remember(nowPlaying, library, atEnd) {
            val toCome = if (atEnd == AfterQueue.Album) library.albumToCome(nowPlaying.queue.last()) else emptyList()
            aheadOf(nowPlaying, toCome) { !greyed(it) }
        }
        val count = pluralStringResource(R.plurals.song_count, ahead.songs, ahead.songs)
        val left = queueLeft(ahead, player, isEndless(nowPlaying, atEnd))
        val total = count + SEPARATOR_OF_LINE + lengthText(left.lengthMs)
        TitleBar(
            title = stringResource(R.string.queue_title),
            onBack = onBack,
            under = { LeftLine(total, left.ends) },
        ) {
            IconAction(R.drawable.ic_options, stringResource(R.string.queue_options)) { options = true }
        }
        QueueSheet(
            name = nowPlaying.name,
            total = total,
            follows = nowPlaying.upNext.isNotEmpty() || nowPlaying.missing > 0,
            shown = options,
            onDismiss = { options = false },
        )
        // Spec 034, REQ-6 REQ-10 REQ-11
        val listed = remember(nowPlaying.queue, nowPlaying.order, nowPlaying.index, nowPlaying.repeats) {
            val times = mutableMapOf<String, Int>()
            nowPlaying.upNext.map {
                val song = nowPlaying.queue[it]
                val time = times.merge(song.id, 1, Int::plus)
                Listed("next:${song.id}:$time", nowPlaying.order[it], song)
            }
        }
        var upNext by remember(listed) { mutableStateOf(listed) }
        val list = rememberLazyListState()
        // Spec 002, REQ-15
        val reorder = rememberReorder(
            list = list,
            indexOf = { key -> upNext.indexOfFirst { it.key == key } + ROWS_BEFORE_NEXT },
            onMove = { key, to ->
                val from = upNext.indexOfFirst { it.key == key }
                val place = to - ROWS_BEFORE_NEXT
                if (from >= 0 && place in upNext.indices) {
                    upNext = upNext.toMutableList().apply { add(place, removeAt(from)) }
                }
            },
            onDrop = { key ->
                val moved = listed.find { it.key == key }
                val replaced = listed.getOrNull(upNext.indexOfFirst { it.key == key })
                if (moved != null && replaced != null && moved != replaced) {
                    player?.moveMediaItem(moved.place, replaced.place)
                }
            },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = list,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "current-heading", contentType = "heading") { QueueHeading(R.string.queue_now_playing) }
            item(key = "current", contentType = "song") {
                val song = nowPlaying.song
                ListRow(song.title, joinedArtists(song), highlighted = true, greyed = greyed(song), titleLines = SONG_TITLE_LINES) {
                    Cover(song.cover, Modifier.size(48.dp), greyed = greyed(song))
                }
            }
            if (upNext.isNotEmpty()) {
                item(key = "next-heading", contentType = "heading") { QueueHeading(R.string.queue_up_next) }
            }
            items(upNext, key = { it.key }, contentType = { "song" }) { row ->
                val key = row.key
                val song = row.song
                val spoken = stringResource(R.string.playlist_move_song, song.title)
                val remove = stringResource(R.string.queue_remove_song, song.title)
                val takeOut = { editor?.takeOut(row.place, song.id) ?: Unit }
                SwipeToRemove(
                    modifier = reorderable(reorder, key),
                    enabled = reorder.dragged == null,
                    onRemove = takeOut,
                ) {
                    ListRow(
                        title = song.title,
                        subtitle = joinedArtists(song),
                        modifier = Modifier
                            .background(
                                if (reorder.dragged == key) {
                                    MaterialTheme.colorScheme.surfaceContainer
                                } else {
                                    MaterialTheme.colorScheme.background
                                },
                            )
                            .semantics(mergeDescendants = true) {
                                customActions = listOf(
                                    CustomAccessibilityAction(remove) {
                                        takeOut()
                                        true
                                    },
                                )
                            },
                        greyed = greyed(song),
                        titleLines = SONG_TITLE_LINES,
                        onClick = { player?.jumpTo(row.place) ?: Unit }.takeUnless { greyed(song) },
                        trailing = {
                            FavoriteMark(song)
                            Duration(song.seconds)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .reorderHandle(reorder, key)
                                    .semantics { contentDescription = spoken },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_drag),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                    ) {
                        Cover(song.cover, Modifier.size(48.dp), greyed = greyed(song))
                    }
                }
            }
        }
    }
}

// Spec 044, REQ-1
@Composable
private fun SwipeToRemove(
    modifier: Modifier,
    enabled: Boolean,
    onRemove: () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = rememberSwipeToDismissBoxState(positionalThreshold = { it * SWIPE_SHARE })
    LaunchedEffect(Unit) { state.snapTo(SwipeToDismissBoxValue.Settled) }
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        gesturesEnabled = enabled,
        onDismiss = { onRemove() },
        backgroundContent = {
            if (state.dismissDirection != SwipeToDismissBoxValue.EndToStart) return@SwipeToDismissBox
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val error = MaterialTheme.colorScheme.error
                Text(stringResource(R.string.queue_remove), color = error, style = MaterialTheme.typography.bodyMedium)
                Icon(painterResource(R.drawable.ic_delete), contentDescription = null, Modifier.size(20.dp), tint = error)
            }
        },
    ) {
        content()
    }
}

private class Left(val lengthMs: Long, val ends: QueueEnds)

// Spec 044, REQ-6 REQ-7
@Composable
private fun queueLeft(ahead: Ahead, player: Player?, endless: Boolean): Left {
    val owner = LocalLifecycleOwner.current
    var ticks by remember { mutableIntStateOf(0) }
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                ticks++
                delay(TICK_MS)
            }
        }
    }
    return ticks.let {
        val position = player?.currentPosition ?: 0
        Left(ahead.lengthMs(position), ahead.endsAt(position, endless, System.currentTimeMillis()))
    }
}

@Composable
private fun lengthText(ms: Long): String {
    val length = lengthOf(ms)
    return if (length.hours == 0) {
        stringResource(R.string.sleep_minutes_short, length.minutes)
    } else {
        stringResource(R.string.queue_length_hours, length.hours, length.minutes)
    }
}

// Spec 044, REQ-7 REQ-8
@Composable
private fun LeftLine(total: String, ends: QueueEnds) {
    val context = LocalContext.current
    val (seen, spoken) = when (ends) {
        is QueueEnds.At -> {
            val time = DateFormat.getTimeFormat(context).format(Date(ends.time))
            stringResource(R.string.queue_ends_at, time).let { it to it }
        }
        QueueEnds.Never -> stringResource(R.string.queue_endless) to stringResource(R.string.queue_endless_spoken)
        QueueEnds.TooFar -> null to null
    }
    val line = listOfNotNull(total, seen).joinToString(SEPARATOR_OF_LINE)
    val heard = listOfNotNull(total, spoken).joinToString(SEPARATOR_OF_LINE)
    Text(
        text = line,
        modifier = Modifier.semantics { contentDescription = heard },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
    )
}

@Composable
private fun QueueHeading(title: Int) {
    Text(
        text = stringResource(title),
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.secondary,
    )
}
