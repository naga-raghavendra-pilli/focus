package com.focus.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Turns blocking back on after a phone restart or an app update. */
class RestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val expected = intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (expected && Store(context).blockingOn) BlockService.start(context)
    }
}
