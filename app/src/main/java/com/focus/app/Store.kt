package com.focus.app

import android.content.Context
import androidx.core.content.edit
import com.focus.core.AllowedHours
import com.focus.core.Countdown
import com.focus.core.PassRules

/** Settings and running timers, on the phone only. Finished sessions are in [FocusDatabase]. */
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

    /** Minutes of a finished study session that Session done has not shown yet, or 0. */
    var finishedMinutes: Long
        get() = prefs.getLong("finishedMinutes", 0)
        set(value) = prefs.edit { putLong("finishedMinutes", value) }

    var hours: AllowedHours
        get() = AllowedHours(
            prefs.getBoolean("hoursOn", AllowedHours.DEFAULT.on),
            prefs.getInt("hoursFrom", AllowedHours.DEFAULT.from),
            prefs.getInt("hoursUntil", AllowedHours.DEFAULT.until),
        )
        set(value) = prefs.edit {
            putBoolean("hoursOn", value.on)
            putInt("hoursFrom", value.from)
            putInt("hoursUntil", value.until)
        }

    /** Deletes the record of covered apps that the test versions kept. */
    fun forgetTestLog() {
        if (prefs.contains("coverLog")) prefs.edit { remove("coverLog") }
    }
}
