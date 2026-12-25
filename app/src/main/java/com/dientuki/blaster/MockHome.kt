package com.dientuki.blaster

import android.content.res.Resources
import androidx.compose.ui.graphics.Color

data class MockEntry(val title: String, val subtitle: String, val color: Color)

private val colors = listOf(
    Color(0xFF8C3B2E),
    Color(0xFF5A2E3D),
    Color(0xFF7A3B69),
    Color(0xFF343C7A),
    Color(0xFF50602A),
    Color(0xFF215F68),
)

private fun entries(resources: Resources, names: List<Pair<Int, Int?>>): List<MockEntry> =
    names.mapIndexed { index, (title, subtitle) ->
        MockEntry(resources.getString(title), subtitle?.let(resources::getString).orEmpty(), colors[index % colors.size])
    }

// Spec 002, REQ-58
fun mockRecentlyPlayed(resources: Resources): List<MockEntry> = entries(
    resources,
    listOf(
        R.string.mock_song_apogee to R.string.mock_artist_nina,
        R.string.mock_song_blue_bicycle to R.string.mock_artist_monte,
        R.string.mock_album_dark_lighthouse to R.string.mock_artist_marea,
        R.string.mock_song_drift to R.string.mock_artist_nina,
        R.string.mock_album_low_tide to R.string.mock_artist_marea,
        R.string.mock_album_into_the_hills to R.string.mock_artist_rio,
        R.string.mock_album_fourteen_floors to R.string.mock_artist_polo,
        R.string.mock_song_night_train to R.string.mock_artist_polo,
    ),
)

fun mockRecentlyAdded(resources: Resources): List<MockEntry> = entries(
    resources,
    listOf(
        R.string.mock_album_low_tide to R.string.mock_artist_marea,
        R.string.mock_album_into_the_hills to R.string.mock_artist_rio,
        R.string.mock_album_fourteen_floors to R.string.mock_artist_polo,
        R.string.mock_album_dark_lighthouse to R.string.mock_artist_marea,
        R.string.mock_song_apogee to R.string.mock_artist_nina,
        R.string.mock_song_blue_bicycle to R.string.mock_artist_monte,
        R.string.mock_song_night_train to R.string.mock_artist_polo,
    ),
)

fun mockRandom(resources: Resources): List<MockEntry> =
    mockRecentlyAdded(resources).let { listOf(it[1], it[3], it[2], it[4], it[0]) }

fun mockMixes(resources: Resources): List<MockEntry> = listOf(
    resources.getString(R.string.mix_because_you_played, resources.getString(R.string.mock_album_dark_lighthouse)),
    resources.getString(R.string.mix_never_played),
    resources.getString(R.string.mix_genre, resources.getString(R.string.mock_genre_indie)),
    resources.getString(R.string.mix_decade, resources.getString(R.string.mock_decade_nineties)),
    resources.getString(R.string.mix_artist_of_the_day),
    resources.getString(R.string.mix_together),
    resources.getString(R.string.mix_not_heard),
    resources.getString(R.string.mix_on_repeat),
).mapIndexed { index, name -> MockEntry(name, "", colors[(index + 3) % colors.size]) }
