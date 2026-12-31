package com.dientuki.blaster

import android.content.res.Resources

private const val CENTURY = 100

// Spec 044, REQ-9 REQ-10
sealed interface QueueName {
    data class Own(val name: String) : QueueName
    data class Radio(val name: String) : QueueName
    data object Favorites : QueueName
    data object Tracks : QueueName
    data object History : QueueName
    data class OfMix(val kind: MixKind, val name: String = "", val decade: Int = 0) : QueueName
    // Spec 047, REQ-17
    data class OfDecade(val key: String) : QueueName
    data class DecadeRadio(val key: String) : QueueName

    val text: String
        get() = when (this) {
            is Own -> "own:$name"
            is Radio -> "radio:$name"
            Favorites -> "favorites"
            Tracks -> "tracks"
            History -> "history"
            is OfMix -> "mix:${kind.name}:$decade:$name"
            is OfDecade -> "decade:$key"
            is DecadeRadio -> "decadeRadio:$key"
        }
}

fun queueNameOf(text: String?): QueueName? {
    if (text == null) return null
    val value = text.substringAfter(':', "")
    return when (text.substringBefore(':')) {
        "own" -> value.takeIf { it.isNotEmpty() }?.let(QueueName::Own)
        "radio" -> value.takeIf { it.isNotEmpty() }?.let(QueueName::Radio)
        "favorites" -> QueueName.Favorites
        "tracks" -> QueueName.Tracks
        "history" -> QueueName.History
        "mix" -> mixNameOf(value)
        "decade" -> value.takeIf { it.isNotEmpty() }?.let(QueueName::OfDecade)
        "decadeRadio" -> value.takeIf { it.isNotEmpty() }?.let(QueueName::DecadeRadio)
        else -> null
    }
}

private fun mixNameOf(value: String): QueueName? {
    val parts = value.split(':', limit = 3)
    val kind = MixKind.entries.find { it.name == parts[0] } ?: return null
    val decade = parts.getOrNull(1)?.toIntOrNull() ?: return null
    return QueueName.OfMix(kind, parts.getOrNull(2).orEmpty(), decade)
}

fun Library.radioName(origin: RadioOrigin): QueueName? = when (origin) {
    is RadioOrigin.OfSong -> song(origin.id)?.title?.let(QueueName::Radio)
    is RadioOrigin.OfAlbum -> album(origin.id)?.title?.let(QueueName::Radio)
    is RadioOrigin.OfArtist -> QueueName.Radio(origin.name)
    is RadioOrigin.OfGenre -> QueueName.Radio(origin.name)
    is RadioOrigin.OfDecade -> QueueName.DecadeRadio(origin.key)
}

fun mixTitle(mix: QueueName.OfMix, resources: Resources): String = when (mix.kind) {
    MixKind.BecauseYouPlayed -> resources.getString(R.string.mix_because_you_played, mix.name)
    MixKind.NeverPlayed -> resources.getString(R.string.mix_never_played)
    MixKind.Genre -> resources.getString(R.string.mix_genre, mix.name)
    MixKind.Decade -> resources.getString(R.string.mix_decade, mix.decade % CENTURY)
    MixKind.ArtistOfTheDay -> resources.getString(R.string.mix_artist_of_the_day)
    MixKind.Together -> resources.getString(R.string.mix_together)
    MixKind.NotHeard -> resources.getString(R.string.mix_not_heard)
    MixKind.OnRepeat -> resources.getString(R.string.mix_on_repeat)
}

fun queueTitle(name: QueueName?, resources: Resources): String = when (name) {
    null -> resources.getString(R.string.queue_title)
    is QueueName.Own -> name.name
    is QueueName.Radio -> resources.getString(R.string.queue_radio, name.name)
    QueueName.Favorites -> resources.getString(R.string.playlist_favorites)
    QueueName.Tracks -> resources.getString(R.string.tab_tracks)
    QueueName.History -> resources.getString(R.string.settings_history)
    is QueueName.OfMix -> mixTitle(name, resources)
    is QueueName.OfDecade -> decadeTitle(name.key, resources)
    is QueueName.DecadeRadio -> resources.getString(R.string.queue_radio, decadeTitle(name.key, resources))
}

typealias PlayQueue = (List<Song>, Song, QueueName?) -> Unit
typealias ShuffleQueue = (List<Song>, QueueName?) -> Unit
