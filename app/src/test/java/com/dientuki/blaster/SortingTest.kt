// Defends against a list in the wrong order, which looks like any other list.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SortingTest {
    private val byName = Library(
        listOf(
            album("Delta", year = 1999, added = 3),
            album("Alpha", year = null, added = 1),
            album("Echo", year = 2020, added = 2, firstModified = 1),
            album("Bravo", year = 1999, added = 2, firstModified = 2),
            album("Charlie", year = null, added = 4),
        ),
    ).albums

    private fun titles(order: Order) = byName.albumsIn(order).map { it.title }

    // Spec 021, AC-7
    @Test
    fun `orders albums by name in both directions`() {
        assertEquals(listOf("Alpha", "Bravo", "Charlie", "Delta", "Echo"), titles(Order(SortBy.Name)))
        assertEquals(listOf("Echo", "Delta", "Charlie", "Bravo", "Alpha"), titles(Order(SortBy.Name, true)))
    }

    // Spec 021, AC-7
    @Test
    fun `orders albums by year, ties by title and those with no year last in both directions`() {
        assertEquals(listOf("Echo", "Bravo", "Delta", "Alpha", "Charlie"), titles(Order(SortBy.Year)))
        assertEquals(listOf("Bravo", "Delta", "Echo", "Alpha", "Charlie"), titles(Order(SortBy.Year, true)))
    }

    // Spec 021, AC-7
    @Test
    fun `orders albums by date added, the date of the file settling a tie`() {
        assertEquals(listOf("Charlie", "Delta", "Bravo", "Echo", "Alpha"), titles(Order(SortBy.Added)))
        assertEquals(listOf("Alpha", "Echo", "Bravo", "Delta", "Charlie"), titles(Order(SortBy.Added, true)))
    }

    // Spec 021, AC-7
    @Test
    fun `orders songs by name and by date added, ties by name in both directions`() {
        val songs = listOf(
            song("Alpha", added = 1),
            song("Bravo", added = 2, firstModified = 5),
            song("Charlie", added = 2, firstModified = 9),
            song("Delta", added = 2, firstModified = 5),
        )
        fun titles(order: Order) = songs.songsIn(order).map { it.title }

        assertEquals(listOf("Delta", "Charlie", "Bravo", "Alpha"), titles(Order(SortBy.Name, true)))
        assertEquals(listOf("Charlie", "Bravo", "Delta", "Alpha"), titles(Order(SortBy.Added)))
        assertEquals(listOf("Alpha", "Bravo", "Delta", "Charlie"), titles(Order(SortBy.Added, true)))
    }

    // Spec 021, AC-7
    @Test
    fun `heads a list by name with its initials, the whole of it reversed from Z to A`() {
        val names = listOf("2 Times", "Abba", "Air", "Beck")

        assertEquals(
            listOf("#" to listOf("2 Times"), "A" to listOf("Abba", "Air"), "B" to listOf("Beck")),
            names.nameSections(Order(SortBy.Name)) { it }.toList(),
        )
        assertEquals(
            listOf("B" to listOf("Beck"), "A" to listOf("Air", "Abba"), "#" to listOf("2 Times")),
            names.nameSections(Order(SortBy.Name, true)) { it }.toList(),
        )
    }

    // Spec 021, AC-7
    @Test
    fun `heads albums with their year, those with none last`() {
        fun headings(order: Order) =
            byName.albumSections(order, "No year").map { (heading, albums) -> heading to albums.map { it.title } }

        assertEquals(
            listOf("2020" to listOf("Echo"), "1999" to listOf("Bravo", "Delta"), "No year" to listOf("Alpha", "Charlie")),
            headings(Order(SortBy.Year)),
        )
        assertEquals(
            listOf("1999" to listOf("Bravo", "Delta"), "2020" to listOf("Echo"), "No year" to listOf("Alpha", "Charlie")),
            headings(Order(SortBy.Year, true)),
        )
    }

    // Spec 021, AC-1
    @Test
    fun `tells apart the years in one direction from the years in the other`() {
        assertNotEquals(
            byName.albumSections(Order(SortBy.Year), "No year"),
            byName.albumSections(Order(SortBy.Year, true), "No year"),
        )
    }

    // Spec 021, AC-7
    @Test
    fun `puts no heading on albums by date added`() {
        assertEquals(listOf(null), byName.albumSections(Order(SortBy.Added), "No year").map { it.first })
    }

    // Spec 047, REQ-7 REQ-9
    @Test
    fun `offers in a decade what Library does, with its albums by year`() {
        assertEquals(listOf(SortBy.Year), SortPlace.Decades.offers)
        assertEquals(SortPlace.Artists.offers, SortPlace.DecadeArtists.offers)
        assertEquals(SortPlace.Albums.offers, SortPlace.DecadeAlbums.offers)
        assertEquals(SortPlace.Tracks.offers, SortPlace.DecadeTracks.offers)
    }

    // Spec 021, REQ-4 REQ-6
    @Test
    fun `starts each place by name, and the albums of an artist by year, newest first`() {
        SortPlace.entries.forEach { place ->
            val byYear = place in listOf(SortPlace.ArtistAlbums, SortPlace.Decades, SortPlace.DecadeAlbums)
            val expected = if (byYear) Order(SortBy.Year) else Order(SortBy.Name)

            assertEquals(expected, place.first)
        }
    }

    @Test
    fun `reverses the criterion chosen again and starts another one not reversed`() {
        val reversed = Order(SortBy.Name).choose(SortBy.Name)

        assertEquals(Order(SortBy.Name, true), reversed)
        assertEquals(Order(SortBy.Name), reversed.choose(SortBy.Name))
        assertEquals(Order(SortBy.Year), reversed.choose(SortBy.Year))
    }

    // Spec 021, REQ-12
    @Test
    fun `reads an order as it was saved`() {
        SortPlace.entries.forEach { place ->
            place.offers.flatMap { listOf(Order(it), Order(it, true)) }.forEach { order ->
                assertEquals(order, place.orderFrom(order.saved()))
            }
        }
    }

    @Test
    fun `gives the first order for a text it does not know`() {
        assertEquals(Order(SortBy.Name), SortPlace.Albums.orderFrom(null))
        assertEquals(Order(SortBy.Name), SortPlace.Albums.orderFrom("Duration:true"))
        assertEquals(Order(SortBy.Name), SortPlace.Tracks.orderFrom(Order(SortBy.Year).saved()))
        assertEquals(Order(SortBy.Year), SortPlace.ArtistAlbums.orderFrom(Order(SortBy.Name, true).saved()))
    }

    private fun song(title: String, added: Long = 0, firstModified: Long = 0) =
        Song(id = title, title = title, artists = listOf("Nina"), added = added, firstModified = firstModified)

    private fun album(title: String, year: Int?, added: Long, firstModified: Long = 0) =
        Album(title, title, listOf("Nina"), year, emptyList(), null, listOf(song(title)), added, firstModified)
}
