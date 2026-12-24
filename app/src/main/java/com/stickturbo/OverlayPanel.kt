package com.stickturbo

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.ContextThemeWrapper
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout

/** Floating control panel drawn with TYPE_ACCESSIBILITY_OVERLAY (no overlay permission needed). */
class OverlayPanel(private val service: TurboAccessibilityService) {

    private val context = ContextThemeWrapper(service, android.R.style.Theme_DeviceDefault)
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private var root: LinearLayout? = null

    fun show() {
        if (root != null) return

        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xCC000000.toInt())
            setPadding(8, 8, 8, 8)
        }

        layout.addView(row(
            button("SPIN") { service.start(Mode.SPIN) },
            button("TAP") { service.start(Mode.TAP) },
        ))
        layout.addView(row(
            button("HORIZONTAL") { service.start(Mode.HORIZONTAL) },
            button("VERTICAL") { service.start(Mode.VERTICAL) },
        ))
        layout.addView(row(
            button("DIAGONAL") { service.start(Mode.DIAGONAL) },
            button("STOP") { service.stop() },
        ))
        layout.addView(row(
            button("SPEED +") { service.changeSpeed(1.25f) },
            button("SPEED -") { service.changeSpeed(0.8f) },
            button("HIDE") { hide() },
        ))

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 16
            y = 200
        }

        windowManager.addView(layout, params)
        root = layout
    }

    fun hide() {
        val view = root ?: return
        root = null
        try {
            windowManager.removeView(view)
        } catch (ignored: IllegalArgumentException) {
            // The view was already removed by the system.
        }
    }

    private fun row(vararg views: View): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        views.forEach { addView(it) }
    }

    private fun button(label: String, onClick: () -> Unit): Button = Button(context).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
    }
}
