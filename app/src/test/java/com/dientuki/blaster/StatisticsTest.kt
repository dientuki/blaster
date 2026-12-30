// Defends against times counted in the wrong period, twice or for nobody, none of which says anything.
package com.dientuki.blaster

import com.dientuki.blaster.tags.readOpusDurationMs
import com.dientuki.blaster.tags.readOpusTags
import java.io.File
import java.io.RandomAccessFile
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val ZONES = listOf("America/Argentina/Buenos_Aires", "Europe/Madrid", "Asia/Tokyo").map(ZoneId::of)

class StatisticsTest {
    private var nextId = 0L

    private fun at(zone: ZoneId, text: String) = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()

    private fun month(text: String) = Period(Span.Month, YearMonth.parse(text))

    // Spec 043, AC-10
    @Test
    fun `holds the first and last moment of a month and a year in each zone`() {
        for (zone in ZONES) {
            for ((period, first, end) in listOf(
                Triple(month("2026-03"), "2026-03-01T00:00:00", "2026-04-01T00:00:00"),
                Triple(month("2026-10"), "2026-10-01T00:00:00", "2026-11-01T00:00:00"),
                Triple(Period(Span.Year, YearMonth.parse("2026-05")), "2026-01-01T00:00:00", "2027-01-01T00:00:00"),
            )) {
                val range = period.from(zone) until period.until(zone)

                assertEquals(true, at(zone, first) in range)
                assertEquals(true, at(zone, end) - 1 in range)
                assertEquals(false, at(zone, first) - 1 in range)
                assertEquals(false, at(zone, end) in range)
            }
        }
    }

    // Spec 043, AC-10
    @Test
    fun `gives a month with a change of hour an hour less`() {
        val madrid = ZoneId.of("Europe/Madrid")
        val march = month("2026-03")

        assertEquals((31 * 24 - 1) * 3_600_000L, march.until(madrid) - march.from(madrid))
    }

    // Spec 043, REQ-1
    @Test
    fun `steps between the first month heard and the current one, or a later one heard`() {
        val zone = ZONES.first()
        val now = at(zone, "2026-12-30T12:00:00")

        assertEquals(
            Limits(YearMonth.parse("2026-12"), YearMonth.parse("2026-12")),
            limitsOf(LongArray(0), now, zone),
        )
        val limits = limitsOf(longArrayOf(at(zone, "2027-02-01T00:00:00"), at(zone, "2025-09-10T00:00:00")), now, zone)
        assertEquals(Limits(YearMonth.parse("2025-09"), YearMonth.parse("2027-02")), limits)

        assertNull(month("2025-09").stepped(-1, limits))
        assertEquals(month("2025-10"), month("2025-09").stepped(1, limits))
        assertNull(month("2027-02").stepped(1, limits))
        val year = Period(Span.Year, YearMonth.parse("2026-03"))
        assertEquals(YearMonth.parse("2025-09"), year.stepped(-1, limits)!!.month)
        assertEquals(YearMonth.parse("2027-02"), year.stepped(1, limits)!!.month)
        assertNull(Period(Span.All, YearMonth.parse("2026-03")).stepped(1, limits))
    }

    // Spec 043, REQ-1
    @Test
    fun `goes from a year to its last month inside the limits`() {
        val limits = Limits(YearMonth.parse("2025-09"), YearMonth.parse("2026-11"))

        assertEquals(month("2025-12"), Period(Span.Year, YearMonth.parse("2025-10")).spanned(Span.Month, limits))
        assertEquals(month("2026-11"), Period(Span.Year, YearMonth.parse("2026-02")).spanned(Span.Month, limits))
        assertEquals(month("2026-02"), Period(Span.All, YearMonth.parse("2026-02")).spanned(Span.Month, limits))
    }

    // Spec 043, AC-8
    @Test
    fun `chooses the month tapped, then its year, and the year tapped in all time`() {
        val limits = Limits(YearMonth.parse("2025-09"), YearMonth.parse("2026-11"))
        val march = YearMonth.parse("2026-03")

        val chosen = month("2026-05").tapped(march, limits)
        assertEquals(month("2026-03"), chosen)
        assertEquals(Period(Span.Year, march), chosen.tapped(march, limits))
        assertEquals(
            Period(Span.Year, YearMonth.parse("2026-11")),
            Period(Span.All, march).tapped(YearMonth.parse("2026-12"), limits),
        )
    }

