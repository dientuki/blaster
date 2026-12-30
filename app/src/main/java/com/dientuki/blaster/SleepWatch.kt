package com.dientuki.blaster

import android.os.SystemClock
import android.util.Log
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

// Spec 041, REQ-2 REQ-3 REQ-4 REQ-7 REQ-8 REQ-9 REQ-10 NFR-1 NFR-2 NFR-5
class SleepWatch(
    private val timer: MutableStateFlow<Sleep?>,
    private val scope: CoroutineScope,
    private val crossfader: () -> Crossfader?,
    private val gate: () -> SoundGate?,
    private val playing: StateFlow<NowPlaying?>,
    private val languages: Flow<Any>,
    private val text: (SleepLeft) -> String,
    private val onChange: () -> Unit,
) {
    private var waiting: Job? = null
    private var known: Sleep? = null

    fun start() {
        scope.launch { timer.collect(::chosen) }
        scope.launch { combine(playing, languages) { queue, _ -> queue }.collect { tell() } }
    }

    // Spec 041, REQ-6 NFR-6
    fun tell() {
        val player = crossfader()?.active?.player ?: return
        player.note = sleepLeft(timer.value, SystemClock.elapsedRealtime(), playing.value)?.let(text)
    }

    // Spec 041, REQ-8
    fun expire(): Boolean {
        val until = timer.value as? Sleep.Until ?: return false
        if (SystemClock.elapsedRealtime() < until.at) return false
        end("the time is up")
        return true
    }

    // Spec 041, REQ-9
    fun musicEnded() {
        if (timer.value == null) return
        // Spec 041, REQ-4
        if (timer.value == Sleep.QueueEnd) gate()?.pause()
        end("the music ended")
    }

    fun follow(exo: ExoPlayer) = object : Player.Listener {
        private val isActive get() = crossfader()?.active?.exo === exo

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            val atTheEnd = reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM
            if (isActive && atTheEnd && timer.value == Sleep.SongEnd) end("the song ended")
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (isActive && playbackState == Player.STATE_ENDED) musicEnded()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            if (isActive && timeline.isEmpty) end("no song is left")
        }
    }

    private fun chosen(sleep: Sleep?) {
        waiting?.cancel()
        if (sleep != null) {
            Log.i(PLAYBACK_LOG, "Sleep timer: ${if (known == null) "started" else "changed to"}, ${nameOf(sleep)}")
        } else if (known != null) {
            Log.i(PLAYBACK_LOG, "Sleep timer: turned off")
        }
        known = sleep
        // Spec 041, REQ-3
        crossfader()?.stopsAtEnd = sleep == Sleep.SongEnd
        onChange()
        tell()
        if (sleep is Sleep.Until) waiting = scope.launch { waitFor(sleep) }
    }

    private suspend fun waitFor(until: Sleep.Until) {
        while (true) {
            val now = SystemClock.elapsedRealtime()
            if (now >= until.at) break
            tell()
            delay(untilNextMinute(until, now))
        }
        if (timer.value != until) return
        gate()?.pause()
        end("the time is up")
    }

    private fun end(why: String) {
        if (timer.value == null) return
        Log.i(PLAYBACK_LOG, "Sleep timer: ended, $why")
        known = null
        timer.value = null
    }

    private fun nameOf(sleep: Sleep) = when (sleep) {
        is Sleep.Until -> "${sleep.minutes} minutes"
        Sleep.SongEnd -> "end of the song"
        Sleep.QueueEnd -> "end of the queue"
    }
}
