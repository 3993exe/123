package com.stickturbo
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
class OverlayService:Service(){
 companion object{var speedMs=60;var amplitude=45}
 private lateinit var wm:WindowManager;private var b:Button?=null
 override fun onCreate(){super.onCreate();wm=getSystemService(WINDOW_SERVICE) as WindowManager
 val btn=Button(this).apply{text="⚡\nTURBO";textSize=13f;setTextColor(Color.WHITE);setBackgroundColor(Color.rgb(70,90,220));setOnClickListener{TurboAccessibilityService.instance?.configure(speedMs,amplitude);TurboAccessibilityService.instance?.toggle();text=if(TurboAccessibilityService.instance?.running==true)"⏸\nSTOP" else "⚡\nTURBO"}}
 b=btn;val p=WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.START;x=20;y=350}
 wm.addView(btn,p);btn.setOnTouchListener(object:android.view.View.OnTouchListener{var sx=0f;var sy=0f;var ox=0;var oy=0;var moved=false
 override fun onTouch(v:android.view.View,e:android.view.MotionEvent):Boolean{when(e.action){android.view.MotionEvent.ACTION_DOWN->{sx=e.rawX;sy=e.rawY;ox=p.x;oy=p.y;moved=false;return true};android.view.MotionEvent.ACTION_MOVE->{if(kotlin.math.abs(e.rawX-sx)>8||kotlin.math.abs(e.rawY-sy)>8)moved=true;p.x=ox+(e.rawX-sx).toInt();p.y=oy+(e.rawY-sy).toInt();wm.updateViewLayout(btn,p);return true};android.view.MotionEvent.ACTION_UP->{if(!moved)v.performClick();return true}};return false}})
 }
 override fun onDestroy(){b?.let{wm.removeView(it)};super.onDestroy()}
 override fun onBind(intent:Intent?):IBinder?=null
}
