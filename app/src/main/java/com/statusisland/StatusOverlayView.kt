package com.statusisland

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.text.format.DateFormat
import android.view.View
import java.util.Date

/** Transparent, non-interactive status glyphs. No background or island capsule. */
class StatusOverlayView(context: Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    private val handler = Handler(Looper.getMainLooper())
    private var battery = 100
    private var wifi = false
    private val refresh = object : Runnable {
        override fun run() {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            battery = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 100) ?: 100
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            wifi = cm.getNetworkCapabilities(cm.activeNetwork)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            invalidate()
            handler.postDelayed(this, 1000)
        }
    }

    init { setLayerType(View.LAYER_TYPE_SOFTWARE, null); handler.post(refresh) }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val s = resources.displayMetrics.density
        p.style = Paint.Style.FILL
        p.alpha = 255
        p.typeface = android.graphics.Typeface.create("sans-serif-medium", 0)
        p.textSize = 17f * s
        val format = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"
        c.drawText(DateFormat.format(format, Date()).toString(), 18f*s, 27f*s, p)
        alarm(c, 83f*s, 20f*s, 7f*s)

        val right = width - 18f*s
        val sx = right - 115f*s
        floatArrayOf(5f, 8f, 12f, 16f).forEachIndexed { i, h ->
            c.drawRoundRect(RectF(sx+i*5f*s, 9f*s+(16f-h)*s, sx+(i*5f+3f)*s, 25f*s), s, s, p)
        }
        wifiIcon(c, right-72f*s, 16f*s, s)

        val bx = right-38f*s; val by = 10f*s
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f*s
        c.drawRoundRect(RectF(bx,by,bx+25f*s,by+14f*s),3f*s,3f*s,p)
        p.style = Paint.Style.FILL
        c.drawRect(bx+25f*s,by+4f*s,bx+27f*s,by+10f*s,p)
        p.textSize = 9f*s
        p.typeface = android.graphics.Typeface.create("sans-serif-bold",0)
        val label = battery.toString()
        c.drawText(label,bx+12.5f*s-p.measureText(label)/2f,by+10.5f*s,p)
    }

    private fun alarm(c: Canvas, x: Float, y: Float, r: Float) {
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.8f*resources.displayMetrics.density
        c.drawCircle(x,y,r,p); c.drawLine(x,y,x,y-r*0.55f,p)
        c.drawLine(x,y,x+r*0.55f,y+r*0.3f,p)
        p.style = Paint.Style.FILL
        c.drawCircle(x-r*0.9f,y-r*1.05f,r*0.28f,p)
        c.drawCircle(x+r*0.9f,y-r*1.05f,r*0.28f,p)
        c.drawLine(x-r*0.8f,y+r*0.9f,x-r*1.2f,y+r*1.35f,p)
        c.drawLine(x+r*0.8f,y+r*0.9f,x+r*1.2f,y+r*1.35f,p)
    }

    private fun wifiIcon(c: Canvas, x: Float, y: Float, s: Float) {
        p.style = Paint.Style.STROKE; p.strokeWidth = 2.2f*s
        val path = Path().apply {
            moveTo(x-11f*s,y-3f*s); quadTo(x,y-14f*s,x+11f*s,y-3f*s)
            moveTo(x-7f*s,y+1f*s); quadTo(x,y-6f*s,x+7f*s,y+1f*s)
            moveTo(x-3f*s,y+5f*s); quadTo(x,y+2f*s,x+3f*s,y+5f*s)
        }
        c.drawPath(path,p); p.style = Paint.Style.FILL; c.drawCircle(x,y+8f*s,1.8f*s,p)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(refresh)
        super.onDetachedFromWindow()
    }
}
