package com.stickturbo

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityService.GestureResultCallback
import android.accessibilityservice.GestureDescription
import android.accessibilityservice.GestureDescription.StrokeDescription
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class Mode { TAP, SPIN, HORIZONTAL, VERTICAL, DIAGONAL }

/**
 * Holds a virtual joystick finger down and moves it continuously.
 *
 * The first stroke is created with willContinue = true. Every following stroke continues
 * the previous one (StrokeDescription.continueStroke), so the finger never lifts between
 * steps. Each new stroke is dispatched from onCompleted of the previous one, which keeps
 * exactly one gesture in flight at a time. STOP lifts the finger with a final stroke
 * whose willContinue = false.
 */
class TurboAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "StickTurbo"
        private const val STEP_MS = 16L
        private const val TAP_MS = 60L
        private const val LINEAR_HZ = 2f          // sweeps per second for H/V/D
        private const val AMPLITUDE = 0.12f      // radius as fraction of the shorter screen side
        const val MIN_RPS = 0.5f
        const val MAX_RPS = 20f

        var instance: TurboAccessibilityService? = null
    }

    private val handler = Handler(Looper.getMainLooper())
    private var panel: OverlayPanel? = null

    private var running = false
    private var mode = Mode.SPIN
    private var spinRps = 4f
    private var centerX = 0f
    private var centerY = 0f
    private var radius = 0f
    private var startMs = 0L
    private var lastX = 0f
    private var lastY = 0f
    private var lastStroke: StrokeDescription? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        panel = OverlayPanel(this).also { it.show() }
        Log.i(TAG, "service connected")
    }

    fun isRunning(): Boolean = running

    fun changeSpeed(factor: Float) {
        spinRps = (spinRps * factor).coerceIn(MIN_RPS, MAX_RPS)
        Log.i(TAG, "spin speed = $spinRps rev/s")
    }

    /** Starts a mode. Recomputes the centre and radius, so portrait and landscape both work. */
    fun start(newMode: Mode) {
        halt()
        val (width, height) = screenSize()
        centerX = width / 2f
        centerY = height / 2f
        radius = min(width, height) * AMPLITUDE
        mode = newMode

        if (mode == Mode.TAP) {
            performTap()
            return
        }

        startMs = SystemClock.uptimeMillis()
        lastX = centerX
        lastY = centerY
        lastStroke = null
        running = true
        dispatchTick()
    }

    /** STOP: ends the motion immediately and lifts the held pointer. */
    fun stop() {
        halt()
    }

    private fun halt() {
        running = false
        val previous = lastStroke ?: return
        lastStroke = null
        releasePointer(previous, lastX, lastY)
    }

    private fun dispatchTick() {
        if (!running) return

        val t = (SystemClock.uptimeMillis() - startMs) / 1000f
        val (targetX, targetY) = positionAt(t)
        val path = segment(lastX, lastY, targetX, targetY)

        val stroke = try {
            lastStroke?.continueStroke(path, 0L, STEP_MS, true)
                ?: StrokeDescription(path, 0L, STEP_MS, true)
        } catch (ex: RuntimeException) {
            Log.w(TAG, "cannot build continuation stroke", ex)
            halt()
            return
        }

        lastStroke = stroke
        lastX = targetX
        lastY = targetY

        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        val accepted = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                dispatchTick()
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                // The system dropped the pointer, so there is nothing left to release.
                Log.w(TAG, "gesture cancelled, pointer lost")
                running = false
                lastStroke = null
            }
        }, handler)

        if (!accepted) {
            Log.w(TAG, "dispatchGesture rejected the tick")
            halt()
        }
    }

    private fun positionAt(t: Float): Pair<Float, Float> = when (mode) {
        Mode.SPIN -> {
            val angle = 2f * PI.toFloat() * spinRps * t
            (centerX + radius * cos(angle)) to (centerY + radius * sin(angle))
        }
        Mode.HORIZONTAL -> (centerX + radius * triangle(t)) to centerY
        Mode.VERTICAL -> centerX to (centerY + radius * triangle(t))
        Mode.DIAGONAL -> {
            val v = triangle(t)
            (centerX + radius * v) to (centerY + radius * v)
        }
        Mode.TAP -> centerX to centerY
    }

    /** Triangle wave in [-1, 1] that sweeps back and forth LINEAR_HZ times per second. */
    private fun triangle(t: Float): Float {
        val phase = (t * LINEAR_HZ) % 1f
        return if (phase < 0.5f) -1f + 4f * phase else 3f - 4f * phase
    }

    private fun segment(x0: Float, y0: Float, x1: Float, y1: Float): Path = Path().apply {
        moveTo(x0, y0)
        // A zero-length path is rejected by the framework, so nudge it by half a pixel.
        if (x0 == x1 && y0 == y1) lineTo(x1 + 0.5f, y1) else lineTo(x1, y1)
    }

    private fun releasePointer(previous: StrokeDescription, x: Float, y: Float) {
        try {
            val release = previous.continueStroke(segment(x, y, x, y), 0L, STEP_MS, false)
            dispatchGesture(GestureDescription.Builder().addStroke(release).build(), null, null)
        } catch (ex: RuntimeException) {
            Log.w(TAG, "cannot release held pointer", ex)
        }
    }

    private fun performTap() {
        val stroke = StrokeDescription(segment(centerX, centerY, centerX, centerY), 0L, TAP_MS)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun screenSize(): Pair<Int, Int> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = getSystemService(WindowManager::class.java).currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = resources.displayMetrics
            metrics.widthPixels to metrics.heightPixels
        }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Not used: the service only dispatches gestures.
    }

    override fun onInterrupt() {
        halt()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        halt()
        panel?.hide()
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        halt()
        panel?.hide()
        instance = null
        super.onDestroy()
    }
}
