package com.statusisland

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Button
import android.widget.Toast

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences(OverlayService.PREFS, MODE_PRIVATE) }
    private lateinit var panelSwitch: Switch
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(26), dp(22), dp(28))
            setBackgroundColor(0xFF111216.toInt())
        }
        val scroll = ScrollView(this).apply { addView(page) }

        page.addView(TextView(this).apply {
            text = "Status Island"
            textSize = 29f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = android.graphics.Typeface.create("sans-serif-medium", 0)
        })
        page.addView(TextView(this).apply {
            text = "Прозрачные часы и системные значки без фона и чёрной капсулы"
            textSize = 15f
            setTextColor(0xFFB8BAC4.toInt())
            setPadding(0, dp(8), 0, dp(22))
        })

        panelSwitch = Switch(this).apply {
            text = "Показывать панель"
            textSize = 18f
            setTextColor(0xFFFFFFFF.toInt())
            isChecked = prefs.getBoolean(OverlayService.KEY_ACTIVE, false)
            setOnCheckedChangeListener { _, checked ->
                if (checked) enablePanel() else disablePanel()
            }
        }
        page.addView(panelSwitch, matchWrap().apply { bottomMargin = dp(12) })

        statusText = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFFB8BAC4.toInt())
            setPadding(0, 0, 0, dp(16))
        }
        page.addView(statusText)

        page.addView(makeButton("Разрешение «Поверх других приложений»") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        })
        page.addView(makeButton("Разрешить определение уровня мобильного сигнала") {
            if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.READ_PHONE_STATE), REQUEST_PHONE)
            } else {
                Toast.makeText(this, "Разрешение уже выдано", Toast.LENGTH_SHORT).show()
            }
        })
        if (Build.VERSION.SDK_INT >= 33) {
            page.addView(makeButton("Разрешить постоянное уведомление службы") {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
            })
        }

        addSection(page, "Положение и размер")
        addSlider(page, "Смещение по горизонтали", -60, 60, prefs.getInt(OverlayService.KEY_X, 0), OverlayService.KEY_X)
        addSlider(page, "Смещение по вертикали", -20, 50, prefs.getInt(OverlayService.KEY_Y, 0), OverlayService.KEY_Y)
        addSlider(page, "Размер значков и времени", 75, 130, prefs.getInt(OverlayService.KEY_SIZE, 100), OverlayService.KEY_SIZE)

        val darkIcons = CheckBox(this).apply {
            text = "Тёмные значки (для светлого фона)"
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            isChecked = prefs.getBoolean(OverlayService.KEY_DARK, false)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(OverlayService.KEY_DARK, checked).apply() }
        }
        page.addView(darkIcons, matchWrap().apply { topMargin = dp(10); bottomMargin = dp(12) })

        page.addView(makeButton("Вернуть настройки по умолчанию") {
            prefs.edit()
                .putInt(OverlayService.KEY_X, 0)
                .putInt(OverlayService.KEY_Y, 0)
                .putInt(OverlayService.KEY_SIZE, 100)
                .putBoolean(OverlayService.KEY_DARK, false)
                .apply()
            recreate()
        })

        page.addView(TextView(this).apply {
            text = "Важно: Android и прошивка Xiaomi могут оставлять штатную строку состояния поверх или рядом с этой панелью. Обычное приложение не имеет системного права полностью заменить её во всех приложениях. Это проверим отдельно на Redmi 13C."
            textSize = 12f
            setTextColor(0xFF9295A0.toInt())
            setPadding(0, dp(22), 0, 0)
        })

        setContentView(scroll)
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::panelSwitch.isInitialized) {
            panelSwitch.isChecked = prefs.getBoolean(OverlayService.KEY_ACTIVE, false)
            refreshStatus()
        }
    }

    private fun enablePanel() {
        if (!Settings.canDrawOverlays(this)) {
            panelSwitch.isChecked = false
            Toast.makeText(this, "Сначала выдай разрешение «Поверх других приложений»", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        prefs.edit().putBoolean(OverlayService.KEY_ACTIVE, true).apply()
        val intent = Intent(this, OverlayService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        refreshStatus()
    }

    private fun disablePanel() {
        prefs.edit().putBoolean(OverlayService.KEY_ACTIVE, false).apply()
        stopService(Intent(this, OverlayService::class.java))
        refreshStatus()
    }

    private fun refreshStatus() {
        val overlayGranted = Settings.canDrawOverlays(this)
        val phoneGranted = Build.VERSION.SDK_INT < 23 || checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        statusText.text = "Наложение: ${if (overlayGranted) "разрешено" else "нужно разрешение"}" +
            "\\nУровень мобильного сигнала: ${if (phoneGranted) "доступен" else "нужно разрешение"}"
    }

    private fun addSection(parent: LinearLayout, title: String) {
        parent.addView(TextView(this).apply {
            text = title
            textSize = 19f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, dp(24), 0, dp(8))
            typeface = android.graphics.Typeface.create("sans-serif-medium", 0)
        })
    }

    private fun addSlider(parent: LinearLayout, title: String, min: Int, max: Int, initial: Int, key: String) {
        val label = TextView(this).apply {
            text = "$title: $initial"
            textSize = 15f
            setTextColor(0xFFE5E6EB.toInt())
        }
        parent.addView(label, matchWrap().apply { topMargin = dp(8) })
        parent.addView(SeekBar(this).apply {
            this.max = max - min
            progress = (initial - min).coerceIn(0, max - min)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val value = min + progress
                    label.text = "$title: $value"
                    prefs.edit().putInt(key, value).apply()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }, matchWrap().apply { bottomMargin = dp(8) })
    }

    private fun makeButton(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun matchWrap() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    @Deprecated("Deprecated in Android")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PHONE && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED &&
            prefs.getBoolean(OverlayService.KEY_ACTIVE, false)) {
            val i = Intent(this, OverlayService::class.java)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
        }
        refreshStatus()
    }

    companion object {
        private const val REQUEST_PHONE = 101
        private const val REQUEST_NOTIFICATIONS = 102
    }
}
