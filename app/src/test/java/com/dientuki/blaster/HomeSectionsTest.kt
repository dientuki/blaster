// Defends against a choice that is read back as another, so that a section disappears from Home with no error.
package com.dientuki.blaster

import com.dientuki.blaster.HomeSection.ForYou
import com.dientuki.blaster.HomeSection.Playlists
import com.dientuki.blaster.HomeSection.Random
import com.dientuki.blaster.HomeSection.RecentlyAdded
import com.dientuki.blaster.HomeSection.RecentlyPlayed
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeSectionsTest {
    private val atFirst = HomeSections(listOf(RecentlyPlayed, ForYou, RecentlyAdded, Random, Playlists), emptySet())

    // Spec 023, AC-8
    @Test
    fun `reads back what it saves after moving and turning off`() {
        val changed = atFirst
            .ordered(listOf("ForYou", "Random", "RecentlyPlayed", "RecentlyAdded", "Playlists"))
            .turned(Random, on = false)

        assertEquals("ForYou,-Random,RecentlyPlayed,RecentlyAdded,Playlists", changed.saved())
        assertEquals(changed, HomeSections.from(changed.saved()))
    }

    // Spec 023, AC-8
    @Test
    fun `keeps the place of a section turned off and shows it there again`() {
        val off = atFirst.turned(ForYou, on = false)

        assertEquals(listOf(RecentlyPlayed, RecentlyAdded, Random, Playlists), off.shown)
        assertEquals(atFirst.shown, HomeSections.from(off.saved()).turned(ForYou, on = true).shown)
    }

    // Spec 023, AC-8
    @Test
    fun `shows nothing with all off`() {
        val off = HomeSection.entries.fold(atFirst) { sections, section -> sections.turned(section, on = false) }

        assertEquals(emptyList<HomeSection>(), HomeSections.from(off.saved()).shown)
    }

    // Spec 023, AC-8
    @Test
    fun `ignores an unknown section`() {
        val read = HomeSections.from("Random,-Lyrics,RecentlyAdded,ForYou,RecentlyPlayed")

        assertEquals(HomeSections(listOf(Random, RecentlyAdded, ForYou, RecentlyPlayed, Playlists), emptySet()), read)
    }

    // Spec 023, AC-8
    @Test
    fun `puts a missing section after the rest and on`() {
        val read = HomeSections.from("Random,-ForYou")

        assertEquals(HomeSections(listOf(Random, ForYou, RecentlyPlayed, RecentlyAdded, Playlists), setOf(ForYou)), read)
    }

    // Spec 023, AC-8
    @Test
    fun `counts a repeated section once, the first time`() {
        val read = HomeSections.from("-Random,ForYou,Random,-ForYou")

        assertEquals(HomeSections(listOf(Random, ForYou, RecentlyPlayed, RecentlyAdded, Playlists), setOf(Random)), read)
    }

    // Spec 023, AC-8
    @Test
    fun `reads nothing, an empty text and nonsense as the choice at first`() {
        listOf(null, "", ",,,", "nonsense", "-,--Random", "random;foryou").forEach {
            assertEquals(it, atFirst, HomeSections.from(it))
        }
    }

    // Spec 042, AC-22
    @Test
    fun `adds Playlists on and last to a choice saved before it`() {
        val read = HomeSections.from("Random,-ForYou,RecentlyPlayed,RecentlyAdded")

        assertEquals(listOf(Random, RecentlyPlayed, RecentlyAdded, Playlists), read.shown)
        assertEquals(Playlists, read.order.last())
    }
}
