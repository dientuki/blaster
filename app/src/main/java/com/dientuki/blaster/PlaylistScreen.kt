package com.dientuki.blaster

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// Spec 002, REQ-60
// Spec 008, REQ-10 REQ-11 REQ-12
class PlaylistActions(
    val remove: (Song) -> Unit,
    val move: suspend (path: String, to: Int) -> Boolean,
    val delete: () -> Unit,
)

// Spec 002, REQ-57 REQ-60
// Spec 008, REQ-7 REQ-8 REQ-9 REQ-11 REQ-13 REQ-14 REQ-15
@Composable
fun PlaylistScreen(
    name: String,
    paths: List<String>,
    library: Library,
    emptyText: Int,
    cover: @Composable (List<Song>) -> Unit,
    onBack: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: (List<Song>, Song) -> Unit,
    shuffle: (List<Song>) -> Unit,
    actions: PlaylistActions? = null,
    mark: Mark? = null,
    onDelete: (() -> Unit)? = actions?.delete,
    known: Boolean = true,
    summary: (@Composable () -> Unit)? = null,
    swipesRight: Boolean = true,
    swipedOut: ((Song) -> SwipeOut)? = null,
    playlistId: Long? = null,
    shareable: Boolean = true,
) {
    var order by remember(paths) { mutableStateOf(paths) }
    val unknownArtist = stringResource(R.string.unknown_artist)
    val songs = remember(order, library) { songsAt(order, library, unknownArtist) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val app = context.applicationContext as BlasterApplication
    val reorder = rememberReorder(
        list = list,
        indexOf = { order.indexOf(it) },
        onMove = { path, to -> order = moved(order, path, to) },
        onDrop = { path ->
            val to = order.indexOf(path)
            if (actions != null && to >= 0 && to != paths.indexOf(path)) {
                scope.launch { if (!actions.move(path, to)) order = paths }
            }
        },
    )

    // Spec 046, REQ-6 REQ-10
    val selectable: (Song) -> Boolean = { it.available || swipedOut != null }
    val (picks, chosen) = rememberSelecting(Tab.Tracks, songs, { it.path }, selectable, ready = known)

    Column(Modifier.fillMaxSize()) {
        if (picks.active) {
            SelectionBar(Tab.Tracks, songs, chosen, { it.path }, selectable, { listOf(it) }, playlistId)
        } else {
            // Spec 038, REQ-12 REQ-15
            TitleBar("", onBack) {
                if (shareable) {
                    IconAction(
                        R.drawable.ic_share,
                        stringResource(R.string.playlist_export),
                        enabled = known && songs.isNotEmpty(),
                    ) {
                        scope.launch {
                            if (!sharePlaylist(context, name, order, library, app.unknownArtists)) app.exportFailed()
                        }
                    }
                }
            }
        }
        PlaylistHeader(
            name = name,
            songCount = songs.size.takeIf { known },
            mark = mark,
            playable = songs.any { it.available },
            cover = { cover(songs) },
            onPlay = { songs.firstOrNull { it.available }?.let { play(songs, it) } },
            onShuffle = { shuffle(songs) },
            onDelete = onDelete,
        )
        summary?.invoke()
        if (songs.isEmpty() && emptyText != 0) {
            EmptyText(emptyText, Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp))
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            state = list,
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(songs, key = { it.path }, contentType = { "song" }) { song ->
                val spoken = stringResource(R.string.playlist_move_song, song.title)
                val movable = actions != null && !picks.active
                SwipeRow(
                    modifier = if (movable) reorderable(reorder, song.path) else Modifier,
                    enabled = reorder.dragged == null && !picks.active,
                    onFavorite = if (swipesRight) favoriteSwipe(song) else null,
                    onRemove = swipedOut?.invoke(song),
                ) { offered ->
                    ListRow(
                        title = song.title,
                        subtitle = joinedArtists(song),
                        modifier = if (reorder.dragged == song.path) {
                            Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                        } else {
                            Modifier
                        },
                        onClick = if (picks.active) picks.tap(song) else { { play(songs, song) }.takeIf { song.available } },
                        onLongClick = picks.start(song),
                        selected = picks.selected(song),
                        actions = offered,
                        greyed = !song.available,
                        titleLines = SONG_TITLE_LINES,
                        sounding = song.path == LocalCurrentSong.current?.path,
                        trailing = {
                            FavoriteMark(song)
                            Duration(song.seconds)
                            if (movable) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .reorderHandle(reorder, song.path)
                                        .semantics { contentDescription = spoken },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_drag),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (!picks.active) {
                                SongOptions(
                                    song = song,
                                    onPlay = { play(songs, song) },
                                    navigate = navigate,
                                    openGreyed = true,
                                    onRemove = actions?.let { { it.remove(song) } },
                                )
                            }
                        },
                    ) {
                        Cover(song.cover, Modifier.size(48.dp), greyed = !song.available)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistHeader(
    name: String,
    songCount: Int?,
    mark: Mark?,
    playable: Boolean,
    cover: @Composable () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    var deleting by rememberSaveable { mutableStateOf(false) }
    CollectionHeader(title = name, cover = cover) {
        SecondLine(songCount?.let { pluralStringResource(R.plurals.song_count, it, it) }.orEmpty(), mark)
        Spacer(Modifier.weight(1f))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayButtons(playable, onPlay, onShuffle)
            if (onDelete != null) {
                IconAction(
                    icon = R.drawable.ic_delete,
                    description = stringResource(R.string.playlist_delete),
                    size = 40.dp,
                    iconSize = 20.dp,
                ) { deleting = true }
            }
        }
    }
    if (deleting && onDelete != null) {
        DeleteDialog(
            name = name,
            onConfirm = {
                deleting = false
                onDelete()
            },
            onDismiss = { deleting = false },
        )
    }
}

@Composable
fun DeleteDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.playlist_delete_title, name)) },
        text = { Text(stringResource(R.string.playlist_delete_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.playlist_delete_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.playlist_cancel)) }
        },
    )
}

