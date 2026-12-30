package com.dientuki.blaster

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
    val spoken = stringResource(R.string.option_remove_from_favorites)
    PlaylistScreen(
        swipesRight = false,
        swipedOut = { song -> SwipeOut(spoken) { app.changes.removeFromFavorites(listOf(song)).await() } },
        name = stringResource(R.string.playlist_favorites),
        paths = saved ?: return,
        library = library,
        emptyText = R.string.favorites_empty,
        cover = { songs ->
            val covers = remember(songs) { firstCovers(songs.asSequence()) }
            SavePicture(covers)
            PlaylistCover(covers, Modifier.size(132.dp), radius = 10.dp, heart = 64.dp)
        },
        onBack = onBack,
        navigate = navigate,
        play = play,
        shuffle = shuffle,
    )
}
