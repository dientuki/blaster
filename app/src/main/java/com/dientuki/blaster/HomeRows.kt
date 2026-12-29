package com.dientuki.blaster

import java.io.Serializable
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
    albums.albumsIn(Order(SortBy.Added)).take(RECENTLY_ADDED)

// Spec 039, REQ-5
data class RandomRow(val albums: List<String> = emptyList(), val barred: List<String> = emptyList()) : Serializable

// Spec 019, REQ-8 REQ-9 REQ-12; Spec 039, REQ-5
fun Library.randomAlbums(kept: List<String>, random: Random = Random, barred: List<String> = emptyList()): List<String> {
    val staying = kept.filter { album(it)?.available == true }
    val others = albums.filter { it.available && it.id !in staying && it.id !in barred }.shuffled(random)
    return staying + others.take(RANDOM_ALBUMS - staying.size).map { it.id }
}

// Spec 019, REQ-9; Spec 039, REQ-5
fun Library.filled(row: RandomRow, random: Random = Random): RandomRow =
    row.copy(albums = randomAlbums(row.albums, random, row.barred))

// Spec 039, REQ-5
fun Library.refreshed(row: RandomRow, random: Random = Random): RandomRow {
    val others = randomAlbums(emptyList(), random, row.albums)
    return if (others.isEmpty()) row else RandomRow(others, row.albums)
}
