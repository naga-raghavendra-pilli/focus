package com.focus.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.focus.core.EarlyExit
import kotlinx.coroutines.launch

private enum class Page { HOME, SETUP, BLOCK_LIST, END_EARLY }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { FocusTheme { FocusApp() } }
    }

    @Composable
    private fun FocusApp() {
        val state = remember { FocusState(applicationContext) }
        val scope = rememberCoroutineScope()
        var page by rememberSaveable {
            mutableStateOf(if (state.permissions.canBlock) Page.HOME else Page.SETUP)
        }
        var endOpenedAt by rememberSaveable { mutableLongStateOf(0L) }

        LaunchedEffect(Unit) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { state.keepFresh() }
        }

        val study = state.study
        val pass = state.pass
        // Only these screens have a light background.
        val light = study == null && (pass != null || page == Page.BLOCK_LIST)
        SideEffect {
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = light
                isAppearanceLightNavigationBars = light
            }
        }

        when {
            study != null && page == Page.END_EARLY -> {
                BackHandler { page = Page.HOME }
                EndEarlyScreen(
                    waitLeftMs = EarlyExit.waitLeftMs(endOpenedAt, state.elapsed()),
                    onKeep = { page = Page.HOME },
                    onEnd = {
                        state.endStudyEarly(endOpenedAt, it)
                        page = Page.HOME
                    },
                )
            }
            study != null -> StudyScreen(study) {
                endOpenedAt = state.elapsed()
                page = Page.END_EARLY
            }
            pass != null -> PassScreen(state.passName, pass, state::finishPass)
            state.finishedMinutes > 0 -> SessionDoneScreen(
                state.finishedMinutes, state.studiedTodayMs / 60_000,
            ) {
                page = Page.HOME
                state.closeSessionDone()
            }
            page == Page.SETUP -> {
                if (state.permissions.canBlock) BackHandler { page = Page.HOME }
                SetupScreen(state.permissions, ::fix) {
                    state.setBlocking(true)
                    page = Page.HOME
                }
            }
            page == Page.BLOCK_LIST -> {
                BackHandler { page = Page.HOME }
                BlockListScreen(
                    state.apps, state.blockList, state.blockingOn, state.dailyLimit, state.hours,
                    onBack = { page = Page.HOME },
                    onBlocked = state::setBlocked,
                    onBlocking = state::setBlocking,
                    onLimit = state::changeLimit,
                    onHours = state::changeHours,
                    onPickTime = ::pickTime,
                )
            }
            else -> HomeScreen(
                trouble = troubleWith(state.permissions, state.blockingOn, state.serviceRunning),
                apps = state.apps.orEmpty().filter { it.packageName in state.blockList },
                minutesLeft = state.minutesLeft,
                dailyLimit = state.dailyLimit,
                hours = state.hours,
                hoursOpen = state.hoursOpen,
                onTrouble = {
                    when (it) {
                        Trouble.PERMISSION, Trouble.MINOR -> page = Page.SETUP
                        Trouble.STOPPED, Trouble.OFF -> state.setBlocking(true)
                    }
                },
                onBlockList = { page = Page.BLOCK_LIST },
                onStudy = state::startStudy,
                onPass = { app, minutes -> scope.launch { state.startPass(app, minutes) } },
            )
        }
    }

    private fun pickTime(minuteOfDay: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(
            this, { _, hour, minute -> onPicked(hour * 60 + minute) },
            minuteOfDay / 60, minuteOfDay % 60, DateFormat.is24HourFormat(this),
        ).show()
    }

    @SuppressLint("BatteryLife") // Personal app; blocking has to survive long idle periods.
    private fun fix(permission: Permission) = when (permission) {
        Permission.USAGE -> openSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        Permission.OVERLAY -> openSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        Permission.BATTERY -> openSettings(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
        Permission.NOTIFICATIONS -> askNotifications()
    }

    private fun askNotifications() {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val prefs = getPreferences(MODE_PRIVATE)
        // After a refusal Android stops showing its dialog, so go to the settings page instead.
        val canAsk = !prefs.getBoolean("askedNotifications", false) ||
            shouldShowRequestPermissionRationale(permission)
        if (Build.VERSION.SDK_INT >= 33 && canAsk) {
            prefs.edit().putBoolean("askedNotifications", true).apply()
            requestPermissions(arrayOf(permission), 1)
        } else {
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            )
        }
    }

    /** Some phones lack the per-app page, so fall back to the general one, then to app info. */
    private fun openSettings(action: String) {
        val app = Uri.parse("package:$packageName")
        val attempts = listOf(
            Intent(action, app),
            Intent(action),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app),
        )
        for (intent in attempts) {
            try {
                startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                continue
            }
        }
    }
}
