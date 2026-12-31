// Defends against a radio that sounds fine and is wrong: music that has nothing to do with its origin,
// songs that come back, one artist taking over, too few or too many of the album or artist it started
// from, and songs that cannot be played.
package com.dientuki.blaster

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val FOLDER = "card"
private const val UNKNOWN = "Unknown artist"
private const val VARIOUS = "Various artists"

class RadioTest {
    private val folders = setOf(FOLDER)

    // Spec 009, AC-8
    @Test
    fun `leaves out a song that shares only a common genre and keeps one that shares a rare one`() {
        val origin = song("origin", "Rock en español", "Punk rock", "Rock")
        val library = libraryOf(listOf(origin, song("common", "Rock"), song("rare", "Rock en español")) + rock(40))
        val seed = library.seed(RadioOrigin.OfSong("origin"))

        assertNull(library.likenessOf(library.song("common")!!, seed))
        assertNotNull(library.likenessOf(library.song("rare")!!, seed))
    }

    // Spec 009, AC-8
    @Test
    fun `takes every rock song from a song whose only genre is rock`() {
        val library = libraryOf(rock(40) + song("late", "Pop", "Funk", "Soul", "Rock"))
        val seed = library.seed(RadioOrigin.OfSong("rock0"))

        assertTrue(library.tracks.all { library.likenessOf(it, seed) != null })
    }

    // Spec 009, REQ-8
    @Test
    fun `counts more a rarer genre and one that comes earlier in the file`() {
        val library = libraryOf(
            listOf(
                song("origin", "Ska", "Dub"),
                song("first", "Ska", "Dub"),
                song("second", "Dub", "Ska"),
            ) + List(10) { song("dub$it", "Dub") },
        )
        val seed = library.seed(RadioOrigin.OfSong("origin"))
        val like = { id: String -> library.likenessOf(library.song(id)!!, seed) }

        assertTrue(like("first")!! > like("second")!!)
        assertNull(like("dub0"))
    }

    // Spec 009, REQ-8
    @Test
    fun `leaves a missing year neutral and lets no song in by its year`() {
        val library = libraryOf(
            listOf(
                song("origin", "Ska", "Dub", "Punk", year = 1990),
                song("same", "Ska", "Dub", year = 1990),
                song("none", "Ska", "Dub"),
                song("far", "Ska", "Dub", year = 2020),
                song("near", "Punk", year = 1990),
            ),
        )
        val seed = library.seed(RadioOrigin.OfSong("origin"))
        val like = { id: String -> library.likenessOf(library.song(id)!!, seed) }

        assertTrue(like("same")!! > like("none")!!)
        assertEquals(like("none")!!, like("far")!!, 0.0001)
        assertNull(like("near"))
    }

    // Spec 009, REQ-11
    @Test
    fun `takes the songs of its artists from a song with no genre`() {
        val library = libraryOf(
            listOf(
                song("origin", artist = "Árbol"),
                song("theirs", "Rock", artist = "Árbol"),
                song("other", "Rock", artist = "Metallica"),
            ),
        )

        assertEquals(listOf("theirs"), library.group(RadioOrigin.OfSong("origin"), "origin").map { it.id })
    }

    // Spec 009, REQ-11
    @Test
    fun `does not count an unknown or a various artists name as a shared artist`() {
        val library = libraryOf(
            listOf(
                song("unknown", artist = UNKNOWN),
                song("also unknown", artist = UNKNOWN),
                song("various", artist = VARIOUS),
                song("also various", artist = VARIOUS),
            ),
        )

        assertTrue(library.start(RadioOrigin.OfSong("unknown")).isEmpty())
        assertTrue(library.start(RadioOrigin.OfSong("various")).isEmpty())
    }

    @Test
    fun `reads back the text of every origin, a colon in a name included`() {
        listOf(RadioOrigin.OfSong("12"), RadioOrigin.OfAlbum("none:Nina"), RadioOrigin.OfArtist("Re: Stacks"), RadioOrigin.OfGenre("Drum: and bass"))
            .forEach { assertEquals(it, radioOriginOf(it.text)) }
        assertNull(radioOriginOf(null))
    }

