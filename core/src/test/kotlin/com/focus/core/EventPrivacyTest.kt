package com.focus.core

import org.junit.Assert.assertEquals
import org.junit.Test

class EventPrivacyTest {
    private val keep = setOf("insta", "launcher")
    private fun event(pkg: String, kind: EventKind, t: Long) = AppEvent(pkg, "$pkg.Main", kind, t)

    @Test fun unlistedAppLosesItsName() {
        val stripped = EventPrivacy.strip(event("bank", EventKind.RESUMED, 5), keep)
        assertEquals(AppEvent("other", "", EventKind.RESUMED, 5), stripped)
    }

    @Test fun listedAppKeepsItsName() {
        val e = event("insta", EventKind.RESUMED, 5)
        assertEquals(e, EventPrivacy.strip(e, keep))
    }

    @Test fun leavingForAnUnnamedAppStillCountsAsLeaving() {
        val tracker = ForegroundTracker()
        val events = listOf(
            event("insta", EventKind.RESUMED, 1),
            event("insta", EventKind.PAUSED, 2),
            event("bank", EventKind.RESUMED, 3),
            event("bank", EventKind.PAUSED, 4),
            event("maps", EventKind.RESUMED, 5),
        )
        tracker.apply(events.map { EventPrivacy.strip(it, keep) }, setOf("launcher"))
        assertEquals(setOf("other"), tracker.inFront().keys)
    }

    @Test fun listedAppIsStillSeenBesideAnUnnamedOne() {
        val tracker = ForegroundTracker()
        val events = listOf(event("insta", EventKind.RESUMED, 1), event("bank", EventKind.RESUMED, 2))
        tracker.apply(events.map { EventPrivacy.strip(it, keep) })
        assertEquals(setOf("insta", "other"), tracker.inFront().keys)
    }
}
