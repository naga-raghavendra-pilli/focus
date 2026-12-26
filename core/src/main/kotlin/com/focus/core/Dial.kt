package com.focus.core

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

/** Turns a touch on the moon's ring into minutes. A full turn is [max] minutes. */
object Dial {
    /** Degrees clockwise from the top, for a point relative to the centre (y grows downwards). */
    fun degrees(x: Float, y: Float): Float =
        ((Math.toDegrees(atan2(x.toDouble(), -y.toDouble())) + 360) % 360).toFloat()

    /** Pass [previous] while dragging, so crossing the top stops there instead of jumping round. */
    fun minutesAt(degrees: Float, min: Int, max: Int, previous: Int? = null): Int {
        val raw = degrees / 360f * max
        if (previous != null && abs(raw - previous) > max / 2f) return if (previous > max / 2f) max else min
        return raw.roundToInt().coerceIn(min, max)
    }
}
