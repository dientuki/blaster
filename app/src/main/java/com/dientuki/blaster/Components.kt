package com.dientuki.blaster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import java.util.Locale
import kotlinx.coroutines.delay

val LocalLibrary = staticCompositionLocalOf<Library> { error("No library provided") }

fun formatTime(seconds: Long): String =
    String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60)

@Composable
fun joinedArtists(song: Song): String = song.artists.joinToString(stringResource(R.string.detail_separator))

@Composable
fun Cover(@DrawableRes cover: Int, modifier: Modifier = Modifier, radius: Dp = 8.dp) {
    Image(painterResource(cover), contentDescription = null, modifier.clip(RoundedCornerShape(radius)))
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
    IconButton(onClick, modifier.size(size), enabled) {
        Icon(painterResource(icon), description, Modifier.size(iconSize), tint)
    }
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
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    subtitleLines: Int = 1,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = subtitleLines,
                overflow = TextOverflow.Ellipsis,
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
    trailing: @Composable RowScope.() -> Unit = {},
    leading: @Composable () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 60.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            TwoLines(title, subtitle, Modifier.weight(1f), highlighted, subtitleLines)
        }
        trailing()
    }
}

@Composable
fun Duration(seconds: Int) {
    Text(
        text = formatTime(seconds.toLong()),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun SongOptions(song: Song) {
    IconAction(
        icon = R.drawable.ic_options,
        description = stringResource(R.string.action_song_options, song.title),
        size = 44.dp,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(UnstableApi::class)
@Composable
fun TransportButtons(
    player: Player?,
    playing: Boolean,
    large: Boolean,
    spacing: Dp = if (large) 28.dp else 2.dp,
) {
    val side = if (large) 56.dp else 44.dp
    val sideIcon = if (large) 30.dp else 24.dp
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(R.drawable.ic_previous, stringResource(R.string.action_previous), size = side, iconSize = sideIcon) {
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
        ) {
            Util.handlePlayPauseButtonAction(player)
        }
        IconAction(R.drawable.ic_next, stringResource(R.string.action_next), size = side, iconSize = sideIcon) {
            player?.seekToNext()
        }
    }
}

// Spec 002, REQ-13
@Composable
fun PositionBar(player: Player?) {
    var position by remember { mutableLongStateOf(0L) }
    var length by remember { mutableLongStateOf(0L) }
    LaunchedEffect(player) {
        while (player != null) {
            length = player.duration.takeIf { it != C.TIME_UNSET } ?: 0L
            position = player.currentPosition.coerceIn(0L, length)
            delay(200)
        }
    }
    val elapsed = formatTime(position / 1000)
    val total = formatTime(length / 1000)
    val spoken = stringResource(R.string.playback_position, elapsed, total)
    Column(
        modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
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
                    .fillMaxWidth(if (length == 0L) 0f else position.toFloat() / length)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(elapsed, total).forEach {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// Spec 002, NFR-3
fun coverBitmap(context: Context, @DrawableRes cover: Int, pixels: Int): Bitmap {
    val bitmap = createBitmap(pixels, pixels)
    context.getDrawable(cover)?.run {
        setBounds(0, 0, pixels, pixels)
        draw(Canvas(bitmap))
    }
    return bitmap
}
