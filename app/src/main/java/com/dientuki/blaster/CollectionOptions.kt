package com.dientuki.blaster

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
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
            missing = R.drawable.cover_missing_album,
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

// Spec 048, REQ-3
class ToPlay(val songs: List<Song>, val name: QueueName)

@Composable
fun artistToPlay(artist: Group): ToPlay {
    val (order) = rememberSort(SortPlace.ArtistAlbums)
    return remember(artist, order) { ToPlay(artist.inAlbumOrder(order), QueueName.Own(artist.name)) }
}

@Composable
fun genreToPlay(genre: Group): ToPlay {
    val (order) = rememberSort(SortPlace.GenreTracks)
    return remember(genre, order) { ToPlay(genre.songs.songsIn(order), QueueName.Own(genre.name)) }
}

@Composable
fun decadeToPlay(decade: Decade): ToPlay {
    val (order) = rememberSort(SortPlace.DecadeAlbums)
    return remember(decade, order) { ToPlay(decade.music.inAlbumOrder(order), QueueName.OfDecade(decade.key)) }
}

// Spec 002, REQ-55
@Composable
fun rememberArtistOptions(
    play: PlayQueue,
    shuffle: ShuffleQueue,
    navigate: (Route, String) -> Unit,
): (Group) -> Unit {
    var chosen by remember { mutableStateOf<Group?>(null) }
    val close = { chosen = null }
    val radio = LocalRadio.current
    val addToPlaylist = rememberAddToPlaylist()
    chosen?.let { artist ->
        val toPlay = artistToPlay(artist)
        val songs = toPlay.songs
        OptionsSheet(
            cover = artist.cover,
            missing = R.drawable.cover_missing_album,
            title = artist.name,
            subtitle = albumAndSongCounts(artist),
            onDismiss = close,
        ) {
            PlayOption(songs, { list, from -> play(list, from, toPlay.name) }, close)
            ShuffleOption(songs, { shuffle(it, toPlay.name) }, close)
            Option(R.drawable.ic_radio, stringResource(R.string.option_play_artist_radio)) {
                close()
                radio.play(RadioOrigin.OfArtist(artist.name))
            }
            QueueOptions(songs, close, addToPlaylist)
            // Spec 002, REQ-55
            Option(R.drawable.ic_smart, stringResource(R.string.smart_new)) {
                close()
                navigate(Route.SmartRules, RulesFor.artist(artist.name))
            }
        }
    }
    return { artist -> if (artist.available) chosen = artist }
}

// Spec 002, REQ-71
// Spec 033, REQ-1
@Composable
fun rememberGenreOptions(
    play: PlayQueue,
    shuffle: ShuffleQueue,
    navigate: (Route, String) -> Unit,
): (Group) -> Unit {
    var chosen by remember { mutableStateOf<Group?>(null) }
    val close = { chosen = null }
    val radio = LocalRadio.current
    val addToPlaylist = rememberAddToPlaylist()
    chosen?.let { genre ->
        val toPlay = genreToPlay(genre)
        val songs = toPlay.songs
        OptionsSheet(
            cover = genre.cover,
            missing = R.drawable.cover_missing_album,
            title = genre.name,
            subtitle = albumAndSongCounts(genre),
            onDismiss = close,
        ) {
            PlayOption(songs, { list, from -> play(list, from, toPlay.name) }, close)
            ShuffleOption(songs, { shuffle(it, toPlay.name) }, close)
            Option(R.drawable.ic_radio, stringResource(R.string.option_play_genre_radio)) {
                close()
                radio.play(RadioOrigin.OfGenre(genre.name))
            }
            QueueOptions(songs, close, addToPlaylist)
            // Spec 002, REQ-71
            Option(R.drawable.ic_smart, stringResource(R.string.smart_new)) {
                close()
                navigate(Route.SmartRules, RulesFor.genre(genre.name))
            }
        }
    }
    return { genre -> if (genre.available) chosen = genre }
}

// Spec 047, REQ-11 REQ-12 REQ-13 REQ-14
@Composable
fun rememberDecadeOptions(
    play: PlayQueue,
    shuffle: ShuffleQueue,
    navigate: (Route, String) -> Unit,
): (Decade) -> Unit {
    var chosen by remember { mutableStateOf<Decade?>(null) }
    val close = { chosen = null }
    val radio = LocalRadio.current
    val addToPlaylist = rememberAddToPlaylist()
    val resources = LocalResources.current
    chosen?.let { decade ->
        val toPlay = decadeToPlay(decade)
        val songs = toPlay.songs
        OptionsSheet(
            cover = decade.music.cover,
            missing = R.drawable.cover_missing_album,
            title = decadeTitle(decade.key, resources),
            subtitle = albumAndSongCounts(decade.music),
            onDismiss = close,
        ) {
            PlayOption(songs, { list, from -> play(list, from, toPlay.name) }, close)
            ShuffleOption(songs, { shuffle(it, toPlay.name) }, close)
            Option(R.drawable.ic_radio, stringResource(R.string.option_play_decade_radio)) {
                close()
                radio.play(RadioOrigin.OfDecade(decade.key))
            }
            QueueOptions(songs, close, addToPlaylist)
            if (decade.key != NO_DECADE) {
                Option(R.drawable.ic_smart, stringResource(R.string.smart_new)) {
                    close()
                    navigate(Route.SmartRules, RulesFor.decade(decade.key))
                }
            }
        }
    }
    return { decade -> if (decade.music.available) chosen = decade }
}

