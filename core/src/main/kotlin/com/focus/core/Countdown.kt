package com.focus.core

import kotlin.math.abs

/** One reading of the phone's clocks. [elapsedMs] counts from boot and cannot be set by hand. */
data class Moment(val elapsedMs: Long, val wallMs: Long, val bootCount: Int)

/**
 * A running timer that can be saved.
 *
 * Within one boot only the elapsed clock counts, so changing the date does nothing.
 * The elapsed clock restarts with the phone, so after a restart the saved wall-clock
 * end is used instead. Focus re-saves that end whenever the wall clock is changed.
 */
data class Countdown(
    val id: Long,
    val totalMs: Long,
    val endElapsedMs: Long,
    val endWallMs: Long,
    val savedAtElapsedMs: Long,
    val bootCount: Int,
) {
    private val remainingWhenSaved get() = endElapsedMs - savedAtElapsedMs

    fun remainingMs(now: Moment): Long {
        val sameBoot = now.bootCount == bootCount && now.elapsedMs >= savedAtElapsedMs
        val left = if (sameBoot) endElapsedMs - now.elapsedMs else endWallMs - now.wallMs
        // Never more than was left at the last save, whatever the clock says.
        return left.coerceIn(0, remainingWhenSaved.coerceIn(0, totalMs))
    }

    /** The same timer, expressed in the clocks as they are now. */
    fun anchoredTo(now: Moment): Countdown {
        val left = remainingMs(now)
        return copy(
            endElapsedMs = now.elapsedMs + left,
            endWallMs = now.wallMs + left,
            savedAtElapsedMs = now.elapsedMs,
            bootCount = now.bootCount,
        )
    }

    /** True if [newer] holds something a restart would need. */
    fun shouldSave(newer: Countdown): Boolean =
        bootCount != newer.bootCount ||
            newer.savedAtElapsedMs < savedAtElapsedMs ||
            abs(newer.endWallMs - endWallMs) > 1_000 ||
            newer.savedAtElapsedMs - savedAtElapsedMs >= 30_000

    fun encode(): String =
        listOf(id, totalMs, endElapsedMs, endWallMs, savedAtElapsedMs, bootCount).joinToString("|")

    companion object {
        fun start(minutes: Int, now: Moment): Countdown {
            val total = minutes * 60_000L
            return Countdown(
                now.wallMs, total, now.elapsedMs + total, now.wallMs + total, now.elapsedMs, now.bootCount,
            )
        }

        fun decode(text: String?): Countdown? {
            val n = text?.split("|")?.map { it.toLongOrNull() ?: return null } ?: return null
            if (n.size != 6) return null
            return Countdown(n[0], n[1], n[2], n[3], n[4], n[5].toInt())
        }
    }
}
