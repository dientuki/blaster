package com.dientuki.blaster

import kotlin.math.pow

// Spec 010, REQ-1 REQ-2 REQ-3
fun volumeFor(trackGainDb: Double?): Float =
    if (trackGainDb == null) 1f else 10.0.pow(trackGainDb / 20).coerceAtMost(1.0).toFloat()
