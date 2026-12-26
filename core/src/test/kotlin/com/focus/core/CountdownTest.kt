package com.focus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CountdownTest {
    private val min = 60_000L
    private val wall = 1_800_000_000_000L
    private val start = Moment(elapsedMs = 500 * min, wallMs = wall, bootCount = 7)
    private val timer = Countdown.start(25, start)

    private fun later(minutes: Long, clockMovedBy: Long = 0) =
        Moment(start.elapsedMs + minutes * min, wall + (minutes + clockMovedBy) * min, 7)

    private fun afterRestart(minutesSinceStart: Long, clockMovedBy: Long = 0) =
        Moment(1 * min, wall + (minutesSinceStart + clockMovedBy) * min, 8)

    @Test fun countsDown() {
        assertEquals(25 * min, timer.remainingMs(start))
        assertEquals(15 * min, timer.remainingMs(later(10)))
        assertEquals(1, timer.remainingMs(Moment(start.elapsedMs + 25 * min - 1, wall, 7)))
    }

    @Test fun stopsAtZero() {
        assertEquals(0, timer.remainingMs(later(25)))
        assertEquals(0, timer.remainingMs(later(400)))
    }

    @Test fun changingTheClockDoesNothing() {
        assertEquals(15 * min, timer.remainingMs(later(10, clockMovedBy = 600)))
        assertEquals(15 * min, timer.remainingMs(later(10, clockMovedBy = -600)))
    }

    @Test fun carriesOnAfterARestart() {
        assertEquals(13 * min, timer.remainingMs(afterRestart(12)))
    }

    @Test fun endsIfTimeRanOutWhileThePhoneWasOff() {
        assertEquals(0, timer.remainingMs(afterRestart(40)))
    }

    @Test fun changingTheClockAndThenRestartingDoesNotEndIt() {
        // Focus notices the change while the phone is still on and re-saves the end time.
        val saved = timer.anchoredTo(later(10, clockMovedBy = 600))
        assertTrue(timer.shouldSave(saved))
        assertEquals(13 * min, saved.remainingMs(afterRestart(12, clockMovedBy = 600)))
    }

    @Test fun aClockSetBackBeforeRestartCannotAddTime() {
        val saved = timer.anchoredTo(later(10))
        assertEquals(15 * min, saved.remainingMs(afterRestart(12, clockMovedBy = -5000)))
    }

    @Test fun restartIsNoticedEvenIfTheBootCountIsMissing() {
        val noCount = Countdown.start(25, start.copy(bootCount = 0))
        assertEquals(13 * min, noCount.remainingMs(afterRestart(12).copy(bootCount = 0)))
    }

    @Test fun keepsCountingAfterTheRestartIsSaved() {
        val saved = timer.anchoredTo(afterRestart(12))
        val tenLater = Moment(11 * min, wall + 9999 * min, 8)
        assertEquals(3 * min, saved.remainingMs(tenLater))
    }

    @Test fun savesOnlyWhenUseful() {
        val soon = Moment(start.elapsedMs + 1_000, wall + 1_000, 7)
        assertFalse(timer.shouldSave(timer.anchoredTo(soon)))
        assertTrue(timer.shouldSave(timer.anchoredTo(later(1))))
        assertTrue(timer.shouldSave(timer.anchoredTo(afterRestart(12))))
    }

    @Test fun survivesSavingAndLoading() {
        assertEquals(timer, Countdown.decode(timer.encode()))
        assertNull(Countdown.decode(null))
        assertNull(Countdown.decode(""))
        assertNull(Countdown.decode("1|2|x"))
        assertNull(Countdown.decode("1|2|3"))
    }
}
