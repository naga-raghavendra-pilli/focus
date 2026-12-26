package com.focus.core

object StudyRules {
    const val MIN_MINUTES = 5
    const val MAX_MINUTES = 90
    val PRESETS = listOf(25, 50, 90)

    fun clampMinutes(minutes: Int): Int = minutes.coerceIn(MIN_MINUTES, MAX_MINUTES)

    /** Minutes and seconds, rounded up so it reads 0:00 only when time is really up. */
    fun clock(remainingMs: Long): String {
        val seconds = (remainingMs.coerceAtLeast(0) + 999) / 1000
        return "%d:%02d".format(java.util.Locale.ROOT, seconds / 60, seconds % 60)
    }
}