    // Spec 009, REQ-2 REQ-3
    @Test
    fun `gives half an album, never more than 25, on top of the song it starts with`() {
        mapOf(1 to 0, 11 to 6, 100 to 25).forEach { (size, expected) ->
            val album = List(size) { song("own$it", "Ska", artist = "Nina", album = "origin") }
            val library = libraryOf(album + ska(80))
            val radio = library.start(RadioOrigin.OfAlbum("origin"))

            assertEquals("album", "origin", radio.first().albumId)
            assertEquals("own of $size", expected, radio.drop(1).count { it.albumId == "origin" })
            assertEquals("length of $size", 51, radio.size)
        }
    }

    // Spec 009, REQ-2
    @Test
    fun `gives 20 to 25 songs of an artist, and all of them when there are fewer`() {
        listOf(5 to 4..4, 120 to 20..25).forEach { (size, expected) ->
            val theirs = List(size) { song("own$it", "Ska", artist = "Nina", album = "n$it") }
            val library = libraryOf(theirs + ska(80))
            val radio = library.start(RadioOrigin.OfArtist("Nina"))
            val own = radio.drop(1).count { "Nina" in it.artists }

            assertEquals(listOf("Nina"), radio.first().artists)
            assertTrue("$own of $size", own in expected)
        }
    }

    // Spec 009, REQ-10
    @Test
    fun `holds at most five songs of an artist`() {
        val crowd = List(30) { song("crowd$it", "Ska", artist = "Crowd") }
        val library = libraryOf(listOf(song("origin", "Ska")) + crowd + ska(60))

        val group = library.group(RadioOrigin.OfSong("origin"), "origin")

        assertEquals(50, group.size)
        assertEquals(5, group.count { it.artists == listOf("Crowd") })
    }

    // Spec 009, REQ-4 REQ-5
    @Test
    fun `never repeats a song over several groups and ends when none is left`() {
        val library = libraryOf(listOf(song("origin", "Ska")) + ska(120))
        val queue = mutableListOf(library.song("origin")!!)
        val sizes = mutableListOf<Int>()

        repeat(4) {
            val group = library.radioGroup(library.seed(RadioOrigin.OfSong("origin")), queue, folders, Random(it)).songs
            sizes += group.size
            queue += group
        }

        assertEquals(listOf(50, 50, 20, 0), sizes)
        assertEquals(121, queue.distinctBy { it.id }.size)
    }

    // Spec 009, REQ-4
    @Test
    fun `asks for more with five songs left and not with six`() {
        assertTrue(radioIsDue(queueSize = 51, at = 45))
        assertFalse(radioIsDue(queueSize = 51, at = 44))
        assertTrue(radioIsDue(queueSize = 1, at = 0))
    }

    // Spec 009, REQ-12
    @Test
    fun `takes no unavailable song nor one of a folder that is out`() {
        val library = libraryOf(
            listOf(
                song("origin", "Ska"),
                song("here", "Ska"),
                song("gone", "Ska", available = false),
                song("out", "Ska", folder = "other"),
            ),
        )

        assertEquals(listOf("here"), library.group(RadioOrigin.OfSong("origin"), "origin").map { it.id })
    }

    // Spec 009, REQ-11
    @Test
    fun `starts nothing when nothing is similar`() {
        val library = libraryOf(listOf(song("origin", "Ska"), song("other", "Jazz")))

        assertTrue(library.start(RadioOrigin.OfSong("origin")).isEmpty())
    }

    // Spec 009, REQ-10
    @Test
    fun `makes two different lists from the same origin`() {
        val library = libraryOf(listOf(song("origin", "Ska")) + ska(120))

        assertNotEquals(
            library.start(RadioOrigin.OfSong("origin"), seed = 1).map { it.id },
            library.start(RadioOrigin.OfSong("origin"), seed = 2).map { it.id },
        )
    }

