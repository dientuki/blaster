package com.dientuki.blaster

import java.io.Serializable

private const val DAY_MS = 24L * 60 * 60 * 1_000

// Spec 042, REQ-2
enum class SmartThing { Genre, Artist, Year, Added, Times, Heard, Favorite }

enum class Comparison { AnyOf, NoneOf, Is, Before, After, InLast, NotInLast, BeforeLast, MoreThan, FewerThan, Never, Yes, No }

val SmartThing.comparisons: List<Comparison>
    get() = when (this) {
        SmartThing.Genre, SmartThing.Artist -> listOf(Comparison.AnyOf, Comparison.NoneOf)
        SmartThing.Year -> listOf(Comparison.Is, Comparison.Before, Comparison.After)
        SmartThing.Added -> listOf(Comparison.InLast, Comparison.BeforeLast)
        SmartThing.Times -> listOf(Comparison.MoreThan, Comparison.FewerThan, Comparison.Never)
        SmartThing.Heard -> listOf(Comparison.NotInLast, Comparison.InLast)
        SmartThing.Favorite -> listOf(Comparison.Yes, Comparison.No)
    }

data class SmartRule(
    val thing: SmartThing,
    val comparison: Comparison,
    val number: Int = 0,
    val names: List<String> = emptyList(),
) : Serializable

// Spec 042, REQ-2
fun newRule(thing: SmartThing): SmartRule = when (thing) {
    SmartThing.Genre, SmartThing.Artist -> SmartRule(thing, Comparison.AnyOf)
    SmartThing.Year -> SmartRule(thing, Comparison.After, 2000)
    SmartThing.Added -> SmartRule(thing, Comparison.InLast, 30)
    SmartThing.Times -> SmartRule(thing, Comparison.MoreThan, 5)
    SmartThing.Heard -> SmartRule(thing, Comparison.NotInLast, 90)
    SmartThing.Favorite -> SmartRule(thing, Comparison.Yes)
}

// Spec 042, REQ-6
enum class SmartOrder { Name, Added, Most, Unheard, Random }

val SMART_LIMITS = listOf(0, 25, 50, 100)

data class SmartSpec(
    val rules: List<SmartRule> = emptyList(),
    val order: SmartOrder = SmartOrder.Name,
    val limit: Int = 0,
) : Serializable {
    // Spec 042, REQ-16
    fun sameAs(other: SmartSpec): Boolean =
        order == other.order && limit == other.limit && rules.asSet() == other.rules.asSet()

    private fun List<SmartRule>.asSet() = mapTo(HashSet()) { it.copy(names = it.names.sorted()) }

    // Spec 042, NFR-4
    val needsHeard: Boolean
        get() = order == SmartOrder.Most || order == SmartOrder.Unheard ||
            rules.any { it.thing == SmartThing.Times || it.thing == SmartThing.Heard }
}

data class SmartPlaylist(val id: Long, val name: String, val spec: SmartSpec)

// Spec 042, REQ-17
enum class SmartExample(val spec: SmartSpec) {
    Unheard(SmartSpec(listOf(SmartRule(SmartThing.Heard, Comparison.NotInLast, 90)), SmartOrder.Unheard)),
    Added(SmartSpec(listOf(SmartRule(SmartThing.Added, Comparison.InLast, 30)), SmartOrder.Added)),
    Most(SmartSpec(listOf(SmartRule(SmartThing.Times, Comparison.MoreThan, 0)), SmartOrder.Most, 50)),
    Favorites(
        SmartSpec(
            listOf(
                SmartRule(SmartThing.Favorite, Comparison.Yes),
                SmartRule(SmartThing.Heard, Comparison.NotInLast, 90),
            ),
        ),
    ),
}

data class Heard(val times: Int, val latest: Long)

class SmartFacts(
    val library: Library,
    val favorites: Set<String>,
    val heard: Map<String, Heard>?,
    val now: Long,
    val seed: Long,
    val unknownArtists: Set<String>,
)

