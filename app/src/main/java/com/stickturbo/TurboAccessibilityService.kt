package com.stickturbo

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class TurboAccessibilityService : AccessibilityService() {
    companion object { var instance: TurboAccessibilityService? = null }
    var running = false
        private set
    private val handler = Handler(Looper.getMainLooper())
    private var right = false

    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() { stop() }

    fun toggle() { if (running) stop() else start() }
    private fun start() {
        running = true
        right = false
        handler.post(loop)
    }
    private fun stop() {
        running = false
        handler.removeCallbacks(loop)
    }

    private val loop = object : Runnable {
        override fun run() {
            if (!running) return
            val dm = resources.displayMetrics
            // Approximate virtual-stick location; adjust these ratios for your game layout.
            val centerX = (dm.widthPixels * 0.16f).toInt()
            val centerY = (dm.heightPixels * 0.78f).toInt()
            val offset = (dm.widthPixels * 0.075f).toInt()
            val targetX = if (right) centerX + offset else centerX - offset
            right = !right
            val path = Path().apply {
                moveTo(centerX.toFloat(), centerY.toFloat())
                lineTo(targetX.toFloat(), centerY.toFloat())
            }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 35))
                .build()
            dispatchGesture(gesture, null, null)
            // Android Accessibility dispatches gestures serially; shorter delays may be ignored.
            handler.postDelayed(this, 45)
        }
    }
}
