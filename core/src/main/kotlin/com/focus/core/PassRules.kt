package com.focus.core

/** A finished pass: when it ended and how much of it was used. */
data class PassUse(val endedAtMs: Long, val usedMs: Long)

object PassRules {
    val PRESETS = listOf(5, 10, 15)
    const val DEFAULT_LIMIT = 30
    const val MIN_LIMIT = 5
    const val MAX_LIMIT = 120
    const val WARN_AT_MS = 60_000L

    fun clampLimit(minutes: Int): Int = minutes.coerceIn(MIN_LIMIT, MAX_LIMIT)

    /** Pass time that fell inside one day. A pass over midnight is split between the two days. */
    fun usedWithin(uses: List<PassUse>, dayStartMs: Long, dayEndMs: Long): Long = uses.sumOf {
        val from = maxOf(it.endedAtMs - it.usedMs, dayStartMs)
        val until = minOf(it.endedAtMs, dayEndMs)
        (until - from).coerceAtLeast(0)
    }

    /** Whole minutes still free today. */
    fun minutesLeft(limitMinutes: Int, usedMs: Long): Int =
        ((limitMinutes * 60_000L - usedMs) / 60_000).coerceAtLeast(0).toInt()

    /** Minutes a pass may last, so that it never runs past the allowed hours. */
    fun available(minutesLeft: Int, hoursOpen: Int?): Int = minOf(minutesLeft, hoursOpen ?: minutesLeft)

    fun canStart(minutes: Int, minutesLeft: Int, studying: Boolean, passRunning: Boolean): Boolean =
        !studying && !passRunning && minutes in 1..minutesLeft

    fun shouldWarn(totalMs: Long, remainingMs: Long, alreadyWarned: Boolean): Boolean =
        !alreadyWarned && totalMs > WARN_AT_MS && remainingMs in 1..WARN_AT_MS

    /** How long to wait before looking again, so the warning and the end are never late. */
    fun nextLookIn(remainingMs: Long?, usualMs: Long): Long {
        if (remainingMs == null) return usualMs
        val toWarning = remainingMs - WARN_AT_MS
        val next = if (toWarning > 0) toWarning else remainingMs
        return next.coerceIn(1, usualMs)
    }
}
