package com.focus.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.focus.core.Countdown

object Notices {
    const val ONGOING_ID = 1
    private const val DONE_ID = 2
    private const val BLOCKING = "blocking"
    private const val DONE = "done"

    fun ongoing(context: Context, study: Countdown?): Notification {
        manager(context).createNotificationChannel(
            NotificationChannel(BLOCKING, "Blocking", NotificationManager.IMPORTANCE_LOW),
        )
        val builder = Notification.Builder(context, BLOCKING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(openFocus(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
        if (study == null) {
            builder.setContentTitle("Focus is on")
                .setContentText("Apps on your block list are closed.")
        } else {
            // Android draws the countdown itself, so nothing has to wake up each second.
            builder.setContentTitle("Study timer")
                .setContentText("Apps on your block list are closed until it ends.")
                .setShowWhen(true)
                .setWhen(study.endWallMs)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        }
        return builder.build()
    }

    fun update(context: Context, study: Countdown?) =
        manager(context).notify(ONGOING_ID, ongoing(context, study))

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
