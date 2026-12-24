package com.dientuki.blaster

import android.content.res.Resources

// Spec 002, NFR-1
fun mockLibrary(resources: Resources): Library {
    fun text(id: Int) = resources.getString(id)
    fun raw(id: Int) = "android.resource://${resources.getResourcePackageName(id)}/$id"
    var songNumber = 0

    // Spec 010, REQ-7
    val clip = raw(R.raw.test_clip)
    val notAudio = raw(R.raw.not_audio)
    val missingFile = "file:///missing.opus"

    fun song(
        title: Int,
        minutes: Int,
        seconds: Int,
        vararg artists: Int,
        disc: Int = 1,
        source: String = clip,
        gain: Double? = null,
    ) = Song((songNumber++).toString(), text(title), artists.map(::text), minutes * 60 + seconds, source, disc, gain)

    fun album(title: Int, artist: Int, year: Int, cover: Int, genres: List<Int>, songs: List<Song>) =
        Album(text(title), text(artist), year, genres.map(::text), cover, songs)

    val mareaBaja = R.string.mock_artist_marea_baja
    val luFerreyra = R.string.mock_artist_lu_ferreyra
    val nina = R.string.mock_artist_nina_saldivar

    val albums = listOf(
        album(
            R.string.mock_album_dark_lighthouse, mareaBaja, 2019, R.drawable.cover_sun_purple,
            listOf(R.string.mock_genre_indie, R.string.mock_genre_dream_pop),
            listOf(
                song(R.string.mock_song_dark_lighthouse, 4, 12, mareaBaja, luFerreyra),
                song(R.string.mock_song_pier_3, 3, 38, mareaBaja, gain = -10.5),
                song(R.string.mock_song_southeaster, 5, 1, mareaBaja, gain = 2.0),
                song(
                    R.string.mock_song_letters_to_the_port, 3, 54, mareaBaja, R.string.mock_artist_tomas_ibarra,
                    source = missingFile,
                ),
                song(R.string.mock_song_fog, 2, 47, mareaBaja, source = notAudio),
                song(R.string.mock_song_last_ferry, 6, 20, mareaBaja),
            ),
        ),
        album(
            R.string.mock_album_sea_salt, mareaBaja, 2016, R.drawable.cover_triangle_teal,
            listOf(R.string.mock_genre_indie),
            listOf(song(R.string.mock_song_sea_salt, 3, 33, mareaBaja)),
        ),
        album(
            R.string.mock_album_low_tide, mareaBaja, 2013, R.drawable.cover_bars_blue,
            listOf(R.string.mock_genre_emo),
            listOf(song(R.string.mock_song_low_tide, 4, 5, mareaBaja)),
        ),
        album(
            R.string.mock_album_summer_of_98, R.string.mock_artist_various, 2021, R.drawable.cover_sun_coral,
            listOf(R.string.mock_genre_funk, R.string.mock_genre_folk),
            listOf(
                song(R.string.mock_song_long_weekend, 3, 12, mareaBaja),
                song(R.string.mock_song_blue_bicycle, 2, 51, R.string.mock_artist_monte_claro),
                song(R.string.mock_song_last_bus, 3, 26, luFerreyra, source = missingFile),
            ),
        ),
        album(
            R.string.mock_album_night_shift, R.string.mock_artist_los_cuarzos, 2018, R.drawable.cover_triangle_teal,
            listOf(R.string.mock_genre_electronic),
            listOf(song(R.string.mock_song_night_shift, 4, 40, R.string.mock_artist_los_cuarzos)),
        ),
        album(
            R.string.mock_album_orbits, nina, 2020, R.drawable.cover_rings_red,
            listOf(R.string.mock_genre_electronic),
            listOf(
                song(R.string.mock_song_orbits, 2, 58, nina),
                song(R.string.mock_song_apogee, 3, 44, nina),
                song(R.string.mock_song_perigee, 4, 2, nina),
                song(R.string.mock_song_slow_spin, 5, 16, nina),
                song(R.string.mock_song_night_side, 3, 9, nina),
                song(R.string.mock_song_free_fall, 2, 37, nina),
                song(R.string.mock_song_tidal_lock, 4, 51, nina),
                song(R.string.mock_song_second_orbit, 3, 23, nina, disc = 2),
                song(R.string.mock_song_static, 2, 44, nina, disc = 2),
                song(R.string.mock_song_solar_wind, 4, 18, nina, disc = 2),
                song(R.string.mock_song_drift, 6, 3, nina, disc = 2),
                song(R.string.mock_song_eclipse, 3, 57, nina, disc = 2),
                song(R.string.mock_song_re_entry, 4, 29, nina, disc = 2),
                song(R.string.mock_song_splashdown, 5, 8, nina, disc = 2),
            ),
        ),
        album(
            R.string.mock_album_fourteen_floors, R.string.mock_artist_polo_norte_club, 2017, R.drawable.cover_bars_blue,
            listOf(R.string.mock_genre_funk),
            listOf(song(R.string.mock_song_fourteen_floors, 3, 21, R.string.mock_artist_polo_norte_club)),
        ),
        album(
            R.string.mock_album_into_the_hills, R.string.mock_artist_rio_quieto, 2015, R.drawable.cover_triangle_olive,
            listOf(R.string.mock_genre_folk),
            listOf(song(R.string.mock_song_into_the_hills, 3, 47, R.string.mock_artist_rio_quieto)),
        ),
    )

    val played = listOf(9, 14, 2, 11, 6, 0).map { index -> albums.flatMap { it.songs }[index] }

    return Library(
        source = albums,
        playlists = listOf(
            Playlist(text(R.string.mock_playlist_recently_added), 40),
            Playlist(text(R.string.mock_playlist_rock_in_spanish), 126),
            Playlist(text(R.string.mock_playlist_road_trip), 58),
            Playlist(text(R.string.mock_playlist_chill), 33),
            Playlist(text(R.string.mock_playlist_similar), 22, madeHere = true),
        ),
        pastSongs = played,
    )
}
