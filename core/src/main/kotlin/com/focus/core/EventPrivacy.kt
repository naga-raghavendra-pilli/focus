package com.focus.core

object EventPrivacy {
    const val OTHER = "other"

    /** Forgets which app an event belongs to unless Focus needs to know. */
    fun strip(event: AppEvent, keep: Set<String>): AppEvent =
        if (event.packageName in keep || event.kind == EventKind.DEVICE_RESTART) event
        else event.copy(packageName = OTHER, activity = "")
}
