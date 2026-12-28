package com.dientuki.blaster

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// Spec 034, REQ-12
class LoadSpeeds(private val dao: LoadSpeedDao, private val scope: CoroutineScope) {
    @Volatile
    var last: LoadSpeedEntity? = null
        private set

    init {
        scope.launch {
            val saved = dao.speed()
            if (last == null) last = saved
        }
    }

    fun measured(songs: Int, millis: Long) {
        val speed = LoadSpeedEntity(songs, millis)
        last = speed
        scope.launch { dao.save(speed) }
    }
}
