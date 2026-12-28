package com.v2ray.ang.helper

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.MyVpnPrefs

/** My VPN: battery-optimisation exemption (Android only allows asking the user). */
object BatteryOptimizationHelper {

    fun isIgnoring(context: Context): Boolean = try {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.isIgnoringBatteryOptimizations(BuildConfig.APPLICATION_ID)
    } catch (_: Exception) {
        true
    }

    /** Opens the system "allow / deny" dialog; falls back to the battery-optimisation list. */
    @SuppressLint("BatteryLife")
    fun request(context: Context) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    .setData(Uri.parse("package:${BuildConfig.APPLICATION_ID}"))
            )
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) {
            }
        }
    }

    /** First launch only: asks once. */
    fun requestOnFirstLaunch(context: Context) {
        if (MmkvManager.decodeSettingsBool(MyVpnPrefs.PREF_BATTERY_ASKED, false)) return
        MmkvManager.encodeSettings(MyVpnPrefs.PREF_BATTERY_ASKED, true)
        if (!isIgnoring(context)) request(context)
    }
}