    // Spec 009, REQ-10
    @Test
    fun `keeps two songs of the origin apart, also from the one the queue ends with`() {
        val theirs = List(40) { song("own$it", "Ska", artist = "Nina", album = "n$it") }
        val library = libraryOf(theirs + ska(80))
        val seed = library.seed(RadioOrigin.OfArtist("Nina"))

        repeat(20) { attempt ->
            val last = library.song("own0")!!
            val radio = listOf(last) + library.radioGroup(seed, listOf(last), folders, Random(attempt)).songs

            assertTrue(radio.zipWithNext().none { (first, next) -> first.artists == next.artists })
        }
    }

    // Spec 009, REQ-2 REQ-10
    @Test
    fun `spreads the songs of an album over the group`() {
        val album = List(11) { song("own$it", "Ska", artist = "Nina", album = "origin") }
        val library = libraryOf(album + ska(80))

        repeat(20) { attempt ->
            val places = library.start(RadioOrigin.OfAlbum("origin"), seed = attempt)
                .drop(1)
                .mapIndexedNotNull { place, song -> place.takeIf { song.albumId == "origin" } }

            assertTrue("$places", places.first() < 15 && places.last() >= 35)
            assertTrue("$places", places.zipWithNext().all { (first, next) -> next - first > 1 })
        }
    }

    // Spec 009, REQ-10
    @Test
    fun `gives a group all by one artist whole`() {
        val library = libraryOf(List(8) { song("s$it", artist = "Nina") })

        assertEquals(5, library.group(RadioOrigin.OfSong("s0"), "s0").size)
    }

    // Spec 033, REQ-2 REQ-5
    @Test
    fun `gives 20 to 25 songs of a genre, and all of them when there are fewer`() {
        listOf(5 to 4..4, 120 to 20..25).forEach { (size, expected) ->
            val own = List(size) { song("own$it", "Ska", "Dub") }
            val library = libraryOf(own + List(80) { song("dub$it", "Dub") })
            val radio = library.start(RadioOrigin.OfGenre("Ska"))
            val count = radio.drop(1).count { "Ska" in it.genres }

            assertTrue("Ska" in radio.first().genres)
            assertTrue("$count of $size", count in expected)
        }
    }

    // Spec 033, REQ-3
    @Test
    fun `takes besides a genre the songs of the genres that go with it, and no other`() {
        val library = libraryOf(
            listOf(song("origin", "Ska", "Dub"), song("alike", "Dub"), song("other", "Jazz")),
        )

        assertEquals(listOf("alike"), library.group(RadioOrigin.OfGenre("Ska"), "origin").map { it.id })
    }

    // Spec 033, REQ-3
    @Test
    fun `finds other songs for a genre that goes with a hundred`() {
        val wide = List(100) { song("own$it", "Rock", "Style$it") } + List(30) { song("often$it", "Rock", "Grunge") }
        val library = libraryOf(wide + List(20) { song("grunge$it", "Grunge") })

        val group = library.group(RadioOrigin.OfGenre("Rock"), "own0")

        assertTrue(group.any { "Rock" !in it.genres })
    }

    // Spec 033, REQ-4
    @Test
    fun `holds at most five songs of an artist, those of the genre included`() {
        val own = List(10) { song("own$it", "Ska", "Dub", artist = "Crowd") }
        val others = List(10) { song("dub$it", "Dub", artist = "Crowd") }
        val library = libraryOf(own + others + List(10) { song("more$it", "Dub") })

        val group = library.group(RadioOrigin.OfGenre("Ska"), "own0")

        assertEquals(5, group.count { it.artists == listOf("Crowd") })
        assertEquals(15, group.size)
    }

