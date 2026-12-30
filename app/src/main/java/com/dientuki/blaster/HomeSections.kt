package com.dientuki.blaster

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val HOME_LOG = "BlasterHome"
private const val SEPARATOR = ","
private const val OFF = "-"

private val homeKey = stringPreferencesKey("home_sections")

enum class HomeSection(val title: Int, val text: Int? = null) {
    RecentlyPlayed(R.string.home_recently_played),
    ForYou(R.string.home_for_you),
    RecentlyAdded(R.string.home_recently_added),
    Random(R.string.home_random),
    Playlists(R.string.nav_playlists, R.string.home_playlists_text),
}

// Spec 023, REQ-1 REQ-2 NFR-3
data class HomeSections(
    val order: List<HomeSection> = HomeSection.entries,
    val off: Set<HomeSection> = emptySet(),
) {
    val shown: List<HomeSection> get() = order.filter { it !in off }

    fun ordered(names: List<String>): HomeSections = copy(order = names.map(HomeSection::valueOf))

    fun turned(section: HomeSection, on: Boolean): HomeSections = copy(off = if (on) off - section else off + section)

    fun saved(): String = order.joinToString(SEPARATOR) { if (it in off) OFF + it.name else it.name }

    companion object {
        fun from(text: String?): HomeSections {
            val read = text.orEmpty().split(SEPARATOR)
                .mapNotNull { entry ->
                    val section = HomeSection.entries.find { it.name == entry.removePrefix(OFF) }
                    section?.let { it to entry.startsWith(OFF) }
                }
                .distinctBy { it.first }
            val order = read.map { it.first }
            return HomeSections(
                order = order + (HomeSection.entries - order.toSet()),
                off = read.filter { it.second }.map { it.first }.toSet(),
            )
        }
    }
}

// Spec 023, REQ-3 NFR-2
class HomeChoice(private val context: Context, private val scope: CoroutineScope) {
    private val chosen = MutableStateFlow<HomeSections?>(null)

    private val saved = context.settings.data
        .map { HomeSections.from(it[homeKey]) }
        .catch {
            Log.w(HOME_LOG, "Home sections: not read", it)
            emit(HomeSections())
        }

    val current: StateFlow<HomeSections?> = combine(saved, chosen) { saved, chosen -> chosen ?: saved }
        .stateIn(scope, SharingStarted.Eagerly, null)

    fun change(change: (HomeSections) -> HomeSections) {
        val next = change(chosen.value ?: current.value ?: return)
        chosen.value = next
        scope.launch {
            try {
                context.settings.edit { it[homeKey] = next.saved() }
            } catch (error: IOException) {
                Log.w(HOME_LOG, "Home sections: not saved", error)
            }
        }
    }
}
