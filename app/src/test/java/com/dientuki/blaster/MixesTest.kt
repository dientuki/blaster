// Defends against a mix that plays the wrong music, or that changes when it should not, which nobody would
// notice.
package com.dientuki.blaster

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val FOLDER = "card"
private const val UNKNOWN = "Unknown artist"
private const val VARIOUS = "Various Artists"
private const val HOUR = 60L * 60 * 1_000
private const val DAY = 24 * HOUR
private const val NOW = 1_000 * DAY
private const val TODAY = 1_000L

class MixesTest {
    private val folders = setOf(FOLDER)

    // Spec 016, AC-12
    @Test
    fun `holds from ten to fifty songs, each once, and only those that can be played`() {
        val nine = library(songs(9, "Rock", "Pop", artists = listOf("Nina", "Ana"), year = 1990))
        val ten = library(songs(10, "Rock", artists = listOf("Nina", "Ana"), year = 1990))
        val many = library(
            songs(60, "Rock", artists = listOf("Nina", "Ana"), year = 1990) +
                songs(20, "Rock", artists = listOf("Nina", "Ana"), year = 1990, prefix = "out", available = false) +
                songs(20, "Rock", artists = listOf("Nina", "Ana"), year = 1990, prefix = "gone", folder = "gone"),
        )
        val kinds = listOf(MixKind.Genre, MixKind.Decade, MixKind.Together)

        kinds.forEach { kind ->
            assertNull(nine.mix(kind))
            assertEquals(10, ten.mix(kind)!!.songs.size)
            val songs = many.mix(kind)!!.songs
            assertEquals(50, songs.distinct().size)
            assertTrue(songs.all { it.startsWith("song") })
        }
    }

    // Spec 016, AC-12
    @Test
    fun `picks only a genre on the ID3 list, however it is written and wherever it comes`() {
        val rare = library(songs(20, "Electro Indie Rock"))
        val written = listOf("Hip Hop", "hip-hop", "HIPHOP").map { library(songs(10, "Electro Indie Rock", it)) }

        assertNull(rare.mix(MixKind.Genre))
        assertEquals(listOf("Hip Hop", "hip-hop", "HIPHOP"), written.map { it.mix(MixKind.Genre)!!.name })
    }

    // Spec 016, AC-12
    @Test
    fun `keeps a decade apart from the next and leaves out songs with no year`() {
        val library = library(
            songs(10, year = 1989, prefix = "eighties") + songs(10, year = 1990, prefix = "nineties") +
                songs(30, prefix = "undated"),
        )

        val seen = (1..40).map { library.mix(MixKind.Decade, seed = it)!! }.associateBy { it.decade }

        assertEquals(setOf(1980, 1990), seen.keys)
        assertTrue(seen.getValue(1980).songs.all { it.startsWith("eighties") })
        assertTrue(seen.getValue(1990).songs.all { it.startsWith("nineties") })
    }

    // Spec 016, AC-12
    @Test
    fun `counts neither an unknown nor a various artist as a second one`() {
        val library = library(
            songs(20, artists = listOf("Nina", UNKNOWN), prefix = "unknown") +
                songs(20, artists = listOf("Nina", VARIOUS), prefix = "various") +
                songs(20, artists = listOf("Nina"), prefix = "alone") +
                songs(10, artists = listOf("Nina", "Ana")),
        )

        assertTrue(library.mix(MixKind.Together)!!.songs.all { it.startsWith("song") })
    }

    // Spec 016, AC-12
    @Test
    fun `takes five songs at most of an album and none of an album with a song heard`() {
        val library = library(
            (0..3).flatMap { songs(20, albumId = "album$it", prefix = "a$it-") } +
                songs(20, albumId = "heard", prefix = "heard"),
        )

        val songs = library.mix(MixKind.NeverPlayed, listened("heard3" to NOW - DAY))!!.songs

        assertEquals(20, songs.size)
        assertEquals(List(4) { 5 }, songs.groupBy { it.substringBefore('-') }.values.map { it.size })
    }

