package com.stickturbo

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class TurboAccessibilityService : AccessibilityService() {
    companion object { @Volatile var instance: TurboAccessibilityService? = null }
    @Volatile var running = false
        private set
    private val handler = Handler(Looper.getMainLooper())
    private var delayMs = 55L
    private var amplitude = 45
    private var mode = Mode.HORIZONTAL
    private var step = 0
    private var activeGesture = false
    enum class Mode { HORIZONTAL, VERTICAL, DIAGONAL, SPIN }

    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { }
    override fun onInterrupt() { stop() }
    override fun onDestroy() { stop(); if (instance === this) instance = null; super.onDestroy() }

    fun configure(ms: Int, amp: Int, selected: Mode) {
        delayMs = ms.toLong().coerceIn(20L, 500L)
        amplitude = amp.coerceIn(5, 100)
        mode = selected
    }
    fun start() { if (running) return; running = true; step = 0; handler.removeCallbacks(loop); handler.post(loop) }
    fun toggle() { if (running) stop() else start() }
    fun stop() {
        running = false
        handler.removeCallbacks(loop)
        // Cancel an in-flight generated gesture immediately.
        dispatchGesture(GestureDescription.Builder().build(), null, null)
        activeGesture = false
    }

    private val loop: Runnable = object : Runnable {
        override fun run() {
            if (!running || activeGesture) return
            val dm = resources.displayMetrics
            val w = dm.widthPixels.toFloat()
            val h = dm.heightPixels.toFloat()
            // Coordinates are recomputed on every cycle, so rotation cannot leave stale points off-screen.
            val cx = w * 0.16f
            val cy = h * 0.78f
            val radius = (minOf(w, h) * (0.025f + amplitude * 0.0010f)).coerceAtMost(minOf(w, h) * 0.18f)
            val path = Path()
            when (mode) {
                Mode.HORIZONTAL -> { path.moveTo(cx - radius, cy); path.lineTo(cx + radius, cy) }
                Mode.VERTICAL -> { path.moveTo(cx, cy - radius); path.lineTo(cx, cy + radius) }
                Mode.DIAGONAL -> { path.moveTo(cx - radius, cy + radius); path.lineTo(cx + radius, cy - radius) }
                Mode.SPIN -> {
                    // Start at the joystick's neutral center, push it outward,
                    // then keep the finger held while tracing a smooth full circle.
                    path.moveTo(cx, cy)
                    path.lineTo(cx + radius, cy)
                    val revolutions = 3
                    val pointsPerRevolution = 60
                    // One continuous path with multiple loops: fewer finger lifts
                    // than dispatching a separate gesture for every revolution.
                    for (i in 0..(revolutions * pointsPerRevolution)) {
                        val a = i.toDouble() / pointsPerRevolution * Math.PI * 2.0
                        val x = cx + (kotlin.math.cos(a) * radius).toFloat()
                        val y = cy + (kotlin.math.sin(a) * radius).toFloat()
                        path.lineTo(x, y)
                    }
                }
            }
            // One continuous held gesture, roughly one joystick revolution per second.
            val duration = if (mode == Mode.SPIN) 2100L else delayMs.coerceAtLeast(20L)
            val stroke = GestureDescription.StrokeDescription(path, 0, duration)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()
            activeGesture = true
            val accepted = dispatchGesture(gesture, object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    activeGesture = false
                    if (running) handler.postDelayed(loop, if (mode == Mode.SPIN) 1L else 6L)
                }
                override fun onCancelled(gestureDescription: GestureDescription?) {
                    activeGesture = false
                    // A user touch commonly cancels an injected gesture; stop instead of fighting the user.
                    stop()
                    OverlayService.instance?.refreshButtons()
                }
            }, handler)
            if (!accepted) { activeGesture = false; stop(); OverlayService.instance?.refreshButtons() }
            step++
        }
    }
}
