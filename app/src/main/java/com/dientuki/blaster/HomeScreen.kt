package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val EDGE = 20.dp
private val CARD = 150.dp
private val TILE_HEIGHT = 52.dp

private enum class Kind(val radio: Int?) {
    Song(R.string.option_play_radio),
    Album(R.string.option_play_album_radio),
    Mix(null),
}

// Spec 002, REQ-58
@Composable
fun HomeScreen() {
    val resources = LocalResources.current
    var chosen by remember { mutableStateOf<Pair<MockEntry, Kind>?>(null) }
    chosen?.let { (entry, kind) -> MockOptions(entry, kind) { chosen = null } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            stringResource(R.string.app_name),
            modifier = Modifier.padding(start = EDGE, top = 16.dp, bottom = 8.dp),
            style = MaterialTheme.typography.headlineSmall,
        )
        Section(R.string.home_recently_played) {
            LazyHorizontalGrid(
                rows = GridCells.Fixed(2),
                modifier = Modifier.fillMaxWidth().height(TILE_HEIGHT * 2 + 8.dp),
                contentPadding = PaddingValues(horizontal = EDGE),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(mockRecentlyPlayed(resources)) { Tile(it) { chosen = it to Kind.Song } }
            }
        }
        Section(R.string.home_for_you) {
            Cards(mockMixes(resources), titleLines = 2) { chosen = it to Kind.Mix }
        }
        Section(R.string.home_recently_added) {
            Cards(mockRecentlyAdded(resources)) { chosen = it to Kind.Album }
        }
        Section(R.string.home_random) {
            Cards(mockRandom(resources)) { chosen = it to Kind.Album }
        }
    }
}

@Composable
private fun Section(title: Int, content: @Composable () -> Unit) {
    Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            stringResource(title),
            modifier = Modifier.padding(horizontal = EDGE),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        content()
    }
}

@Composable
private fun Cards(entries: List<MockEntry>, titleLines: Int = 1, onOptions: (MockEntry) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = EDGE), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(entries) { entry ->
            Column(Modifier.width(CARD), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Picture(entry.color, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)), 56.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TwoLines(
                        entry.title,
                        entry.subtitle.ifEmpty { null },
                        Modifier.weight(1f),
                        titleLines = titleLines,
                    )
                    Options(entry, 36.dp) { onOptions(entry) }
                }
            }
        }
    }
}

@Composable
private fun Tile(entry: MockEntry, onOptions: () -> Unit) {
    Row(
        modifier = Modifier
            .width(200.dp)
            .height(TILE_HEIGHT)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Picture(entry.color, Modifier.size(TILE_HEIGHT), 24.dp)
        TwoLines(entry.title, entry.subtitle, Modifier.weight(1f))
        Options(entry, 36.dp, onOptions)
    }
}

@Composable
private fun Picture(color: Color, modifier: Modifier, iconSize: Dp) {
    Box(modifier.background(color), contentAlignment = Alignment.Center) {
        Icon(painterResource(R.drawable.ic_album), null, Modifier.size(iconSize), Color.White.copy(alpha = 0.7f))
    }
}

@Composable
private fun Options(entry: MockEntry, size: Dp, onClick: () -> Unit) {
    IconAction(
        icon = R.drawable.ic_options,
        description = stringResource(R.string.action_collection_options, entry.title),
        size = size,
        iconSize = 20.dp,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        onClick = onClick,
    )
}

// Spec 002, REQ-21 REQ-58
@Composable
private fun MockOptions(entry: MockEntry, kind: Kind, onDismiss: () -> Unit) {
    OptionsSheet(cover = null, title = entry.title, subtitle = entry.subtitle, onDismiss = onDismiss) {
        Option(R.drawable.ic_play, stringResource(R.string.option_play))
        kind.radio?.let { Option(R.drawable.ic_radio, stringResource(it)) }
        Option(R.drawable.ic_play_next, stringResource(R.string.option_play_next))
        Option(R.drawable.ic_add_to_queue, stringResource(R.string.option_add_to_queue))
        Option(R.drawable.ic_add_to_playlist, stringResource(R.string.option_add_to_playlist))
    }
}
