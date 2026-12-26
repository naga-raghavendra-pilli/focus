package com.focus.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.focus.core.Countdown
import com.focus.core.PassRules

object Notices {
    const val ONGOING_ID = 1
    private const val DONE_ID = 2
    private const val WARNING_ID = 3
    private const val WARNING = "warning"
    private const val BLOCKING = "blocking"
    private const val DONE = "done"

    fun ongoing(context: Context, study: Countdown?, pass: RunningPass?): Notification {
        manager(context).createNotificationChannel(
            NotificationChannel(BLOCKING, "Blocking", NotificationManager.IMPORTANCE_LOW),
        )
        val builder = Notification.Builder(context, BLOCKING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(openFocus(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
        if (study != null) {
            builder.setContentTitle("Study timer")
                .setContentText("Apps on your block list are closed until it ends.")
        } else if (pass != null) {
            builder.setContentTitle("${Phone.label(context, pass.app)} is open")
                .setContentText("It closes when the time is up.")
        } else {
            builder.setContentTitle("Focus is on")
                .setContentText("Apps on your block list are closed.")
        }
        (study ?: pass?.timer)?.let { timer ->
            // Android draws the countdown itself, so nothing has to wake up each second.
            builder.setShowWhen(true)
                .setWhen(timer.endWallMs)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        }
        return builder.build()
    }

    fun update(context: Context, study: Countdown?, pass: RunningPass?) =
        manager(context).notify(ONGOING_ID, ongoing(context, study, pass))

    fun oneMinuteLeft(context: Context, pass: RunningPass) {
        manager(context).createNotificationChannel(
            NotificationChannel(WARNING, "1 minute left", NotificationManager.IMPORTANCE_HIGH),
        )
        manager(context).notify(
            WARNING_ID,
            Notification.Builder(context, WARNING)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("1 minute left")
                .setContentText("${Phone.label(context, pass.app)} closes soon.")
                .setContentIntent(openFocus(context))
                .setAutoCancel(true)
                .setTimeoutAfter(PassRules.WARN_AT_MS)
                .build(),
        )
    }

    fun clearWarning(context: Context) = manager(context).cancel(WARNING_ID)

    fun sessionDone(context: Context, minutes: Long) {
        manager(context).createNotificationChannel(
            NotificationChannel(DONE, "Session done", NotificationManager.IMPORTANCE_HIGH),
        )
        manager(context).notify(
            DONE_ID,
            Notification.Builder(context, DONE)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Session done")
                .setContentText("$minutes minutes studied.")
                .setContentIntent(openFocus(context))
                .setAutoCancel(true)
                .build(),
        )
    }

    private fun manager(context: Context) = context.getSystemService(NotificationManager::class.java)

    private fun openFocus(context: Context) = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
    )
}
