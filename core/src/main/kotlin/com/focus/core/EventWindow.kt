package com.focus.core

/** Decides how far back each usage-event query must look. */
class EventWindow(
    private val firstLookBackMs: Long = 12 * 60 * 60 * 1000L,
    private val overlapMs: Long = 2_000L,
) {
    private var newestSeen: Long? = null

    fun startFor(nowMs: Long): Long {
        val seen = newestSeen ?: return nowMs - firstLookBackMs
        // If the phone's clock was moved back, the old position lies in the future.
        if (seen > nowMs) newestSeen = nowMs
        return minOf(seen, nowMs) - overlapMs
    }

    fun onEvents(events: List<AppEvent>) {
        val newest = events.maxOfOrNull { it.timeMs } ?: return
        newestSeen = maxOf(newestSeen ?: newest, newest)
    }
}
