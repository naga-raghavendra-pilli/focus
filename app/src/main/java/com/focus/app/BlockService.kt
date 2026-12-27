package com.focus.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.focus.core.BlockPolicy
import com.focus.core.Countdown
import com.focus.core.CoverHold
import com.focus.core.EventWindow
import com.focus.core.ForegroundTracker
import com.focus.core.PassRules
import kotlin.math.abs

/** Looks once a second at which app is in front and covers it if it is on the block list. */
class BlockService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var tracker = ForegroundTracker()
    private var window = EventWindow()
    private var watched: Set<String> = emptySet()
    private var shownStudy: Countdown? = null
    private var shownPass: RunningPass? = null
    /** The pass that ran out and whose app may still be in front. */
    private var justEnded: RunningPass? = null
    private lateinit var store: Store
    private lateinit var reader: UsageEventReader
    private lateinit var cover: Cover
    private var neverBlock: Set<String> = emptySet()
    private var home: Set<String> = emptySet()
    private val hold = CoverHold()
    private var coverShownAt = 0L

    private val tick = object : Runnable {
        override fun run() {
            try {
                syncTimers()
                check()
            } catch (e: RuntimeException) {
                // One failed look must not end the blocking.
                Log.e("Focus", "Check failed", e)
            }
            val left = shownPass?.timer?.remainingMs(Timers.now(this@BlockService))
            handler.postDelayed(this, PassRules.nextLookIn(left, CHECK_EVERY_MS))
        }
    }

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    handler.removeCallbacks(tick)
                    // Do not greet the next unlock with a cover over the home screen.
                    if (hold.overHome) removeCover()
                }
                CLOSE_DIALOGS -> if (intent.getStringExtra("reason") in LEAVING) onHomeGesture()
                // Re-save the timer's end at once, in case a restart follows.
                Intent.ACTION_TIME_CHANGED -> syncTimers()
                else -> resume()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        store.forgetTestLog()
        reader = UsageEventReader(this)
        cover = Cover(this, ::onGoHome)
        ContextCompat.registerReceiver(
            this,
            screen,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(CLOSE_DIALOGS)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val study = Timers.study(this)
        val pass = Timers.pass(this)
        try {
            ServiceCompat.startForeground(
                this,
                Notices.ONGOING_ID,
                Notices.ongoing(this, study, pass),
                if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
            )
        } catch (e: RuntimeException) {
            Log.e("Focus", "Not allowed to run in the foreground", e)
            stopSelf()
            return START_NOT_STICKY
        }
        if (!store.blockingOn) {
            stopSelf()
            return START_NOT_STICKY
        }
        running = true
        syncTimers()
        if (getSystemService(PowerManager::class.java).isInteractive) resume()
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(tick)
        unregisterReceiver(screen)
        cover.hide()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun resume() {
        // The default phone, messages or home app may have changed since last time.
        neverBlock = Phone.neverBlock(this)
        home = Phone.homePackages(this)
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    /** Keeps the notification, the warning and the end alarm in step with the saved timers. */
    private fun syncTimers() {
        val study = Timers.study(this)
        val pass = Timers.pass(this)
        val passBefore = shownPass
        val same = sameTimer(study, shownStudy) && sameTimer(pass?.timer, passBefore?.timer)
        shownStudy = study
        shownPass = pass
        if (passBefore != null && pass == null) {
            justEnded = passBefore
            Notices.clearWarning(this)
        }
        if (pass != null && Timers.takeWarning(this, pass)) Notices.oneMinuteLeft(this, pass)
        if (same) return
        Notices.update(this, study, pass)
        (study ?: pass?.timer)?.let(::wakeAtEnd)
    }

    private fun sameTimer(a: Countdown?, b: Countdown?): Boolean =
        a?.id == b?.id && abs((a?.endWallMs ?: 0) - (b?.endWallMs ?: 0)) <= 1_000

    /** Only one timer runs at a time, so one alarm is enough. */
    private fun wakeAtEnd(timer: Countdown) {
        val alarms = getSystemService(AlarmManager::class.java)
        val wake = PendingIntent.getForegroundService(
            this, 0, Intent(this, BlockService::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val type = AlarmManager.ELAPSED_REALTIME_WAKEUP
        try {
            alarms.setExactAndAllowWhileIdle(type, timer.endElapsedMs, wake)
        } catch (e: SecurityException) {
            Log.w("Focus", "Exact alarms not allowed; the end may be announced late", e)
            alarms.setAndAllowWhileIdle(type, timer.endElapsedMs, wake)
        }
    }

    private fun check() {
        if (!Phone.permissions(this).canBlock) {
            removeCover()
            return
        }
        val blockList = store.blockList
        if (blockList.isEmpty()) { // Nothing to block, so no reason to look.
            removeCover()
            return
        }
        val keep = blockList + home
        if (keep != watched) {
            // Names of unlisted apps were not kept, so look again with the new list.
            watched = keep
            tracker = ForegroundTracker()
            window = EventWindow()
        }
        val now = System.currentTimeMillis()
        val events = reader.read(window.startFor(now), now + 1_000, keep)
        window.onEvents(events)
        tracker.apply(events, home)

        val front = tracker.inFront()
        val target = BlockPolicy.appToCover(front.keys, blockList, neverBlock, shownPass?.app)
        // Once the app is left, opening it again is an ordinary block.
        if (justEnded?.app !in front.keys) justEnded = null
        val shown = hold.update(target, front.keys, home, SystemClock.elapsedRealtime())
        if (shown == null) {
            cover.hide()
            return
        }
        if (target == null) return // Only the home screen is left under the cover.
        val ended = justEnded?.takeIf { it.app == target }
        val line = if (ended != null) "Time is up." else "${Phone.label(this, target)}? Locked up."
        if (cover.coveredApp != target) coverShownAt = SystemClock.elapsedRealtime()
        // A covered app keeps playing until it leaves the front, so send it away.
        // Repeated on every look until it has really gone.
        if (cover.show(target, line)) goHome()
    }

    private fun removeCover() {
        hold.clear()
        cover.hide()
    }

    private fun onGoHome() {
        hold.dismiss()
        goHome()
        resume()
    }

    /** The home or recent-apps gesture, made while the cover is up. */
    private fun onHomeGesture() {
        // Some phones may report Focus's own trip home as a gesture.
        val justShown = SystemClock.elapsedRealtime() - coverShownAt < 1_000
        if (cover.coveredApp == null || justShown) return
        hold.dismiss()
        resume()
    }

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                // Not a user action, or a video app may shrink into a floating window.
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
        )
    }

    companion object {
        private const val CHECK_EVERY_MS = 1_000L

        // Android sends this when the user goes home or to recent apps. Apps may still
        // receive it; the constant is deprecated because they may no longer send it.
        private const val CLOSE_DIALOGS = "android.intent.action.CLOSE_SYSTEM_DIALOGS"
        private val LEAVING = setOf("homekey", "recentapps")

        /** Same process as the screen, so it is false whenever the service is gone. */
        @Volatile
        var running = false
            private set

        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, BlockService::class.java))
            } catch (e: IllegalStateException) { // Background start refused by Android.
                Log.e("Focus", "Could not start blocking", e)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, BlockService::class.java))
        }
    }
}