// Spec 042, REQ-8 REQ-9 REQ-12 REQ-13 NFR-4
fun songsMeeting(spec: SmartSpec, facts: SmartFacts): List<Song>? {
    if (spec.needsHeard && facts.heard == null) return null
    if (spec.rules.isEmpty()) return emptyList()
    val tests = spec.rules.map { testOf(it, facts) }
    val found = facts.library.tracks.filter { song -> song.found && tests.all { it(song) } }
    val ordered = ordered(found, spec.order, facts)
    return if (spec.limit > 0) ordered.take(spec.limit) else ordered
}

private fun testOf(rule: SmartRule, facts: SmartFacts): (Song) -> Boolean {
    val before = facts.now - rule.number * DAY_MS
    return when (rule.thing) {
        SmartThing.Genre -> named(rule, rule.names.toHashSet()) { it.genres }
        // Spec 030, NFR-2
        SmartThing.Artist -> {
            val names = rule.names.toHashSet()
            if (names.any { it in facts.unknownArtists }) names.addAll(facts.unknownArtists)
            named(rule, names) { it.artists }
        }
        SmartThing.Year -> { song ->
            val year = facts.library.album(song.albumId)?.year
            year != null && when (rule.comparison) {
                Comparison.Before -> year < rule.number
                Comparison.After -> year > rule.number
                else -> year == rule.number
            }
        }
        SmartThing.Added -> if (rule.comparison == Comparison.BeforeLast) {
            { it.added < before }
        } else {
            { it.added >= before }
        }
        SmartThing.Times -> { song ->
            val times = facts.heard?.get(song.path)?.times ?: 0
            when (rule.comparison) {
                Comparison.MoreThan -> times > rule.number
                Comparison.FewerThan -> times < rule.number
                else -> times == 0
            }
        }
        // Spec 042, REQ-5
        SmartThing.Heard -> { song ->
            val latest = facts.heard?.get(song.path)?.latest
            val lately = latest != null && latest >= before
            lately == (rule.comparison == Comparison.InLast)
        }
        SmartThing.Favorite -> { song -> (song.path in facts.favorites) == (rule.comparison == Comparison.Yes) }
    }
}

// Spec 042, REQ-3 REQ-4
private fun named(rule: SmartRule, names: Set<String>, of: (Song) -> List<String>): (Song) -> Boolean {
    val wanted = rule.comparison == Comparison.AnyOf
    return { song -> of(song).any { it in names } == wanted }
}

private fun ordered(songs: List<Song>, order: SmartOrder, facts: SmartFacts): List<Song> {
    fun heard(song: Song) = facts.heard?.get(song.path)
    return when (order) {
        SmartOrder.Name -> songs
        // Spec 019, REQ-6
        SmartOrder.Added -> songs.sortedWith(compareByDescending<Song> { it.added }.thenByDescending { it.firstModified })
        SmartOrder.Most -> songs.sortedWith(
            compareByDescending<Song> { heard(it)?.times ?: 0 }.thenByDescending { heard(it)?.latest ?: Long.MIN_VALUE },
        )
        SmartOrder.Unheard -> songs.sortedBy { heard(it)?.latest ?: Long.MIN_VALUE }
        SmartOrder.Random -> songs.sortedBy { drawOf(it.path, facts.seed) }
    }
}

private fun drawOf(path: String, seed: Long): Long {
    var hash = -0x340d631b7bdddcdbL
    for (char in path) hash = (hash xor char.code.toLong()) * 0x100000001b3L
    var mixed = hash + seed * -0x61c8864680b583ebL
    mixed = (mixed xor (mixed ushr 30)) * -0x40a7b892e31b1a47L
    mixed = (mixed xor (mixed ushr 27)) * -0x6b2fb644ecceee15L
    return mixed xor (mixed ushr 31)
}
