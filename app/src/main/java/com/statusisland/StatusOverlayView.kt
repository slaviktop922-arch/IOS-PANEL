package com.statusisland

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telephony.PhoneStateListener
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.text.format.DateFormat
import android.view.View
import java.util.Date

/** Draws status glyphs only: no bar, background, blur, or Dynamic Island capsule. */
class StatusOverlayView(context: Context) : View(context) {
    private val prefs = context.getSharedPreferences(OverlayService.PREFS, Context.MODE_PRIVATE)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val handler = Handler(Looper.getMainLooper())
    private var batteryPercent = 100
    private var wifiConnected = false
    private var signalLevel = -1
    private var alarmSet = false
    private var telephonyManager: TelephonyManager? = null
    private var telephonyCallback: TelephonyCallback? = null

    @Suppress("DEPRECATION")
    private val legacySignalListener = object : PhoneStateListener() {
        override fun onSignalStrengthsChanged(signalStrength: SignalStrength?) {
            signalLevel = signalStrength?.level ?: -1
            invalidate()
        }
    }

    private val refresh = object : Runnable {
        override fun run() {
            refreshSystemState()
            invalidate()
            handler.postDelayed(this, 1000L)
        }
    }

    init {
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        refreshSystemState()
        startSignalListener()
        handler.post(refresh)
    }

    private fun refreshSystemState() {
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, 100) ?: 100
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        batteryPercent = (level * 100 / scale).coerceIn(0, 100)

        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
        wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        alarmSet = try {
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarm.nextAlarmClock != null
        } catch (_: Exception) { false }
    }

    private fun startSignalListener() {
        if (Build.VERSION.SDK_INT < 23 ||
            context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            signalLevel = -1
            return
        }
        try {
            telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            if (Build.VERSION.SDK_INT >= 31) {
                val callback = object : TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
                    override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                        signalLevel = signalStrength.level.coerceIn(0, 4)
                        postInvalidate()
                    }
                }
                telephonyCallback = callback
                telephonyManager?.registerTelephonyCallback(context.mainExecutor, callback)
            } else {
                @Suppress("DEPRECATION")
                telephonyManager?.listen(legacySignalListener, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS)
            }
        } catch (_: SecurityException) {
            signalLevel = -1
        } catch (_: Exception) {
            signalLevel = -1
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val density = resources.displayMetrics.density
        val scale = prefs.getInt(OverlayService.KEY_SIZE, 100).coerceIn(75, 130) / 100f
        val color = if (prefs.getBoolean(OverlayService.KEY_DARK, false)) 0xFF171717.toInt() else 0xFFFFFFFF.toInt()
        paint.color = color
        paint.alpha = 255
        paint.style = Paint.Style.FILL
        paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
        paint.textSize = 16.5f * density * scale

        val timePattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"
        val time = DateFormat.format(timePattern, Date()).toString()
        val left = 17f * density
        val baseline = 26f * density * scale
        canvas.drawText(time, left, baseline, paint)

        if (alarmSet) {
            val alarmX = left + paint.measureText(time) + 8f * density
            drawAlarm(canvas, alarmX, 18f * density * scale, 6.7f * density * scale)
        }

        val right = width - 16f * density
        val batteryX = right - 27f * density
        val wifiX = right - 66f * density
        val signalX = right - 111f * density
        drawSignal(canvas, signalX, 8f * density, density, scale)
        if (wifiConnected) drawWifi(canvas, wifiX, 16f * density, density * scale)
        drawBattery(canvas, batteryX, 9f * density, density, batteryPercent)
    }

    private fun drawSignal(canvas: Canvas, x: Float, top: Float, density: Float, scale: Float) {
        val heights = floatArrayOf(5f, 8f, 11f, 15f)
        val activeBars = if (signalLevel < 0) 0 else signalLevel
        for (index in heights.indices) {
            val left = x + index * 5f * density * scale
            val topY = top * scale + (15f - heights[index]) * density * scale
            val right = left + 3.1f * density * scale
            val bottom = top * scale + 15f * density * scale
            paint.style = if (activeBars < 0) Paint.Style.STROKE else Paint.Style.FILL
            paint.alpha = if (index < activeBars || activeBars == 0 && signalLevel < 0) 255 else 100
            canvas.drawRoundRect(RectF(left, topY, right, bottom), 1.2f * density, 1.2f * density, paint)
        }
        paint.alpha = 255
        paint.style = Paint.Style.FILL
    }

    private fun drawWifi(canvas: Canvas, cx: Float, cy: Float, s: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.1f * s
        paint.strokeCap = Paint.Cap.ROUND
        val path = Path().apply {
            moveTo(cx - 10f*s, cy - 3f*s); quadTo(cx, cy - 13f*s, cx + 10f*s, cy - 3f*s)
            moveTo(cx - 6.5f*s, cy + 1f*s); quadTo(cx, cy - 5f*s, cx + 6.5f*s, cy + 1f*s)
            moveTo(cx - 3f*s, cy + 5f*s); quadTo(cx, cy + 2f*s, cx + 3f*s, cy + 5f*s)
        }
        canvas.drawPath(path, paint)
        paint.style = Paint.Style.FILL
        canvas.drawCircle(cx, cy + 8f*s, 1.7f*s, paint)
    }

    private fun drawBattery(canvas: Canvas, x: Float, y: Float, density: Float, percent: Int) {
        val width = 26f * density
        val height = 14f * density
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.3f * density
        canvas.drawRoundRect(RectF(x, y, x + width, y + height), 3f*density, 3f*density, paint)
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(RectF(x + 2f*density, y + 2f*density,
            x + 2f*density + (width - 4f*density) * percent / 100f, y + height - 2f*density),
            1.5f*density, 1.5f*density, paint)
        canvas.drawRect(x + width, y + 4f*density, x + width + 2f*density, y + 10f*density, paint)

        val oldColor = paint.color
        val labelColor = if (oldColor == 0xFFFFFFFF.toInt()) 0xFF171717.toInt() else 0xFFFFFFFF.toInt()
        paint.color = labelColor
        paint.textSize = 8.5f * density
        paint.typeface = android.graphics.Typeface.create("sans-serif-bold", android.graphics.Typeface.NORMAL)
        val label = percent.toString()
        val textWidth = paint.measureText(label)
        canvas.drawText(label, x + 13f*density - textWidth/2f, y + 10.3f*density, paint)
        paint.color = oldColor
    }

    private fun drawAlarm(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.7f * resources.displayMetrics.density
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawCircle(cx, cy, radius, paint)
        canvas.drawLine(cx, cy, cx, cy - radius*0.48f, paint)
        canvas.drawLine(cx, cy, cx + radius*0.48f, cy + radius*0.28f, paint)
        paint.style = Paint.Style.FILL
        canvas.drawCircle(cx-radius*0.9f, cy-radius*1.02f, radius*0.25f, paint)
        canvas.drawCircle(cx+radius*0.9f, cy-radius*1.02f, radius*0.25f, paint)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(refresh)
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                telephonyCallback?.let { telephonyManager?.unregisterTelephonyCallback(it) }
            } else {
                @Suppress("DEPRECATION")
                telephonyManager?.listen(legacySignalListener, PhoneStateListener.LISTEN_NONE)
            }
        } catch (_: Exception) {}
        telephonyCallback = null
        telephonyManager = null
        super.onDetachedFromWindow()
    }
}
