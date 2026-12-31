// Defends against songs that vanish, never come back or are never read again, with no error
// anywhere.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Test

private const val ROOT = "content://tree/card"

class ScanPlanTest {
    private val song = ScanFile(ROOT, "card:Music/A/one.opus", 100, 1000)
    private val track = KnownTrack(7, ROOT, song.path, 100, 1000, found = true)

    @Test
    fun `reads a new file`() {
        assertEquals(ScanPlan(listOf(song), emptyList(), emptyList(), emptyList()), plan(listOf(song)))
    }

    @Test
    fun `reads a file whose size or date changed`() {
        val bigger = song.copy(size = 101)
        val newer = song.copy(modified = 1001)

        assertEquals(listOf(bigger), plan(listOf(bigger), listOf(track)).read)
        assertEquals(listOf(newer), plan(listOf(newer), listOf(track)).read)
    }

    @Test
    fun `leaves an unchanged file alone`() {
        assertEquals(nothing(), plan(listOf(song), listOf(track)))
    }

    @Test
    fun `marks a file that is not there as gone, once`() {
        assertEquals(listOf(7L), plan(emptyList(), listOf(track)).gone)
        assertEquals(nothing(), plan(emptyList(), listOf(track.copy(found = false))))
    }

    @Test
    fun `restores a file that came back unchanged without reading it`() {
        val result = plan(listOf(song), listOf(track.copy(found = false)))

        assertEquals(ScanPlan(emptyList(), listOf(7), emptyList(), emptyList()), result)
    }

    @Test
    fun `does not open an unreadable file that did not change`() {
        assertEquals(nothing(), plan(listOf(song), unreadable = listOf(song)))
        assertEquals(nothing(), plan(listOf(song), listOf(track.copy(found = false, size = 1)), listOf(song)))
    }

    @Test
    fun `reads an unreadable file again once it changes`() {
        val changed = song.copy(size = 101)

        val result = plan(listOf(changed), unreadable = listOf(song))

        assertEquals(listOf(changed), result.read)
        assertEquals(listOf(song), result.forget)
    }

    @Test
    fun `forgets an unreadable file that is not there`() {
        assertEquals(listOf(song), plan(emptyList(), unreadable = listOf(song)).forget)
    }

    @Test
    fun `judges nothing under a subfolder that failed to list`() {
        val failed = listOf(Subfolder(ROOT, "card:Music/A"))

        assertEquals(nothing(), plan(emptyList(), listOf(track), listOf(song.copy(path = "card:Music/A/x.opus")), failed))
    }

    @Test
    fun `does not take a folder for another whose name starts alike`() {
        val other = track.copy(id = 8, path = "card:Music/A 2/two.opus")

        val result = plan(emptyList(), listOf(track, other), failed = listOf(Subfolder(ROOT, "card:Music/A")))

        assertEquals(listOf(8L), result.gone)
    }

    @Test
    fun `judges nothing when a whole card failed to list`() {
        assertEquals(nothing(), plan(emptyList(), listOf(track), failed = listOf(Subfolder(ROOT, "card:"))))
    }

    @Test
    fun `judges nothing in a folder that was not listed`() {
        assertEquals(nothing(), planScan(emptyList(), listOf(track), listOf(song), emptySet(), emptyList()))
    }

    // Spec 019, AC-14
    @Test
    fun `dates a new song by its file in a first scan and by the scan later`() {
        assertEquals(1000, dateAdded(null, song, firstScan = true, scanTime = 5000))
        assertEquals(5000, dateAdded(null, song, firstScan = false, scanTime = 5000))
    }

    // Spec 019, AC-12 AC-14
    @Test
    fun `keeps the date of a known song in any scan`() {
        val tagged = song.copy(size = 101, modified = 9000)

        assertEquals(42, dateAdded(42, tagged, firstScan = true, scanTime = 5000))
        assertEquals(42, dateAdded(42, tagged, firstScan = false, scanTime = 5000))
    }

    // Spec 019, REQ-6
    @Test
    fun `takes a scan as the first only after a wipe or with none before`() {
        assertEquals(true, isFirstScan(null))
        assertEquals(true, isFirstScan(3))
        assertEquals(false, isFirstScan(4))
        assertEquals(false, isFirstScan(LIBRARY_VERSION))
    }

    private fun plan(
        listed: List<ScanFile>,
        tracks: List<KnownTrack> = emptyList(),
        unreadable: List<ScanFile> = emptyList(),
        failed: List<Subfolder> = emptyList(),
    ) = planScan(listed, tracks, unreadable, setOf(ROOT), failed)

    private fun nothing() = ScanPlan(emptyList(), emptyList(), emptyList(), emptyList())
}