// Spec 008, REQ-7 REQ-10 REQ-11 REQ-12
@Composable
fun UserPlaylistScreen(
    playlist: Playlist,
    library: Library,
    onBack: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: (List<Song>, Song) -> Unit,
    shuffle: (List<Song>) -> Unit,
) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val spoken = stringResource(R.string.playlist_remove_song)
    PlaylistScreen(
        playlistId = playlist.id,
        swipedOut = { song ->
            SwipeOut(spoken) { app.changes.removeFromPlaylist(playlist.id, listOf(song)).await() }
        },
        name = playlist.name,
        mark = markOf(PlaylistKind.Manual),
        paths = playlist.paths,
        library = library,
        emptyText = R.string.playlist_no_songs,
        cover = { songs ->
            val covers = remember(songs) { firstCovers(songs.asSequence()) }
            SavePicture(covers)
            PlaylistCover(covers, Modifier.size(132.dp), radius = 10.dp)
        },
        onBack = onBack,
        navigate = navigate,
        play = play,
        shuffle = shuffle,
        actions = PlaylistActions(
            remove = { app.changes.removeFromPlaylist(playlist.id, listOf(it)) },
            move = { path, to -> app.playlists.move(playlist.id, path, to).await() },
            delete = { app.playlists.delete(playlist.id) },
        ),
    )
}

// Spec 002, REQ-92
// Spec 016, REQ-1 REQ-17
@Composable
fun MixScreen(
    mix: MixCard,
    library: Library,
    onBack: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: PlayQueue,
    shuffle: ShuffleQueue,
) {
    val paths = remember(mix) { mix.songs.map { it.path } }
    PlaylistScreen(
        name = mix.title,
        paths = paths,
        library = library,
        emptyText = 0,
        cover = {
            SavePicture(mix.covers)
            PlaylistCover(mix.covers, Modifier.size(132.dp), radius = 10.dp)
        },
        onBack = onBack,
        navigate = navigate,
        play = { songs, from -> play(songs, from, mix.name) },
        shuffle = { songs -> shuffle(songs, mix.name) },
        shareable = false,
    )
}

// Spec 002, REQ-83
// Spec 042, REQ-9 REQ-10 REQ-11 REQ-12 REQ-15 NFR-4
@Composable
fun SmartPlaylistScreen(
    playlist: SmartPlaylist,
    library: Library,
    onBack: () -> Unit,
    navigate: (Route, String) -> Unit,
    play: (List<Song>, Song) -> Unit,
    shuffle: (List<Song>) -> Unit,
) {
    val app = LocalContext.current.applicationContext as BlasterApplication
    val all by app.smartPlaylists.songs.collectAsStateWithLifecycle()
    val worked = all?.containsKey(playlist.id) == true
    val found = all?.get(playlist.id)
    val paths = remember(found) { found.orEmpty().map { it.path } }
    PlaylistScreen(
        name = playlist.name,
        paths = paths,
        library = library,
        emptyText = when {
            !worked -> 0
            found == null -> R.string.smart_heard_failed
            else -> R.string.smart_empty
        },
        cover = { songs ->
            val covers = remember(songs) { firstCovers(songs.asSequence()) }
            SavePicture(covers)
            PlaylistCover(covers, Modifier.size(132.dp), radius = 10.dp)
        },
        onBack = onBack,
        navigate = navigate,
        play = play,
        shuffle = shuffle,
        mark = markOf(PlaylistKind.Smart),
        onDelete = { app.smartPlaylists.delete(playlist.id) },
        known = found != null,
        summary = { RulesBox(playlist.spec) { navigate(Route.SmartRules, RulesFor.edit(playlist.id)) } },
    )
}

@Composable
private fun RulesBox(spec: SmartSpec, onClick: () -> Unit) {
    val resources = LocalResources.current
    val error = MaterialTheme.colorScheme.error
    val text = remember(spec, resources, error) {
        buildAnnotatedString {
            spec.rules.forEachIndexed { at, rule ->
                if (at > 0) append(" · ")
                append(resources.getString(rule.thing.title))
                append(' ')
                append(ruleWords(rule, resources, error))
            }
        }
    }
    val shape = RoundedCornerShape(14.dp)
    val spoken = stringResource(R.string.smart_edit)
    Row(
        modifier = Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClickLabel = spoken, onClick = onClick)
            .padding(start = 14.dp, top = 8.dp, end = 6.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(painterResource(R.drawable.ic_edit), spoken, Modifier.size(36.dp).padding(8.dp))
    }
}
