package com.dientuki.blaster

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Spec 034, REQ-3 NFR-3
fun Library.albumOfLast(last: Song, folders: Set<String>): List<Song> {
    if (last.albumId.startsWith(NO_ALBUM_PREFIX)) return emptyList()
    return album(last.albumId)?.songs.orEmpty().filter { it.canSound(folders) }
}

// Spec 034, REQ-4 NFR-3
fun Library.albumAtRandom(last: Song, folders: Set<String>, remembered: String?, random: Random): Album? {
    val playable = albums.filter { album ->
        !album.id.startsWith(NO_ALBUM_PREFIX) && album.songs.any { it.canSound(folders) }
    }
    val others = playable.filter { it.id != last.albumId }.ifEmpty { playable }
    return others.firstOrNull { it.id == remembered } ?: others.randomOrNull(random)
}

// Spec 009, REQ-6 REQ-11
fun Library.similarToLast(
    last: Song,
    queue: List<Song>,
    folders: Set<String>,
    unnamed: Set<String>,
    random: Random,
    leftOut: Set<String>,
): List<Song> {
    val seed = seedOf(RadioOrigin.OfSong(last.id), unnamed) ?: return emptyList()
    return radioGroup(seed, queue.filterNot { it.id == last.id } + last, folders, random, leftOut).songs
}

// Spec 009, REQ-6
// Spec 034, REQ-3 REQ-4 REQ-5 REQ-6 REQ-7 REQ-9
@OptIn(UnstableApi::class)
class QueueEnd(
    private val choice: MutableStateFlow<AfterQueue>,
    private val scope: CoroutineScope,
    private val library: () -> Library?,
    private val folders: suspend () -> Set<String>,
    private val itemOf: (Song) -> MediaItem,
    private val stops: () -> Boolean = { false },
    private val leftOut: () -> Set<String> = { emptySet() },
    private val unnamed: () -> Set<String> = { emptySet() },
) {
    // Spec 041, REQ-4
    private val ruling get() = if (stops()) AfterQueue.Stop else choice.value

    // Spec 034, REQ-6 REQ-7
    var brought = 0
        private set
    private var broughtFor = AfterQueue.Stop
    private var random: String? = null
    private var similarTo: String? = null
    private var adding: Job? = null

    val albumBrought get() = brought > 0 && broughtFor == AfterQueue.Album

    fun lost() {
        brought--
    }

    fun regained() {
        brought++
    }

    fun load(atEnd: AfterQueue) {
        adding?.cancel()
        brought = 0
        random = null
        similarTo = null
        choice.value = atEnd
    }

    fun ownSongs(player: Player): Int {
        val own = player.mediaItemCount - brought
        return if (player.currentMediaItemIndex < own) own else player.mediaItemCount
    }

    fun follow(player: QueuePlayer) {
        if (player.loading) return
        adding?.cancel()
        val radio = player.radio
        val repeat = if (ruling == AfterQueue.Repeat && radio == null) {
            Player.REPEAT_MODE_ALL
        } else {
            Player.REPEAT_MODE_OFF
        }
        if (player.repeatMode != repeat) player.repeatMode = repeat
        if (player.mediaItemCount == 0) return
        if (brought > 0) {
            val own = player.mediaItemCount - brought
            if (player.currentMediaItemIndex >= own) {
                start(player)
                return
            }
            if (ruling == broughtFor && radio == null && player.nextInOrder() >= own) return
            takeBack(player)
        }
        if (radio == null && isDue(player)) adding = scope.launch { bring(player, ruling) }
    }

    fun takeBack(player: QueuePlayer) {
        adding?.cancel()
        if (brought == 0) return
        val own = player.mediaItemCount - brought
        brought = 0
        if (player.currentMediaItemIndex < own) player.dropFrom(own)
    }

    suspend fun ready() {
        adding?.join()
    }

    private fun isDue(player: Player): Boolean =
        (ruling == AfterQueue.Album || ruling == AfterQueue.RandomAlbum || ruling == AfterQueue.Similar) &&
            player.nextInOrder() == C.INDEX_UNSET

    private suspend fun bring(player: QueuePlayer, chosen: AfterQueue) {
        val connected = folders()
        if (brought > 0 || ruling != chosen || player.radio != null || !isDue(player)) return
        val last = player.currentMediaItem?.let(::songOf) ?: return
        val from = library() ?: return
        val songs = when (chosen) {
            AfterQueue.Album -> from.albumOfLast(last, connected)
            AfterQueue.Similar -> {
                val queue = List(player.mediaItemCount) { songOf(player.getMediaItemAt(it)) }
                val nameless = unnamed()
                val out = leftOut()
                similarTo = last.id
                withContext(Dispatchers.Default) {
                    from.similarToLast(last, queue, connected, nameless, Random.Default, out)
                }
            }
            else -> {
                val album = from.albumAtRandom(last, connected, random, Random.Default)
                random = album?.id
                album?.songs.orEmpty().filter { it.canSound(connected) }
            }
        }.filterNot { it.path in leftOut() }
        if (songs.isEmpty()) return
        brought = songs.size
        broughtFor = chosen
        player.bring(songs.map(itemOf))
    }

    private fun start(player: QueuePlayer) {
        val origin = when (broughtFor) {
            AfterQueue.RandomAlbum -> random?.let(RadioOrigin::OfAlbum)
            AfterQueue.Similar -> similarTo?.let(RadioOrigin::OfSong)
            else -> null
        }
        brought = 0
        random = null
        similarTo = null
        origin?.let { player.markRadio(it, library()?.radioName(it)) }
        choice.value = AfterQueue.Stop
    }
}

private fun Player.nextInOrder(): Int =
    currentTimeline.getNextWindowIndex(currentMediaItemIndex, Player.REPEAT_MODE_OFF, shuffleModeEnabled)
