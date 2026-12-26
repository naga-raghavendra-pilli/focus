package com.focus.app

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import com.focus.core.Countdown
import com.focus.core.Moment
import com.focus.core.StudyRules
import java.util.concurrent.Executors

/** The one study timer. Used by both the service and the screen, so either can settle it. */
object StudyTimer {
    private val background = Executors.newSingleThreadExecutor()
    private var finishingId: Long? = null

    fun now(context: Context) = Moment(
        SystemClock.elapsedRealtime(),
        System.currentTimeMillis(),
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0),
    )

    @Synchronized
    fun start(context: Context, minutes: Int) {
        if (sync(context) != null) return
        val store = Store(context)
        store.studyTimer = Countdown.start(StudyRules.clampMinutes(minutes), now(context))
        store.blockingOn = true
        BlockService.start(context)
    }

    /** Brings the saved timer up to date. Returns null if none is running. */
    @Synchronized
    fun sync(context: Context): Countdown? {
        val store = Store(context)
        val saved = store.studyTimer ?: return null
        if (saved.id == finishingId) return null
        val current = saved.anchoredTo(now(context))
        if (current.remainingMs(now(context)) == 0L) {
            finish(context, saved, completed = true)
            return null
        }
        if (saved.shouldSave(current)) store.studyTimer = current
        return current
    }

    @Synchronized
    fun endEarly(context: Context) {
        sync(context)?.let { finish(context, it, completed = false) }
    }

    private fun finish(context: Context, timer: Countdown, completed: Boolean) {
        val app = context.applicationContext
        finishingId = timer.id
        val studied = if (completed) timer.totalMs else timer.totalMs - timer.remainingMs(now(app))
        val session = StudySession(
            timer.id, System.currentTimeMillis(), timer.totalMs, studied, completed,
        )
        background.execute {
            try {
                // Save first, then clear: a crash in between only repeats the save.
                FocusDatabase.get(app).sessions().save(session)
                synchronized(this) {
                    val store = Store(app)
                    if (store.studyTimer?.id == timer.id) store.studyTimer = null
                }
                if (completed) Notices.sessionDone(app, timer.totalMs / 60_000)
            } catch (e: RuntimeException) {
                Log.e("Focus", "Could not save the session", e)
            }
        }
    }
}
