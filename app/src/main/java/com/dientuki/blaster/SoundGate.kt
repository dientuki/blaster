package com.dientuki.blaster

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val SETTLE_MS = 250L
private const val CALL_ASKED_AGAIN_MS = 1_000L
private const val RAMP_STEP_MS = 20L

// Spec 040, REQ-1 REQ-3 REQ-5 REQ-6 REQ-7 REQ-8 NFR-1 NFR-2 NFR-3 NFR-6
class SoundGate(
    context: Context,
    private val scope: CoroutineScope,
    private val crossfader: () -> Crossfader?,
    private val choices: StateFlow<FadeChoices>,
    private val over: () -> Boolean = { false },
    private val followsAndroid: () -> Boolean = { true },
    private val onPlayUnheard: () -> Unit,
) {
    private val phone = PhoneSound(context, scope, onChange = ::changed, onOutput = ::devicesChanged, onUnplugged = ::unplugged)
    private var holder: QueuePlayer? = null
    private var leaving: QueuePlayer? = null
    private var settling: Job? = null
    private var ramp: Job? = null
    private var readingAgain: Job? = null
    private var otherOutput = false

    // Spec 045, REQ-8
    var changing = false
        private set

    val waiting get() = holder != null

    private val active get() = crossfader()?.active

    fun play() {
        // Spec 041, REQ-8
        over()
        val deck = active ?: return
        settling?.cancel()
        if (deck.exo.mediaItemCount > 0 && answer(Happened.Play, moment(deck)) == Answer.Hold) {
            hold(deck, "play without sound")
            onPlayUnheard()
        } else {
            goOn(deck)
        }
    }

    // Spec 040, REQ-11 REQ-16
    fun pause() {
        val deck = active ?: return
        settling?.cancel()
        changing = false
        when {
            waiting -> {
                endWait("paused")
                deck.exo.pause()
            }
            leaving != null -> Unit
            choices.value.fadeOut && deck.exo.isPlaying -> leave(deck)
            else -> {
                ramp?.cancel()
                deck.exo.pause()
            }
        }
    }

    fun stop() {
        val deck = active ?: return
        settling?.cancel()
        ramp?.cancel()
        changing = false
        stopLeaving()
        endWait("stopped")
        deck.exo.stop()
    }

    // Spec 040, REQ-7 REQ-15
    fun cardGone() {
        if (leaving != null) finishLeaving()
        if (answer(Happened.CardEjected, Moment(waiting = waiting)) == Answer.StayPaused) endWait("the card is gone")
    }

    // Spec 040, REQ-12 REQ-13
    fun follow(exo: ExoPlayer) = object : Player.Listener {
        private val isActive get() = active?.exo === exo

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isActive) return
            if (!isPlaying) changing = false
            if (!isPlaying || changing || leaving != null || ramp?.isActive == true) return
            if ((crossfader()?.level ?: 1f) < 1f) fade(1f)
        }

        override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) {
            if (!isActive || playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE) return
            if (leaving == null) ready()
        }
    }

    fun release() {
        settling?.cancel()
        ramp?.cancel()
        readingAgain?.cancel()
        phone.release()
    }

    private fun moment(deck: Deck): Moment {
        val exo = deck.exo
        val going = exo.playbackState == Player.STATE_READY || exo.playbackState == Player.STATE_BUFFERING
        return Moment(
            playing = exo.playWhenReady && going && exo.mediaItemCount > 0,
            waiting = waiting,
            heard = phone.heard,
            inCall = phone.inCall,
            otherSounding = phone.otherSounding,
        )
    }

    private fun changed() {
        val deck = active ?: return
        if (!phone.heard) {
            settling?.cancel()
            if (leaving != null) {
                finishLeaving()
            } else if (answer(Happened.Silence, moment(deck)) == Answer.Hold) {
                hold(deck, "no sound")
            }
            return
        }
        if (!waiting || settling?.isActive == true) return
        settling = scope.launch {
            delay(SETTLE_MS)
            settle()
        }
    }

    private suspend fun settle() {
        while (true) {
            val deck = active ?: return
            // Spec 041, REQ-8
            if (over()) return endWait("the sleep timer ended")
            when (answer(Happened.Sound, moment(deck))) {
                Answer.AskAgain -> delay(CALL_ASKED_AGAIN_MS)
                Answer.GoOn -> return goOn(deck)
                Answer.StayPaused -> return endWait("another app is playing")
                else -> return
            }
        }
    }

    // Spec 045, NFR-2
    fun chosen(elsewhere: Boolean) {
        if (elsewhere) outputChanged()
        readAgain()
    }

    // Spec 045, REQ-8
    fun goSilent(atOnce: Boolean): Long? {
        val deck = active ?: return null
        val volume = crossfader() ?: return null
        if (!choices.value.onOutput || !deck.exo.isPlaying || leaving != null || waiting) return null
        changing = true
        ramp?.cancel()
        if (atOnce) volume.level = 0f
        if (volume.level == 0f) return 0
        val ms = fadeMs(volume.level, 0f)
        fade(0f)
        return ms + 2 * RAMP_STEP_MS
    }

    // Spec 045, REQ-8
    fun settled() {
        readAgain()
        if (!changing) return
        changing = false
        ramp?.cancel()
        fade(1f)
    }

    // Spec 045, REQ-8
    fun landed() {
        val deck = active ?: return
        if (!choices.value.onOutput || changing || leaving != null || !deck.exo.isPlaying) return
        ramp?.cancel()
        crossfader()?.level = 0f
        fade(1f)
    }

    private fun readAgain() {
        readingAgain?.cancel()
        readingAgain = scope.launch {
            for (wait in READ_AGAIN_AFTER_MS) {
                delay(wait)
                changed()
            }
        }
    }

    // Spec 045, REQ-4
    fun lost() {
        val deck = active ?: return
        settling?.cancel()
        ramp?.cancel()
        changing = false
        endWait("the chosen output is gone")
        if (leaving != null) finishLeaving() else deck.exo.pause()
        otherOutput = true
    }

    private fun devicesChanged() {
        if (followsAndroid()) outputChanged()
    }

    // Spec 040, REQ-13
    private fun outputChanged() {
        if (!choices.value.onOutput) return
        val deck = active ?: return
        if (!deck.exo.isPlaying || leaving != null) otherOutput = true
    }

    private fun unplugged() {
        // Spec 045, REQ-4
        if (!followsAndroid()) return
        if (answer(Happened.HeadphonesGone, Moment(waiting = waiting)) == Answer.StayPaused) {
            settling?.cancel()
            endWait("headphones disconnected")
        }
    }

    private fun hold(deck: Deck, why: String) {
        if (!waiting) Log.i(PLAYBACK_LOG, "Sound: waiting, $why")
        ramp?.cancel()
        stopLeaving()
        holder = deck.player
        deck.player.held = Held.Waiting
        deck.exo.pause()
    }

    private fun goOn(deck: Deck) {
        val exo = deck.exo
        val waited = holder
        if (waited != null) Log.i(PLAYBACK_LOG, "Sound: going on")
        val reversed = leaving != null
        val silent = !exo.playWhenReady ||
            exo.playbackState == Player.STATE_ENDED ||
            exo.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE
        if (reversed) {
            ramp?.cancel()
            stopLeaving()
        } else if (silent) {
            ready()
        }
        exo.play()
        holder = null
        waited?.held = null
        if (reversed) fade(1f)
    }

    private fun endWait(why: String) {
        val waited = holder ?: return
        Log.i(PLAYBACK_LOG, "Sound: wait ended, $why")
        holder = null
        waited.held = null
    }

    private fun ready() {
        ramp?.cancel()
        val rises = choices.value.fadeIn || (choices.value.onOutput && otherOutput)
        otherOutput = false
        crossfader()?.level = if (rises) 0f else 1f
    }

    private fun leave(deck: Deck) {
        ramp?.cancel()
        leaving = deck.player
        crossfader()?.leaving = true
        deck.player.held = Held.Leaving
        fade(0f) { finishLeaving() }
    }

    private fun finishLeaving() {
        ramp?.cancel()
        active?.exo?.pause()
        stopLeaving()
    }

    private fun stopLeaving() {
        val left = leaving ?: return
        leaving = null
        left.held = null
        crossfader()?.leaving = false
    }

    // Spec 040, REQ-9 NFR-6
    private fun fade(to: Float, then: () -> Unit = {}) {
        val volume = crossfader() ?: return
        val from = volume.level
        val ms = fadeMs(from, to)
        Log.i(PLAYBACK_LOG, "Fade ${if (to > from) "in" else "out"}: $ms ms")
        val started = SystemClock.elapsedRealtime()
        ramp = scope.launch {
            do {
                delay(RAMP_STEP_MS)
                volume.level = levelAt(from, to, SystemClock.elapsedRealtime() - started)
            } while (volume.level != to)
            ramp = null
            then()
        }
    }
}
