package com.example.autotether

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.provider.Settings
import java.net.Inet4Address
import java.net.NetworkInterface

object Tether {
    private fun prefs(c: Context) = c.getSharedPreferences("prefs", Context.MODE_PRIVATE)
    fun get(c: Context, key: String) = prefs(c).getBoolean(key, false)
    fun set(c: Context, key: String, value: Boolean) = prefs(c).edit().putBoolean(key, value).apply()

    fun plugged(i: Intent?) = i?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0

    fun connection(c: Context) =
        when (plugged(c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))) {
            BatteryManager.BATTERY_PLUGGED_USB -> "Computer"
            0 -> "Not connected"
            else -> "Charger or charge-only port"
        }

    /** An rndis, ncm or usb interface with an IPv4 address means USB tethering is up. */
    fun isOn() = runCatching {
        NetworkInterface.getNetworkInterfaces().toList().any { n ->
            n.isUp && listOf("rndis", "ncm", "usb").any { n.name.startsWith(it) } &&
                n.inetAddresses.toList().any { it is Inet4Address }
        }
    }.getOrDefault(false)

    fun intent(c: Context): Intent {
        val tether = Intent("android.settings.TETHER_SETTINGS")
        val target = if (tether.resolveActivity(c.packageManager) != null) tether
        else Intent(Settings.ACTION_WIRELESS_SETTINGS)
        return target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun pending(c: Context): PendingIntent = PendingIntent.getActivity(
        c, 0, intent(c), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
}
