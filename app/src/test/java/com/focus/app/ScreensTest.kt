package com.focus.app

import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.focus.core.AllowedHours
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws every screen, so a crash fails the build, and saves pictures for a person to look at. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-420dpi")
class ScreensTest {
    private val apps = listOf(
        InstalledApp("a", "Instagram"), InstalledApp("b", "YouTube"), InstalledApp("c", "Facebook"),
        InstalledApp("d", "Snapchat"), InstalledApp("e", "Chess"),
    )
    private val hours = AllowedHours(true, 18 * 60, 21 * 60)
    private val allOn = Permissions(true, true, true, true)

    private fun draw(name: String, content: @Composable () -> Unit) =
        captureRoboImage("build/screens/$name.png") { FocusTheme(content) }

    @Composable
    private fun Home(trouble: Trouble? = null, onPass: Boolean = false, left: Int = 22, open: Int? = null) = HomeScreen(
        trouble, apps.take(3), left, 30, hours, open, {}, {}, {}, { _, _ -> }, startOnPass = onPass,
    )

    @Test fun setup() = draw("01-setup") { SetupScreen(Permissions(true, false, true, false), {}, {}) }
    @Test fun homeStudy() = draw("02-home-study") { Home() }
    @Test fun homePass() = draw("03-home-pass") { Home(onPass = true, open = 14) }
    @Test fun homeTrouble() = draw("04-home-trouble") { Home(Trouble.STOPPED) }
    @Test fun homeClosed() = draw("05-home-closed") { Home(onPass = true, open = 0) }
    @Test fun blockList() = draw("06-block-list") {
        BlockListScreen(apps, setOf("a", "b"), true, 30, hours, {}, { _, _ -> }, {}, {}, {}, { _, _ -> })
    }
    @Test fun studying() = draw("07-study") { StudyScreen(Showing("18:24", 0.73f, false)) {} }
    @Test fun endEarlyWait() = draw("08-end-early-wait") { EndEarlyScreen(42_000, {}, {}) }
    @Test fun endEarlyType() = draw("09-end-early-type") { EndEarlyScreen(0, {}, {}) }
    @Test fun sessionDone() = draw("10-session-done") { SessionDoneScreen(25, 75) {} }
    @Test fun pass() = draw("11-pass") { PassScreen("Instagram", Showing("3:12", 0.64f, false)) {} }
    @Test fun passLastMinute() = draw("12-pass-last-minute") { PassScreen("Instagram", Showing("0:41", 0.14f, true)) {} }
    @Test fun blocked() = draw("13-block") { BlockScreen("Instagram? Locked up.") {} }

    @Test
    @Config(qualifiers = "w320dp-h568dp-320dpi")
    fun smallPhone() = draw("14-small-phone") { Home() }

    @Test fun moods() = draw("00-moods") {
        Column(Modifier.background(Night.Background)) {
            Mood.entries.chunked(3).forEach { row -> Row { row.forEach { Silas(it, 180.dp) } } }
        }
    }

    @Test fun coverShowsAndHidesOverOtherApps() {
        val cover = Cover(RuntimeEnvironment.getApplication()) {}
        repeat(3) {
            assertTrue(cover.show("a", "Instagram? Locked up."))
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals("a", cover.coveredApp)
            cover.hide()
            shadowOf(Looper.getMainLooper()).idle()
            assertNull(cover.coveredApp)
        }
    }

    @Test fun warnings() {
        assertEquals(Trouble.PERMISSION, troubleWith(allOn.copy(overlay = false), true, true))
        assertEquals(Trouble.OFF, troubleWith(allOn, false, false))
        assertEquals(Trouble.STOPPED, troubleWith(allOn, true, false))
        assertEquals(Trouble.MINOR, troubleWith(allOn.copy(battery = false), true, true))
        assertNull(troubleWith(allOn, true, true))
    }
}
