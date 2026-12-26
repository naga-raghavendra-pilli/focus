package com.focus.core

import org.junit.Assert.assertEquals
import org.junit.Test

class StudyRulesTest {
    @Test fun minutesStayInRange() {
        assertEquals(5, StudyRules.clampMinutes(0))
        assertEquals(37, StudyRules.clampMinutes(37))
        assertEquals(90, StudyRules.clampMinutes(200))
    }

    @Test fun clockRoundsUp() {
        assertEquals("25:00", StudyRules.clock(25 * 60_000L))
        assertEquals("0:01", StudyRules.clock(1))
        assertEquals("0:00", StudyRules.clock(0))
        assertEquals("0:00", StudyRules.clock(-5))
        assertEquals("90:00", StudyRules.clock(90 * 60_000L))
    }
}
