package com.dientuki.blaster

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList

enum class Section { Home, Library, Playlists, Settings }

// Spec 002, REQ-1
enum class Route(val section: Section?) {
    Home(Section.Home),
    Library(Section.Library),
    ArtistAlbums(Section.Library),
    GenreAlbums(Section.Library),
    AlbumDetail(Section.Library),
    SongInfo(Section.Library),
    AlbumInfo(Section.Library),
    Folders(Section.Settings),
    NowPlaying(null),
    Queue(null),
    Playlists(Section.Playlists),
    Favorites(Section.Playlists),
    Playlist(Section.Playlists),
    Settings(Section.Settings),
    History(Section.Settings),
    HomeSettings(Section.Settings),
    LockSettings(Section.Settings),
    CrossfadeSettings(Section.Settings),
    Errors(Section.Settings),
    Export(Section.Settings),
    About(Section.Settings),
}

data class Screen(val id: Int, val route: Route, val argument: String = "")

// Spec 002, REQ-3
class BackStack(initial: List<Screen>) {
    private val screens = initial.toMutableStateList()

    val current: Screen get() = screens.last()
    val canGoBack: Boolean get() = screens.size > 1

    fun push(route: Route, argument: String = "") {
        if (current.route == route && current.argument == argument) return
        screens.add(Screen(current.id + 1, route, argument))
    }

    fun pop(): Screen = screens.removeAt(screens.lastIndex)

    companion object {
        val Saver = listSaver<BackStack, String>(
            save = { stack -> stack.screens.flatMap { listOf(it.id.toString(), it.route.name, it.argument) } },
            restore = { saved ->
                BackStack(saved.chunked(3).map { (id, route, argument) -> Screen(id.toInt(), Route.valueOf(route), argument) })
            },
        )
    }
}

// Spec 002, REQ-2
@Composable
fun rememberBackStack(): BackStack =
    rememberSaveable(saver = BackStack.Saver) { BackStack(listOf(Screen(0, Route.Home))) }
