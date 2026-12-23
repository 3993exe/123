package com.stickturbo

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.DisplayMetrics
import android.view.WindowManager
import android.os.Handler
import android.os.Looper

class TurboAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    @Volatile private var running = false
    private var step = 0
    private var screenW = 1080f
    private var screenH = 2400f

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(dm)
        screenW = dm.widthPixels.toFloat()
        screenH = dm.heightPixels.toFloat()
    }

    fun startTurbo() {
        if (running) return
        running = true
        step = 0
        runGesture()
    }

    fun stopTurbo() {
        running = false
        handler.removeCallbacksAndMessages(null)
    }

    private fun point(x: Float, y: Float): Pair<Float, Float> {
        return Pair(x / 1080f * screenW, y / 2400f * screenH)
    }

    private fun makePath(points: List<Pair<Float, Float>>, close: Boolean = false): Path {
        val p = Path()
        val first = point(points.first().first, points.first().second)
        p.moveTo(first.first, first.second)
        for (i in 1 until points.size) {
            val q = point(points[i].first, points[i].second)
            p.lineTo(q.first, q.second)
        }
        if (close) p.close()
        return p
    }

    private fun presetPath(mode: Int): Path {
        val cx = 540f
        val cy = 1490f
        val d = 180f
        return when (mode) {
            0 -> { // up/down
                if (step % 2 == 0) makePath(listOf(589f to 1427f, 591f to 1552f))
                else makePath(listOf(591f to 1552f, 589f to 1427f))
            }
            1 -> { // left/right
                if (step % 2 == 0) makePath(listOf(cx-d to cy, cx+d to cy))
                else makePath(listOf(cx+d to cy, cx-d to cy))
            }
            2 -> { // diagonals, alternating both directions
                when (step % 4) {
                    0 -> makePath(listOf(cx-d to cy-d, cx+d to cy+d))
                    1 -> makePath(listOf(cx+d to cy+d, cx-d to cy-d))
                    2 -> makePath(listOf(cx-d to cy+d, cx+d to cy-d))
                    else -> makePath(listOf(cx+d to cy-d, cx-d to cy+d))
                }
            }
            else -> { // square-like circular loop
                val points = listOf(
                    cx to (cy-d), (cx+d) to cy, cx to (cy+d),
                    (cx-d) to cy, cx to (cy-d)
                )
                makePath(points)
            }
        }
    }

    private fun runGesture() {
        if (!running) return
        val mode = selectedPreset.coerceIn(0, 3)
        val speed = getSharedPreferences("turbo", MODE_PRIVATE)
            .getFloat("speed", 1f).coerceIn(0.5f, 3f)
        val duration = (40f / speed).toLong().coerceAtLeast(1L)
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(presetPath(mode), 0, duration))
            .build()
        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                step++
                if (running) handler.postDelayed({ runGesture() }, 7)
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                if (running) handler.postDelayed({ runGesture() }, 30)
            }
        }, null)
    }

    override fun onInterrupt() { stopTurbo() }
    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) {}

    override fun onDestroy() {
        stopTurbo()
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile var instance: TurboAccessibilityService? = null
        @Volatile var selectedPreset: Int = 0
    }
}
