package com.focus.core

/** Ending a study session early: wait a minute, then type a sentence. */
object EarlyExit {
    const val WAIT_MS = 60_000L
    const val PHRASE = "I choose to stop"

    fun waitLeftMs(openedAtElapsedMs: Long, nowElapsedMs: Long): Long =
        (WAIT_MS - (nowElapsedMs - openedAtElapsedMs)).coerceIn(0, WAIT_MS)

    fun allows(openedAtElapsedMs: Long, nowElapsedMs: Long, typed: String): Boolean =
        waitLeftMs(openedAtElapsedMs, nowElapsedMs) == 0L && typed.trim().equals(PHRASE, ignoreCase = true)
}
