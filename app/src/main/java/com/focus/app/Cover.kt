package com.focus.app

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/** The full-screen cover over a blocked app. */
class Cover(private val context: Context, private val onGoHome: () -> Unit) {
    private val windows = context.getSystemService(WindowManager::class.java)
    private var view: View? = null
    private var owner: CoverOwner? = null
    var coveredApp: String? = null
        private set

    /** Returns true if the cover is on screen. */
    fun show(packageName: String, message: String): Boolean {
        if (coveredApp == packageName) return true
        hide()
        val newOwner = CoverOwner()
        val content = ComposeView(context).apply {
            setBackgroundColor(Night.Block.toArgb())
            setViewTreeLifecycleOwner(newOwner)
            setViewTreeSavedStateRegistryOwner(newOwner)
            setContent { FocusTheme { BlockScreen(message, onGoHome) } }
        }
        return try {
            windows.addView(content, layoutParams())
            newOwner.move(Lifecycle.State.RESUMED)
            view = content
            owner = newOwner
            coveredApp = packageName
            true
        } catch (e: RuntimeException) { // Permission withdrawn, or the window was refused.
            Log.w("Focus", "Could not show the cover", e)
            false
        }
    }

    fun hide() {
        view?.let {
            try {
                windows.removeViewImmediate(it)
            } catch (e: IllegalArgumentException) {
                Log.w("Focus", "The cover was already gone", e)
            }
        }
        owner?.move(Lifecycle.State.DESTROYED)
        view = null
        owner = null
        coveredApp = null
    }

    // Focusable on purpose: the app underneath loses focus, and Back cannot reach it.
    private fun layoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
        PixelFormat.OPAQUE,
    ).apply {
        title = "Focus cover"
        if (Build.VERSION.SDK_INT >= 30) {
            fitInsetsTypes = 0
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    /** Compose needs a lifecycle, which an activity would normally supply. */
    private class CoverOwner : SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val saved = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

        init {
            saved.performRestore(null)
            registry.currentState = Lifecycle.State.CREATED
        }

        fun move(state: Lifecycle.State) {
            registry.currentState = state
        }
    }
}
