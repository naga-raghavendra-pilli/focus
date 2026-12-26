package com.focus.core

/** The part of the day in which passes work. Times are minutes after midnight. */
data class AllowedHours(val on: Boolean, val from: Int, val until: Int) {
    /** Whole minutes until passes close, 0 outside the hours, or null if there is no restriction. */
    fun minutesOpen(secondOfDay: Int): Int? {
        if (!on || from == until) return null
        val start = from * 60
        val end = until * 60
        val inside = if (start < end) secondOfDay in start until end else secondOfDay >= start || secondOfDay < end
        return if (inside) Math.floorMod(end - secondOfDay, DAY) / 60 else 0
    }

    companion object {
        private const val DAY = 24 * 60 * 60
        val DEFAULT = AllowedHours(on = false, from = 18 * 60, until = 21 * 60)

        fun label(minuteOfDay: Int): String =
            "%02d:%02d".format(java.util.Locale.ROOT, minuteOfDay / 60, minuteOfDay % 60)
    }
}
