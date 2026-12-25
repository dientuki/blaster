package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

// Spec 002, REQ-57
// Spec 015, REQ-7 REQ-8 REQ-9 REQ-12 NFR-6
@Composable
fun FavoritesScreen(
    library: Library,
    onBack: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: (List<Song>, Song) -> Unit,
    shuffle: (List<Song>) -> Unit,
) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val saved by app.favorites.paths.collectAsState()
    PlaylistScreen(
        name = stringResource(R.string.playlist_favorites),
        paths = saved ?: return,
        library = library,
        emptyText = R.string.favorites_empty,
        cover = { HeartCover() },
        onBack = onBack,
        navigate = navigate,
        play = play,
        shuffle = shuffle,
    )
}

@Composable
private fun HeartCover() {
    Box(
        modifier = Modifier
            .size(132.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_favorite_filled),
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}
