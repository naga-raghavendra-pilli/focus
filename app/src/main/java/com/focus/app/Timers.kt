package com.focus.app

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import com.focus.core.Countdown
import com.focus.core.EarlyExit
import com.focus.core.Moment
import com.focus.core.PassRules
import com.focus.core.StudyRules
import java.time.LocalTime
import java.util.concurrent.Callable
import java.util.concurrent.Executors

data class RunningPass(val app: String, val timer: Countdown)

/**
 * The study timer and the timed pass. At most one of them runs.
 * Both the service and the screen use this, so either can settle a timer that has ended.
 */
object Timers {
    private val background = Executors.newSingleThreadExecutor()
    private val finishing = HashSet<String>()

    fun now(context: Context) = Moment(
        SystemClock.elapsedRealtime(),
        System.currentTimeMillis(),
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0),
    )

    // Study

    @Synchronized
    fun startStudy(context: Context, minutes: Int) {
        if (study(context) != null) return
        finishPass(context) // Unused pass minutes are kept.
        val store = Store(context)
        store.finishedMinutes = 0
        store.studyTimer = Countdown.start(StudyRules.clampMinutes(minutes), now(context))
        store.blockingOn = true
        BlockService.start(context)
    }

    /** The running study timer, brought up to date, or null. */
    @Synchronized
    fun study(context: Context): Countdown? {
        val store = Store(context)
        val saved = store.studyTimer ?: return null
        return settle(context, "study", saved, { store.studyTimer = it }) { endStudy(context, saved, true) }
    }

    /** Ends the session only after the full wait and the typed sentence. */
    @Synchronized
    fun endStudyEarly(context: Context, askedAtElapsedMs: Long, typed: String): Boolean {
        if (!EarlyExit.allows(askedAtElapsedMs, SystemClock.elapsedRealtime(), typed)) return false
        study(context)?.let { endStudy(context, it, completed = false) }
        return true
    }

    private fun endStudy(context: Context, timer: Countdown, completed: Boolean) =
        finish(context, "study", timer, completed) { app, endedAt, used ->
            FocusDatabase.get(app).sessions()
                .save(StudySession(timer.id, endedAt, timer.totalMs, used, completed))
            synchronized(this) {
                val store = Store(app)
                if (store.studyTimer?.id == timer.id) {
                    store.studyTimer = null
                    if (completed) store.finishedMinutes = timer.totalMs / 60_000
                }
            }
            if (completed) Notices.sessionDone(app, timer.totalMs / 60_000)
        }

    // Timed pass

    /** Call off the main thread. Returns false if the rules do not allow this pass. */
    fun startPass(context: Context, packageName: String, minutes: Int): Boolean =
        // Queued behind any pass still being saved, so its minutes are counted.
        background.submit(
            Callable {
                synchronized(this) {
                    val store = Store(context)
                    val left = PassRules.available(
                        PassRules.minutesLeft(store.dailyLimit, FocusDatabase.get(context).passUsedTodayMs()),
                        store.hours.minutesOpen(LocalTime.now().toSecondOfDay()),
                    )
                    val allowed = packageName in store.blockList &&
                        PassRules.canStart(minutes, left, study(context) != null, pass(context) != null)
                    if (allowed) {
                        store.savePass(packageName, Countdown.start(minutes, now(context)))
                        store.blockingOn = true
                        BlockService.start(context)
                    }
                    allowed
                }
            },
        ).get()

    /** The running pass, brought up to date, or null. */
    @Synchronized
    fun pass(context: Context): RunningPass? {
        val store = Store(context)
        val saved = store.passTimer ?: return null
        val app = store.passApp ?: return null
        return settle(context, "pass", saved, { store.savePass(app, it) }) { endPass(context, app, saved, true) }
            ?.let { RunningPass(app, it) }
    }

    @Synchronized
    fun finishPass(context: Context) {
        pass(context)?.let { endPass(context, it.app, it.timer, completed = false) }
    }

    /** True exactly once per pass, when its last minute begins. */
    @Synchronized
    fun takeWarning(context: Context, pass: RunningPass): Boolean {
        val store = Store(context)
        val warn = PassRules.shouldWarn(
            pass.timer.totalMs, pass.timer.remainingMs(now(context)), store.warnedPass == pass.timer.id,
        )
        if (warn) store.warnedPass = pass.timer.id
        return warn
    }

    private fun endPass(context: Context, packageName: String, timer: Countdown, completed: Boolean) =
        finish(context, "pass", timer, completed) { app, endedAt, used ->
            FocusDatabase.get(app).passes()
                .save(PassSession(timer.id, packageName, endedAt, timer.totalMs, used))
            synchronized(this) {
                val store = Store(app)
                if (store.passTimer?.id == timer.id) store.clearPass()
            }
        }

    // Shared

    private fun settle(
        context: Context,
        kind: String,
        saved: Countdown,
        save: (Countdown) -> Unit,
        end: () -> Unit,
    ): Countdown? {
        if (kind + saved.id in finishing) return null
        val now = now(context)
        val current = saved.anchoredTo(now)
        if (current.remainingMs(now) == 0L) {
            end()
            return null
        }
        if (saved.shouldSave(current)) save(current)
        return current
    }

    private fun finish(
        context: Context,
        kind: String,
        timer: Countdown,
        completed: Boolean,
        record: (app: Context, endedAtMs: Long, usedMs: Long) -> Unit,
    ) {
        val app = context.applicationContext
        finishing += kind + timer.id
        val now = now(app)
        val used = if (completed) timer.totalMs else timer.totalMs - timer.remainingMs(now)
        // It may be noticed late, for example if the phone was off when it ended.
        val endedAt = if (completed) minOf(now.wallMs, timer.endWallMs) else now.wallMs
        background.execute {
            try {
                // Save first, then clear: a crash in between only repeats the save.
                record(app, endedAt, used)
                synchronized(this) { finishing -= kind + timer.id }
            } catch (e: RuntimeException) {
                Log.e("Focus", "Could not save the $kind", e)
            }
        }
    }

    /** Waits until everything that has ended is saved. For tests. */
    internal fun awaitSaved() {
        background.submit {}.get()
    }
}
