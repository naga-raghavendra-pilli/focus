package com.focus.app

import android.content.Context
import androidx.core.content.edit
import com.focus.core.Countdown
import com.focus.core.PassRules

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

    val passTimer: Countdown? get() = Countdown.decode(prefs.getString("passTimer", null))
    val passApp: String? get() = prefs.getString("passApp", null)

    fun savePass(app: String, timer: Countdown) = prefs.edit(commit = true) {
        putString("passApp", app)
        putString("passTimer", timer.encode())
    }

    fun clearPass() = prefs.edit(commit = true) {
        remove("passApp")
        remove("passTimer")
    }

    /** The id of the last pass that gave its 1-minute warning. */
    var warnedPass: Long
        get() = prefs.getLong("warnedPass", 0)
        set(value) = prefs.edit { putLong("warnedPass", value) }

    var dailyLimit: Int
        get() = prefs.getInt("dailyLimit", PassRules.DEFAULT_LIMIT)
        set(value) = prefs.edit { putInt("dailyLimit", PassRules.clampLimit(value)) }

    /** Newest first: "wall-clock ms|package|ms from opening to cover". */
    var coverLog: List<String>
        get() = prefs.getString("coverLog", "").orEmpty().lines().filter { it.isNotBlank() }
        set(value) = prefs.edit { putString("coverLog", value.take(60).joinToString("\n")) }
}
