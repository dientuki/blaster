package com.dientuki.blaster

import android.content.res.Resources
import android.os.SystemClock
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.io.File
import java.time.LocalDate
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val CENTURY = 100

class MixCard(val title: String, val covers: List<File>, val songs: List<Song>)

// Spec 016, REQ-3 REQ-4 NFR-3
// Spec 036, REQ-8
fun Library.mixCards(mixes: MixSet?, resources: Resources): List<MixCard> =
    mixes?.mixes.orEmpty().mapNotNull { mix ->
        val songs = shownSongs(mix)
        if (songs.isEmpty()) null else MixCard(titleOf(mix, resources), firstCovers(songs.asSequence()), songs)
    }

private fun titleOf(mix: Mix, resources: Resources): String = when (mix.kind) {
    MixKind.BecauseYouPlayed -> resources.getString(R.string.mix_because_you_played, mix.name)
    MixKind.NeverPlayed -> resources.getString(R.string.mix_never_played)
    MixKind.Genre -> resources.getString(R.string.mix_genre, mix.name)
    MixKind.Decade -> resources.getString(R.string.mix_decade, mix.decade % CENTURY)
    MixKind.ArtistOfTheDay -> resources.getString(R.string.mix_artist_of_the_day)
    MixKind.Together -> resources.getString(R.string.mix_together)
    MixKind.NotHeard -> resources.getString(R.string.mix_not_heard)
    MixKind.OnRepeat -> resources.getString(R.string.mix_on_repeat)
}

// Spec 002, REQ-58
// Spec 036, REQ-14
@Composable
fun MixRow(cards: List<MixCard>, cardWidth: Dp, edge: Dp, onPlay: (MixCard) -> Unit, onOptions: (MixCard) -> Unit) {
    val list = rememberLazyListState()
    SavePictures(list, cards) { cards.map { it.covers } }
    LazyRow(state = list, contentPadding = PaddingValues(horizontal = edge), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(cards) { card ->
            Box(Modifier.width(cardWidth)) {
                CoverEntry(
                    cover = null,
                    covers = card.covers,
                    title = card.title,
                    subtitle = null,
                    asGrid = true,
                    titleLines = 2,
                    onOptions = { onOptions(card) },
                ) {
                    onPlay(card)
                }
            }
        }
    }
}

// Spec 016, REQ-2 REQ-7 NFR-2; Spec 039, REQ-3 REQ-6 NFR-1
@Composable
fun RenewMixes(
    app: BlasterApplication,
    mixes: () -> MixSet?,
    entering: () -> Boolean,
    asked: () -> Boolean,
    onSettled: (MixSet?, refreshed: Boolean) -> Unit,
) {
    val owner = LocalLifecycleOwner.current
    val settled by rememberUpdatedState(onSettled)
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val reading = app.scanner.status.map { it is ScanStatus.Reading }.distinctUntilChanged()
            val library = app.library.filterNotNull()
            combine(library, app.listens.read(), reading, snapshotFlow(asked)) { music, listened, scanning, _ ->
                Triple(music, listened, scanning)
            }
                .conflate()
                .collect { (library, listened, scanning) ->
                    val refresh = asked()
                    val kept = scanning && !refresh
                    settled(if (kept) mixes() else renewed(app, library, listened, mixes(), entering(), refresh), refresh)
                }
        }
    }
}

private suspend fun renewed(
    app: BlasterApplication,
    library: Library,
    listened: Listened?,
    current: MixSet?,
    entering: Boolean,
    refresh: Boolean,
): MixSet? {
    val now = System.currentTimeMillis()
    val day = LocalDate.now().toEpochDay()
    val kept = current.stillGood(now, day, entering, refresh)
    val there = kept?.mixes.orEmpty()
    val missing = MixKind.entries.toSet() - there.map { it.kind }.toSet()
    if (missing.isEmpty()) return kept
    val started = SystemClock.elapsedRealtime()
    val folders = app.libraryFolders.connected().mapTo(HashSet()) { it.uri.toString() }
    val artist = app.dailyArtist.saved()
    val sources = MixSources(listened, folders, app.unnamedArtists, artist, now, day, Random.Default, anotherArtist = refresh)
    val made = withContext(Dispatchers.Default) { library.makeMixes(missing, sources) }
    made.artist?.takeIf { it != artist }?.let { app.dailyArtist.save(it) }
    val took = SystemClock.elapsedRealtime() - started
    Log.i(PLAYBACK_LOG, "Mixes: made ${made.mixes.size} of ${missing.size} missing, $took ms")
    return kept.joined(made.mixes, now, day)
}
