package com.stickturbo

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {
    companion object {
        @Volatile var speedMs = 55
        @Volatile var amplitude = 45
        @Volatile var instance: OverlayService? = null
    }
    private lateinit var wm: WindowManager
    private var panel: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var startStop: Button? = null
    private var selected = TurboAccessibilityService.Mode.HORIZONTAL
    private val markers = mutableListOf<TextView>()

    override fun onCreate() {
        super.onCreate(); instance = this
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 8, 8, 8)
            setBackgroundColor(Color.argb(235, 24, 28, 42))
        }
        val title = TextView(this).apply { text = "STICK TURBO"; setTextColor(Color.WHITE); textSize = 14f; gravity = Gravity.CENTER; setPadding(4, 4, 4, 8) }
        root.addView(title)
        fun control(text: String, action: () -> Unit) = Button(this).apply { this.text = text; textSize = 11f; setOnClickListener { action() } }
        root.addView(control("START / STOP") { toggle() }.also { startStop = it })
        root.addView(control("↔ HORIZONTAL") { choose(TurboAccessibilityService.Mode.HORIZONTAL) })
        root.addView(control("↕ VERTICAL") { choose(TurboAccessibilityService.Mode.VERTICAL) })
        root.addView(control("DIAGONAL") { choose(TurboAccessibilityService.Mode.DIAGONAL) })
        root.addView(control("⚡ FAST SPIN") { choose(TurboAccessibilityService.Mode.SPIN) })
        root.addView(control("MARKERS ON / OFF") { toggleMarkers() })
        root.addView(control("CLOSE PANEL") { stopSelf() })
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 12; y = 160 }
        params = p; panel = root; wm.addView(root, p)
        attachDrag(root, p)
        showMarkers()
        refreshButtons()
    }

    private fun choose(mode: TurboAccessibilityService.Mode) {
        selected = mode
        TurboAccessibilityService.instance?.configure(speedMs, amplitude, selected)
        showMarkers()
        ToastMessage.show(this, when (mode) { TurboAccessibilityService.Mode.SPIN -> "FAST SPIN"; else -> mode.name })
        refreshButtons()
    }
    private fun toggle() {
        val service = TurboAccessibilityService.instance
        if (service == null) { ToastMessage.show(this, "Сначала включи Accessibility"); return }
        service.configure(speedMs, amplitude, selected)
        if (service.running) service.stop() else service.start()
        refreshButtons()
    }
    fun refreshButtons() { startStop?.text = if (TurboAccessibilityService.instance?.running == true) "■ STOP" else "▶ START" }

    private fun showMarkers() {
        removeMarkers()
        val dm = resources.displayMetrics
        val w = dm.widthPixels; val h = dm.heightPixels
        val cx = (w * 0.16f).toInt(); val cy = (h * 0.78f).toInt()
        val r = (minOf(w, h) * (0.025f + amplitude * 0.0010f)).toInt().coerceAtLeast(18)
        val coords: List<Pair<Int, Int>> = when (selected) {
            TurboAccessibilityService.Mode.HORIZONTAL -> listOf(cx-r to cy, cx+r to cy)
            TurboAccessibilityService.Mode.VERTICAL -> listOf(cx to cy-r, cx to cy+r)
            TurboAccessibilityService.Mode.DIAGONAL -> listOf(cx-r to cy+r, cx+r to cy-r)
            TurboAccessibilityService.Mode.SPIN -> (0..7).map { i ->
                val a = i * Math.PI / 4.0
                (cx + kotlin.math.cos(a) * r).toInt() to (cy + kotlin.math.sin(a) * r).toInt()
            }
        }
        coords.forEachIndexed { index, pair ->
            val dot = TextView(this).apply { text = "●"; textSize = 18f; setTextColor(if (selected == TurboAccessibilityService.Mode.SPIN) Color.MAGENTA else if (index == 0) Color.GREEN else Color.CYAN) }
            val lp = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = pair.first.coerceIn(0, w-24); y = pair.second.coerceIn(0, h-24) }
            try { wm.addView(dot, lp); markers.add(dot) } catch (_: Exception) { }
        }
    }
    private fun toggleMarkers() { if (markers.isEmpty()) showMarkers() else removeMarkers() }
    private fun removeMarkers() { markers.forEach { try { wm.removeView(it) } catch (_: Exception) {} }; markers.clear() }

    private fun attachDrag(view: android.view.View, p: WindowManager.LayoutParams) {
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0
        view.setOnTouchListener { _, e ->
            when (e.action) {
                android.view.MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ox=p.x; oy=p.y; true }
                android.view.MotionEvent.ACTION_MOVE -> { p.x=ox+(e.rawX-sx).toInt(); p.y=oy+(e.rawY-sy).toInt(); try { wm.updateViewLayout(view,p) } catch (_: Exception) {}; true }
                else -> false
            }
        }
    }
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) { super.onConfigurationChanged(newConfig); showMarkers() }
    override fun onDestroy() {
        TurboAccessibilityService.instance?.stop(); removeMarkers()
        panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panel = null; if (instance === this) instance = null; super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}

private object ToastMessage {
    fun show(context: android.content.Context, text: String) = android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show()
}
