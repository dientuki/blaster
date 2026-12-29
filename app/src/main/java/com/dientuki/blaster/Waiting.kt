package com.dientuki.blaster

enum class Happened { Silence, Sound, Play, Pause, HeadphonesGone, CardEjected }

data class Moment(
    val playing: Boolean = false,
    val waiting: Boolean = false,
    val heard: Boolean = true,
    val inCall: Boolean = false,
    val otherSounding: Boolean = false,
)

enum class Answer { Hold, GoOn, StayPaused, AskAgain, Nothing }

// Spec 040, REQ-1 REQ-3 REQ-5 REQ-6 REQ-7
fun answer(happened: Happened, moment: Moment): Answer = when (happened) {
    Happened.Silence -> if (moment.playing && !moment.waiting) Answer.Hold else Answer.Nothing
    Happened.Play -> if (moment.heard) Answer.GoOn else Answer.Hold
    Happened.Pause -> Answer.StayPaused
    Happened.HeadphonesGone, Happened.CardEjected -> if (moment.waiting) Answer.StayPaused else Answer.Nothing
    Happened.Sound -> when {
        !moment.waiting || !moment.heard -> Answer.Nothing
        moment.inCall -> Answer.AskAgain
        moment.otherSounding -> Answer.StayPaused
        else -> Answer.GoOn
    }
}
