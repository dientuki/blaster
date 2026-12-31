// Defends against an album in the wrong decade, or in two, and a decade with the wrong name, order, cover
// or origin for its radio, none of which shows an error.
package com.dientuki.blaster

import android.app.Application
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DecadesTest {
    // Spec 047, AC-1
    @Test
    fun `takes the years from 0 to 9 as one decade, newest first, and no empty one`() {
        val library = libraryOf(album("a", 1989), album("b", 1990), album("c", 1999), album("d", 2000))

        assertEquals(listOf("2000", "1990", "1980"), library.decades.map { it.key })
        assertEquals(listOf("b", "c"), library.decade("1990")!!.music.albums.map { it.id })
        assertEquals(listOf("song of b", "song of c"), library.decade("1990")!!.music.songs.map { it.title })
    }

    // Spec 047, AC-2
    @Test
    fun `keeps the albums with no year last in both orders, and has no entry for them with none`() {
        val library = libraryOf(album("a", null), album("b", 1990), album("c", 2001))

        assertEquals(listOf("2000", "1990", NO_DECADE), library.decades.decadesIn(Order(SortBy.Year)).map { it.key })
        assertEquals(listOf("1990", "2000", NO_DECADE), library.decades.decadesIn(Order(SortBy.Year, true)).map { it.key })
        assertEquals(listOf("1990"), libraryOf(album("a", 1990)).decades.map { it.key })
    }

    // Spec 047, REQ-6
    @Test
    fun `takes the cover of the newest album that has one`() {
        val library = libraryOf(album("old", 1991, "old"), album("new", 1995, "new"), album("bare", 1999))

        assertEquals(File("new"), library.decade("1990")!!.music.cover)
    }

    // Spec 048, REQ-8
    @Test
    fun `orders the covers of a decade from its newest album`() {
        val library = libraryOf(album("old", 1991, "old"), album("new", 1995, "new"), album("bare", 1999))

        assertEquals(listOf("bare", "new", "old"), library.decade("1990")!!.music.coverOrder.map { it.id })
    }

    // Spec 047, AC-10
    @Test
    fun `names the current decade and the nine before it by two digits`() {
        assertEquals(
            listOf("20s", "00s", "90s", "60s", "30s", "1920s", "2030s", "No year"),
            names(2026, "2020", "2000", "1990", "1960", "1930", "1920", "2030", NO_DECADE),
        )
        assertEquals(listOf("30s", "40s", "1930s"), names(2031, "2030", "1940", "1930"))
    }

    @Test
    @Config(qualifiers = "es")
    fun `names them in Spanish on a phone in Spanish`() {
        assertEquals(listOf("Años 90", "Años 1920", "Sin año"), names(2026, "1990", "1920", NO_DECADE))
    }

    // Spec 047, AC-12
    @Test
    fun `takes the three genres with most songs, by name between equals, and fewer with fewer`() {
        val decade = decadeOf(
            song("1", "Rock", "Pop"),
            song("2", "Rock", "Metal"),
            song("3", "Rock", "Pop"),
            song("4", "Ska"),
            song("5", "Dub"),
        )

        assertEquals(listOf("Rock", "Pop", "Dub"), decade.mainGenres())
        assertEquals(listOf("Rock"), decadeOf(song("1", "Rock"), song("2")).mainGenres())
        assertEquals(emptyList<String>(), decadeOf(song("1")).mainGenres())
    }

    // Spec 047, AC-12
    @Test
    fun `takes the three songs heard most, the last heard between equals`() {
        val decade = decadeOf(song("1"), song("2"), song("3"), song("4"))
        fun heard(vararg songs: SongListens) = decade.mostHeard(songs.toList()).map { it.id }

        assertEquals(
            listOf("3", "2", "1"),
            heard(SongListens("1", 1, 5), SongListens("2", 2, 1), SongListens("3", 2, 9), SongListens("4", 1, 2)),
        )
        assertEquals(listOf("4"), heard(SongListens("4", 1, 1), SongListens("elsewhere", 9, 9)))
        assertEquals(emptyList<String>(), heard())
    }

    // Spec 047, AC-14
    @Test
    fun `holds the 90s as after 1989 and before 2000`() {
        assertEquals(
            listOf(
                SmartRule(SmartThing.Year, Comparison.After, 1989),
                SmartRule(SmartThing.Year, Comparison.Before, 2000),
            ),
            decadeRules("1990"),
        )
    }

    private fun names(thisYear: Int, vararg keys: String) =
        keys.map { decadeTitle(it, RuntimeEnvironment.getApplication().resources, thisYear) }

    private fun decadeOf(vararg songs: Song) =
        Library(listOf(Album("a", "a", listOf("Nina"), 1990, emptyList(), null, songs.toList()))).decade("1990")!!

    private fun song(id: String, vararg genres: String) =
        Song(id = id, title = id, artists = listOf("Nina"), albumId = "a", genres = genres.toList(), path = id)

    private fun album(id: String, year: Int?, cover: String? = null) = Album(
        id,
        id,
        listOf("Nina"),
        year,
        emptyList(),
        cover?.let(::File),
        listOf(Song(id = id, title = "song of $id", artists = listOf("Nina"), albumId = id, path = id)),
    )

    private fun libraryOf(vararg albums: Album) = Library(albums.toList())
}
