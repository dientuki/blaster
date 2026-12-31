package com.dientuki.blaster

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import kotlin.enums.EnumEntries
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val CHOICE_LOG = "BlasterChoice"
private const val SEPARATOR = ","
private const val OFF = "-"

enum class HomeSection(val title: Int, val text: Int? = null) {
    RecentlyPlayed(R.string.home_recently_played),
    ForYou(R.string.home_for_you),
    RecentlyAdded(R.string.home_recently_added),
    Random(R.string.home_random),
    Playlists(R.string.nav_playlists, R.string.home_playlists_text),
}

// Spec 023, REQ-1 REQ-2 NFR-3
// Spec 049, REQ-5 REQ-7 NFR-2
data class ShownOrder<T : Enum<T>>(
    val entries: EnumEntries<T>,
    val order: List<T> = entries,
    val off: Set<T> = emptySet(),
    val least: Int = 0,
) {
    val shown: List<T> get() = order.filter { it !in off }

    fun ordered(names: List<String>): ShownOrder<T> = copy(order = names.map(::named))

    fun canTurnOff(entry: T): Boolean = entry in off || shown.size > least

    fun turned(entry: T, on: Boolean): ShownOrder<T> =
        when {
            on -> copy(off = off - entry)
            canTurnOff(entry) -> copy(off = off + entry)
            else -> this
        }

    fun saved(): String = order.joinToString(SEPARATOR) { if (it in off) OFF + it.name else it.name }

    fun read(text: String?): ShownOrder<T> {
        val read = text.orEmpty().split(SEPARATOR)
            .mapNotNull { entry ->
                val found = entries.find { it.name == entry.removePrefix(OFF) }
                found?.let { it to entry.startsWith(OFF) }
            }
            .distinctBy { it.first }
        val order = read.map { it.first }
        val chosen = copy(
            order = order + (entries - order.toSet()),
            off = read.filter { it.second }.map { it.first }.toSet(),
        )
        return if (chosen.shown.size < least) ShownOrder(entries, least = least) else chosen
    }

    private fun named(name: String): T = entries.first { it.name == name }
}

// Spec 023, REQ-3 NFR-2
// Spec 049, REQ-10 NFR-4
class ShownChoice<T : Enum<T>>(
    private val context: Context,
    private val scope: CoroutineScope,
    name: String,
    atFirst: ShownOrder<T>,
) {
    private val key = stringPreferencesKey(name)
    private val chosen = MutableStateFlow<ShownOrder<T>?>(null)

    private val saved = context.settings.data
        .map { atFirst.read(it[key]) }
        .catch {
            Log.w(CHOICE_LOG, "$name: not read", it)
            emit(atFirst)
        }

    val current: StateFlow<ShownOrder<T>?> = combine(saved, chosen) { saved, chosen -> chosen ?: saved }
        .stateIn(scope, SharingStarted.Eagerly, null)

    fun change(change: (ShownOrder<T>) -> ShownOrder<T>) {
        val next = change(chosen.value ?: current.value ?: return)
        chosen.value = next
        scope.launch {
            try {
                context.settings.edit { it[key] = next.saved() }
            } catch (error: IOException) {
                Log.w(CHOICE_LOG, "${key.name}: not saved", error)
            }
        }
    }
}
