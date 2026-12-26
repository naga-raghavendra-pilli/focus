package com.focus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BlockPolicyTest {
    private val list = setOf("insta", "dialer")
    private val never = setOf("dialer", "focus")

    @Test fun listedAppIsCovered() =
        assertEquals("insta", BlockPolicy.appToCover(setOf("insta"), list, never))

    @Test fun unlistedAppIsLeftAlone() =
        assertNull(BlockPolicy.appToCover(setOf("maps"), list, never))

    @Test fun protectedAppIsNeverCoveredEvenIfListed() =
        assertNull(BlockPolicy.appToCover(setOf("dialer"), list, never))

    @Test fun listedAppIsCoveredInSplitScreen() =
        assertEquals("insta", BlockPolicy.appToCover(setOf("maps", "insta"), list, never))

    @Test fun passOpensOnlyItsOwnApp() {
        val both = setOf("insta", "tube")
        assertNull(BlockPolicy.appToCover(setOf("insta"), both, never, openByPass = "insta"))
        assertEquals("tube", BlockPolicy.appToCover(setOf("tube"), both, never, openByPass = "insta"))
        assertEquals("tube", BlockPolicy.appToCover(both, both, never, openByPass = "insta"))
    }

    @Test fun nothingInFrontMeansNoCover() =
        assertNull(BlockPolicy.appToCover(emptySet(), list, never))
}
