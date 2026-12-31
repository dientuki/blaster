// A phone left silent after the music, or notifications that are never muted, give no error anywhere.
package com.dientuki.blaster

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Test

class MuteTest {
    private val said = mutableListOf<String>()
    private var refused = false
    private val reasons = mutableListOf<String>()
    private var held = false
    private var wait = CompletableDeferred<Unit>()

    private val rule = object : MuteRule {
        override fun start(): Boolean {
            said += "on"
            return !refused
        }
        override fun stop(why: String) {
            said += "off"
        }
        override fun remove() {
            said += "remove"
        }
        override fun refused(why: String) {
            reasons += why
        }
    }

    private val turns = MuteTurns(
        CoroutineScope(Dispatchers.Unconfined),
        rule,
        pause = { CompletableDeferred<Unit>().also { wait = it }.await() },
        awake = { held = it },
    )

    private fun heard(playing: Boolean, chosen: Boolean? = true, access: Boolean = true, other: Boolean = false) =
        turns.heard(MuteInput(chosen, access, playing, other))

    private fun since(start: () -> Unit): List<String> {
        start()
        val before = said.toList()
        said.clear()
        return before
    }

    private fun playingAlready() {
        heard(playing = false)
        heard(playing = true)
        said.clear()
    }

    @Test
    fun aStartWithNothingPlayingEndsAMuteLeftOnEvenBeforeTheSwitchIsRead() {
        heard(playing = false, chosen = null)
        assertEquals(listOf("off"), said)
    }

    @Test
    fun musicStartsTheMuteOnce() {
        assertEquals(listOf("off", "on"), since { heard(false); heard(true); heard(true) })
    }

    @Test
    fun aShortPauseKeepsTheMute() {
        playingAlready()
        heard(playing = false)
        assertEquals(true, held)
        heard(playing = true)
        assertEquals(false, held)
        wait.complete(Unit)
        assertEquals(emptyList<String>(), said)
    }

    @Test
    fun aLongPauseEndsItAndMusicBringsItBack() {
        playingAlready()
        heard(playing = false)
        heard(playing = false)
        wait.complete(Unit)
        assertEquals(false, held)
        heard(playing = true)
        assertEquals(listOf("off", "on"), said)
    }

    @Test
    fun aChangeOfSongSaysNothing() {
        playingAlready()
        heard(playing = true)
        assertEquals(emptyList<String>(), said)
    }

    @Test
    fun aMuteTurnedOffFromOutsideIsNotAskedForAgainUntilALongPause() {
        playingAlready()
        heard(playing = true, other = false)
        heard(playing = false)
        heard(playing = true)
        assertEquals(emptyList<String>(), said)
        heard(playing = false)
        wait.complete(Unit)
        heard(playing = true)
        assertEquals(listOf("off", "on"), said)
    }

    @Test
    fun switchingOnWhilePlayingMutesAtOnceAndOffEndsIt() {
        heard(playing = true, chosen = false)
        assertEquals(listOf("off", "remove"), since { })
        heard(playing = true)
        heard(playing = true, chosen = false)
        assertEquals(listOf("on", "off", "remove"), said)
    }

    @Test
    fun switchingOffDuringTheWaitEndsItAtOnce() {
        playingAlready()
        heard(playing = false)
        heard(playing = false, chosen = false)
        assertEquals(false, held)
        assertEquals(listOf("off", "remove"), said)
    }

    @Test
    fun noAccessMutesNothingAndAccessGivenStartsIt() {
        heard(playing = true, access = false)
        assertEquals(listOf("off"), since { })
        heard(playing = true)
        assertEquals(listOf("on"), said)
    }

    @Test
    fun accessTakenAwayForgetsTheMuteSoThatItStartsAgainWhenGivenBack() {
        playingAlready()
        heard(playing = true, access = false)
        heard(playing = true)
        assertEquals(listOf("on"), said)
    }

    @Test
    fun anotherDoNotDisturbKeepsItOutUntilThatOneEnds() {
        heard(playing = false)
        heard(playing = true, other = true)
        assertEquals(listOf("off"), since { })
        heard(playing = true)
        assertEquals(listOf("on"), said)
    }

    @Test
    fun aRefusedMuteIsAskedForAgain() {
        refused = true
        playingAlready()
        heard(playing = true)
        assertEquals(listOf("on"), said)
    }

    @Test
    fun theServiceEndingDuringTheWaitEndsItAtOnce() {
        playingAlready()
        heard(playing = false)
        turns.end("playback ended")
        assertEquals(false, held)
        wait.complete(Unit)
        assertEquals(listOf("off"), said)
    }

    @Test
    fun whyItCouldNotStartIsSaid() {
        heard(playing = true, access = false)
        heard(playing = true, other = true)
        assertEquals(listOf("no access to Do Not Disturb", "Do Not Disturb is already on"), reasons)
        reasons.clear()
        heard(playing = true)
        heard(playing = true, other = true)
        assertEquals(emptyList<String>(), reasons)
    }

    @Test
    fun theRowSaysWhatIsTrue() {
        assertEquals(MuteSummary.Off, muteSummary(chosen = false, access = true))
        assertEquals(MuteSummary.On, muteSummary(chosen = true, access = true))
        assertEquals(MuteSummary.NoAccess, muteSummary(chosen = true, access = false))
    }
}