    // Spec 016, AC-12
    @Test
    fun `holds as not heard what was heard twice and not in ninety days`() {
        val library = library(songs(14))
        val old = NOW - 90 * DAY
        val twice = (0..9).flatMap { listOf("song$it" to old - DAY, "song$it" to old) }
        val others = listOf("song10" to old, "song11" to old - DAY, "song11" to old + 1)

        val mix = library.mix(MixKind.NotHeard, listened(*(twice + others).toTypedArray()))!!

        assertEquals((0..9).map { "song$it" }.toSet(), mix.songs.toSet())
    }

    // Spec 016, AC-12
    @Test
    fun `puts on repeat what was heard three times in thirty days, most heard and then last heard first`() {
        val library = library(songs(14))
        val since = NOW - 30 * DAY
        val times = (0..9).flatMap { song -> List(3) { "song$song" to NOW - DAY - song * HOUR } }
        val most = List(4) { "song9" to since }
        val others = List(2) { "song10" to NOW } + List(2) { "song11" to NOW } + ("song11" to since - 1)

        val mix = library.mix(MixKind.OnRepeat, listened(*(times + most + others).toTypedArray()))!!

        assertEquals(listOf("song9") + (0..8).map { "song$it" }, mix.songs)
    }

    // Spec 016, AC-12
    @Test
    fun `opens with a song heard in the last twelve hours when there is one`() {
        val library = library(songs(30, "Ska"))

        repeat(20) { seed ->
            val mix = library.mix(
                MixKind.BecauseYouPlayed,
                listened("song1" to NOW - 12 * HOUR, "song2" to NOW - 12 * HOUR - 1),
                seed,
            )!!

            assertEquals("song1", mix.songs.first())
            assertEquals("song1", mix.name)
            assertTrue(mix.songs.size in 10..50)
        }
    }

    // Spec 016, AC-12
    @Test
    fun `opens with one of the last thirty songs heard when nothing was heard in twelve hours`() {
        val library = library(songs(40, "Ska"))
        val heard = listened(*(0..34).map { "song$it" to NOW - DAY - it * HOUR }.toTypedArray())

        val openers = (1..200).map { library.mix(MixKind.BecauseYouPlayed, heard, it)!!.songs.first() }.toSet()

        assertTrue(openers.all { it.removePrefix("song").toInt() < 30 })
        assertTrue(openers.size > 10)
    }

    // Spec 016, AC-12
    @Test
    fun `opens with another song when the first has too few similar, or cannot be played`() {
        val library = library(
            songs(20, "Ska") + songs(1, "Polka", prefix = "lonely") + songs(1, "Ska", prefix = "out", available = false),
        )
        val heard = listened("lonely0" to NOW, "out0" to NOW, "song3" to NOW - DAY)

        repeat(20) { seed ->
            assertEquals("song3", library.mix(MixKind.BecauseYouPlayed, heard, seed)!!.songs.first())
        }
    }

    // Spec 016, AC-14
    @Test
    fun `keeps the artist through a day and takes another the next`() {
        val library = library(
            listOf("Ana", "Bea", "Nina").flatMap { songs(12, "Ska", artists = listOf(it), prefix = it) },
        )

        repeat(20) { seed ->
            val first = library.make(MixKind.ArtistOfTheDay, seed = seed).artist!!
            val later = library.make(MixKind.ArtistOfTheDay, artist = first, seed = seed + 1).artist
            val next = library.make(MixKind.ArtistOfTheDay, artist = first, day = TODAY + 1, seed = seed).artist!!

            assertEquals(first, later)
            assertTrue(first.name != next.name)
        }
    }

