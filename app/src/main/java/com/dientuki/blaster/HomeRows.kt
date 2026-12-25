package com.dientuki.blaster

import kotlin.random.Random

private const val RECENTLY_PLAYED = 10
private const val RECENTLY_ADDED = 7
private const val RANDOM_ALBUMS = 5

// Spec 019, REQ-4 NFR-1
fun Library.heardSongs(paths: List<String>): List<Song> =
    paths.mapNotNull { path -> songAt(path)?.let { song(it.id) } }

// Spec 019, REQ-1 REQ-12
fun Library.recentlyPlayed(paths: List<String>): List<Song> = heardSongs(paths).take(RECENTLY_PLAYED)

// Spec 019, REQ-5 REQ-6 REQ-12
fun Library.recentlyAdded(): List<Album> =
    albums
        .sortedWith(compareByDescending<Album> { it.added }.thenByDescending { it.modified })
        .take(RECENTLY_ADDED)

// Spec 019, REQ-8 REQ-9 REQ-12
fun Library.randomAlbums(kept: List<String>, random: Random = Random): List<String> {
    val staying = kept.filter { album(it)?.available == true }
    val others = albums.filter { it.available && it.id !in staying }.shuffled(random)
    return staying + others.take(RANDOM_ALBUMS - staying.size).map { it.id }
}
