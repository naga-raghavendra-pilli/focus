package com.focus.core

object BlockPolicy {
    /** The app to cover, or null when nothing in front should be covered. */
    fun appToCover(
        inFront: Set<String>,
        blockList: Set<String>,
        neverBlock: Set<String>,
        openByPass: String? = null,
    ): String? = inFront.firstOrNull { it in blockList && it !in neverBlock && it != openByPass }
}
