package com.statusisland

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 28)
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(0xFF151515.toInt())
        }
        val title = TextView(this).apply {
            text = "Status Island"; textSize = 28f; setTextColor(0xFFFFFFFF.toInt())
        }
        val description = TextView(this).apply {
            text = "Прозрачная строка времени и системных значков"
            textSize = 16f; setTextColor(0xFFCCCCCC.toInt()); setPadding(0, 14, 0, 24)
        }
        val permission = Button(this).apply {
            text = "Разрешить отображение поверх окон"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity))
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                else Toast.makeText(this@MainActivity, "Разрешение уже выдано", Toast.LENGTH_SHORT).show()
            }
        }
        val start = Button(this).apply {
            text = "Запустить панель"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Сначала разреши отображение поверх окон", Toast.LENGTH_LONG).show()
                } else {
                    val i = Intent(this@MainActivity, OverlayService::class.java)
                    if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
                }
            }
        }
        val stop = Button(this).apply {
            text = "Остановить панель"
            setOnClickListener { stopService(Intent(this@MainActivity, OverlayService::class.java)) }
        }
        listOf(title, description, permission, start, stop).forEach {
            root.addView(it, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 })
        }
        setContentView(root)
    }
}
