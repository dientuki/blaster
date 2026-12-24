package com.dientuki.blaster

import android.content.res.Resources

// Spec 002, NFR-1
fun mockPlaylists(resources: Resources): List<Playlist> {
    fun text(id: Int) = resources.getString(id)

    return listOf(
        Playlist(text(R.string.mock_playlist_recently_added), 40),
        Playlist(text(R.string.mock_playlist_rock_in_spanish), 126),
        Playlist(text(R.string.mock_playlist_road_trip), 58),
        Playlist(text(R.string.mock_playlist_chill), 33),
        Playlist(text(R.string.mock_playlist_similar), 22, madeHere = true),
    )
}
