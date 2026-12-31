package com.dientuki.blaster

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalScreenId = staticCompositionLocalOf { 0 }

// Spec 046, REQ-6 REQ-8 REQ-9 REQ-10
class Selecting<T>(
    private val app: BlasterApplication,
    private val screen: Int,
    private val kind: Tab,
    private val keys: Set<String>,
    private val key: (T) -> String,
    private val selectable: (T) -> Boolean,
) {
    val active: Boolean get() = keys.isNotEmpty()

    fun selected(entry: T): Boolean? = if (active) key(entry) in keys else null

    fun start(entry: T): (() -> Unit)? {
        if (active || !selectable(entry)) return null
        return { app.selection.value = Selection(screen, kind, setOf(key(entry))) }
    }

    fun tap(entry: T): (() -> Unit)? {
        if (!selectable(entry)) return null
        return { app.selection.value = app.selection.value?.tapped(key(entry)) }
    }
}

// Spec 046, REQ-7 REQ-9 REQ-12 REQ-15 NFR-5
@Composable
fun <T> rememberSelecting(
    kind: Tab,
    entries: List<T>,
    key: (T) -> String,
    selectable: (T) -> Boolean,
    ready: Boolean = true,
): Pair<Selecting<T>, List<T>> {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val screen = LocalScreenId.current
    val selection by app.selection.collectAsState()
    val own = selection?.takeIf { it.screen == screen && it.kind == kind }
    val keys = own?.keys.orEmpty()
    if (own != null && ready) {
        LaunchedEffect(own, entries) {
            val left = own.left(entries.filter(selectable).map(key))
            if (left != own && app.selection.value == own) app.selection.value = left
        }
    }
    val chosen = remember(entries, keys) {
        if (keys.isEmpty()) emptyList() else chosenOf(entries, keys, key).filter(selectable)
    }
    return Selecting(app, screen, kind, keys, key, selectable) to chosen
}

// Spec 046, REQ-8 REQ-9 REQ-11 REQ-13 REQ-14 REQ-15
@Composable
fun <T> SelectionBar(
    kind: Tab,
    entries: List<T>,
    chosen: List<T>,
    key: (T) -> String,
    selectable: (T) -> Boolean,
    songsOf: (T) -> List<Song>,
    playlistId: Long? = null,
) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val end = { app.selection.value = null }
    var options by remember { mutableStateOf(false) }
    BackHandler(onBack = end)
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(R.drawable.ic_close, stringResource(R.string.selection_cancel), onClick = end)
        Text(
            text = countOf(kind, chosen.size),
            modifier = Modifier.weight(1f),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconAction(R.drawable.ic_select_all, stringResource(R.string.selection_all)) {
            app.selection.value = app.selection.value?.toggledAll(entries.filter(selectable).map(key))
        }
        IconAction(R.drawable.ic_options, stringResource(R.string.selection_options)) { options = true }
    }
    if (options) {
        SelectionSheet(
            kind = kind,
            count = chosen.size,
            songs = remember(chosen) { songsOfChosen(chosen, songsOf) },
            playlistId = playlistId,
            onDone = {
                options = false
                end()
            },
            onDismiss = { options = false },
        )
    }
}

@Composable
fun countOf(kind: Tab, count: Int): String = pluralStringResource(
    when (kind) {
        Tab.Tracks -> R.plurals.song_count
        Tab.Albums -> R.plurals.album_count
        Tab.Artists -> R.plurals.artist_count
        Tab.Genres -> R.plurals.genre_count
        Tab.Decades -> R.plurals.decade_count
    },
    count,
    count,
)

// Spec 046, REQ-6
fun Modifier.darkened(radius: Dp) = background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(radius))

// Spec 046, REQ-6
@Composable
fun BoxScope.DarkTick() {
    Box(
        modifier = Modifier.matchParentSize().darkened(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Tick(28.dp)
    }
}

// Spec 046, REQ-6
@Composable
fun NumberTick() {
    Tick(22.dp)
}

// Spec 046, REQ-6
@Composable
fun BoxScope.CornerTick(selected: Boolean) {
    val corner = Modifier.align(Alignment.TopStart).padding(8.dp)
    if (selected) {
        Tick(28.dp, corner)
    } else {
        Box(
            corner
                .size(28.dp)
                .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                .border(2.dp, Color.White, CircleShape),
        )
    }
}

@Composable
private fun Tick(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(size).background(MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_check),
            contentDescription = null,
            modifier = Modifier.size(size * 0.65f),
            tint = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
