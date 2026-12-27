package com.focus.core

/**
 * Decides how long the cover stays. The covered app is sent to the background at
 * once so that its video stops, which leaves only the home screen under the cover.
 * The cover then stays for [holdMs], or until it is dismissed or another app opens.
 */
class CoverHold(private val holdMs: Long = 5_000L) {
    private var covered: String? = null
    private var leftAtMs: Long? = null
    private var dismissed = false

    /** True while the cover is up although its app has already been left. */
    val overHome: Boolean get() = leftAtMs != null

    /** The app whose cover should be on screen now, or null for no cover. */
    fun update(target: String?, inFront: Set<String>, home: Set<String>, nowMs: Long): String? {
        if (target != null) {
            if (target != covered || leftAtMs != null) dismissed = false
            covered = target
            leftAtMs = null
            return target
        }
        if (covered == null) return null
        val since = leftAtMs ?: nowMs.also { leftAtMs = it }
        if (dismissed || !home.containsAll(inFront) || nowMs - since >= holdMs) clear()
        return covered
    }

    /** The user asked to go home. The cover still waits until the app is really left. */
    fun dismiss() {
        dismissed = true
    }

    fun clear() {
        covered = null
        leftAtMs = null
        dismissed = false
    }
}
