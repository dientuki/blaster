package com.dientuki.blaster

import androidx.media3.common.MediaItem

const val PART_BUDGET_MS = 750L
const val UNMEASURED_PART = 300
const val REST_PART = 1_000
const val SMALLEST_PART = 100

// Spec 034, REQ-12 NFR-1
fun partSize(speed: LoadSpeedEntity?): Int {
    if (speed == null || speed.millis <= 0) return UNMEASURED_PART
    return (speed.songs * PART_BUDGET_MS / speed.millis).toInt().coerceAtLeast(SMALLEST_PART)
}

// Spec 034, REQ-12
fun firstPart(total: Int, start: Int, size: Int): IntRange {
    val first = (start - size / 10).coerceIn(0, (total - size).coerceAtLeast(0))
    return first until minOf(total, first + size)
}

// Spec 034, REQ-12
class QueueRest(
    before: List<String>,
    after: List<String>,
    private val size: Int,
    private val itemOf: (String) -> MediaItem?,
    val order: List<Int>? = null,
    val whenDone: () -> Unit = {},
) {
    private var before = before
    private var after = after

    val isEmpty: Boolean get() = before.isEmpty() && after.isEmpty()

    val idsBefore: List<String> get() = before

    val idsAfter: List<String> get() = after

    fun items(ids: List<String>): List<MediaItem> = ids.mapNotNull(itemOf)

    fun next(atEnd: Int): Pair<Int, List<MediaItem>> {
        if (after.isNotEmpty()) {
            val part = after.take(size)
            after = after.drop(part.size)
            return atEnd to part.mapNotNull(itemOf)
        }
        val part = before.takeLast(size)
        before = before.dropLast(part.size)
        return 0 to part.mapNotNull(itemOf)
    }

    fun dropBefore() {
        before = emptyList()
    }

    fun dropAfter() {
        after = emptyList()
    }
}
