package com.dientuki.blaster

import java.text.Normalizer
import java.util.Locale

private const val SHORTEST_QUERY = 2

// Spec 022, REQ-5
fun searchable(name: String): String {
    val kept = StringBuilder()
    Normalizer.normalize(name, Normalizer.Form.NFKD)
        .codePoints()
        .filter(Character::isLetterOrDigit)
        .forEach { kept.appendCodePoint(it) }
    return kept.toString().lowercase(Locale.ROOT)
}

// Spec 022, REQ-5 REQ-6 REQ-7
data class Query(val words: List<String>, val written: String = "") {
    fun matches(name: String, searchName: String): Boolean =
        if (words.isEmpty()) name.contains(written, ignoreCase = true) else words.all { it in searchName }
}

// Spec 022, REQ-2
fun queryOf(typed: String): Query? {
    val words = typed.split(Regex("\\s+")).map(::searchable).filter { it.isNotEmpty() }
    val written = typed.trim()
    val counted = words.ifEmpty { listOf(written) }.sumOf { it.codePointCount(0, it.length) }
    return when {
        counted < SHORTEST_QUERY -> null
        words.isEmpty() -> Query(words, written)
        else -> Query(words)
    }
}

fun <T> List<T>.matching(query: Query?, name: (T) -> String, searchName: (T) -> String): List<T> =
    if (query == null) this else filter { query.matches(name(it), searchName(it)) }

// Spec 022, REQ-8
fun <T> Sections<T>.entriesMatching(query: Query?, name: (T) -> String, searchName: (T) -> String): Sections<T> =
    if (query == null) {
        this
    } else {
        mapNotNull { (heading, entries) ->
            val found = entries.matching(query, name, searchName)
            if (found.isEmpty()) null else heading to found
        }
    }
