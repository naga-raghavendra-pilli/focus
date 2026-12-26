package com.focus.app

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.focus.core.AllowedHours
import com.focus.core.PassRules
import com.focus.core.StudyRules
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** A countdown as a screen shows it. */
data class Showing(val clock: String, val fraction: Float, val lastMinute: Boolean)

/** What the screens show. Refreshed twice a second while Focus is open. */
class FocusState(private val context: Context) {
    private val store = Store(context)

    var permissions by mutableStateOf(Phone.permissions(context)); private set
    var serviceRunning by mutableStateOf(BlockService.running); private set
    var blockingOn by mutableStateOf(store.blockingOn); private set
    var study by mutableStateOf<Showing?>(null); private set
    var pass by mutableStateOf<Showing?>(null); private set
    var passName by mutableStateOf(""); private set
    var finishedMinutes by mutableStateOf(store.finishedMinutes); private set
    var blockList by mutableStateOf(store.blockList); private set
    var dailyLimit by mutableStateOf(store.dailyLimit); private set
    var hours by mutableStateOf(store.hours); private set
    var hoursOpen by mutableStateOf<Int?>(null); private set
    /** Null until first read. */
    var passUsedMs by mutableStateOf<Long?>(null); private set
    var studiedTodayMs by mutableStateOf(0L); private set
    var apps by mutableStateOf<List<InstalledApp>?>(null); private set

    val minutesLeft get() = PassRules.minutesLeft(dailyLimit, passUsedMs ?: 0)

    init {
        refresh()
    }

    suspend fun keepFresh() {
        apps = withContext(Dispatchers.IO) { Phone.installedApps(context) }
        var turn = 0
        while (true) {
            refresh()
            if (turn++ % 2 == 0) readHistory()
            delay(500)
        }
    }

    suspend fun readHistory() = withContext(Dispatchers.IO) {
        val database = FocusDatabase.get(context)
        passUsedMs = database.passUsedTodayMs()
        studiedTodayMs = database.studiedTodayMs()
    }

    fun refresh() {
        val now = Timers.now(context)
        permissions = Phone.permissions(context)
        serviceRunning = BlockService.running
        blockingOn = store.blockingOn
        finishedMinutes = store.finishedMinutes
        hoursOpen = store.hours.minutesOpen(LocalTime.now().toSecondOfDay())
        study = Timers.study(context)?.let { showing(it.remainingMs(now), it.totalMs) }
        val running = Timers.pass(context)
        if (running != null && pass == null) passName = Phone.label(context, running.app)
        pass = running?.timer?.let { showing(it.remainingMs(now), it.totalMs) }
    }

    private fun showing(left: Long, total: Long) =
        Showing(StudyRules.clock(left), left / total.toFloat(), left <= PassRules.WARN_AT_MS)

    fun startStudy(minutes: Int) {
        Timers.startStudy(context, minutes)
        refresh()
    }

    fun endStudyEarly(openedAt: Long, typed: String) {
        Timers.endStudyEarly(context, openedAt, typed)
        refresh()
    }

    suspend fun startPass(app: String, minutes: Int) {
        withContext(Dispatchers.IO) { Timers.startPass(context, app, minutes) }
        refresh()
    }

    fun finishPass() {
        Timers.finishPass(context)
        refresh()
    }

    fun closeSessionDone() {
        store.finishedMinutes = 0
        refresh()
    }

    fun setBlocking(on: Boolean) {
        store.blockingOn = on
        if (on) BlockService.start(context) else BlockService.stop(context)
        refresh()
    }

    fun setBlocked(app: String, blocked: Boolean) {
        blockList = if (blocked) blockList + app else blockList - app
        store.blockList = blockList
    }

    fun changeLimit(minutes: Int) {
        store.dailyLimit = minutes
        dailyLimit = store.dailyLimit
    }

    fun changeHours(value: AllowedHours) {
        store.hours = value
        hours = value
        refresh()
    }

    fun elapsed(): Long = SystemClock.elapsedRealtime()
}
