package com.dientuki.blaster.tags

import java.util.Locale

internal class TagEntry(
    val source: String,
    val name: String,
    val values: List<String>,
    val userDefined: Boolean,
)

internal val musicBrainzNames = mapOf(
    "MusicBrainz Album Id" to "MUSICBRAINZ_ALBUMID",
    "MusicBrainz Release Group Id" to "MUSICBRAINZ_RELEASEGROUPID",
    "MusicBrainz Artist Id" to "MUSICBRAINZ_ARTISTID",
    "MusicBrainz Album Artist Id" to "MUSICBRAINZ_ALBUMARTISTID",
    "MusicBrainz Release Track Id" to "MUSICBRAINZ_RELEASETRACKID",
)

// Spec 012, REQ-3
internal fun fieldsOf(entries: List<TagEntry>): List<TagField> =
    entries
        .filter { it.values.isNotEmpty() }
        .groupBy { it.name.uppercase(Locale.ROOT) }
        .values
        .map { named ->
            val winner = named.firstOrNull { !it.userDefined } ?: named.first()
            TagField(winner.name, named.filter { it.source == winner.source }.flatMap { it.values })
        }

internal fun List<TagField>.byName(): Map<String, List<String>> =
    associate { it.name.uppercase(Locale.ROOT) to it.values }
