package com.dientuki.blaster

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

// Spec 002, REQ-53
// Spec 032, REQ-4
@Composable
fun rememberAlbumOptions(
    navigate: (Route, String) -> Unit,
    play: ((List<Song>, Song) -> Unit)? = null,
    shuffle: ((List<Song>) -> Unit)? = null,
): (Album) -> Unit {
    var chosen by remember { mutableStateOf<Album?>(null) }
    val close = { chosen = null }
    val radio = LocalRadio.current
    val addToPlaylist = rememberAddToPlaylist()
    chosen?.let { album ->
        OptionsSheet(
            cover = album.cover,
            title = album.title,
            subtitle = album.artists.joinToString(stringResource(R.string.detail_separator)),
            onInfo = {
                close()
                navigate(Route.AlbumInfo, album.id)
            },
            onDismiss = close,
            favorite = album.songs,
        ) {
            if (play != null) PlayOption(album.songs, play, close)
            if (shuffle != null) ShuffleOption(album.songs, shuffle, close)
            Option(R.drawable.ic_radio, stringResource(R.string.option_play_album_radio)) {
                close()
                radio.play(RadioOrigin.OfAlbum(album.id))
            }
            QueueOptions(album.songs, close, addToPlaylist)
        }
    }
    return { album -> if (album.available) chosen = album }
}

// Spec 002, REQ-55
@Composable
fun rememberArtistOptions(play: (List<Song>, Song) -> Unit, shuffle: (List<Song>) -> Unit): (Group) -> Unit {
    var chosen by remember { mutableStateOf<Group?>(null) }
    val close = { chosen = null }
    val radio = LocalRadio.current
    val addToPlaylist = rememberAddToPlaylist()
    val (order) = rememberSort(SortPlace.ArtistAlbums)
    chosen?.let { artist ->
        val songs = artist.inAlbumOrder(order)
        OptionsSheet(
            cover = artist.cover,
            title = artist.name,
            subtitle = albumAndSongCounts(artist),
            onDismiss = close,
        ) {
            PlayOption(songs, play, close)
            ShuffleOption(songs, shuffle, close)
            Option(R.drawable.ic_radio, stringResource(R.string.option_play_artist_radio)) {
                close()
                radio.play(RadioOrigin.OfArtist(artist.name))
            }
            QueueOptions(songs, close, addToPlaylist)
        }
    }
    return { artist -> if (artist.available) chosen = artist }
}

// Spec 002, REQ-71
// Spec 033, REQ-1
@Composable
fun rememberGenreOptions(play: (List<Song>, Song) -> Unit, shuffle: (List<Song>) -> Unit): (Group) -> Unit {
    var chosen by remember { mutableStateOf<Group?>(null) }
    val close = { chosen = null }
    val radio = LocalRadio.current
    val addToPlaylist = rememberAddToPlaylist()
    val (order) = rememberSort(SortPlace.GenreTracks)
    chosen?.let { genre ->
        val songs = remember(genre, order) { genre.songs.songsIn(order) }
        OptionsSheet(
            cover = genre.cover,
            title = genre.name,
            subtitle = albumAndSongCounts(genre),
            onDismiss = close,
        ) {
            PlayOption(songs, play, close)
            ShuffleOption(songs, shuffle, close)
            Option(R.drawable.ic_radio, stringResource(R.string.option_play_genre_radio)) {
                close()
                radio.play(RadioOrigin.OfGenre(genre.name))
            }
            QueueOptions(songs, close, addToPlaylist)
        }
    }
    return { genre -> if (genre.available) chosen = genre }
}

// Spec 016, REQ-1 REQ-15
@Composable
fun rememberMixOptions(play: (List<Song>, Song) -> Unit): (MixCard) -> Unit {
    var chosen by remember { mutableStateOf<MixCard?>(null) }
    val close = { chosen = null }
    val addToPlaylist = rememberAddToPlaylist()
    chosen?.let { mix ->
        OptionsSheet(cover = null, title = mix.title, subtitle = "", onDismiss = close, covers = mix.covers) {
            PlayOption(mix.songs, play, close)
            QueueOptions(mix.songs, close, addToPlaylist)
        }
    }
    return { chosen = it }
}

