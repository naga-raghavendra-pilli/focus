package com.focus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AllowedHoursTest {
    private fun at(hour: Int, minute: Int = 0, second: Int = 0) = (hour * 60 + minute) * 60 + second
    private val evening = AllowedHours(true, 18 * 60, 21 * 60)
    private val overnight = AllowedHours(true, 22 * 60, 1 * 60)

    @Test fun offMeansNoRestriction() = assertNull(evening.copy(on = false).minutesOpen(at(3)))
    @Test fun sameStartAndEndMeansNoRestriction() = assertNull(AllowedHours(true, 60, 60).minutesOpen(at(3)))

    @Test fun closedOutsideTheHours() {
        assertEquals(0, evening.minutesOpen(at(17, 59, 59)))
        assertEquals(0, evening.minutesOpen(at(21)))
    }

    @Test fun countsDownToClosing() {
        assertEquals(180, evening.minutesOpen(at(18)))
        assertEquals(10, evening.minutesOpen(at(20, 50)))
        assertEquals(9, evening.minutesOpen(at(20, 50, 1)))
        assertEquals(0, evening.minutesOpen(at(20, 59, 30)))
    }

    @Test fun worksOverMidnight() {
        assertEquals(120, overnight.minutesOpen(at(23)))
        assertEquals(30, overnight.minutesOpen(at(0, 30)))
        assertEquals(0, overnight.minutesOpen(at(1)))
        assertEquals(0, overnight.minutesOpen(at(12)))
    }

    @Test fun passCannotRunPastClosing() {
        assertEquals(9, PassRules.available(30, evening.minutesOpen(at(20, 50, 1))))
        assertEquals(30, PassRules.available(30, evening.minutesOpen(at(18))))
        assertEquals(30, PassRules.available(30, null))
    }

    @Test fun labels() = assertEquals("07:05", AllowedHours.label(425))
}

class EarlyExitTest {
    @Test fun needsTheFullWait() {
        assertFalse(EarlyExit.allows(1_000, 60_999, EarlyExit.PHRASE))
        assertTrue(EarlyExit.allows(1_000, 61_000, EarlyExit.PHRASE))
    }

    @Test fun needsTheWholeSentence() {
        assertFalse(EarlyExit.allows(0, 60_000, "I choose to"))
        assertFalse(EarlyExit.allows(0, 60_000, ""))
        assertTrue(EarlyExit.allows(0, 60_000, " i choose to stop "))
    }

    @Test fun waitNeverExceedsAMinute() {
        assertEquals(60_000, EarlyExit.waitLeftMs(5_000, 1_000))
        assertEquals(0, EarlyExit.waitLeftMs(0, 999_999))
    }
}

class DialTest {
    @Test fun degreesGoClockwiseFromTheTop() {
        assertEquals(0f, Dial.degrees(0f, -1f), 0.01f)
        assertEquals(90f, Dial.degrees(1f, 0f), 0.01f)
        assertEquals(180f, Dial.degrees(0f, 1f), 0.01f)
        assertEquals(270f, Dial.degrees(-1f, 0f), 0.01f)
    }

    @Test fun turnsIntoMinutes() {
        assertEquals(45, Dial.minutesAt(180f, 5, 90))
        assertEquals(5, Dial.minutesAt(2f, 5, 90))
        assertEquals(90, Dial.minutesAt(359f, 5, 90))
    }

    @Test fun draggingPastTheTopStopsThere() {
        assertEquals(90, Dial.minutesAt(4f, 5, 90, previous = 88))
        assertEquals(5, Dial.minutesAt(356f, 5, 90, previous = 6))
        assertEquals(50, Dial.minutesAt(200f, 5, 90, previous = 48))
    }

    @Test fun oneMinuteDialIsAlwaysOne() = assertEquals(1, Dial.minutesAt(123f, 1, 1, previous = 1))
}
