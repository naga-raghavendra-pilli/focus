package com.focus.app

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** The plain full-screen cover for step 1. */
class Cover(private val context: Context, private val onGoHome: () -> Unit) {
    private val windows = context.getSystemService(WindowManager::class.java)
    private var view: View? = null
    var coveredApp: String? = null
        private set

    /** Returns true if the cover is on screen. */
    fun show(packageName: String): Boolean {
        if (coveredApp == packageName) return true
        hide()
        val content = build(Phone.label(context, packageName))
        return try {
            windows.addView(content, layoutParams())
            view = content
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
        view = null
        coveredApp = null
    }

    // Focusable on purpose: the app underneath loses focus, and Back cannot reach it.
    private fun layoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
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

    private fun build(label: String): View {
        val gap = (24 * context.resources.displayMetrics.density).toInt()
        val message = TextView(context).apply {
            text = "$label? Locked up."
            textSize = 32f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val home = Button(context).apply {
            text = "Go home"
            setOnClickListener { onGoHome() }
        }
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(gap, gap, gap, gap)
            setBackgroundColor(Color.parseColor("#3A0D12"))
            isClickable = true
            addView(message)
            addView(
                home,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = gap },
            )
        }
    }
}
