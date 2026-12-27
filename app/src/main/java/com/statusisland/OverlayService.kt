package com.statusisland

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager

class OverlayService : Service(), SharedPreferences.OnSharedPreferenceChangeListener {
    private lateinit var windowManager: WindowManager
    private lateinit var prefs: SharedPreferences
    private var overlay: StatusOverlayView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(this)
        if (!Settings.canDrawOverlays(this)) {
            prefs.edit().putBoolean(KEY_ACTIVE, false).apply()
            stopSelf()
            return
        }
        startForeground(NOTIFICATION_ID, buildNotification())
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        overlay = StatusOverlayView(this)
        layoutParams = createLayoutParams()
        try {
            windowManager.addView(overlay, layoutParams)
        } catch (_: Exception) {
            prefs.edit().putBoolean(KEY_ACTIVE, false).apply()
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    private fun createLayoutParams(): WindowManager.LayoutParams {
        val size = prefs.getInt(KEY_SIZE, 100).coerceIn(75, 130) / 100f
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            dp((38f * size).toInt()),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.getInt(KEY_X, 0)
            y = prefs.getInt(KEY_Y, 0)
        }
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (key == KEY_ACTIVE && prefs.getBoolean(KEY_ACTIVE, false).not()) {
            stopSelf()
            return
        }
        val view = overlay ?: return
        view.invalidate()
        val params = layoutParams ?: return
        val size = prefs.getInt(KEY_SIZE, 100).coerceIn(75, 130) / 100f
        params.height = dp((38f * size).toInt())
        params.x = prefs.getInt(KEY_X, 0)
        params.y = prefs.getInt(KEY_Y, 0)
        try { windowManager.updateViewLayout(view, params) } catch (_: Exception) {}
    }

    private fun buildNotification(): Notification {
        val channelId = "status_island_service"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "Status Island", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Постоянная работа прозрачной панели"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId) else Notification.Builder(this)
        return builder.setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Status Island")
            .setContentText("Прозрачная панель активна")
            .setContentIntent(open)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(this)
        overlay?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        overlay = null
        layoutParams = null
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val PREFS = "status_island_settings"
        const val KEY_ACTIVE = "panel_active"
        const val KEY_X = "panel_x"
        const val KEY_Y = "panel_y"
        const val KEY_SIZE = "panel_size"
        const val KEY_DARK = "dark_icons"
        private const val NOTIFICATION_ID = 72
    }
}
