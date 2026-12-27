package com.focus.app

import android.app.AppOpsManager
import android.app.Application
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.os.Looper
import android.os.Process
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

/** Runs the real service against a pretend phone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BlockServiceTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val insta = "com.instagram.android"
    private val launcher = "com.example.launcher"
    private lateinit var service: ServiceController<BlockService>

    @Before fun setUp() {
        ShadowSettings.setCanDrawOverlays(true)
        shadowOf(app.getSystemService(AppOpsManager::class.java)).setMode(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName,
            AppOpsManager.MODE_ALLOWED,
        )
        val home = ComponentName(launcher, "$launcher.Home")
        shadowOf(app.packageManager).addActivityIfNotPresent(home)
        shadowOf(app.packageManager).addIntentFilterForActivity(
            home,
            IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addCategory(Intent.CATEGORY_DEFAULT)
            },
        )
        Store(app).blockList = setOf(insta)
        Store(app).blockingOn = true
        service = Robolectric.buildService(BlockService::class.java)
    }

    @After fun tearDown() {
        service.destroy()
    }

    @Test fun blockedAppIsSentHomeSoItsVideoStops() {
        open(insta)
        service.create().startCommand(0, 1)
        pass(0)
        assertEquals(insta, covered())
        val sent = nextStarted()
        assertNotNull("The app was only covered, not sent away", sent)
        assertEquals(Intent.ACTION_MAIN, sent!!.action)
        assertTrue(sent.hasCategory(Intent.CATEGORY_HOME))
    }

    @Test fun keepsSendingItHomeUntilItHasGone() {
        open(insta)
        service.create().startCommand(0, 1)
        pass(0)
        while (nextStarted() != null) Unit
        pass(1)
        assertNotNull(nextStarted())
        leaveFor(launcher)
        pass(1)
        while (nextStarted() != null) Unit
        pass(1)
        assertNull(nextStarted())
    }

    @Test fun coverStaysBrieflyOverTheHomeScreen() {
        open(insta)
        service.create().startCommand(0, 1)
        pass(0)
        leaveFor(launcher)
        pass(2)
        assertEquals(insta, covered())
        pass(6)
        assertNull(covered())
    }

    @Test fun homeGestureRemovesTheCover() {
        open(insta)
        service.create().startCommand(0, 1)
        pass(0)
        leaveFor(launcher)
        pass(2)
        assertEquals(insta, covered())
        app.sendBroadcast(Intent("android.intent.action.CLOSE_SYSTEM_DIALOGS").putExtra("reason", "homekey"))
        pass(0)
        assertNull(covered())
    }

    @Test fun unlistedAppIsNotTouched() {
        open("com.example.maps")
        service.create().startCommand(0, 1)
        pass(2)
        assertNull(covered())
        assertNull(nextStarted())
    }

    private fun covered(): String? {
        val field = BlockService::class.java.getDeclaredField("cover").apply { isAccessible = true }
        return (field.get(service.get()) as Cover).coveredApp
    }

    private fun nextStarted(): Intent? = shadowOf(app).nextStartedActivity

    private fun pass(seconds: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))

    private fun open(name: String) = event(name, UsageEvents.Event.ACTIVITY_RESUMED)

    private fun leaveFor(name: String) {
        event(insta, UsageEvents.Event.ACTIVITY_PAUSED)
        open(name)
    }

    private fun event(name: String, type: Int) =
        shadowOf(app.getSystemService(UsageStatsManager::class.java))
            .addEvent(name, System.currentTimeMillis(), type)
}
