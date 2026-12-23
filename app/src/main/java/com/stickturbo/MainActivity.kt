package com.stickturbo

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import android.graphics.Color

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("turbo", MODE_PRIVATE)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(Color.rgb(18, 20, 27))
        }
        fun label(s: String, size: Float = 16f) = TextView(this).apply {
            text = s; textSize = size; setTextColor(Color.WHITE)
            setPadding(0, 10, 0, 8)
        }
        layout.addView(label("STICK TURBO", 25f))
        layout.addView(label("Автоматические вертикальные свайпы", 14f))
        val access = Button(this).apply {
            text = "1. Включить службу специальных возможностей"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        layout.addView(access)
        val overlay = Button(this).apply {
            text = "2. Разрешение поверх других окон"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")))
                } else {
                    startService(Intent(this@MainActivity, OverlayService::class.java))
                }
            }
        }
        layout.addView(overlay)
        layout.addView(label("Скорость", 18f))
        val speedText = label("", 14f)
        layout.addView(speedText)
        val speed = SeekBar(this).apply {
            max = 250
            progress = (prefs.getFloat("speed", 1f) * 100).toInt().coerceIn(50, 300) - 50
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    val v = (p + 50) / 100f
                    speedText.text = String.format("%.2fx · свайп %.0f мс", v, 40f / v)
                    prefs.edit().putFloat("speed", v).apply()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        layout.addView(speed)
        speedText.text = String.format("%.2fx · свайп %.0f мс", prefs.getFloat("speed", 1f), 40f / prefs.getFloat("speed", 1f))
        layout.addView(label("Интервал между свайпами: 7 мс по исходному профилю", 13f))
        layout.addView(label("Профиль: два чередующихся свайпа вверх/вниз. Координаты масштабируются под экран.", 13f))
        layout.addView(label("После выдачи разрешений панель запускается кнопкой выше. STOP останавливает жесты сразу.", 13f))
        setContentView(ScrollView(this).apply { addView(layout) })
    }
}
