package com.stickturbo
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.*
class MainActivity:Activity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
 val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(24,24,24,24);gravity=Gravity.CENTER_VERTICAL;setBackgroundColor(Color.rgb(15,18,29))}
 fun label(s:String,n:Float=16f)=TextView(this).apply{text=s;textSize=n;setTextColor(Color.WHITE);setPadding(0,10,0,10)}
 root.addView(label("⚡ STICK TURBO",28f));root.addView(label("Быстрое движение стика влево ↔ вправо"))
 root.addView(label("1. Разреши плавающее окно\n2. Включи Accessibility\n3. Открой Brawl Stars / Null's\n4. Нажми TURBO"))
 root.addView(Button(this).apply{text="РАЗРЕШИТЬ ПОВЕРХ ОКОН";setOnClickListener{startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))}})
 root.addView(Button(this).apply{text="ВКЛЮЧИТЬ ACCESSIBILITY";setOnClickListener{startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}})
 root.addView(label("Скорость переключения",18f));val speed=SeekBar(this).apply{max=90;progress=35};root.addView(speed)
 root.addView(label("Амплитуда движения",18f));val amp=SeekBar(this).apply{max=100;progress=45};root.addView(amp)
 root.addView(label("Android может ограничивать частоту жестов. Настройка приблизительная.",14f))
 root.addView(Button(this).apply{text="ПОКАЗАТЬ ПЛАВАЮЩУЮ КНОПКУ";setOnClickListener{OverlayService.speedMs=(95-speed.progress).coerceAtLeast(25);OverlayService.amplitude=amp.progress;startService(Intent(this@MainActivity,OverlayService::class.java))}})
 setContentView(ScrollView(this).apply{addView(root)})}
}
