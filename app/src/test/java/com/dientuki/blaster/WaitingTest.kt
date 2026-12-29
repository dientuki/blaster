// Defends against music that starts by itself, or that never comes back after the phone was silent.
package com.dientuki.blaster

import org.junit.Assert.assertEquals
import org.junit.Test

private val playing = Moment(playing = true)
private val paused = Moment()
private val waiting = Moment(waiting = true)

class WaitingTest {
    @Test
    fun `losing the sound holds music that plays`() {
        assertEquals(Answer.Hold, answer(Happened.Silence, playing.copy(heard = false)))
    }

    @Test
    fun `music that the user paused never starts by itself`() {
        assertEquals(Answer.Nothing, answer(Happened.Silence, paused.copy(heard = false)))
        assertEquals(Answer.Nothing, answer(Happened.Sound, paused))
        assertEquals(Answer.Nothing, answer(Happened.HeadphonesGone, paused))
        assertEquals(Answer.Nothing, answer(Happened.CardEjected, paused))
    }

    @Test
    fun `sound that comes back makes waiting music go on`() {
        assertEquals(Answer.GoOn, answer(Happened.Sound, waiting))
    }

    @Test
    fun `waiting goes on waiting while nothing is heard`() {
        assertEquals(Answer.Nothing, answer(Happened.Sound, waiting.copy(heard = false)))
        assertEquals(Answer.Nothing, answer(Happened.Silence, waiting.copy(heard = false)))
    }

    @Test
    fun `play without sound waits, and with sound plays`() {
        assertEquals(Answer.Hold, answer(Happened.Play, paused.copy(heard = false)))
        assertEquals(Answer.Hold, answer(Happened.Play, waiting.copy(heard = false)))
        assertEquals(Answer.GoOn, answer(Happened.Play, paused))
    }

    @Test
    fun `a pause, headphones gone or an ejected card end the wait`() {
        assertEquals(Answer.StayPaused, answer(Happened.Pause, waiting))
        assertEquals(Answer.StayPaused, answer(Happened.HeadphonesGone, waiting))
        assertEquals(Answer.StayPaused, answer(Happened.CardEjected, waiting))
    }

    @Test
    fun `another app sounding ends the wait, and a call only delays it`() {
        assertEquals(Answer.StayPaused, answer(Happened.Sound, waiting.copy(otherSounding = true)))
        assertEquals(Answer.AskAgain, answer(Happened.Sound, waiting.copy(inCall = true)))
        assertEquals(Answer.AskAgain, answer(Happened.Sound, waiting.copy(inCall = true, otherSounding = true)))
    }
}
