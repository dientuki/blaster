package com.dientuki.blaster

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.suspendCancellableCoroutine

fun buildController(context: Context): ListenableFuture<MediaController> {
    val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
    return MediaController.Builder(context, token).buildAsync()
}

suspend fun connectController(context: Context): MediaController =
    suspendCancellableCoroutine { continuation ->
        val future = buildController(context)
        continuation.invokeOnCancellation { MediaController.releaseFuture(future) }
        future.addListener(
            { if (!future.isCancelled) continuation.resumeWith(runCatching { future.get() }) },
            context.mainExecutor,
        )
    }

@Composable
fun rememberController(): Player? {
    val context = LocalContext.current
    var controller by remember { mutableStateOf<Player?>(null) }
    LifecycleStartEffect(context) {
        val future = buildController(context)
        future.addListener(
            { if (!future.isCancelled) controller = future.get() },
            context.mainExecutor,
        )
        onStopOrDispose {
            controller = null
            MediaController.releaseFuture(future)
        }
    }
    return controller
}

// Spec 002, REQ-12
// Spec 007, REQ-10
// Spec 015, REQ-10
// Spec 017, REQ-6
fun Player.playQueue(
    songs: List<Song>,
    from: Song,
    shuffled: Boolean = false,
    kind: QueueKind = QueueKind.Ordinary,
    name: QueueName?,
) {
    val playable = playableOf(songs)
    val start = playable.indexOfFirst { it.id == from.id }
    if (start < 0) return
    shuffleModeEnabled = false
    playlistMetadata = when (kind) {
        QueueKind.Playlist -> playlistMark(name)
        QueueKind.Album -> albumMark(from.albumId, name)
        else -> namedMark(name)
    }
    setMediaItems(playable.map(::itemOf), start, 0)
    shuffleModeEnabled = shuffled
    prepare()
    play()
}

// Spec 034, REQ-11
fun Player.jumpTo(place: Int) {
    seekTo(place, 0)
    prepare()
    play()
}

// Spec 009, REQ-7
val Player.radio: RadioOrigin?
    get() = playlistMetadata
        .takeIf { it.mediaType == MediaMetadata.MEDIA_TYPE_RADIO_STATION }
        ?.let { radioOriginOf(it.station?.toString()) }

// Spec 009, REQ-3
fun Player.playRadio(songs: List<Song>, origin: RadioOrigin, name: QueueName?) {
    playQueue(songs, songs.first(), name = name)
    markRadio(origin, name)
}

// Spec 009, REQ-6
fun Player.turnIntoRadio(songs: List<Song>, origin: RadioOrigin, name: QueueName?) {
    stopRadio()
    shuffleModeEnabled = false
    val current = currentMediaItemIndex
    removeMediaItems(current + 1, mediaItemCount)
    removeMediaItems(0, current)
    addMediaItems(songs.map(::itemOf))
    markRadio(origin, name)
}

// Spec 009, REQ-7
fun Player.stopRadio() {
    if (radio != null) playlistMetadata = namedMark(queueName)
}

fun Player.markRadio(origin: RadioOrigin, name: QueueName? = queueName) {
    playlistMetadata = namedMark(name).buildUpon()
        .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
        .setStation(origin.text)
        .build()
}

// Spec 002, REQ-51 REQ-53
fun Player.playNext(songs: List<Song>) = enqueue(songs) { addMediaItems(currentMediaItemIndex + 1, it) }

fun Player.addToQueue(songs: List<Song>) = enqueue(songs) { addMediaItems(it) }

private fun Player.enqueue(songs: List<Song>, add: Player.(List<MediaItem>) -> Unit) {
    val playable = playableOf(songs)
    if (playable.isEmpty()) return
    if (mediaItemCount == 0) playQueue(playable, playable.first(), name = null) else add(playable.map(::itemOf))
}

// Spec 044, REQ-9
val Player.queueName: QueueName?
    get() = queueNameOf(playlistMetadata.subtitle?.toString())

fun namedMark(name: QueueName?): MediaMetadata =
    if (name == null) MediaMetadata.EMPTY else MediaMetadata.Builder().setSubtitle(name.text).build()

fun playlistMark(name: QueueName?): MediaMetadata =
    namedMark(name).buildUpon().setMediaType(MediaMetadata.MEDIA_TYPE_PLAYLIST).build()

// Spec 017, REQ-6
fun albumMark(albumId: String, name: QueueName?): MediaMetadata = namedMark(name).buildUpon()
    .setMediaType(MediaMetadata.MEDIA_TYPE_ALBUM)
    .setStation(albumId)
    .build()

val Player.albumPlayed: String?
    get() = playlistMetadata.takeIf { it.mediaType == MediaMetadata.MEDIA_TYPE_ALBUM }?.station?.toString()

// Spec 017, REQ-6
// Spec 020, REQ-4 REQ-7
val Player.albumInOrder: String?
    get() = albumPlayed.takeUnless { shuffleModeEnabled }

private fun itemOf(song: Song): MediaItem = MediaItem.Builder().setMediaId(song.id).build()
