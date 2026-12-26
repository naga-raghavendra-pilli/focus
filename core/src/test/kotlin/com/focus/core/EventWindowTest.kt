package com.focus.core

import org.junit.Assert.assertEquals
import org.junit.Test

class EventWindowTest {
    private val window = EventWindow(firstLookBackMs = 10_000, overlapMs = 2_000)
    private fun seen(t: Long) = window.onEvents(listOf(AppEvent("a", "b", EventKind.RESUMED, t)))

    @Test fun firstQueryLooksFarBack() = assertEquals(90_000, window.startFor(100_000))

    @Test fun laterQueriesOverlapTheNewestEvent() {
        seen(100_000)
        assertEquals(98_000, window.startFor(500_000))
    }

    @Test fun movingTheClockBackDoesNotBlindIt() {
        seen(100_000)
        assertEquals(48_000, window.startFor(50_000))
        seen(51_000)
        assertEquals(49_000, window.startFor(52_000))
    }

    @Test fun noEventsKeepsThePosition() {
        seen(100_000)
        window.onEvents(emptyList())
        assertEquals(98_000, window.startFor(101_000))
    }
}
