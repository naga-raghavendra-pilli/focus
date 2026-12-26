package com.focus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PassRulesTest {
    private val min = 60_000L
    private val dayStart = 1_000_000 * min
    private val dayEnd = dayStart + 24 * 60 * min
    private fun used(vararg uses: PassUse) = PassRules.usedWithin(uses.toList(), dayStart, dayEnd)

    @Test fun addsUpAllPassesOfTheDay() =
        assertEquals(12 * min, used(PassUse(dayStart + 60 * min, 5 * min), PassUse(dayStart + 90 * min, 7 * min)))

    @Test fun yesterdayDoesNotCount() = assertEquals(0, used(PassUse(dayStart, 15 * min)))

    @Test fun passOverMidnightIsSplit() {
        val pass = PassUse(dayStart + 10 * min, 15 * min)
        assertEquals(10 * min, used(pass))
        assertEquals(5 * min, PassRules.usedWithin(listOf(pass), dayStart - 24 * 60 * min, dayStart))
    }

    @Test fun tomorrowDoesNotCount() = assertEquals(0, used(PassUse(dayEnd + 60 * min, 5 * min)))

    @Test fun finishingEarlySavesTheRest() {
        assertEquals(28, PassRules.minutesLeft(30, 2 * min))
        assertEquals(27, PassRules.minutesLeft(30, 2 * min + 1))
    }

    @Test fun nothingLeftIsZeroNotNegative() {
        assertEquals(0, PassRules.minutesLeft(30, 30 * min))
        assertEquals(0, PassRules.minutesLeft(5, 30 * min))
    }

    @Test fun startsOnlyWithinTheLimit() {
        assertTrue(PassRules.canStart(10, 10, studying = false, passRunning = false))
        assertFalse(PassRules.canStart(11, 10, studying = false, passRunning = false))
        assertFalse(PassRules.canStart(0, 10, studying = false, passRunning = false))
        assertFalse(PassRules.canStart(1, 0, studying = false, passRunning = false))
    }

    @Test fun noPassWhileStudyingOrDuringAnotherPass() {
        assertFalse(PassRules.canStart(5, 30, studying = true, passRunning = false))
        assertFalse(PassRules.canStart(5, 30, studying = false, passRunning = true))
    }

    @Test fun warnsOnceAtOneMinute() {
        assertFalse(PassRules.shouldWarn(5 * min, min + 1, alreadyWarned = false))
        assertTrue(PassRules.shouldWarn(5 * min, min, alreadyWarned = false))
        assertTrue(PassRules.shouldWarn(5 * min, 1, alreadyWarned = false))
        assertFalse(PassRules.shouldWarn(5 * min, 30_000, alreadyWarned = true))
        assertFalse(PassRules.shouldWarn(5 * min, 0, alreadyWarned = false))
    }

    @Test fun aOneMinutePassHasNoWarning() =
        assertFalse(PassRules.shouldWarn(min, min, alreadyWarned = false))

    @Test fun looksAgainExactlyAtTheWarningAndTheEnd() {
        assertEquals(1_000, PassRules.nextLookIn(null, 1_000))
        assertEquals(1_000, PassRules.nextLookIn(5 * min, 1_000))
        assertEquals(300, PassRules.nextLookIn(min + 300, 1_000))
        assertEquals(1_000, PassRules.nextLookIn(min, 1_000))
        assertEquals(200, PassRules.nextLookIn(200, 1_000))
        assertEquals(1, PassRules.nextLookIn(0, 1_000))
    }

    @Test fun limitStaysInRange() {
        assertEquals(5, PassRules.clampLimit(1))
        assertEquals(120, PassRules.clampLimit(500))
    }
}
