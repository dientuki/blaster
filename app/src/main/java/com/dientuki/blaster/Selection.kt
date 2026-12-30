package com.dientuki.blaster

// Spec 046, REQ-6 REQ-7
data class Selection(val screen: Int, val kind: Tab, val keys: Set<String>) {
    fun tapped(key: String): Selection? = holding(if (key in keys) keys - key else keys + key)

    // Spec 046, REQ-8
    fun toggledAll(selectable: List<String>): Selection? {
        val all = selectable.all { it in keys }
        return holding(if (all) emptySet() else selectable.toSet())
    }

    // Spec 046, REQ-9 REQ-10 NFR-5
    fun left(selectable: List<String>): Selection? {
        val there = selectable.toHashSet()
        return if (keys.all { it in there }) this else holding(keys.filterTo(LinkedHashSet()) { it in there })
    }

    private fun holding(next: Set<String>): Selection? = next.takeIf { it.isNotEmpty() }?.let { copy(keys = it) }
}

// Spec 046, REQ-12
fun <T> chosenOf(entries: List<T>, keys: Set<String>, key: (T) -> String): List<T> = entries.filter { key(it) in keys }

// Spec 046, REQ-12
fun <T> songsOfChosen(chosen: List<T>, songsOf: (T) -> List<Song>): List<Song> =
    chosen.flatMap(songsOf).distinctBy { it.path }

// Spec 046, REQ-15
fun lengthMsOf(songs: List<Song>): Long = songs.sumOf { (it.seconds ?: 0) * 1_000L }
