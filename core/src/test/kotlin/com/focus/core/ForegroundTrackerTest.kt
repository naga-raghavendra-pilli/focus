package com.focus.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ForegroundTrackerTest {
    private val tracker = ForegroundTracker()
    private val home = setOf("launcher")

    private fun on(pkg: String, t: Long, activity: String = "Main") =
        AppEvent(pkg, activity, EventKind.RESUMED, t)

    private fun off(pkg: String, t: Long, activity: String = "Main") =
        AppEvent(pkg, activity, EventKind.PAUSED, t)

    private fun feed(vararg events: AppEvent) = tracker.apply(events.toList(), home)
    private fun front() = tracker.inFront().keys

    @Test fun nothingIsInFrontAtFirst() = assertEquals(emptySet<String>(), front())

    @Test fun openingAnAppPutsItInFront() {
        feed(on("launcher", 1), off("launcher", 2), on("insta", 3))
        assertEquals(mapOf("insta" to 3L), tracker.inFront())
    }

    @Test fun goingHomeLeavesTheApp() {
        feed(on("insta", 1), off("insta", 2), on("launcher", 3))
        assertEquals(setOf("launcher"), front())
    }

    @Test fun goingHomeLeavesTheAppEvenIfPauseIsMissing() {
        feed(on("insta", 1), on("launcher", 2))
        assertEquals(setOf("launcher"), front())
    }

    @Test fun appStaysInFrontWhileThePhoneIsLocked() {
        feed(on("insta", 1), off("insta", 2))
        assertEquals(setOf("insta"), front())
    }

    @Test fun movingBetweenScreensOfOneAppKeepsIt() {
        feed(on("insta", 1, "Feed"), off("insta", 2, "Feed"), on("insta", 3, "Reels"))
        assertEquals(setOf("insta"), front())
    }

    @Test fun splitScreenCountsBothApps() {
        feed(on("insta", 1), on("chrome", 2))
        assertEquals(setOf("insta", "chrome"), front())
    }

    @Test fun readingTheSameEventsAgainChangesNothing() {
        val events = arrayOf(
            on("insta", 1), off("insta", 2), on("launcher", 3), off("launcher", 4), on("chrome", 5),
        )
        feed(*events)
        val before = tracker.inFront()
        for (from in events.indices) {
            feed(*events.copyOfRange(from, events.size))
            assertEquals(before, tracker.inFront())
        }
    }

    @Test fun restartForgetsEverything() {
        feed(on("insta", 1), AppEvent("android", "", EventKind.DEVICE_RESTART, 2))
        assertEquals(emptySet<String>(), front())
    }
}