    // Spec 033, REQ-4
    @Test
    fun `keeps two songs of an artist apart in a genre radio`() {
        val own = List(5) { song("own$it", "Ska", "Dub", artist = "Nina") }
        val library = libraryOf(own + List(20) { song("ska$it", "Ska", "Dub") } + List(40) { song("dub$it", "Dub") })
        val seed = library.seed(RadioOrigin.OfGenre("Ska"))

        repeat(20) { attempt ->
            val group = library.radioGroup(seed, listOf(library.song("own0")!!), folders, Random(attempt)).songs

            assertTrue(group.zipWithNext().none { (first, next) -> first.artists == next.artists })
        }
    }

    // Spec 033, REQ-5
    @Test
    fun `never repeats a song of a genre radio and ends when none is left`() {
        val own = List(60) { song("own$it", "Ska", "Dub") }
        val library = libraryOf(own + List(60) { song("dub$it", "Dub") })
        val queue = mutableListOf(library.song("own0")!!)
        val seed = library.seed(RadioOrigin.OfGenre("Ska"))

        repeat(10) { queue += library.radioGroup(seed, queue, folders, Random(it)).songs }

        assertEquals(120, queue.size)
        assertEquals(120, queue.distinctBy { it.id }.size)
    }

    // Spec 033, REQ-3
    @Test
    fun `takes the other songs of its artists for a genre that goes with no other`() {
        val library = libraryOf(
            listOf(
                song("origin", "Ska", artist = "Nina"),
                song("theirs", "Jazz", artist = "Nina"),
                song("other", "Jazz"),
            ),
        )

        assertEquals(listOf("theirs"), library.group(RadioOrigin.OfGenre("Ska"), "origin").map { it.id })
    }

    // Spec 033, AC-6
    @Test
    fun `starts no radio from a genre of one song with nothing similar`() {
        val library = libraryOf(listOf(song("origin", "Ska"), song("other", "Jazz")))

        assertTrue(library.start(RadioOrigin.OfGenre("Ska")).isEmpty())
    }

    // Spec 044, REQ-5
    @Test
    fun `brings no song that was taken out`() {
        val library = libraryOf(ska(10))
        val out = setOf("path3", "path4")
        val songs = library.radioGroup(
            library.seed(RadioOrigin.OfSong("ska0")),
            listOf(library.song("ska0")!!),
            folders,
            Random(1),
            out,
        ).songs

        assertEquals((1..9).map { "ska$it" }.toSet() - setOf("ska3", "ska4"), songs.map { it.id }.toSet())
    }

    // Spec 047, AC-11
    @Test
    fun `never leaves its decade, the similar songs first and then the others`() {
        val similar = List(60) { song("rock$it", "Rock", year = 1994) }
        val others = List(20) { song("folk$it", "Folk$it", year = 1996) }
        val outside = List(40) { song("new$it", "Rock", year = 2004) }
        val main = List(2) { index -> List(30) { song("main$index-$it", "Main$index", year = 1990) } }.flatten()
        val library = libraryOf(similar + others + outside + main)
        val seed = library.seed(RadioOrigin.OfDecade("1990"))
        var queue = library.start(RadioOrigin.OfDecade("1990"))
        while (true) {
            val group = library.radioGroup(seed, queue, folders, Random(queue.size)).songs
            if (group.isEmpty()) break
            queue = queue + group
        }

        assertEquals(140, queue.distinctBy { it.id }.size)
        assertEquals(140, queue.size)
        assertTrue(queue.all { library.album(it.albumId)!!.year!! / 10 == 199 })
        val unlike = queue.map { library.likenessOf(it, seed) == null }
        assertEquals(20, unlike.count { it })
        assertTrue(unlike.takeLast(20).all { it })
    }

