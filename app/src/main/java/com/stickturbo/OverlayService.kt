package com.stickturbo

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.FrameLayout
import android.view.MotionEvent

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var panel: View? = null
    private var markers: View? = null
    private var selectedButton: Button? = null
    private var showingMarkers = true
    private var running = false
    private val presetNames = listOf("↑↓", "←→", "↗↙", "⟳")

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return }
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showPanel()
    }

    private fun params(): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 20; y = 220 }
    }

    private fun showPanel() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 8, 10, 8)
            background = bg(Color.rgb(27, 31, 42), 18)
        }
        val title = TextView(this).apply {
            text = "STICK TURBO  ·  STOP"; textSize = 13f; setTextColor(Color.WHITE)
            setPadding(8, 6, 8, 8)
        }
        root.addView(title)

        val presetLabel = TextView(this).apply {
            text = "ПРЕСЕТЫ"; textSize = 10f; setTextColor(Color.LTGRAY)
            setPadding(8, 2, 8, 4)
        }
        root.addView(presetLabel)
        val presetRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        presetNames.forEachIndexed { index, name ->
            val b = button(name, if (index == TurboAccessibilityService.selectedPreset) Color.rgb(35, 115, 190) else Color.DKGRAY) {
                TurboAccessibilityService.selectedPreset = index
                updatePresetButtons(presetRow)
                updateMarkers()
                title.text = "STICK TURBO · ${presetFullName(index)}"
            }
            b.tag = index
            presetRow.addView(b)
            if (index == TurboAccessibilityService.selectedPreset) selectedButton = b
        }
        root.addView(presetRow)

        val actionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actionRow.addView(button("▶ СТАРТ", Color.rgb(24, 145, 90)) {
            val svc = TurboAccessibilityService.instance
            if (svc == null) title.text = "Включи службу в настройках"
            else { svc.startTurbo(); running = true; title.text = "STICK TURBO · RUN"; }
        })
        actionRow.addView(button("■ STOP", Color.rgb(190, 55, 60)) {
            TurboAccessibilityService.instance?.stopTurbo()
            running = false; title.text = "STICK TURBO · STOP"
        })
        root.addView(actionRow)

        lateinit var markerButton: Button
        markerButton = button(if (showingMarkers) "Скрыть точки" else "Показать точки", Color.DKGRAY) {
            showingMarkers = !showingMarkers
            updateMarkers()
            markerButton.text = if (showingMarkers) "Скрыть точки" else "Показать точки"
        }
        root.addView(markerButton)
        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bottom.addView(button("— Свернуть", Color.DKGRAY) {
            panel?.let { v -> try { wm.removeView(v) } catch (_: Exception) {} }
            showMini()
        })
        bottom.addView(button("✕ Убрать", Color.DKGRAY) {
            TurboAccessibilityService.instance?.stopTurbo()
            stopSelf()
        })
        root.addView(bottom)

        panel = root
        wm.addView(root, params())
        updateMarkers()
        title.setOnTouchListener(object : View.OnTouchListener {
            var sx = 0f; var sy = 0f; var ox = 0; var oy = 0
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                val lp = root.layoutParams as WindowManager.LayoutParams
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ox=lp.x; oy=lp.y; return true }
                    MotionEvent.ACTION_MOVE -> { lp.x=ox+(e.rawX-sx).toInt(); lp.y=oy+(e.rawY-sy).toInt(); wm.updateViewLayout(root,lp); return true }
                }
                return true
            }
        })
    }

    private fun presetFullName(i: Int) = listOf("ВЕРХ / НИЗ", "ЛЕВО / ПРАВО", "ДИАГОНАЛИ", "ПО КРУГУ")[i]

    private fun updatePresetButtons(row: LinearLayout) {
        for (i in 0 until row.childCount) {
            val b = row.getChildAt(i) as? Button ?: continue
            b.background = bg(if (i == TurboAccessibilityService.selectedPreset) Color.rgb(35, 115, 190) else Color.DKGRAY, 12)
        }
    }

    private fun showMini() {
        val mini = TextView(this).apply {
            text = "ST"; textSize = 14f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); background = bg(Color.rgb(24, 110, 180), 40)
            setPadding(18, 12, 18, 12)
            setOnClickListener {
                try { wm.removeView(this) } catch (_: Exception) {}
                showPanel()
            }
        }
        panel = mini
        wm.addView(mini, params())
    }

    private fun updateMarkers() {
        markers?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        markers = null
        if (!showingMarkers) return
        val frame = FrameLayout(this)
        val dm = resources.displayMetrics
        val coords = when (TurboAccessibilityService.selectedPreset) {
            0 -> listOf(589f to 1427f, 591f to 1552f)
            1 -> listOf(360f to 1490f, 720f to 1490f)
            2 -> listOf(360f to 1310f, 720f to 1670f)
            else -> listOf(540f to 1310f, 720f to 1490f, 540f to 1670f, 360f to 1490f)
        }
        coords.forEachIndexed { i, c ->
            val dot = View(this).apply { background = bg(if (i == 0) Color.rgb(40, 220, 130) else Color.rgb(255, 180, 40), 30) }
            val x = (c.first / 1080f * dm.widthPixels).toInt()
            val y = (c.second / 2400f * dm.heightPixels).toInt()
            frame.addView(dot, FrameLayout.LayoutParams(18,18, Gravity.TOP or Gravity.LEFT).apply { leftMargin=x-9; topMargin=y-9 })
        }
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 0; y = 0 }
        markers = frame
        wm.addView(frame, p)
    }

    private fun button(t: String, c: Int, action: () -> Unit) = Button(this).apply {
        text = t; textSize = 11f; setTextColor(Color.WHITE); background = bg(c, 12)
        setOnClickListener { action() }
    }
    private fun bg(c: Int, r: Int) = GradientDrawable().apply { setColor(c); cornerRadius = r.toFloat() }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onDestroy() {
        TurboAccessibilityService.instance?.stopTurbo()
        listOfNotNull(panel, markers).forEach { try { wm.removeView(it) } catch (_: Exception) {} }
        panel = null; markers = null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
