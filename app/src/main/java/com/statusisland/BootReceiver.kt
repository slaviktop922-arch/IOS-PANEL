package com.statusisland

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = context.getSharedPreferences(OverlayService.PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(OverlayService.KEY_ACTIVE, false) || !Settings.canDrawOverlays(context)) return
        val service = Intent(context, OverlayService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service) else context.startService(service)
        } catch (_: Exception) {
            prefs.edit().putBoolean(OverlayService.KEY_ACTIVE, false).apply()
        }
    }
}
