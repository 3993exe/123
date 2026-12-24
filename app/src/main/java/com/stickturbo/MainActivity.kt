package com.stickturbo

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        status = TextView(this).apply {
            textSize = 16f
            gravity = Gravity.CENTER
        }
        val openSettings = Button(this).apply {
            text = "Открыть настройки спец. возможностей"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val refresh = Button(this).apply {
            text = "Проверить статус"
            setOnClickListener { refreshStatus() }
        }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            addView(status)
            addView(openSettings)
            addView(refresh)
        })
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        status.text = if (TurboAccessibilityService.instance != null) {
            "Служба включена. Панель управления показана поверх игры."
        } else {
            "Служба выключена. Включите Stick Turbo в настройках спец. возможностей."
        }
    }
}
