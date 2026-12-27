package com.statusisland

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
import android.widget.Toast

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences(OverlayService.PREFS, MODE_PRIVATE) }
    private lateinit var panelSwitch: Switch
    private lateinit var statusText: TextView
    private lateinit var overlayStatus: TextView
    private lateinit var phoneStatus: TextView
    private lateinit var notificationStatus: TextView

    private val bg = 0xFF0B0915.toInt()
    private val surface = 0xFF19152A.toInt()
    private val surfaceAlt = 0xFF211B37.toInt()
    private val border = 0xFF3B3157.toInt()
    private val white = 0xFFF8F6FF.toInt()
    private val muted = 0xFFAAA4BC.toInt()
    private val accent = 0xFFB18CFF.toInt()
    private val accent2 = 0xFF7655E8.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = 0xFF08070E.toInt()
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(30))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF17102D.toInt(), 0xFF100E1D.toInt(), 0xFF090A12.toInt())
            )
        }
        val scroll = ScrollView(this).apply {
            clipToPadding = false
            isFillViewport = true
            setBackgroundColor(bg)
            addView(page)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = TextView(this).apply {
            text = "◉"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(white)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF9A6CFF.toInt(), 0xFF5938C9.toInt())).apply {
                cornerRadius = dp(17).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(54))
        }
        header.addView(logo)
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
        }
        heading.addView(text("IOS PANEL", 21f, white, true))
        heading.addView(text("Прозрачная строка состояния", 12f, muted))
        header.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        val version = TextView(this).apply {
            text = "BETA"
            textSize = 10f
            letterSpacing = .12f
            setTextColor(0xFFE0D2FF.toInt())
            background = rounded(0x443F2D70, 0x775F48A0, 40f)
            setPadding(dp(11), dp(7), dp(11), dp(7))
        }
        header.addView(version)
        page.addView(header, matchWrap().apply { bottomMargin = dp(22) })

        val liveCard = card(page, 18)
        val liveTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        liveTop.addView(text("ПАНЕЛЬ", 11f, accent, true).apply { letterSpacing = .14f },
            LinearLayout.LayoutParams(0, -2, 1f))
        liveTop.addView(TextView(this).apply {
            text = "●  LIVE"
            textSize = 10f
            letterSpacing = .08f
            setTextColor(0xFF8DE2B4.toInt())
            background = rounded(0x223EAA78, 0x4448B982, 40f)
            setPadding(dp(10), dp(6), dp(10), dp(6))
        })
        liveCard.addView(liveTop)
        val switchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(14), 0, dp(7))
        }
        val switchLabels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        switchLabels.addView(text("Показывать панель", 18f, white, true))
        switchLabels.addView(text("Включить прозрачные часы и значки", 12f, muted).apply {
            setPadding(0, dp(4), 0, 0)
        })
        switchRow.addView(switchLabels, LinearLayout.LayoutParams(0, -2, 1f))
        panelSwitch = Switch(this).apply {
            isChecked = prefs.getBoolean(OverlayService.KEY_ACTIVE, false)
            thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(0xFFF7F2FF.toInt(), 0xFFB4AEC2.toInt())
            )
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(0xFF8060D8.toInt(), 0xFF4A4556.toInt())
            )
            setOnCheckedChangeListener { _, checked ->
                if (checked) enablePanel() else disablePanel()
            }
        }
        switchRow.addView(panelSwitch)
        liveCard.addView(switchRow)
        statusText = text("", 12f, muted).apply { setPadding(0, dp(5), 0, 0) }
        liveCard.addView(statusText)

        sectionTitle(page, "РАЗРЕШЕНИЯ", "Нужно только для отображения и системных индикаторов")
        val permissions = card(page, 8)
        permissionRow(permissions, "Поверх других приложений", "Разрешить отображение панели", "ОТКРЫТЬ") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        divider(permissions)
        permissionRow(permissions, "Уровень мобильного сигнала", "Доступ к состоянию мобильной сети", "РАЗРЕШИТЬ") {
            if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.READ_PHONE_STATE), REQUEST_PHONE)
            } else Toast.makeText(this, "Разрешение уже выдано", Toast.LENGTH_SHORT).show()
        }
        if (Build.VERSION.SDK_INT >= 33) {
            divider(permissions)
            permissionRow(permissions, "Постоянное уведомление", "Чтобы Android не остановил службу", "РАЗРЕШИТЬ") {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
            }
        }
        overlayStatus = text("", 11f, muted).apply { setPadding(dp(14), dp(3), dp(14), dp(8)) }
        permissions.addView(overlayStatus)
        phoneStatus = text("", 11f, muted).apply { setPadding(dp(14), 0, dp(14), dp(8)) }
        permissions.addView(phoneStatus)
        notificationStatus = text("", 11f, muted).apply { setPadding(dp(14), 0, dp(14), dp(10)) }
        if (Build.VERSION.SDK_INT >= 33) permissions.addView(notificationStatus)

        sectionTitle(page, "ВНЕШНИЙ ВИД", "Подстрой положение и масштаб под экран")
        val appearance = card(page, 18)
        addSlider(appearance, "По горизонтали", -60, 60, prefs.getInt(OverlayService.KEY_X, 0), OverlayService.KEY_X, "px")
        addSlider(appearance, "По вертикали", -20, 50, prefs.getInt(OverlayService.KEY_Y, 0), OverlayService.KEY_Y, "px")
        addSlider(appearance, "Размер значков", 75, 130, prefs.getInt(OverlayService.KEY_SIZE, 100), OverlayService.KEY_SIZE, "%")

        val themeCard = card(page, 16)
        val darkRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val themeLabels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        themeLabels.addView(text("Тёмные значки", 15f, white, true))
        themeLabels.addView(text("Для светлых обоев и экранов", 11f, muted).apply {
            setPadding(0, dp(3), 0, 0)
        })
        darkRow.addView(themeLabels, LinearLayout.LayoutParams(0, -2, 1f))
        val darkIcons = Switch(this).apply {
            isChecked = prefs.getBoolean(OverlayService.KEY_DARK, false)
            thumbTintList = panelSwitch.thumbTintList
            trackTintList = panelSwitch.trackTintList
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(OverlayService.KEY_DARK, checked).apply()
            }
        }
        darkRow.addView(darkIcons)
        themeCard.addView(darkRow)

        val reset = TextView(this).apply {
            text = "↺    Сбросить настройки"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(white)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = rounded(0xFF30254E.toInt(), 0xFF514071.toInt(), 17f)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                prefs.edit()
                    .putInt(OverlayService.KEY_X, 0)
                    .putInt(OverlayService.KEY_Y, 0)
                    .putInt(OverlayService.KEY_SIZE, 100)
                    .putBoolean(OverlayService.KEY_DARK, false)
                    .apply()
                recreate()
            }
        }
        page.addView(reset, matchWrap().apply { topMargin = dp(17) })

        page.addView(text("IOS PANEL  •  Создано для Android", 11f, muted).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(23), 0, 0)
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

    private fun card(parent: LinearLayout, padding: Int): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(padding), dp(padding), dp(padding), dp(padding))
            background = rounded(surface, border, 22f)
        }
        parent.addView(box, matchWrap().apply { bottomMargin = dp(12) })
        return box
    }

    private fun sectionTitle(parent: LinearLayout, title: String, subtitle: String) {
        val group = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(13), dp(3), dp(10))
        }
        group.addView(text(title, 11f, accent, true).apply { letterSpacing = .15f })
        group.addView(text(subtitle, 12f, muted).apply { setPadding(0, dp(4), 0, 0) })
        parent.addView(group)
    }

    private fun permissionRow(parent: LinearLayout, title: String, subtitle: String, action: String, callback: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(12), dp(8), dp(12))
        }
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(text(title, 14f, white, true))
        labels.addView(text(subtitle, 11f, muted).apply { setPadding(0, dp(4), 0, 0) })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        val button = TextView(this).apply {
            text = action
            textSize = 10f
            letterSpacing = .04f
            gravity = Gravity.CENTER
            setTextColor(0xFFF4EEFF.toInt())
            background = rounded(0xFF493477.toInt(), 0xFF7054A9.toInt(), 12f)
            setPadding(dp(11), dp(10), dp(11), dp(10))
            isClickable = true
            isFocusable = true
            setOnClickListener { callback() }
        }
        row.addView(button)
        parent.addView(row, matchWrap())
    }

    private fun divider(parent: LinearLayout) {
        parent.addView(View(this).apply { setBackgroundColor(0xFF332B48.toInt()) },
            LinearLayout.LayoutParams(-1, dp(1)).apply { leftMargin = dp(10); rightMargin = dp(10) })
    }

    private fun addSlider(parent: LinearLayout, title: String, min: Int, max: Int, initial: Int, key: String, unit: String) {
        val label = text("", 13f, white, true)
        parent.addView(label)
        val seek = SeekBar(this).apply {
            this.max = max - min
            progress = (initial - min).coerceIn(0, max - min)
            progressTintList = ColorStateList.valueOf(accent2)
            thumbTintList = ColorStateList.valueOf(0xFFE4D8FF.toInt())
            progressBackgroundTintList = ColorStateList.valueOf(0xFF514A61.toInt())
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val value = min + progress
                    label.text = "$title     $value $unit"
                    if (fromUser) prefs.edit().putInt(key, value).apply()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        label.text = "$title     $initial $unit"
        parent.addView(seek, matchWrap().apply { topMargin = dp(1); bottomMargin = dp(14) })
    }

    private fun refreshStatus() {
        val overlayGranted = Settings.canDrawOverlays(this)
        val phoneGranted = Build.VERSION.SDK_INT < 23 || checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        val notificationGranted = Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        statusText.text = "Состояние: " + if (prefs.getBoolean(OverlayService.KEY_ACTIVE, false)) "панель включена" else "панель выключена"
        overlayStatus.text = "●  Отображение поверх окон: " + if (overlayGranted) "разрешено" else "не разрешено"
        phoneStatus.text = "●  Мобильный сигнал: " + if (phoneGranted) "доступ разрешён" else "доступ не выдан"
        if (::notificationStatus.isInitialized) {
            notificationStatus.text = "●  Уведомления: " + if (notificationGranted) "разрешены" else "не разрешены"
        }
    }

    private fun enablePanel() {
        if (!Settings.canDrawOverlays(this)) {
            panelSwitch.isChecked = false
            Toast.makeText(this, "Разреши отображение поверх других приложений", Toast.LENGTH_LONG).show()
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

    private fun rounded(color: Int, stroke: Int, radiusDp: Float): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp.toInt()).toFloat()
            setStroke(dp(1), stroke)
        }

    private fun text(value: String, size: Float, color: Int, medium: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = Typeface.create(if (medium) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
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
