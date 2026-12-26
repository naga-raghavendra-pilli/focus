package com.focus.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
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
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.focus.core.BlockPolicy
import com.focus.core.EventWindow
import com.focus.core.ForegroundTracker

/** Looks once a second at which app is in front and covers it if it is on the block list. */
class BlockService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val tracker = ForegroundTracker()
    private val window = EventWindow()
    private lateinit var store: Store
    private lateinit var reader: UsageEventReader
    private lateinit var cover: Cover
    private var neverBlock: Set<String> = emptySet()
    private var home: Set<String> = emptySet()

    private val tick = object : Runnable {
        override fun run() {
            try {
                check()
            } catch (e: RuntimeException) {
                // One failed look must not end the blocking.
                Log.e("Focus", "Check failed", e)
            }
            handler.postDelayed(this, CHECK_EVERY_MS)
        }
    }

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) handler.removeCallbacks(tick) else resume()
        }
    }

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        reader = UsageEventReader(this)
        cover = Cover(this, ::goHome)
        ContextCompat.registerReceiver(
            this,
            screen,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification(),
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

    private fun check() {
        if (!Phone.permissions(this).canBlock) {
            cover.hide()
            return
        }
        val now = System.currentTimeMillis()
        val events = reader.read(window.startFor(now), now + 1_000)
        window.onEvents(events)
        tracker.apply(events, home)

        val front = tracker.inFront()
        val target = BlockPolicy.appToCover(front.keys, store.blockList, neverBlock)
        if (target == null) {
            cover.hide()
        } else if (cover.coveredApp != target && cover.show(target)) {
            val shown = System.currentTimeMillis()
            val delay = shown - (front[target] ?: shown)
            store.coverLog = listOf("$shown|$target|$delay") + store.coverLog
        }
    }

    private fun goHome() {
        // The cover stays until the launcher is really in front.
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Blocking", NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Focus is on")
            .setContentText("Apps on your block list are closed.")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHECK_EVERY_MS = 1_000L
        private const val CHANNEL = "blocking"
        private const val NOTIFICATION_ID = 1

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
