package com.dientuki.blaster

// Spec 021, REQ-3 REQ-4 REQ-5 REQ-6
enum class SortBy { Name, Year, Added }

data class Order(val by: SortBy, val reversed: Boolean = false) {
    fun choose(chosen: SortBy): Order = if (chosen == by) copy(reversed = !reversed) else Order(chosen)

    fun saved(): String = "${by.name}:$reversed"
}

// Spec 021, REQ-2 REQ-12
// Spec 047, REQ-7 REQ-9
enum class SortPlace(val offers: List<SortBy>, val startsBy: SortBy = offers.first()) {
    Artists(listOf(SortBy.Name)),
    Albums(listOf(SortBy.Name, SortBy.Year, SortBy.Added)),
    Genres(listOf(SortBy.Name)),
    Tracks(listOf(SortBy.Name, SortBy.Added)),
    GenreArtists(listOf(SortBy.Name)),
    GenreAlbums(listOf(SortBy.Name, SortBy.Year, SortBy.Added)),
    GenreTracks(listOf(SortBy.Name, SortBy.Added)),
    ArtistAlbums(listOf(SortBy.Year)),
    Decades(listOf(SortBy.Year)),
    DecadeArtists(listOf(SortBy.Name)),
    DecadeAlbums(listOf(SortBy.Name, SortBy.Year, SortBy.Added), startsBy = SortBy.Year),
    DecadeTracks(listOf(SortBy.Name, SortBy.Added)),
    ;

    val first: Order get() = Order(startsBy)

    fun orderFrom(saved: String?): Order =
        offers.flatMap { listOf(Order(it), Order(it, true)) }.firstOrNull { it.saved() == saved } ?: first
}

// Spec 021, REQ-3 REQ-9
fun <T> List<T>.byNameIn(order: Order): List<T> = if (order.reversed) asReversed() else this

// Spec 021, REQ-4 REQ-7 REQ-8
fun List<Album>.albumsIn(order: Order): List<Album> =
    when (order.by) {
        SortBy.Name -> byNameIn(order)
        SortBy.Year -> {
            val years = compareBy<Album> { it.year }
            sortedWith(compareBy<Album> { it.year == null }.then(if (order.reversed) years else years.reversed()))
        }
        SortBy.Added -> byDateAdded(order, { it.added }, { it.firstModified })
    }

// Spec 021, REQ-5 REQ-7
fun List<Song>.songsIn(order: Order): List<Song> =
    if (order.by == SortBy.Added) byDateAdded(order, { it.added }, { it.firstModified }) else byNameIn(order)

private fun <T> List<T>.byDateAdded(order: Order, added: (T) -> Long, firstModified: (T) -> Long): List<T> {
    val oldestFirst = compareBy(added).thenBy(firstModified)
    return sortedWith(if (order.reversed) oldestFirst else oldestFirst.reversed())
}

// Spec 021, REQ-1
typealias Sections<T> = List<Pair<String?, List<T>>>

fun <T> List<T>.nameSections(order: Order, name: (T) -> String): Sections<T> {
    val sections = byInitial(name).toList()
    if (!order.reversed) return sections
    return sections.asReversed().map { (heading, entries) -> heading to entries.asReversed() }
}

fun List<Album>.albumSections(order: Order, noYear: String): Sections<Album> =
    when (order.by) {
        SortBy.Name -> nameSections(order) { it.title }
        SortBy.Year -> albumsIn(order).groupBy { it.year?.toString() ?: noYear }.toList()
        SortBy.Added -> listOf(null to albumsIn(order))
    }
