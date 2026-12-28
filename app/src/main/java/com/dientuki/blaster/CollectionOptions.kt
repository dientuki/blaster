package com.dientuki.blaster

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource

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

@Composable
private fun PlayOption(songs: List<Song>, play: (List<Song>, Song) -> Unit, close: () -> Unit) {
    Option(R.drawable.ic_play, stringResource(R.string.option_play)) {
        close()
        songs.firstOrNull { it.available }?.let { play(songs, it) }
    }
}

@Composable
private fun ShuffleOption(songs: List<Song>, shuffle: (List<Song>) -> Unit, close: () -> Unit) {
    Option(R.drawable.ic_shuffle, stringResource(R.string.action_shuffle)) {
        close()
        shuffle(songs)
    }
}

@Composable
private fun QueueOptions(songs: List<Song>, close: () -> Unit, addToPlaylist: (List<Song>) -> Unit) {
    val player = LocalPlayer.current
    Option(R.drawable.ic_play_next, stringResource(R.string.option_play_next)) {
        close()
        player?.playNext(songs)
    }
    Option(R.drawable.ic_add_to_queue, stringResource(R.string.option_add_to_queue)) {
        close()
        player?.addToQueue(songs)
    }
    Option(R.drawable.ic_add_to_playlist, stringResource(R.string.option_add_to_playlist)) {
        close()
        addToPlaylist(songs)
    }
}

// Spec 008, REQ-4
@Composable
private fun rememberAddToPlaylist(): (List<Song>) -> Unit {
    var sending by remember { mutableStateOf<List<Song>?>(null) }
    sending?.let { songs -> AddToPlaylistSheet(songs) { sending = null } }
    return { sending = playableOf(it) }
}
