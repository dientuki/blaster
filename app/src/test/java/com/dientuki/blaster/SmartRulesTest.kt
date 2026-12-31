// Defends against a song that comes into a smart playlist, or stays out of it, with no error anywhere.
package com.dientuki.blaster

import com.dientuki.blaster.tags.readOpusTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DAY = 24L * 60 * 60 * 1_000
private const val NOW = 1_000 * DAY
private val UNKNOWN = setOf("Unknown artist", "Artista desconocido")

class SmartRulesTest {
    private val fourGenres = javaClass.getResourceAsStream("/second_disc.opus")!!.use { readOpusTags(it)!!.genres }

    private val albums = mutableListOf<Album>()

    private fun song(
        name: String,
        genres: List<String> = emptyList(),
        artists: List<String> = listOf("Nina"),
        year: Int? = null,
        added: Long = NOW,
        found: Boolean = true,
        available: Boolean = true,
        firstModified: Long = 0,
    ): Song {
        val song = Song(
            id = name,
            title = name,
            artists = artists,
            albumId = name,
            genres = genres,
            path = "primary:$name.opus",
            added = added,
            found = found,
            available = available,
            firstModified = firstModified,
        )
        albums += Album(name, name, artists, year, genres, null, listOf(song))
        return song
    }

    private fun titles(
        rules: List<SmartRule>,
        order: SmartOrder = SmartOrder.Name,
        limit: Int = 0,
        heard: Map<String, Heard>? = emptyMap(),
        favorites: Set<String> = emptySet(),
        now: Long = NOW,
        seed: Long = 1,
    ): List<String> = songsMeeting(
        SmartSpec(rules, order, limit),
        SmartFacts(Library(albums), favorites, heard, now, seed, UNKNOWN),
    )!!.map { it.title }

    private fun one(rule: SmartRule, heard: Map<String, Heard> = emptyMap(), favorites: Set<String> = emptySet()) =
        titles(listOf(rule), heard = heard, favorites = favorites)

    private fun genre(comparison: Comparison, vararg names: String) =
        SmartRule(SmartThing.Genre, comparison, names = names.toList())

    // Spec 042, AC-1 AC-9
    @Test
    fun `joins and leaves out genres, with the four of a real file`() {
        assertEquals(4, fourGenres.size)
        song("four", fourGenres)
        song("metalLive", listOf("Metal", "Live"))
        song("metal", listOf("Metal"))
        song("punk", listOf("Punk"))
        song("none")

        assertEquals(listOf("metal"), titles(listOf(genre(Comparison.AnyOf, "Metal"), genre(Comparison.NoneOf, "Live"))))
        fourGenres.forEach { assertEquals(listOf("four"), one(genre(Comparison.AnyOf, it))) }
        assertEquals(listOf("metal", "metalLive", "punk"), one(genre(Comparison.AnyOf, "Metal", "Punk")))
        assertEquals(listOf("metal", "metalLive", "none", "punk"), one(genre(Comparison.NoneOf, *fourGenres.toTypedArray())))
        assertEquals(emptyList<String>(), one(genre(Comparison.AnyOf, "metal")))
    }

    // Spec 042, AC-9
    @Test
    fun `knows the unknown artist in both languages`() {
        song("anon", artists = listOf("Unknown artist"))
        song("named")

        val rule = SmartRule(SmartThing.Artist, Comparison.AnyOf, names = listOf("Artista desconocido"))
        assertEquals(listOf("anon"), one(rule))
        assertEquals(listOf("named"), one(rule.copy(comparison = Comparison.NoneOf)))
    }

    // Spec 042, AC-9
    @Test
    fun `compares years on both sides of their limit, and no year meets none`() {
        song("1999", year = 1999)
        song("2000", year = 2000)
        song("2001", year = 2001)
        song("noYear")

        assertEquals(listOf("2000"), one(SmartRule(SmartThing.Year, Comparison.Is, 2000)))
        assertEquals(listOf("1999"), one(SmartRule(SmartThing.Year, Comparison.Before, 2000)))
        assertEquals(listOf("2001"), one(SmartRule(SmartThing.Year, Comparison.After, 2000)))
    }

    // Spec 042, AC-9 AC-10
    @Test
    fun `counts days back from now, the last one in`() {
        song("edge", added = NOW - 30 * DAY)
        song("out", added = NOW - 30 * DAY - 1)
        song("ahead", added = NOW + DAY)

        val lately = SmartRule(SmartThing.Added, Comparison.InLast, 30)
        assertEquals(listOf("ahead", "edge"), one(lately))
        assertEquals(listOf("out"), one(lately.copy(comparison = Comparison.BeforeLast)))
        assertEquals(listOf("ahead"), titles(listOf(lately), now = NOW + 1))
    }

    // Spec 042, AC-9
    @Test
    fun `meets never heard with not in the last and fewer than, and no other`() {
        val edge = song("edge")
        val old = song("old")
        song("never")
        val heard = mapOf(edge.path to Heard(5, NOW - 90 * DAY), old.path to Heard(6, NOW - 90 * DAY - 1))
        fun times(comparison: Comparison, number: Int = 0) =
            one(SmartRule(SmartThing.Times, comparison, number), heard)
        fun last(comparison: Comparison) = one(SmartRule(SmartThing.Heard, comparison, 90), heard)

        assertEquals(listOf("old"), times(Comparison.MoreThan, 5))
        assertEquals(listOf("never"), times(Comparison.FewerThan, 5))
        assertEquals(listOf("edge", "never"), times(Comparison.FewerThan, 6))
        assertEquals(listOf("never"), times(Comparison.Never))
        assertEquals(listOf("edge", "old"), times(Comparison.MoreThan))
        assertEquals(listOf("edge"), last(Comparison.InLast))
        assertEquals(listOf("never", "old"), last(Comparison.NotInLast))
    }

