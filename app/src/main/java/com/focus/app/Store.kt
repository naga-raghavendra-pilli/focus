package com.focus.app

import android.content.Context
import androidx.core.content.edit
import com.focus.core.Countdown

/** Small on-device settings for step 1. Room takes over when there are sessions to keep. */
class Store(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("focus", Context.MODE_PRIVATE)

    var blockingOn: Boolean
        get() = prefs.getBoolean("blockingOn", false)
        set(value) = prefs.edit { putBoolean("blockingOn", value) }

    var blockList: Set<String>
        get() = prefs.getStringSet("blockList", null)?.toSet() ?: setOf("com.instagram.android")
        set(value) = prefs.edit { putStringSet("blockList", value.toSet()) }

    /** Written straight to disk, so a sudden restart cannot lose it. */
    var studyTimer: Countdown?
        get() = Countdown.decode(prefs.getString("studyTimer", null))
        set(value) = prefs.edit(commit = true) { putString("studyTimer", value?.encode()) }

    /** Newest first: "wall-clock ms|package|ms from opening to cover". */
    var coverLog: List<String>
        get() = prefs.getString("coverLog", "").orEmpty().lines().filter { it.isNotBlank() }
        set(value) = prefs.edit { putString("coverLog", value.take(60).joinToString("\n")) }
}