    // Spec 043, AC-10
    @Test
    fun `makes columns that add up to the total of the period`() {
        val zone = ZoneId.of("Europe/Madrid")
        val moments = longArrayOf(
            at(zone, "2025-12-31T23:59:59"),
            at(zone, "2026-01-01T00:00:00"),
            at(zone, "2026-03-31T23:59:59"),
            at(zone, "2026-04-01T00:00:00"),
            at(zone, "2026-12-31T23:59:59"),
            at(zone, "2027-01-01T00:00:00"),
        )
        val limits = limitsOf(moments, at(zone, "2027-01-02T00:00:00"), zone)

        val year = columnsOf(moments, Period(Span.Year, YearMonth.parse("2026-01")), limits, zone)
        assertEquals(listOf(1, 0, 1, 1, 0, 0, 0, 0, 0, 0, 0, 1), year.map { it.times })
        assertEquals(12, year.count { it.chosen })

        val march = columnsOf(moments, month("2026-03"), limits, zone)
        assertEquals(listOf(YearMonth.parse("2026-03")), march.filter { it.chosen }.map { it.month })

        val all = columnsOf(moments, Period(Span.All, YearMonth.parse("2026-01")), limits, zone)
        assertEquals(listOf(2025 to 1, 2026 to 4, 2027 to 1), all.map { it.month.year to it.times })
        assertEquals(moments.size, all.sumOf { it.times })
    }

    // Spec 043, AC-2, AC-10
    @Test
    fun `counts a song once for each artist and genre it has`() {
        val library = buildLibrary(
            listOf(fixture("compilation.opus", 1), fixture("second_disc.opus", 2)),
            mapOf("internal" to true),
            UnknownNames("Unknown artist", "Unknown album", "Various artists"),
            ::File,
        )
        val heard = library.tracks.map { SongListens(it.path, 1, 0) }

        val statistics = statisticsOf(heard, library, "Unknown artist")

        assertEquals(2, statistics.total)
        val genres = statistics.genres.associate { it.item.name to it.times }
        assertEquals(1, genres.getValue("Progressive metal"))
        assertEquals(1, genres.getValue("Rock opera"))
        val artists = statistics.artists.associate { it.item.name to it.times }
        assertEquals(1, artists.getValue("Hagi"))
        assertEquals(1, artists.getValue("Furukawa Nobuo"))
    }

    // Spec 043, REQ-4
    @Test
    fun `counts an artist repeated in the tags once`() {
        val library = library(song("a", artists = listOf("Nina", "Nina"), genres = listOf("Rock", "Rock")))

        val statistics = statisticsOf(listOf(SongListens("a", 3, 1)), library, "Unknown artist")

        assertEquals(listOf(3), statistics.artists.map { it.times })
        assertEquals(listOf(3), statistics.genres.map { it.times })
    }

    // Spec 043, AC-10
    @Test
    fun `puts the one heard last first between two heard as often, and takes 50 after ordering`() {
        val library = library(*(1..60).map { song("%02d".format(it), artists = listOf("Artist %02d".format(it))) }.toTypedArray())
        val heard = (1..60).map { SongListens("%02d".format(it), 1, it.toLong()) } + SongListens("z", 1, 0)

        val statistics = statisticsOf(heard, library, "Unknown artist")

        assertEquals(50, statistics.songs.size)
        assertEquals("60", statistics.songs.first().item.path)
        assertEquals("Artist 60", statistics.artists.first().item.name)
        assertEquals("Artist 11", statistics.artists.last().item.name)
        assertEquals(61, statistics.total)
    }

    // Spec 043, REQ-13, AC-10
    @Test
    fun `counts a greyed song of Library, but a removed or unknown one only as a song`() {
        val gone = song("gone", artists = listOf("Gone"), available = false)
        val removed = song("removed", artists = listOf("Removed"), available = false)
        val library = Library(listOf(album(gone)), removed = listOf(removed))
        val heard = listOf(
            SongListens("gone", 3, 0),
            SongListens("removed", 2, 0),
            SongListens("primary:Music/lost.opus", 1, 0),
        )

        val statistics = statisticsOf(heard, library, "Unknown artist")

        assertEquals(6, statistics.total)
        assertEquals(listOf("Gone"), statistics.artists.map { it.item.name })
        assertEquals(listOf(3), statistics.albums.map { it.times })
        assertEquals(listOf("gone", "removed", "lost"), statistics.songs.map { it.item.title })
        assertEquals(listOf(false, false, false), statistics.songs.map { it.item.available })
    }

    private fun song(
        path: String,
        artists: List<String> = listOf("Nina"),
        genres: List<String> = emptyList(),
        available: Boolean = true,
    ) = Song(
        id = "id-$path",
        title = path,
        artists = artists,
        albumId = "1",
        genres = genres,
        path = path,
        available = available,
    )

    private fun album(vararg songs: Song) = Album("1", "Dusk", listOf("Nina"), null, emptyList(), null, songs.toList())

    private fun library(vararg songs: Song) = Library(listOf(album(*songs)))

    private fun fixture(name: String, albumId: Long): ScannedSong {
        val file = File(javaClass.getResource("/$name")!!.toURI())
        val tags = file.inputStream().use { readOpusTags(it)!! }
        val row = songRow(tags, RandomAccessFile(file, "r").use { readOpusDurationMs(it.channel) })
        return ScannedSong(++nextId, row, ScanFile("internal", "primary:Music/$name", 0, 0), albumId, true)
    }
}