    // Spec 047, AC-12
    @Test
    fun `starts with a song of the three main genres, or with any`() {
        val main = List(3) { index -> List(5) { song("main$index-$it", "Main$index", year = 1990) } }.flatten()
        val library = libraryOf(main + List(3) { song("rare$it", "Rare", year = 1990) })
        val silent = main.map { (year, song) -> year to song.copy(available = false) }
        val without = libraryOf(silent + List(3) { song("rare$it", "Rare", year = 1990) })

        (1..20).forEach { seed ->
            assertTrue(library.start(RadioOrigin.OfDecade("1990"), seed).first().id.startsWith("main"))
            assertTrue(without.start(RadioOrigin.OfDecade("1990"), seed).first().id.startsWith("rare"))
        }
    }

    // Spec 047, AC-12
    @Test
    fun `goes by a genre alone and by a song heard alone`() {
        val main = List(3) { index -> List(5) { song("main$index-$it", "Main$index", year = 1990) } }.flatten()
        val heardOne = song("heard", "Rare", year = 1990)
        val library = libraryOf(main + heardOne + song("alike", "Rare", year = 1990))
        val unheard = library.seed(RadioOrigin.OfDecade("1990"))
        val heard = library.seedOf(
            RadioOrigin.OfDecade("1990"),
            setOf(UNKNOWN, VARIOUS),
            listOf(SongListens(heardOne.second.path, 3, 1)),
        )!!

        assertNotNull(library.likenessOf(library.song("main1-0")!!, unheard))
        assertNull(library.likenessOf(library.song("alike")!!, unheard))
        assertNotNull(library.likenessOf(library.song("alike")!!, heard))
    }

    // Spec 047, REQ-13
    @Test
    fun `takes at most five songs of an artist from a decade`() {
        val library = libraryOf(List(30) { song("a$it", "Rock", artist = "Nina", year = 1990) })
        val group = library.radioGroup(library.seed(RadioOrigin.OfDecade("1990")), emptyList(), folders, Random(1))

        assertEquals(5, group.songs.size)
    }

    // Spec 047, AC-13
    @Test
    fun `starts nothing from a decade with one song`() {
        val library = libraryOf(listOf(song("alone", "Rock", year = 1990), song("other", "Rock", year = 2000)))

        assertEquals(emptyList<Song>(), library.start(RadioOrigin.OfDecade("1990")))
    }

    // Spec 047, REQ-13
    @Test
    fun `works among the songs with no year`() {
        val library = libraryOf(List(8) { song("bare$it", "Rock") } + List(8) { song("new$it", "Rock", year = 2000) })

        val songs = library.start(RadioOrigin.OfDecade(NO_DECADE))

        assertEquals(8, songs.size)
        assertTrue(songs.all { it.id.startsWith("bare") })
        assertEquals(RadioOrigin.OfDecade(NO_DECADE), radioOriginOf(RadioOrigin.OfDecade(NO_DECADE).text))
    }

    private fun Library.seed(origin: RadioOrigin) = seedOf(origin, setOf(UNKNOWN, VARIOUS))!!

    private fun Library.start(origin: RadioOrigin, seed: Int = 1) = startRadio(seed(origin), folders, Random(seed))

    private fun Library.group(origin: RadioOrigin, after: String) =
        radioGroup(seed(origin), listOf(song(after)!!), folders, Random(1)).songs

    private fun rock(count: Int) = List(count) { song("rock$it", "Rock") }

    private fun ska(count: Int) = List(count) { song("ska$it", "Ska") }

    private fun song(
        id: String,
        vararg genres: String,
        artist: String = "artist of $id",
        album: String = "album of $id",
        year: Int? = null,
        available: Boolean = true,
        folder: String = FOLDER,
    ) = year to Song(
        id = id,
        title = id,
        artists = listOf(artist),
        albumId = album,
        genres = genres.toList(),
        folder = folder,
        path = "path" + id.takeLastWhile(Char::isDigit),
        available = available,
    )

    private fun libraryOf(songs: List<Pair<Int?, Song>>) = Library(
        songs.groupBy { it.second.albumId }.map { (id, members) ->
            val own = members.map { it.second }
            Album(id, id, own.first().artists, members.first().first, emptyList(), null, own)
        },
    )
}
