package com.example.autotether

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val muted = 0xFF9DAABB.toInt()
    private val blue = 0xFF5AAEFF.toInt()
    private val connection by lazy { label("", 24f) }
    private val tethering by lazy { label("", 24f, blue) }

    private val refresh = object : Runnable {
        override fun run() {
            connection.text = Tether.connection(this@MainActivity)
            tethering.text = if (Tether.isOn()) "On" else "Off"
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = box(
            label("Auto USB Tethering", 28f),
            card(
                label("USB connection", 14f, muted), connection,
                label("USB tethering", 14f, muted), tethering
            ),
            card(
                toggle("Auto prompt on computer", Tether.get(this, "on"), ::setMonitoring),
                toggle("Open tethering screen on plug-in", Tether.get(this, "open"), ::setAutoOpen),
                toggle("Off on unplug (Android does this)", true) {}.apply { isEnabled = false }
            ),
            button("Open tethering settings") { startActivity(Tether.intent(this)) },
            button("Hands-free setup") { developerOptions() },
            label("In Developer options, set “Default USB configuration” to “USB tethering”.", 14f, muted)
        )
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(page)
        })
    }

    override fun onResume() {
        super.onResume()
        if (Tether.get(this, "on")) MonitorService.start(this)
        refresh.run()
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }

    private fun setMonitoring(on: Boolean) {
        Tether.set(this, "on", on)
        if (!on) {
            stopService(Intent(this, MonitorService::class.java))
            return
        }
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        MonitorService.start(this)
    }

    private fun setAutoOpen(on: Boolean) {
        Tether.set(this, "open", on)
        if (on && !Settings.canDrawOverlays(this)) startActivity(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
        )
    }

    private fun developerOptions() {
        val enabled = Settings.Global.getInt(contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        if (!enabled) Toast.makeText(this, "Tap Build number 7 times, then try again", Toast.LENGTH_LONG).show()
        startActivity(Intent(
            if (enabled) Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
            else Settings.ACTION_DEVICE_INFO_SETTINGS
        ))
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun label(value: String, size: Float, color: Int = Color.WHITE) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun toggle(title: String, checked: Boolean, action: (Boolean) -> Unit) = Switch(this).apply {
        text = title
        textSize = 16f
        isChecked = checked
        setPadding(0, dp(12), 0, dp(12))
        setOnCheckedChangeListener { _, value -> action(value) }
    }

    private fun button(title: String, action: () -> Unit) = Button(this).apply {
        text = title
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun box(vararg views: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(16), dp(20), dp(16))
        views.forEach { addView(it) }
    }

    private fun card(vararg views: View) = box(*views).apply {
        background = GradientDrawable().apply {
            setColor(0xFF1C2430.toInt())
            cornerRadius = dp(16).toFloat()
        }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) }
    }
}
