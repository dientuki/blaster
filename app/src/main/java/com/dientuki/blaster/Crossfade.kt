package com.dientuki.blaster

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val CROSSFADE_SECONDS = 1..12

// Spec 017, REQ-1 REQ-2 REQ-3
data class CrossfadeChoices(
    val on: Boolean = false,
    val seconds: Int = 6,
    val offForAlbums: Boolean = true,
)

enum class NoCrossfade { Off, LastSong, SameAlbum, UnknownLength, NoTime }

sealed interface Transition {
    data class Fade(val ms: Long) : Transition
    data class Cut(val why: NoCrossfade) : Transition
}

class Sounding(val albumId: String, val durationMs: Long?)

// Spec 017, REQ-5 REQ-6 REQ-10 REQ-11
fun transitionBetween(
    choices: CrossfadeChoices,
    current: Sounding,
    positionMs: Long,
    next: Sounding?,
    albumInOrder: String?,
): Transition {
    if (!choices.on) return Transition.Cut(NoCrossfade.Off)
    if (next == null) return Transition.Cut(NoCrossfade.LastSong)
    val sameAlbum = current.albumId == albumInOrder && next.albumId == albumInOrder
    if (choices.offForAlbums && sameAlbum) return Transition.Cut(NoCrossfade.SameAlbum)
    val length = current.durationMs ?: return Transition.Cut(NoCrossfade.UnknownLength)
    val nextLength = next.durationMs ?: return Transition.Cut(NoCrossfade.UnknownLength)
    val ms = minOf(choices.seconds * 1_000L, length / 2, nextLength / 2, length - positionMs)
    return if (ms > 0) Transition.Fade(ms) else Transition.Cut(NoCrossfade.NoTime)
}

class Volumes(val outgoing: Float, val incoming: Float)

// Spec 017, REQ-5
fun volumesAt(elapsedMs: Long, fadeMs: Long): Volumes {
    val angle = (elapsedMs.toDouble() / fadeMs).coerceIn(0.0, 1.0) * PI / 2
    return Volumes(cos(angle).toFloat(), sin(angle).toFloat())
}
