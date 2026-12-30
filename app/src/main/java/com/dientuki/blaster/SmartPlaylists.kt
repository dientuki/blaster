package com.dientuki.blaster

import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn

private const val MINUTE_MS = 60_000L
private const val NANOS_PER_MS = 1_000_000

private class HeardRead(val songs: Map<String, Heard>?)

fun SavedSmartPlaylist.toSmart(): SmartPlaylist {
    val saved = rules.groupBy { it.place }.toSortedMap().values.map { rows ->
        val first = rows.first()
        val names = first.thing == SmartThing.Genre || first.thing == SmartThing.Artist
        SmartRule(
            thing = first.thing,
            comparison = first.comparison,
            number = if (names) 0 else first.value.toIntOrNull() ?: 0,
            names = if (names) rows.sortedBy { it.turn }.map { it.value } else emptyList(),
        )
    }
    return SmartPlaylist(playlist.id, playlist.name, SmartSpec(saved, playlist.sort, playlist.size))
}

fun SmartSpec.rows(id: Long): List<SmartRuleEntity> = rules.flatMapIndexed { place, rule ->
    val values = when (rule.thing) {
        SmartThing.Genre, SmartThing.Artist -> rule.names
        else -> listOf(if (rule.number == 0 && rule.comparison == Comparison.Never) "" else rule.number.toString())
    }
    values.mapIndexed { turn, value -> SmartRuleEntity(id, place, turn, rule.thing, rule.comparison, value) }
}

// Spec 042, REQ-1 REQ-6 REQ-8 NFR-3 NFR-4
class SmartPlaylists(
    private val database: PlaylistDatabase,
    private val scope: CoroutineScope,
    library: Flow<Library?>,
    favorites: Flow<List<String>?>,
    listened: () -> Flow<List<SongListens>?>,
    private val favoritesName: () -> String,
    unknownArtists: Set<String>,
    private val onSaveFailed: (rules: Boolean) -> Unit,
    private val onHeardFailed: () -> Unit,
    private val log: (String) -> Unit,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val dao = database.smart()

    val all: StateFlow<List<SmartPlaylist>?> = dao.playlists()
        .map { saved -> saved.map(SavedSmartPlaylist::toSmart).sortedByName { it.name } }
        .stateIn(scope, SharingStarted.Eagerly, null)

    // Spec 042, REQ-6
    val seed = MutableStateFlow(0L)

    private var told = false

    private val heard: Flow<HeardRead> = flow<List<SongListens>?> { listened().collect { emit(it) } }
        .onStart { told = false }
        .map { read -> HeardRead(read?.associate { it.path to Heard(it.times, it.latest) }) }
        .shareIn(scope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), replay = 1)

    private val minutes: Flow<Long> = flow {
        while (true) {
            emit(now())
            delay(MINUTE_MS)
        }
    }

    val facts: Flow<SmartFacts> =
        combine(library.filterNotNull(), favorites.filterNotNull(), heard, minutes, seed) { music, loved, read, at, draw ->
            SmartFacts(music, loved.toHashSet(), read.songs, at, draw, unknownArtists)
        }

    // Spec 042, REQ-8 REQ-9
    val songs: StateFlow<Map<Long, List<Song>?>?> =
        combine(all.filterNotNull(), facts) { playlists, facts ->
            val started = System.nanoTime()
            val found = playlists.associate { it.id to songsMeeting(it.spec, facts) }
            if (found.values.any { it == null }) heardNeeded()
            if (playlists.isNotEmpty()) {
                val count = found.values.sumOf { it?.size ?: 0 }
                log("Smart playlists: ${playlists.size} playlists, $count songs, ${(System.nanoTime() - started) / NANOS_PER_MS} ms")
            }
            found
        }
            .flowOn(Dispatchers.Default)
            .stateIn(scope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), null)

    fun heardNeeded() {
        if (told) return
        told = true
        onHeardFailed()
    }

    fun save(id: Long?, name: String, spec: SmartSpec): Deferred<Long?> = scope.async {
        var saved: Long? = null
        saving({ onSaveFailed(true) }) {
            saved = database.withTransaction {
                val others = database.playlists().saved().map { it.playlist.name } +
                    dao.saved().filterNot { it.playlist.id == id }.map { it.playlist.name }
                check(checkName(name, others, favoritesName()) == NameCheck.Fine)
                val written = id ?: dao.create(SmartPlaylistEntity(name.trim(), spec.order, spec.limit))
                if (id != null) check(dao.update(id, name.trim(), spec.order, spec.limit) == 1)
                dao.clear(written)
                dao.insert(spec.rows(written))
                written
            }
        }
        saved?.let { written -> all.first { list -> list.orEmpty().any { it.id == written } } }
        saved
    }

    fun rename(id: Long, name: String): Deferred<Boolean> = scope.async {
        saving({ onSaveFailed(false) }) { dao.rename(id, name.trim()) }
    }

    fun delete(id: Long): Deferred<Boolean> = scope.async {
        saving({ onSaveFailed(false) }) {
            database.withTransaction {
                dao.delete(id)
                database.uses().forget(PlaylistKind.Smart, id)
            }
        }
    }
}
