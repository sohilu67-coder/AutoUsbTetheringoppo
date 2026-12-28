package com.example.autotether

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

private const val ONGOING = 1
private const val PROMPT = 2

class MonitorService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val manager by lazy { getSystemService(NotificationManager::class.java) }
    private var onComputer = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val now = Tether.plugged(intent) == BatteryManager.BATTERY_PLUGGED_USB
            if (now == onComputer) return
            onComputer = now
            handler.removeCallbacksAndMessages(null)
            // The delay lets charger detection settle and any system auto-tethering start.
            if (now) handler.postDelayed({ prompt() }, 3000) else manager.cancel(PROMPT)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        manager.createNotificationChannel(
            NotificationChannel("monitor", "Monitoring", NotificationManager.IMPORTANCE_LOW))
        manager.createNotificationChannel(
            NotificationChannel("prompt", "Computer connected", NotificationManager.IMPORTANCE_HIGH))
        registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(
            ONGOING, note("monitor", "Watching for a computer").setOngoing(true).build(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        )
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterReceiver(receiver)
        handler.removeCallbacksAndMessages(null)
        manager.cancel(PROMPT)
        super.onDestroy()
    }

    private fun note(channel: String, title: String) = Notification.Builder(this, channel)
        .setSmallIcon(R.drawable.ic_usb)
        .setContentTitle(title)
        .setContentText("Tap to open tethering settings")
        .setContentIntent(Tether.pending(this))

    private fun prompt() {
        if (Tether.isOn()) return
        manager.notify(PROMPT, note("prompt", "Turn on USB tethering").setAutoCancel(true).build())
        // Background screen launches need the overlay permission on Android 10+.
        if (Tether.get(this, "open") && Settings.canDrawOverlays(this)) startActivity(Tether.intent(this))
    }

    companion object {
        fun start(c: Context) {
            c.startForegroundService(Intent(c, MonitorService::class.java))
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val expected = intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (expected && Tether.get(context, "on")) MonitorService.start(context)
    }
}

class TetherTile : TileService() {
    override fun onStartListening() {
        val tile = qsTile ?: return
        tile.state = if (Tether.isOn()) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    override fun onClick() {
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(Tether.pending(this))
        else startActivityAndCollapse(Tether.intent(this))
    }
}
