package com.focus.core

enum class EventKind { RESUMED, PAUSED, DEVICE_RESTART }

data class AppEvent(
    val packageName: String,
    val activity: String,
    val kind: EventKind,
    val timeMs: Long,
)

/**
 * Works out which apps are in front from a stream of usage events.
 *
 * Several apps can be in front at once (split screen), so this keeps a set.
 * Feeding it the latest events again leaves the result unchanged, which lets
 * the caller re-read a short overlap and never miss a late event.
 */
class ForegroundTracker {
    private val resumed = LinkedHashMap<Pair<String, String>, Long>()
    private var last: Pair<String, Long>? = null

    fun apply(events: List<AppEvent>, homePackages: Set<String> = emptySet()) {
        for (event in events) {
            val key = event.packageName to event.activity
            when (event.kind) {
                EventKind.RESUMED -> {
                    // Reaching the home screen means every other app was left,
                    // even if its PAUSED event went missing.
                    if (event.packageName in homePackages) resumed.clear()
                    resumed[key] = event.timeMs
                    last = event.packageName to event.timeMs
                }
                EventKind.PAUSED -> resumed.remove(key)
                EventKind.DEVICE_RESTART -> {
                    resumed.clear()
                    last = null
                }
            }
        }
    }

    /**
     * Apps in front, each with the time it came to the front. Between one app
     * pausing and the next resuming, the last app still counts as in front.
     */
    fun inFront(): Map<String, Long> {
        if (resumed.isEmpty()) return last?.let { mapOf(it) } ?: emptyMap()
        val result = LinkedHashMap<String, Long>()
        for ((key, time) in resumed) result[key.first] = maxOf(time, result[key.first] ?: time)
        return result
    }
}
