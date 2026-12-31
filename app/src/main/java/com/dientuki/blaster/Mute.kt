package com.dientuki.blaster

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

const val MUTE_AFTER_MUSIC_MS = 10_000L

interface MuteRule {
    fun start(): Boolean
    fun stop(why: String)
    fun remove()
    fun refused(why: String)
}

// Spec 050, REQ-5 REQ-6 REQ-10
data class MuteInput(val chosen: Boolean?, val access: Boolean, val playing: Boolean, val otherQuiet: Boolean)

// Spec 050, REQ-2
enum class MuteSummary { Off, On, NoAccess }

fun muteSummary(chosen: Boolean, access: Boolean): MuteSummary = when {
    !chosen -> MuteSummary.Off
    access -> MuteSummary.On
    else -> MuteSummary.NoAccess
}

// Spec 050, REQ-5 REQ-6 REQ-9 REQ-10 REQ-11 NFR-1
class MuteTurns(
    private val scope: CoroutineScope,
    private val rule: MuteRule,
    private val pause: suspend () -> Unit,
    private val awake: (Boolean) -> Unit,
) {
    private var on = false
    private var started = false
    private var chosen: Boolean? = null
    private var waiting: Job? = null

    fun heard(input: MuteInput) {
        if (!started) {
            started = true
            rule.stop("Blaster starts")
        }
        val wanted = input.chosen ?: return
        val switchedOff = !wanted && chosen != false
        chosen = wanted
        when {
            !wanted -> {
                end("switched off")
                if (switchedOff) rule.remove()
            }
            !input.access -> {
                settle()
                on = false
                // Spec 050, NFR-7
                if (input.playing) rule.refused("no access to Do Not Disturb")
            }
            input.playing -> {
                settle()
                if (on) return
                if (input.otherQuiet) rule.refused("Do Not Disturb is already on") else on = rule.start()
            }
            on && waiting == null -> startWait()
        }
    }

    fun end(why: String) {
        settle()
        if (on) {
            on = false
            rule.stop(why)
        }
    }

    private fun startWait() {
        awake(true)
        val job = scope.launch(start = CoroutineStart.LAZY) {
            pause()
            waiting = null
            on = false
            rule.stop("no music for a while")
            awake(false)
        }
        waiting = job
        job.start()
    }

    private fun settle() {
        val job = waiting ?: return
        waiting = null
        job.cancel()
        awake(false)
    }
}
