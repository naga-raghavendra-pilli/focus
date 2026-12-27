package com.focus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverHoldTest {
    private val home = setOf("launcher")
    private val hold = CoverHold(holdMs = 5_000)

    private fun insta(at: Long) = hold.update("insta", setOf("insta"), home, at)
    private fun launcher(at: Long) = hold.update(null, home, home, at)

    @Test fun staysForAWhileAfterTheAppIsSentAway() {
        assertEquals("insta", insta(0))
        assertFalse(hold.overHome)
        assertEquals("insta", launcher(1_000))
        assertTrue(hold.overHome)
        assertEquals("insta", launcher(5_999))
        assertNull(launcher(6_000))
        assertNull(launcher(7_000))
    }

    @Test fun staysAsLongAsTheAppIsInFront() {
        for (second in 0L..60L) assertEquals("insta", insta(second * 1_000))
    }

    @Test fun goHomeRemovesItOnceTheAppIsLeft() {
        insta(0)
        hold.dismiss()
        assertEquals("insta", insta(500))
        assertNull(launcher(1_000))
    }

    @Test fun goHomeRemovesItAtOnceOverTheHomeScreen() {
        insta(0)
        launcher(1_000)
        hold.dismiss()
        assertNull(launcher(1_100))
    }

    @Test fun anotherAppIsNotCovered() {
        insta(0)
        launcher(1_000)
        assertNull(hold.update(null, setOf("other"), home, 2_000))
        assertNull(launcher(3_000))
    }

    @Test fun openingTheAppAgainCoversItAgain() {
        insta(0)
        launcher(1_000)
        hold.dismiss()
        assertEquals("insta", insta(1_500))
        // The earlier tap belongs to the earlier attempt.
        assertEquals("insta", launcher(2_000))
        assertEquals("insta", launcher(6_999))
        assertNull(launcher(7_000))
    }

    @Test fun nothingCoveredMeansNothingToHold() = assertNull(launcher(0))
}