class ChosenPlaylist(val id: Long?, val name: String, val paths: List<String>)

// Spec 002, REQ-18
// Spec 038, REQ-20
@Composable
fun rememberPlaylistOptions(
    play: (List<Song>, Song) -> Unit,
    shuffle: (List<Song>) -> Unit,
    loaded: Boolean,
    rename: (ChosenPlaylist) -> Unit,
    export: (ChosenPlaylist) -> Unit,
    delete: (ChosenPlaylist) -> Unit,
): (ChosenPlaylist) -> Unit {
    var chosen by remember { mutableStateOf<ChosenPlaylist?>(null) }
    val close = { chosen = null }
    val library = LocalLibrary.current
    val unknownArtist = stringResource(R.string.unknown_artist)
    chosen?.let { playlist ->
        val songs = remember(playlist, library) { songsAt(playlist.paths, library, unknownArtist) }
        val playable = playableOf(songs)
        val count = playlist.paths.size
        OptionsSheet(
            cover = null,
            title = playlist.name,
            subtitle = pluralStringResource(R.plurals.song_count, count, count),
            onDismiss = close,
            covers = remember(songs) { firstCovers(songs.asSequence()) },
            heart = 24.dp.takeIf { playlist.id == null },
        ) {
            val enabled = playable.isNotEmpty()
            PlayOption(songs, play, close, enabled)
            ShuffleOption(songs, shuffle, close, enabled)
            QueueOptions(playable, close, addToPlaylist = null, enabled = enabled)
            // Spec 008, REQ-16
            if (playlist.id != null) {
                Option(R.drawable.ic_edit, stringResource(R.string.playlist_rename)) {
                    close()
                    rename(playlist)
                }
            }
            Option(R.drawable.ic_share, stringResource(R.string.playlist_export), enabled = loaded && count > 0) {
                close()
                export(playlist)
            }
            if (playlist.id != null) {
                Option(R.drawable.ic_delete, stringResource(R.string.playlist_delete_confirm)) {
                    close()
                    delete(playlist)
                }
            }
        }
    }
    return { chosen = it }
}

@Composable
private fun PlayOption(
    songs: List<Song>,
    play: (List<Song>, Song) -> Unit,
    close: () -> Unit,
    enabled: Boolean = true,
) {
    Option(R.drawable.ic_play, stringResource(R.string.option_play), enabled) {
        close()
        songs.firstOrNull { it.available }?.let { play(songs, it) }
    }
}

@Composable
private fun ShuffleOption(
    songs: List<Song>,
    shuffle: (List<Song>) -> Unit,
    close: () -> Unit,
    enabled: Boolean = true,
) {
    Option(R.drawable.ic_shuffle, stringResource(R.string.action_shuffle), enabled) {
        close()
        shuffle(songs)
    }
}

@Composable
private fun QueueOptions(
    songs: List<Song>,
    close: () -> Unit,
    addToPlaylist: ((List<Song>) -> Unit)?,
    enabled: Boolean = true,
) {
    val player = LocalPlayer.current
    Option(R.drawable.ic_play_next, stringResource(R.string.option_play_next), enabled) {
        close()
        player?.playNext(songs)
    }
    Option(R.drawable.ic_add_to_queue, stringResource(R.string.option_add_to_queue), enabled) {
        close()
        player?.addToQueue(songs)
    }
    if (addToPlaylist != null) {
        Option(R.drawable.ic_add_to_playlist, stringResource(R.string.option_add_to_playlist)) {
            close()
            addToPlaylist(songs)
        }
    }
}

// Spec 008, REQ-4
@Composable
private fun rememberAddToPlaylist(): (List<Song>) -> Unit {
    var sending by remember { mutableStateOf<List<Song>?>(null) }
    sending?.let { songs -> AddToPlaylistSheet(songs) { sending = null } }
    return { sending = playableOf(it) }
}
