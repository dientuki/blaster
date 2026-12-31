package com.dientuki.blaster

import androidx.compose.runtime.saveable.listSaver

enum class Section(val first: Route) {
    Home(Route.Home),
    Library(Route.Library),
    Playlists(Route.Playlists),
    Settings(Route.Settings),
}

// Spec 002, REQ-1
enum class Route {
    Home,
    Mix,
    Library,
    ArtistAlbums,
    GenreAlbums,
    DecadeAlbums,
    AlbumDetail,
    SongInfo,
    AlbumInfo,
    Folders,
    NowPlaying,
    Queue,
    Playlists,
    Favorites,
    Playlist,
    SmartPlaylist,
    SmartRules,
    Settings,
    History,
    Statistics,
    HomeSettings,
    LockSettings,
    CrossfadeSettings,
    FadeSettings,
    MuteSettings,
    EyeCandySettings,
    Errors,
    Export,
    About,
}

data class Screen(val id: Int, val route: Route, val argument: String = "")

private const val OVER = "over"

// Spec 002, REQ-3 REQ-65
// Spec 029, REQ-1 REQ-2
data class Places(
    val section: Section = Section.Home,
    val paths: Map<Section, List<Screen>> = mapOf(Section.Home to listOf(Screen(0, Route.Home))),
    val over: List<Screen> = emptyList(),
) {
    val screens: List<Screen> get() = paths.values.flatten() + over
    val current: Screen get() = over.lastOrNull() ?: paths.getValue(section).last()
    val highlighted: Section? get() = section.takeIf { over.isEmpty() }
    private val nextId: Int get() = screens.maxOf { it.id } + 1

    fun open(route: Route, argument: String = ""): Places {
        if (current.route == route && current.argument == argument) return this
        val screen = Screen(nextId, route, argument)
        return if (over.isNotEmpty() || route == Route.NowPlaying) {
            copy(over = over + screen)
        } else {
            copy(paths = paths + (section to paths.getValue(section) + screen))
        }
    }

    fun go(target: Section): Places {
        if (target == section && over.isEmpty()) return this
        val kept = paths.mapValues { (of, path) ->
            if (of == Section.Home || of == Section.Settings) path.take(1) else path
        }
        val fresh = target == Section.Home || target == Section.Settings || target !in kept
        val entered = if (fresh) kept + (target to listOf(Screen(nextId, target.first))) else kept
        return Places(target, entered)
    }

    fun back(): Places? {
        val path = paths.getValue(section)
        return when {
            over.isNotEmpty() -> copy(over = over.dropLast(1))
            path.size > 1 -> copy(paths = paths + (section to path.dropLast(1)))
            section != Section.Home -> copy(section = Section.Home)
            else -> null
        }
    }

    // Spec 042, REQ-1
    fun replaced(id: Int, route: Route, argument: String): Places {
        fun List<Screen>.saved(): List<Screen> {
            val at = indexOfFirst { it.id == id }
            if (at < 0) return this
            val under = getOrNull(at - 1)
            val rest = take(at) + drop(at + 1)
            return if (under?.route == route && under.argument == argument) {
                rest
            } else {
                take(at) + Screen(nextId, route, argument) + drop(at + 1)
            }
        }
        return copy(paths = paths.mapValues { it.value.saved() }, over = over.saved())
    }

    fun save(): List<String> =
        listOf(section.name) +
            paths.flatMap { (of, path) -> path.flatMap { saved(of.name, it) } } +
            over.flatMap { saved(OVER, it) }

    private fun saved(list: String, screen: Screen) =
        listOf(list, screen.id.toString(), screen.route.name, screen.argument)

    companion object {
        fun restore(saved: List<String>): Places? {
            val section = Section.entries.find { it.name == saved.firstOrNull() } ?: return null
            val paths = LinkedHashMap<Section, MutableList<Screen>>()
            val over = mutableListOf<Screen>()
            for (entry in saved.drop(1).chunked(4)) {
                if (entry.size < 4) return null
                val (list, id, route, argument) = entry
                val screen = Screen(
                    id.toIntOrNull() ?: return null,
                    Route.entries.find { it.name == route } ?: return null,
                    argument,
                )
                if (list == OVER) {
                    over += screen
                } else {
                    val of = Section.entries.find { it.name == list } ?: return null
                    paths.getOrPut(of) { mutableListOf() } += screen
                }
            }
            if (Section.Home !in paths || section !in paths) return null
            return Places(section, paths, over)
        }

        val Saver = listSaver<Places, String>(
            save = { it.save() },
            restore = { restore(it) ?: Places() },
        )
    }
}
