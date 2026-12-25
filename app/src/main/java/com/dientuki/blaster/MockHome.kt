package com.dientuki.blaster

import android.content.res.Resources
import androidx.compose.ui.graphics.Color

data class MockEntry(val title: String, val color: Color)

private val colors = listOf(
    Color(0xFF8C3B2E),
    Color(0xFF5A2E3D),
    Color(0xFF7A3B69),
    Color(0xFF343C7A),
    Color(0xFF50602A),
    Color(0xFF215F68),
)

// Spec 002, REQ-58
fun mockMixes(resources: Resources): List<MockEntry> = listOf(
    resources.getString(R.string.mix_because_you_played, resources.getString(R.string.mock_album_dark_lighthouse)),
    resources.getString(R.string.mix_never_played),
    resources.getString(R.string.mix_genre, resources.getString(R.string.mock_genre_indie)),
    resources.getString(R.string.mix_decade, resources.getString(R.string.mock_decade_nineties)),
    resources.getString(R.string.mix_artist_of_the_day),
    resources.getString(R.string.mix_together),
    resources.getString(R.string.mix_not_heard),
    resources.getString(R.string.mix_on_repeat),
).mapIndexed { index, name -> MockEntry(name, colors[(index + 3) % colors.size]) }
