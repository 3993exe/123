package com.stickturbo

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 28, 28, 28)
        }
        layout.addView(TextView(this).apply {
            text = "Stick Turbo\n\nНастрой доступность и разрешение поверх окон. Затем открой игру и нажми плавающую кнопку."
            textSize = 18f
        })
        val overlay = Button(this).apply { text = "Разрешить поверх окон" }
        overlay.setOnClickListener {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")))
        }
        layout.addView(overlay)
        val accessibility = Button(this).apply { text = "Включить службу доступности" }
        accessibility.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        layout.addView(accessibility)
        val help = TextView(this).apply {
            text = "\nУправление: плавающая кнопка START/STOP. Вращай/перемещай её в свободную область. Жесты отправляются в зоне стика слева снизу. Сначала проверь в тренировочной комнате."
            textSize = 15f
        }
        layout.addView(help)
        setContentView(layout)
        if (Settings.canDrawOverlays(this)) startService(Intent(this, OverlayService::class.java))
    }

    override fun onResume() {
        super.onResume()
        if (Settings.canDrawOverlays(this)) startService(Intent(this, OverlayService::class.java))
    }
}
