package com.stickturbo

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var button: Button? = null
    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val b = Button(this).apply {
            text = "TURBO: OFF"
            setOnClickListener {
                TurboAccessibilityService.instance?.toggle()
                text = if (TurboAccessibilityService.instance?.running == true) "TURBO: ON" else "TURBO: OFF"
            }
        }
        button = b
        val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 30; y = 250 }
        wm.addView(b, p)
        b.setOnTouchListener(object : android.view.View.OnTouchListener {
            var sx = 0f; var sy = 0f; var ox = 0; var oy = 0
            override fun onTouch(v: android.view.View, e: android.view.MotionEvent): Boolean {
                when (e.action) {
                    android.view.MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ox=p.x; oy=p.y; return true }
                    android.view.MotionEvent.ACTION_MOVE -> { p.x=ox+(e.rawX-sx).toInt(); p.y=oy+(e.rawY-sy).toInt(); wm.updateViewLayout(b,p); return true }
                    android.view.MotionEvent.ACTION_UP -> { v.performClick(); return true }
                }
                return false
            }
        })
    }
    override fun onDestroy() { button?.let { wm.removeView(it) }; super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
