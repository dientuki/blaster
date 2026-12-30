package com.dientuki.blaster

import android.content.res.Resources
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

// Spec 041, REQ-6
fun Resources.sleepText(left: SleepLeft): String = when (left) {
    is SleepLeft.Minutes -> getString(R.string.sleep_minutes_short, left.count)
    is SleepLeft.Songs -> getQuantityString(R.plurals.song_count, left.count, left.count)
    SleepLeft.ThisSong -> getString(R.string.sleep_song_short)
}

@Composable
private fun sleepTextOf(left: SleepLeft): String = when (left) {
    is SleepLeft.Minutes -> stringResource(R.string.sleep_minutes_short, left.count)
    is SleepLeft.Songs -> pluralStringResource(R.plurals.song_count, left.count, left.count)
    SleepLeft.ThisSong -> stringResource(R.string.sleep_song_short)
}

@Composable
private fun sleepSentence(left: SleepLeft): String = when (left) {
    is SleepLeft.Minutes -> pluralStringResource(R.plurals.sleep_minutes_left, left.count, left.count)
    is SleepLeft.Songs -> pluralStringResource(R.plurals.sleep_songs_left, left.count, left.count)
    SleepLeft.ThisSong -> stringResource(R.string.sleep_song_left)
}

// Spec 041, REQ-6 NFR-2
@Composable
private fun sleepLeftSeen(sleep: Sleep?, nowPlaying: NowPlaying?): SleepLeft? {
    val owner = LocalLifecycleOwner.current
    var minutes by remember { mutableIntStateOf(0) }
    LaunchedEffect(sleep, owner) {
        val until = sleep as? Sleep.Until ?: return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                minutes++
                val now = SystemClock.elapsedRealtime()
                if (now >= until.at) break
                delay(untilNextMinute(until, now))
            }
        }
    }
    return minutes.let { sleepLeft(sleep, SystemClock.elapsedRealtime(), nowPlaying) }
}

@Composable
private fun rememberSleep(): Sleep? {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val sleep by app.sleep.collectAsStateWithLifecycle()
    return sleep
}

// Spec 002, REQ-81
// Spec 041, REQ-1 REQ-7
@Composable
fun SleepButton(nowPlaying: NowPlaying?) {
    val left = sleepLeftSeen(rememberSleep(), nowPlaying)
    var open by rememberSaveable { mutableStateOf(false) }
    val name = stringResource(R.string.sleep_timer)
    if (left == null) {
        IconAction(R.drawable.ic_sleep, name, enabled = nowPlaying != null) { open = true }
    } else {
        val spoken = "$name, ${sleepSentence(left)}"
        Box(
            modifier = Modifier
                .height(48.dp)
                .clickable { open = true }
                .clearAndSetSemantics {
                    contentDescription = spoken
                    role = Role.Button
                    onClick {
                        open = true
                        true
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val colors = MaterialTheme.colorScheme
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceContainer.copy(alpha = 0.6f))
                    .border(1.dp, colors.onSurface.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                    .padding(start = 9.dp, end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SleepMoon()
                Text(sleepTextOf(left), fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
    if (open && nowPlaying != null) SleepSheet(left) { open = false }
}

// Spec 002, REQ-22
// Spec 041, REQ-6
@Composable
fun SleepNote(nowPlaying: NowPlaying?) {
    val left = sleepLeftSeen(rememberSleep(), nowPlaying) ?: return
    val spoken = "${stringResource(R.string.sleep_timer)}, ${sleepSentence(left)}"
    Row(
        modifier = Modifier.padding(horizontal = 10.dp).clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SleepMoon()
        Text(sleepTextOf(left), fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun SleepMoon() {
    Icon(
        painterResource(R.drawable.ic_sleep),
        contentDescription = null,
        Modifier.size(16.dp),
        MaterialTheme.colorScheme.secondary,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepSheet(left: SleepLeft?, onDismiss: () -> Unit) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val chosen = rememberSleep()
    val colors = MaterialTheme.colorScheme
    val choose = { sleep: Sleep? ->
        app.sleep.value = sleep
        onDismiss()
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainer,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                Text(
                    stringResource(R.string.sleep_timer),
                    modifier = Modifier.weight(1f).alignByBaseline(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                )
                if (left != null) {
                    Text(sleepSentence(left), Modifier.alignByBaseline(), color = colors.secondary, fontSize = 14.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SLEEP_MINUTES.forEach { minutes ->
                    val selected = (chosen as? Sleep.Until)?.minutes == minutes
                    Choice(selected, 72.dp, 16.dp, { choose(sleepFor(minutes, SystemClock.elapsedRealtime())) }) {
                        Text(
                            text = if (minutes == 60) "1" else "$minutes",
                            fontSize = 24.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            stringResource(if (minutes == 60) R.string.sleep_hour else R.string.sleep_minutes),
                            fontSize = 13.sp,
                        )
                    }
                }
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice(chosen == Sleep.SongEnd, 48.dp, 24.dp, { choose(Sleep.SongEnd) }) {
                    Text(stringResource(R.string.sleep_song_end), fontSize = 15.sp, maxLines = 1)
                }
                Choice(chosen == Sleep.QueueEnd, 48.dp, 24.dp, { choose(Sleep.QueueEnd) }) {
                    Text(stringResource(R.string.sleep_queue_end), fontSize = 15.sp, maxLines = 1)
                }
            }
            if (chosen != null) {
                Surface(
                    onClick = { choose(null) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = colors.primary,
                    contentColor = colors.onPrimary,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.sleep_off), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RowScope.Choice(
    chosen: Boolean,
    height: Dp,
    corner: Dp,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.weight(1f).height(height).semantics { selected = chosen },
        shape = RoundedCornerShape(corner),
        color = if (chosen) colors.primary.copy(alpha = 0.12f) else colors.onSurface.copy(alpha = 0.04f),
        contentColor = if (chosen) colors.primary else colors.onSurface,
        border = BorderStroke(1.dp, if (chosen) colors.primary.copy(alpha = 0.6f) else colors.onSurface.copy(alpha = 0.14f)),
    ) {
        Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            content()
        }
    }
}
