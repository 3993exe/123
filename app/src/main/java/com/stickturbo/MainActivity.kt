package com.stickturbo

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.rgb(15, 18, 29))
        }
        fun label(s: String, size: Float = 16f) = TextView(this).apply {
            text = s; textSize = size; setTextColor(Color.WHITE); setPadding(0, 10, 0, 10)
        }
        fun button(text: String, action: () -> Unit) = Button(this).apply { this.text = text; setOnClickListener { action() } }
        root.addView(label("⚡ STICK TURBO", 28f))
        root.addView(label("Исправленная версия: точки, быстрый спин и приоритет STOP"))
        root.addView(button("РАЗРЕШИТЬ ПОВЕРХ ОКОН") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        })
        root.addView(button("ВКЛЮЧИТЬ ACCESSIBILITY") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        root.addView(label("Скорость", 18f))
        val speed = SeekBar(this).apply { max = 90; progress = 55 }
        root.addView(speed)
        root.addView(label("Амплитуда", 18f))
        val amp = SeekBar(this).apply { max = 100; progress = 45 }
        root.addView(amp)
        root.addView(button("ПОКАЗАТЬ ПАНЕЛЬ STICK TURBO") {
            if (Settings.canDrawOverlays(this)) {
                OverlayService.speedMs = (110 - speed.progress).coerceAtLeast(20)
                OverlayService.amplitude = amp.progress.coerceAtLeast(5)
                startService(Intent(this, OverlayService::class.java))
            } else {
                Toast.makeText(this, "Сначала разреши плавающее окно", Toast.LENGTH_SHORT).show()
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        })
        root.addView(label("STOP также срабатывает при отмене жеста системой или ручным касанием.", 13f))
        setContentView(ScrollView(this).apply { addView(root) })
    }
}
