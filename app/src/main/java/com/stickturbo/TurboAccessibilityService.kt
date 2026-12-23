package com.stickturbo
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
class TurboAccessibilityService:AccessibilityService(){
 companion object{var instance:TurboAccessibilityService?=null}
 var running=false;private set
 private val handler=Handler(Looper.getMainLooper());private var delay=60L;private var amplitude=45;private var direction=1
 override fun onServiceConnected(){instance=this}
 override fun onAccessibilityEvent(event:AccessibilityEvent?){}
 override fun onInterrupt(){stop()}
 fun configure(ms:Int,amp:Int){delay=ms.toLong();amplitude=amp.coerceIn(5,100)}
 fun toggle(){if(running)stop()else start()}
 private fun start(){running=true;direction=1;handler.post(loop)}
 private fun stop(){running=false;handler.removeCallbacks(loop)}
 private val loop=object:Runnable{override fun run(){if(!running)return
 val d=resources.displayMetrics;val cx=d.widthPixels*.16f;val cy=d.heightPixels*.78f;val off=d.widthPixels*(.025f+amplitude*.0011f);val tx=cx+direction*off;direction*=-1
 val path=Path().apply{moveTo(cx,cy);lineTo(tx,cy)}
 dispatchGesture(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path,0,delay.coerceAtLeast(25))).build(),null,null)
 handler.postDelayed(this,delay+8)}}
}