// Spec 016, REQ-1 REQ-15
@Composable
fun rememberMixOptions(play: PlayQueue): (MixCard) -> Unit {
    var chosen by remember { mutableStateOf<MixCard?>(null) }
    val close = { chosen = null }
    val addToPlaylist = rememberAddToPlaylist()
    chosen?.let { mix ->
        OptionsSheet(cover = null, title = mix.title, subtitle = "", onDismiss = close, covers = mix.covers) {
            PlayOption(mix.songs, { list, from -> play(list, from, mix.name) }, close)
            QueueOptions(mix.songs, close, addToPlaylist)
        }
    }
    return { chosen = it }
}

class ChosenPlaylist(val ref: PlaylistRef, val name: String, val paths: List<String>?)

// Spec 002, REQ-18
// Spec 038, REQ-20
// Spec 042, REQ-10 REQ-25
@Composable
fun rememberPlaylistOptions(
    play: (PlaylistRef, List<Song>, Song) -> Unit,
    shuffle: (PlaylistRef, List<Song>) -> Unit,
    loaded: Boolean,
    rename: (ChosenPlaylist) -> Unit,
    editRules: (ChosenPlaylist) -> Unit,
    export: ((ChosenPlaylist) -> Unit)? = null,
    delete: ((ChosenPlaylist) -> Unit)? = null,
): (ChosenPlaylist) -> Unit {
    var chosen by remember { mutableStateOf<ChosenPlaylist?>(null) }
    val close = { chosen = null }
    val library = LocalLibrary.current
    val unknownArtist = stringResource(R.string.unknown_artist)
    chosen?.let { playlist ->
        val ref = playlist.ref
        val songs = remember(playlist, library) { songsAt(playlist.paths.orEmpty(), library, unknownArtist) }
        val playable = playableOf(songs)
        val count = playlist.paths?.size
        OptionsSheet(
            cover = null,
            title = playlist.name,
            subtitle = count?.let { pluralStringResource(R.plurals.song_count, it, it) }.orEmpty(),
            onDismiss = close,
            covers = remember(songs) { firstCovers(songs.asSequence()) },
            heart = 24.dp.takeIf { ref.kind == PlaylistKind.Favorites },
            mark = markOf(ref.kind),
        ) {
            val enabled = playable.isNotEmpty()
            PlayOption(songs, { list, from -> play(ref, list, from) }, close, enabled)
            ShuffleOption(songs, { shuffle(ref, it) }, close, enabled)
            QueueOptions(playable, close, addToPlaylist = null, enabled = enabled)
            if (ref.kind == PlaylistKind.Smart) {
                Option(R.drawable.ic_smart, stringResource(R.string.smart_edit)) {
                    close()
                    editRules(playlist)
                }
            }
            // Spec 008, REQ-16
            if (ref.kind != PlaylistKind.Favorites) {
                Option(R.drawable.ic_edit, stringResource(R.string.playlist_rename)) {
                    close()
                    rename(playlist)
                }
            }
            if (export != null) {
                Option(R.drawable.ic_share, stringResource(R.string.playlist_export), enabled = loaded && (count ?: 0) > 0) {
                    close()
                    export(playlist)
                }
            }
            if (delete != null && ref.kind != PlaylistKind.Favorites) {
                Option(R.drawable.ic_delete, stringResource(R.string.playlist_delete_confirm)) {
                    close()
                    delete(playlist)
                }
            }
        }
    }
    return { chosen = it }
}

// Spec 046, REQ-9 REQ-10 REQ-11 REQ-13 REQ-14 REQ-15 REQ-16
@Composable
fun SelectionSheet(
    kind: Tab,
    count: Int,
    songs: List<Song>,
    playlistId: Long?,
    onDone: () -> Unit,
    onDismiss: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    var adding by remember { mutableStateOf(false) }
    val playable = remember(songs) { playableOf(songs) }
    if (adding) {
        AddToPlaylistSheet(playable, onAdded = onDone, onDismiss = onDismiss)
        return
    }
    val player = LocalPlayer.current
    val length = lengthText(lengthMsOf(songs))
    val notices = remember { SnackbarHostState() }
    UndoNotice(app, notices)
    OptionsSheet(
        cover = null,
        title = countOf(kind, count),
        subtitle = if (kind == Tab.Tracks) {
            length
        } else {
            pluralStringResource(R.plurals.song_count, songs.size, songs.size) +
                stringResource(R.string.detail_separator) + length
        },
        onDismiss = onDismiss,
        favorite = songs,
        favoriteUndoable = true,
        covers = remember(songs) { firstCovers(songs.asSequence()) },
        missing = if (kind == Tab.Tracks) R.drawable.cover_missing else R.drawable.cover_missing_album,
        notices = notices,
    ) {
        val enabled = playable.isNotEmpty()
        PlayOption(playable, { list, from -> player?.playQueue(list, from, name = null) }, onDone, enabled)
        ShuffleOption(playable, { list ->
            list.randomOrNull()?.let { player?.playQueue(list, it, shuffled = true, name = null) }
        }, onDone, enabled)
        QueueOptions(playable, onDone, addToPlaylist = null, enabled = enabled)
        Option(R.drawable.ic_add_to_playlist, stringResource(R.string.option_add_to_playlist), enabled) { adding = true }
        if (playlistId != null) {
            Option(R.drawable.ic_remove, stringResource(R.string.playlist_remove_song)) {
                onDone()
                app.changes.removeFromPlaylist(playlistId, songs)
            }
        }
    }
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
