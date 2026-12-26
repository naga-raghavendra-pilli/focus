package com.focus.app

import android.database.sqlite.SQLiteDatabase
import android.os.SystemClock
import java.time.Duration
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StorageTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val insta = "com.instagram.android"

    private fun <T> offMain(work: () -> T): T {
        val thread = Executors.newSingleThreadExecutor()
        try {
            return thread.submit(Callable { work() }).get()
        } finally {
            thread.shutdown()
        }
    }

    private fun startPass(minutes: Int, app: String = insta) =
        offMain { Timers.startPass(context, app, minutes) }

    private fun savedPasses(): List<PassSession> {
        Timers.awaitSaved()
        return offMain { FocusDatabase.get(context).passes().endedAfter(0) }
    }

    @After fun closeDatabase() {
        Timers.awaitSaved()
        FocusDatabase.close()
    }

    @Test fun updatingFromStepTwoKeepsStudyHistory() {
        val file = context.getDatabasePath("focus.db")
        file.parentFile!!.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use {
            it.execSQL(
                "CREATE TABLE `study_sessions` (`id` INTEGER NOT NULL, `endedAtMs` INTEGER NOT NULL, " +
                    "`plannedMs` INTEGER NOT NULL, `studiedMs` INTEGER NOT NULL, " +
                    "`completed` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            it.execSQL("INSERT INTO study_sessions VALUES (1, 1000, 300000, 300000, 1)")
            it.version = 1
        }
        assertEquals(300_000L, offMain { FocusDatabase.get(context).sessions().studiedSince(0) })
        assertTrue(savedPasses().isEmpty())
    }

    @Test fun onlyOnePassRunsAndUnusedTimeIsKept() {
        assertTrue(startPass(10))
        assertEquals(insta, Timers.pass(context)?.app)
        assertFalse(startPass(5))

        ShadowSystemClock.advanceBy(Duration.ofMinutes(6))
        Timers.finishPass(context)
        assertNull(Timers.pass(context))
        val used = savedPasses().single().usedMs
        assertTrue("used $used", used in 360_000L..365_000L)
    }

    @Test fun passEndsByItselfAndIsSavedOnce() {
        assertTrue(startPass(5))
        ShadowSystemClock.advanceBy(Duration.ofMinutes(5))
        assertNull(Timers.pass(context))
        assertNull(Timers.pass(context))
        assertEquals(300_000L, savedPasses().single().usedMs)
        assertNull(Store(context).passTimer)
    }

    @Test fun passIsRefusedOverTheLimitOrForAnUnlistedApp() {
        Store(context).dailyLimit = 5
        assertFalse(startPass(6))
        assertFalse(startPass(5, app = "com.example.unlisted"))
        assertTrue(startPass(5))
    }

    @Test fun studyingEndsThePassAndRefusesNewOnes() {
        assertTrue(startPass(10))
        Timers.startStudy(context, 25)
        assertNull(Timers.pass(context))
        assertNotNull(Timers.study(context))
        assertFalse(startPass(5))

        val askedAt = SystemClock.elapsedRealtime()
        assertFalse(Timers.endStudyEarly(context, askedAt, "I choose to stop"))
        ShadowSystemClock.advanceBy(Duration.ofSeconds(60))
        assertFalse(Timers.endStudyEarly(context, askedAt, "stop"))
        assertNotNull(Timers.study(context))
        assertTrue(Timers.endStudyEarly(context, askedAt, "I choose to stop"))
        assertNull(Timers.study(context))
        Timers.awaitSaved()
        assertEquals(0L, Store(context).finishedMinutes)
    }

    @Test fun finishedStudyWaitsToBeShown() {
        Timers.startStudy(context, 25)
        ShadowSystemClock.advanceBy(Duration.ofMinutes(25))
        assertNull(Timers.study(context))
        Timers.awaitSaved()
        assertEquals(25L, Store(context).finishedMinutes)
    }

    @Test fun warnsOnce() {
        assertTrue(startPass(5))
        assertFalse(Timers.takeWarning(context, Timers.pass(context)!!))
        ShadowSystemClock.advanceBy(Duration.ofSeconds(241))
        assertTrue(Timers.takeWarning(context, Timers.pass(context)!!))
        assertFalse(Timers.takeWarning(context, Timers.pass(context)!!))
        assertTrue(SystemClock.elapsedRealtime() > 0)
    }
}
