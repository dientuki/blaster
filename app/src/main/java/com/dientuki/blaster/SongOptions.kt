package com.dientuki.blaster

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.io.File
import kotlinx.coroutines.launch

// Spec 002, REQ-51
@Composable
fun SongOptions(
    song: Song,
    onPlay: () -> Unit,
    navigate: (Route, String) -> Unit,
    fromAlbum: Boolean = false,
    openGreyed: Boolean = false,
    onRemove: (() -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }
    SongOptionsButton(song) {
        if (song.available || openGreyed) open = true
    }
    if (open) SongSheet(song, onPlay, navigate, { open = false }, fromAlbum, onRemove)
}

@Composable
fun SongOptionsButton(song: Song, size: Dp = 44.dp, onClick: () -> Unit) {
    IconAction(
        icon = R.drawable.ic_options,
        description = stringResource(R.string.action_song_options, song.title),
        size = size,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        onClick = onClick,
    )
}

// Spec 002, REQ-51
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongSheet(
    song: Song,
    onPlay: () -> Unit,
    navigate: (Route, String) -> Unit,
    onDismiss: () -> Unit,
    fromAlbum: Boolean = false,
    onRemove: (() -> Unit)? = null,
) {
    var adding by remember { mutableStateOf(false) }
    val player = LocalPlayer.current
    val radio = LocalRadio.current
    // Spec 008, REQ-3
    if (adding) {
        AddToPlaylistSheet(listOf(song)) {
            adding = false
            onDismiss()
        }
        return
    }
    // Spec 008, REQ-10
    val removeOption: @Composable () -> Unit = {
        if (onRemove != null) {
            Option(R.drawable.ic_remove, stringResource(R.string.playlist_remove_song)) {
                onDismiss()
                onRemove()
            }
        }
    }
    // Spec 015, REQ-13
    if (!song.available) {
        OptionsSheet(
            cover = song.cover,
            title = song.title,
            subtitle = joinedArtists(song),
            onDismiss = onDismiss,
            favorite = listOf(song).takeIf { onRemove == null },
        ) {
            removeOption()
        }
        return
    }

    var choosingArtist by remember { mutableStateOf(false) }
    val app = LocalContext.current.applicationContext as BlasterApplication
    val artists = song.artists - app.unknownArtists
    val hasAlbum = !song.albumId.startsWith(NO_ALBUM_PREFIX)
    val go = { route: Route, argument: String ->
        onDismiss()
        navigate(route, argument)
    }

    OptionsSheet(
        cover = song.cover,
        title = song.title,
        subtitle = joinedArtists(song),
        onInfo = { go(Route.SongInfo, song.id) },
        onDismiss = onDismiss,
        favorite = listOf(song),
    ) {
            if (choosingArtist) {
                Text(
                    text = stringResource(R.string.option_go_to_artist),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                )
                artists.forEach { artist ->
                    Option(R.drawable.ic_artist, artist) { go(Route.ArtistAlbums, artist) }
                }
            } else {
                Option(R.drawable.ic_play, stringResource(R.string.option_play)) {
                    onDismiss()
                    onPlay()
                }
                Option(R.drawable.ic_radio, stringResource(R.string.option_play_radio)) {
                    onDismiss()
                    radio.play(RadioOrigin.OfSong(song.id))
                }
                Option(R.drawable.ic_play_next, stringResource(R.string.option_play_next)) {
                    onDismiss()
                    player?.playNext(listOf(song))
                }
                Option(R.drawable.ic_add_to_queue, stringResource(R.string.option_add_to_queue)) {
                    onDismiss()
                    player?.addToQueue(listOf(song))
                }
                Option(R.drawable.ic_add_to_playlist, stringResource(R.string.option_add_to_playlist)) {
                    adding = true
                }
                if (artists.isNotEmpty()) {
                    Option(R.drawable.ic_artist, stringResource(R.string.option_go_to_artist)) {
                        if (artists.size == 1) go(Route.ArtistAlbums, artists.first()) else choosingArtist = true
                    }
                }
                if (hasAlbum && !fromAlbum) {
                    Option(R.drawable.ic_album, stringResource(R.string.option_go_to_album)) {
                        go(Route.AlbumDetail, song.albumId)
                    }
                }
                removeOption()
            }
    }
}

// Spec 002, REQ-51 REQ-53
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptionsSheet(
    cover: File?,
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onInfo: (() -> Unit)? = null,
    favorite: List<Song>? = null,
    covers: List<File>? = null,
    heart: Dp? = null,
    mark: Mark? = null,
    @DrawableRes missing: Int = R.drawable.cover_missing,
    pictured: Boolean = true,
    favoriteUndoable: Boolean = false,
    notices: SnackbarHostState? = null,
    options: @Composable ColumnScope.() -> Unit = {},
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
            Row(
                modifier = Modifier.padding(start = 24.dp, end = 12.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (covers != null) {
                    PlaylistCover(covers, Modifier.size(48.dp), heart = heart, missing = missing)
                } else if (pictured) {
                    Cover(cover, Modifier.size(48.dp), missing = missing)
                }
                TwoLines(title, subtitle, Modifier.weight(1f), titleLines = SONG_TITLE_LINES, mark = mark)
                Row {
                    if (favorite != null) {
                        FavoriteButton(favorite, undoable = favoriteUndoable, onFailed = if (favoriteUndoable) ({}) else onDismiss)
                    }
                    if (onInfo != null) {
                        IconAction(
                            icon = R.drawable.ic_info,
                            description = stringResource(R.string.option_information),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onInfo,
                        )
                    }
                }
            }
            HorizontalDivider(Modifier.padding(bottom = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
            options()
            if (notices != null) SnackbarHost(notices)
        }
    }
}

// Spec 002, REQ-56
@Composable
fun FavoriteButton(songs: List<Song>, onFailed: () -> Unit, undoable: Boolean = false) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val saved by app.favorites.paths.collectAsState()
    val marked = allIn(songs, saved.orEmpty())
    val scope = rememberCoroutineScope()
    IconAction(
        icon = if (marked) R.drawable.ic_favorite_filled else R.drawable.ic_favorite,
        description = stringResource(
            if (marked) R.string.option_remove_from_favorites else R.string.option_add_to_favorites,
        ),
        tint = MaterialTheme.colorScheme.primary,
    ) {
        scope.launch {
            val saved = if (undoable) app.changes.toggleFavorites(songs) else app.favorites.toggle(songs)
            if (!saved.await()) onFailed()
        }
    }
}

@Composable
fun Option(@DrawableRes icon: Int, label: String, enabled: Boolean = true, onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .greyedWhen(!enabled)
            .height(56.dp)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            Modifier.size(24.dp),
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