    // Spec 016, AC-12 AC-14
    @Test
    fun `picks no artist with four songs, nor an unnamed one`() {
        val similar = songs(20, "Ska")
        val library = library(
            similar + songs(4, "Ska", artists = listOf("Few"), prefix = "few") +
                songs(9, "Ska", artists = listOf(UNKNOWN), prefix = "unknown") +
                songs(5, "Ska", artists = listOf("Nina"), prefix = "nina"),
        )
        val alone = library(songs(20, "Ska", artists = listOf(UNKNOWN)) + songs(4, "Ska", artists = listOf("Few")))

        repeat(30) { seed ->
            val picked = library.make(MixKind.ArtistOfTheDay, seed = seed).artist!!.name
            assertTrue(picked != "Few" && picked != UNKNOWN)
        }
        assertNull(alone.mix(MixKind.ArtistOfTheDay))
    }

    // Spec 016, AC-14
    @Test
    fun `keeps an artist out of reach, with no mix, and replaces one gone from the library`() {
        val others = songs(12, "Ska", artists = listOf("Bea"), prefix = "bea")
        val out = library(others + songs(8, "Ska", artists = listOf("Nina"), prefix = "nina", available = false))
        val gone = library(others)
        val kept = DailyArtist("Nina", TODAY)

        val whileOut = out.make(MixKind.ArtistOfTheDay, artist = kept)

        assertTrue(whileOut.mixes.isEmpty())
        assertEquals(kept, whileOut.artist)
        assertEquals("Bea", gone.make(MixKind.ArtistOfTheDay, artist = kept).artist!!.name)
    }

    // Spec 016, AC-12
    @Test
    fun `lacks the four mixes that need what was heard when it cannot be read`() {
        val library = library(songs(30, "Ska", artists = listOf("Nina", "Ana"), year = 1990))

        val made = library.makeMixes(MixKind.entries.toSet(), sources(listened = null))

        assertEquals(
            listOf(MixKind.Genre, MixKind.Decade, MixKind.ArtistOfTheDay, MixKind.Together),
            made.mixes.map { it.kind },
        )
    }

    // Spec 016, AC-3
    @Test
    fun `shows only Never played of the four before anything is heard`() {
        val library = library(songs(30, "Ska"))

        val kinds = library.makeMixes(MixKind.entries.toSet(), sources()).mixes.map { it.kind }

        assertEquals(listOf(MixKind.NeverPlayed, MixKind.Genre), kinds)
    }

    // Spec 016, AC-14
    @Test
    fun `renews after twelve hours and on entering Home only`() {
        val set = MixSet(NOW, TODAY, listOf(Mix(MixKind.Genre, emptyList()), Mix(MixKind.ArtistOfTheDay, emptyList())))

        assertEquals(set, set.stillGood(NOW + 12 * HOUR - 1, TODAY, entering = true))
        assertNull(set.stillGood(NOW + 12 * HOUR, TODAY, entering = true))
        assertNull(set.stillGood(NOW - 1, TODAY, entering = true))
        assertEquals(set, set.stillGood(NOW + 3 * DAY, TODAY + 3, entering = false))
        assertEquals(
            listOf(MixKind.Genre),
            set.stillGood(NOW + HOUR, TODAY + 1, entering = true)!!.mixes.map { it.kind },
        )
    }

    // Spec 039, AC-12
    @Test
    fun `keeps no mix on a refresh, and starts the twelve hours again`() {
        val set = MixSet(NOW, TODAY, listOf(Mix(MixKind.Genre, emptyList())))
        val made = listOf(Mix(MixKind.Together, emptyList()), Mix(MixKind.Genre, emptyList()))
        val later = NOW + HOUR

        listOf(true, false).forEach { entering ->
            assertNull(set.stillGood(later, TODAY, entering, refresh = true))
        }
        val refreshed = set.stillGood(later, TODAY, entering = false, refresh = true).joined(made, later, TODAY)
        val renewed = set.joined(listOf(Mix(MixKind.Together, emptyList())), later, TODAY)

        assertEquals(later, refreshed.madeAt)
        assertEquals(listOf(MixKind.Genre, MixKind.Together), refreshed.mixes.map { it.kind })
        assertEquals(NOW, renewed.madeAt)
        assertEquals(listOf(MixKind.Genre, MixKind.Together), renewed.mixes.map { it.kind })
    }

