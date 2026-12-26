package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp

private val CHIP_HEIGHT = 27.dp
private val CHIP_SHAPE = RoundedCornerShape(14.dp)

// Spec 002, REQ-13
fun chipsThatFit(widths: List<Int>, room: Int, gap: Int): Int {
    var used = -gap
    var count = 0
    for (width in widths) {
        used += gap + width
        if (used > room && count > 0) break
        count++
    }
    return count
}

// Spec 002, REQ-13 REQ-40
@Composable
fun AlbumAndGenres(album: String?, genres: List<String>?, modifier: Modifier = Modifier) {
    Layout(
        modifier = modifier.height(CHIP_HEIGHT),
        content = {
            Box {
                if (album == null) {
                    Missing(Modifier.size(130.dp, 12.dp))
                } else {
                    Text(
                        text = album,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (genres == null) {
                Missing(Modifier.size(58.dp, CHIP_HEIGHT))
                Missing(Modifier.size(88.dp, CHIP_HEIGHT))
            } else {
                genres.forEach { GenreChip(it) }
            }
        },
    ) { measurables, constraints ->
        val gap = 8.dp.roundToPx()
        val space = 12.dp.roundToPx()
        val loose = Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight)
        val chips = measurables.drop(1).map { it.measure(loose) }
        val first = chips.firstOrNull()?.let { it.width + space } ?: 0
        val name = measurables.first().measure(loose.copy(maxWidth = (constraints.maxWidth - first).coerceAtLeast(0)))
        val room = constraints.maxWidth - name.width - space
        val shown = chips.take(chipsThatFit(chips.map { it.width }, room, gap))
        layout(constraints.maxWidth, constraints.maxHeight) {
            name.placeRelative(0, (constraints.maxHeight - name.height) / 2)
            var x = constraints.maxWidth - shown.sumOf { it.width } - gap * (shown.size - 1)
            shown.forEach {
                it.placeRelative(x, 0)
                x += it.width + gap
            }
        }
    }
}

@Composable
private fun GenreChip(genre: String) {
    Box(
        modifier = Modifier
            .height(CHIP_HEIGHT)
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f), CHIP_SHAPE)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = genre,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun Missing(modifier: Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.outlineVariant, CHIP_SHAPE))
}
