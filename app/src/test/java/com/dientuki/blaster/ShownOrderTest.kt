// Defends against a choice that is read back as another, so that a section of Home or a tab of Library disappears with no error.
package com.dientuki.blaster

import com.dientuki.blaster.HomeSection.ForYou
import com.dientuki.blaster.HomeSection.Playlists
import com.dientuki.blaster.HomeSection.Random
import com.dientuki.blaster.HomeSection.RecentlyAdded
import com.dientuki.blaster.HomeSection.RecentlyPlayed
import com.dientuki.blaster.Tab.Albums
import com.dientuki.blaster.Tab.Artists
import com.dientuki.blaster.Tab.Decades
import com.dientuki.blaster.Tab.Genres
import com.dientuki.blaster.Tab.Tracks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ShownOrderTest {
    private val atFirst = home(listOf(RecentlyPlayed, ForYou, RecentlyAdded, Random, Playlists))
    private val library = ShownOrder(Tab.entries, least = 1)

    // Spec 023, AC-8
    @Test
    fun `reads back what it saves after moving and turning off`() {
        val changed = atFirst
            .ordered(listOf("ForYou", "Random", "RecentlyPlayed", "RecentlyAdded", "Playlists"))
            .turned(Random, on = false)

        assertEquals("ForYou,-Random,RecentlyPlayed,RecentlyAdded,Playlists", changed.saved())
        assertEquals(changed, atFirst.read(changed.saved()))
    }

    // Spec 023, AC-8
    @Test
    fun `keeps the place of a section turned off and shows it there again`() {
        val off = atFirst.turned(ForYou, on = false)

        assertEquals(listOf(RecentlyPlayed, RecentlyAdded, Random, Playlists), off.shown)
        assertEquals(atFirst.shown, atFirst.read(off.saved()).turned(ForYou, on = true).shown)
    }

    // Spec 023, AC-8
    @Test
    fun `shows nothing with all off`() {
        val off = HomeSection.entries.fold(atFirst) { sections, section -> sections.turned(section, on = false) }

        assertEquals(emptyList<HomeSection>(), atFirst.read(off.saved()).shown)
    }

    // Spec 023, AC-8
    @Test
    fun `ignores an unknown section`() {
        val read = atFirst.read("Random,-Lyrics,RecentlyAdded,ForYou,RecentlyPlayed")

        assertEquals(home(listOf(Random, RecentlyAdded, ForYou, RecentlyPlayed, Playlists), emptySet()), read)
    }

    // Spec 023, AC-8
    @Test
    fun `puts a missing section after the rest and on`() {
        val read = atFirst.read("Random,-ForYou")

        assertEquals(home(listOf(Random, ForYou, RecentlyPlayed, RecentlyAdded, Playlists), setOf(ForYou)), read)
    }

    // Spec 023, AC-8
    @Test
    fun `counts a repeated section once, the first time`() {
        val read = atFirst.read("-Random,ForYou,Random,-ForYou")

        assertEquals(home(listOf(Random, ForYou, RecentlyPlayed, RecentlyAdded, Playlists), setOf(Random)), read)
    }

    // Spec 023, AC-8
    @Test
    fun `reads nothing, an empty text and nonsense as the choice at first`() {
        listOf(null, "", ",,,", "nonsense", "-,--Random", "random;foryou").forEach {
            assertEquals(it, atFirst, atFirst.read(it))
        }
    }

    // Spec 042, AC-22
    @Test
    fun `adds Playlists on and last to a choice saved before it`() {
        val read = atFirst.read("Random,-ForYou,RecentlyPlayed,RecentlyAdded")

        assertEquals(listOf(Random, RecentlyPlayed, RecentlyAdded, Playlists), read.shown)
        assertEquals(Playlists, read.order.last())
    }

    private fun home(order: List<HomeSection>, off: Set<HomeSection> = emptySet()) =
        ShownOrder(HomeSection.entries, order, off)

    // Spec 049, AC-9
    @Test
    fun `reads back the tabs after moving and turning off`() {
        val changed = library
            .ordered(listOf("Albums", "Artists", "Genres", "Decades", "Tracks"))
            .turned(Genres, on = false)

        assertEquals("Albums,Artists,-Genres,Decades,Tracks", changed.saved())
        assertEquals(changed, library.read(changed.saved()))
        assertEquals(listOf(Albums, Artists, Decades, Tracks), changed.shown)
    }

    // Spec 049, AC-9
    @Test
    fun `reads an unknown, a missing and a repeated tab`() {
        assertEquals(listOf(Albums, Artists, Genres, Decades, Tracks), library.read("Albums,-Videos,Artists").shown)
        assertEquals(listOf(Tracks, Artists, Albums, Genres, Decades), library.read("Tracks").shown)
        assertEquals(listOf(Albums, Genres, Decades, Tracks), library.read("Albums,-Artists,Albums,Artists").shown)
    }

    // Spec 049, AC-9
    @Test
    fun `reads nothing, an empty text, nonsense and all the tabs off as the choice at first`() {
        listOf(null, "", ",,,", "nonsense", "-Artists,-Albums,-Genres,-Decades,-Tracks").forEach {
            assertEquals(it, library, library.read(it))
        }
    }

    // Spec 049, AC-9
    @Test
    fun `keeps the last tab on, lets it move and frees it once another is on`() {
        val one = listOf(Artists, Genres, Decades, Tracks).fold(library) { tabs, tab -> tabs.turned(tab, on = false) }

        assertFalse(one.canTurnOff(Albums))
        assertEquals(listOf(Albums), one.turned(Albums, on = false).shown)
        assertEquals(Albums, one.ordered(listOf("Albums", "Artists", "Genres", "Decades", "Tracks")).order.first())
        assertEquals(listOf(Artists), one.turned(Artists, on = true).turned(Albums, on = false).shown)
    }
}