    // Spec 039, AC-12
    @Test
    fun `takes another artist on a refresh, and keeps that one for the rest of the day`() {
        val library = library(
            listOf("Ana", "Bea", "Nina").flatMap { songs(12, "Ska", artists = listOf(it), prefix = it) },
        )

        repeat(30) { seed ->
            val first = library.make(MixKind.ArtistOfTheDay, seed = seed).artist!!
            val refreshed = library.make(MixKind.ArtistOfTheDay, artist = first, seed = seed, anotherArtist = true)
                .artist!!
            val later = library.make(MixKind.ArtistOfTheDay, artist = refreshed, seed = seed + 1).artist

            assertTrue(first.name != refreshed.name)
            assertEquals(refreshed, later)
        }
    }

    // Spec 039, AC-12
    @Test
    fun `keeps the artist on a refresh when there is no other`() {
        val library = library(songs(20, "Ska", artists = listOf("Nina")) + songs(4, "Ska", artists = listOf("Few"), prefix = "few"))
        val kept = DailyArtist("Nina", TODAY)

        repeat(20) { seed ->
            val made = library.make(MixKind.ArtistOfTheDay, artist = kept, seed = seed, anotherArtist = true)

            assertEquals(kept, made.artist)
            assertEquals(MixKind.ArtistOfTheDay, made.mixes.single().kind)
        }
    }

    // Spec 016, NFR-3
    @Test
    fun `shows of a mix what can be played, and nothing with fewer than ten`() {
        val mix = Mix(MixKind.Genre, (0..9).map { "song$it" } + "out0")
        val all = library(songs(10) + songs(1, prefix = "out", available = false))
        val less = library(songs(9) + songs(1, prefix = "song9", available = false))

        assertEquals(10, all.shownSongs(mix).size)
        assertTrue(less.shownSongs(mix).isEmpty())
    }

    private fun songs(
        count: Int,
        vararg genres: String,
        artists: List<String>? = null,
        year: Int? = null,
        albumId: String? = null,
        prefix: String = "song",
        available: Boolean = true,
        folder: String = FOLDER,
    ) = List(count) {
        val id = "$prefix$it"
        year to Song(
            id = id,
            title = id,
            artists = artists ?: listOf("artist of $id"),
            albumId = albumId ?: "album of $id",
            genres = genres.toList(),
            available = available,
            folder = folder,
            path = id,
        )
    }

    private fun library(songs: List<Pair<Int?, Song>>) = Library(
        songs.groupBy { it.second.albumId }.map { (id, members) ->
            val own = members.map { it.second }
            Album(id, id, own.first().artists, members.first().first, emptyList(), null, own)
        },
    )

    private fun listened(vararg times: Pair<String, Long>) = Listened(
        songs = times.groupBy({ it.first }, { it.second }).map { SongListens(it.key, it.value.size, it.value.max()) },
        recent = times.map { ListenEntity(it.first, it.second) },
    )

    private fun sources(
        listened: Listened? = listened(),
        artist: DailyArtist? = null,
        day: Long = TODAY,
        seed: Int = 1,
        anotherArtist: Boolean = false,
    ) = MixSources(listened, folders, setOf(UNKNOWN, VARIOUS), artist, NOW, day, Random(seed), anotherArtist)

    private fun Library.make(
        kind: MixKind,
        artist: DailyArtist? = null,
        day: Long = TODAY,
        seed: Int = 1,
        anotherArtist: Boolean = false,
    ) = makeMixes(setOf(kind), sources(artist = artist, day = day, seed = seed, anotherArtist = anotherArtist))

    private fun Library.mix(kind: MixKind, listened: Listened = listened(), seed: Int = 1) =
        makeMixes(setOf(kind), sources(listened, seed = seed)).mixes.singleOrNull()
}
