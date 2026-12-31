package com.dientuki.blaster

import java.io.File

private const val MOST_COVERS = 3

// Spec 048, REQ-4 REQ-5
fun headerSize(index: Int, offset: Int, shrink: Int): Float =
    if (index > 0 || shrink <= 0) 1f else (offset.toFloat() / shrink).coerceIn(0f, 1f)

// Spec 048, REQ-5
fun settleAt(index: Int, offset: Int, shrink: Int): Int? {
    if (index > 0 || offset <= 0 || offset >= shrink) return null
    return if (offset * 2 >= shrink) shrink else 0
}

// Spec 048, REQ-6
fun isShortList(lastBottom: Int, lead: Int, end: Int, seen: Int): Boolean = lastBottom - lead + end < seen

data class SmallRow(val covers: Int, val word: Boolean)

data class SmallMeasures(
    val fixed: Float,
    val coverStep: Float,
    val counts: Float,
    val playWithWord: Float,
    val playRound: Float,
)

// Spec 048, REQ-10 NFR-5
fun smallRow(width: Float, measures: SmallMeasures): SmallRow {
    fun fits(covers: Int, play: Float) = measures.fixed + covers * measures.coverStep + measures.counts + play <= width
    if (fits(MOST_COVERS, measures.playWithWord)) return SmallRow(MOST_COVERS, word = true)
    val covers = (MOST_COVERS downTo 1).firstOrNull { fits(it, measures.playRound) } ?: 0
    return SmallRow(covers, word = false)
}

// Spec 048, REQ-2
fun yearsOf(albums: List<Album>): IntRange? {
    val years = albums.mapNotNull { it.year }
    return if (years.isEmpty()) null else years.min()..years.max()
}

// Spec 048, REQ-8
fun headerCovers(order: List<Album>): List<File> =
    firstCovers(order.asSequence().map { album -> album.songs.firstOrNull { it.cover == album.cover } }).drop(1)

data class LargeRow(val side: Float, val gap: Float)

// Spec 048, REQ-10 NFR-5
fun largeRow(room: Float, fixed: Float, gap: Float, tight: Float, side: Float, least: Float): LargeRow {
    val spare = (room - fixed - gap * 2) / 2
    return if (spare >= least) LargeRow(minOf(spare, side), gap) else LargeRow(least, tight)
}