    // Spec 042, AC-9
    @Test
    fun `tells favorites from the rest`() {
        val loved = song("loved")
        song("other")

        val rule = SmartRule(SmartThing.Favorite, Comparison.Yes)
        assertEquals(listOf("loved"), one(rule, favorites = setOf(loved.path)))
        assertEquals(listOf("other"), one(rule.copy(comparison = Comparison.No), favorites = setOf(loved.path)))
    }

    // Spec 042, AC-5 AC-9
    @Test
    fun `leaves out a file that is gone, keeps one whose card is out, and waits for a name to come back`() {
        song("gone", listOf("Metal"), found = false, available = false)
        song("away", listOf("Metal"), available = false)

        assertEquals(listOf("away"), one(genre(Comparison.AnyOf, "Metal")))
        assertEquals(emptyList<String>(), one(genre(Comparison.AnyOf, "Ska")))
        song("back", listOf("Ska"))
        assertEquals(listOf("back"), one(genre(Comparison.AnyOf, "Ska")))
        assertEquals(emptyList<String>(), titles(emptyList()))
    }

    // Spec 042, NFR-4
    @Test
    fun `gives no songs, not never heard ones, when what was heard is not there`() {
        song("a")
        val facts = SmartFacts(Library(albums), emptySet(), null, NOW, 1, UNKNOWN)

        assertNull(songsMeeting(SmartSpec(listOf(SmartRule(SmartThing.Heard, Comparison.NotInLast, 90))), facts))
        assertNull(songsMeeting(SmartSpec(listOf(genre(Comparison.NoneOf, "x")), SmartOrder.Most), facts))
        assertEquals(1, songsMeeting(SmartSpec(listOf(genre(Comparison.NoneOf, "x"))), facts)!!.size)
    }

    // Spec 042, AC-10
    @Test
    fun `orders by each order and the limit takes the first`() {
        val a = song("a", added = NOW - 3 * DAY)
        val b = song("b", added = NOW - DAY)
        val c = song("c", added = NOW - 2 * DAY)
        song("d", added = NOW - 3 * DAY)
        val heard = mapOf(a.path to Heard(2, NOW - 5 * DAY), b.path to Heard(2, NOW - DAY), c.path to Heard(1, NOW - 9 * DAY))
        val all = listOf(genre(Comparison.NoneOf, "x"))
        fun by(order: SmartOrder, limit: Int = 0) = titles(all, order, limit, heard)

        assertEquals(listOf("a", "b", "c", "d"), by(SmartOrder.Name))
        assertEquals(listOf("b", "c", "a", "d"), by(SmartOrder.Added))
        assertEquals(listOf("b", "a", "c", "d"), by(SmartOrder.Most))
        assertEquals(listOf("d", "c", "a", "b"), by(SmartOrder.Unheard))
        assertEquals(listOf("b", "a"), by(SmartOrder.Most, 2))
        assertEquals(listOf("d"), by(SmartOrder.Unheard, 1))
    }

    // Spec 019, REQ-6
    @Test
    fun `orders songs added together by the date their file had first, newest first`() {
        song("a", firstModified = 1)
        song("b", firstModified = 2)

        assertEquals(listOf("b", "a"), titles(listOf(genre(Comparison.NoneOf, "x")), SmartOrder.Added))
    }

    // Spec 042, AC-10
    @Test
    fun `keeps a random order for one opening, and no other song moves when one leaves`() {
        val songs = (1..40).map { song("s$it") }
        val all = listOf(genre(Comparison.NoneOf, "x"))
        val first = titles(all, SmartOrder.Random, seed = 7)

        assertEquals(first, titles(all, SmartOrder.Random, seed = 7))
        assertNotEquals(first, titles(all, SmartOrder.Random, seed = 8))
        assertEquals(songs.size, first.toSet().size)
        albums.removeAt(3)
        assertEquals(first - "s4", titles(all, SmartOrder.Random, seed = 7))
        assertEquals((first - "s4").take(25), titles(all, SmartOrder.Random, 25, seed = 7))
    }

    // Spec 042, AC-13
    @Test
    fun `asks in each example what the spec says`() {
        val old = SmartRule(SmartThing.Heard, Comparison.NotInLast, 90)

        assertEquals(SmartSpec(listOf(old), SmartOrder.Unheard), SmartExample.Unheard.spec)
        assertEquals(
            SmartSpec(listOf(SmartRule(SmartThing.Added, Comparison.InLast, 30)), SmartOrder.Added),
            SmartExample.Added.spec,
        )
        assertEquals(
            SmartSpec(listOf(SmartRule(SmartThing.Times, Comparison.MoreThan, 0)), SmartOrder.Most, 50),
            SmartExample.Most.spec,
        )
        assertEquals(SmartSpec(listOf(SmartRule(SmartThing.Favorite, Comparison.Yes), old)), SmartExample.Favorites.spec)
    }

    // Spec 042, REQ-16
    @Test
    fun `takes the same rules in another order as the same`() {
        val year = SmartRule(SmartThing.Year, Comparison.Is, 2000)
        val spec = SmartSpec(listOf(genre(Comparison.AnyOf, "a", "b"), year))

        assertTrue(spec.sameAs(SmartSpec(listOf(year, genre(Comparison.AnyOf, "b", "a")))))
        assertFalse(spec.sameAs(spec.copy(limit = 25)))
        assertFalse(spec.sameAs(spec.copy(order = SmartOrder.Added)))
        assertFalse(spec.sameAs(spec.copy(rules = listOf(year))))
    }
}
