package com.focus.app

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import com.focus.core.AppEvent
import com.focus.core.EventKind

class UsageEventReader(context: Context) {
    private val stats = context.getSystemService(UsageStatsManager::class.java)

    @Suppress("DEPRECATION") // The replacement needs API 35; Focus supports API 29.
    fun read(startMs: Long, endMs: Long): List<AppEvent> {
        // Null while the phone is locked after a restart.
        val events: UsageEvents = stats.queryEvents(startMs, endMs) ?: return emptyList()
        val result = ArrayList<AppEvent>()
        val event = UsageEvents.Event()
        while (events.getNextEvent(event)) {
            val kind = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> EventKind.RESUMED
                UsageEvents.Event.ACTIVITY_PAUSED -> EventKind.PAUSED
                UsageEvents.Event.DEVICE_SHUTDOWN,
                UsageEvents.Event.DEVICE_STARTUP -> EventKind.DEVICE_RESTART
                else -> continue
            }
            result += AppEvent(
                event.packageName.orEmpty(), event.className.orEmpty(), kind, event.timeStamp,
            )
        }
        return result
    }
}
