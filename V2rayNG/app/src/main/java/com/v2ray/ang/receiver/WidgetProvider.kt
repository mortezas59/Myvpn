package com.v2ray.ang.receiver

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.CoreServiceManager
import com.v2ray.ang.core.LauncherManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.ServerGeo
import com.v2ray.ang.handler.ServerName
import com.v2ray.ang.handler.WidgetState
import com.v2ray.ang.ui.mobile.main.MainActivity

/**
 * My VPN 1.0.2 (#43): 4x1 home-screen widget (white glass, red «M», «My VPN», green «متصل» / grey
 * «قطع», server • live timer, big power button, green glow border while connected).
 * The power button uses the same start / stop calls as before; nothing else about the connection changed.
 */
class WidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        updateWidgets(context, appWidgetManager, appWidgetIds, CoreServiceManager.isRunning())
    }

    private fun updateWidgets(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray, isRunning: Boolean) {
        if (appWidgetIds.isEmpty()) return
        val views = buildViews(context, isRunning)
        for (appWidgetId in appWidgetIds) {
            try {
                appWidgetManager.updateAppWidget(appWidgetId, views)
            } catch (_: Exception) {
            }
        }
    }

    private fun buildViews(context: Context, isRunning: Boolean): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_myvpn)
        val toggle = Intent(context, WidgetProvider::class.java).apply { action = AppConfig.BROADCAST_ACTION_WIDGET_CLICK }
        views.setOnClickPendingIntent(
            R.id.widget_power,
            PendingIntent.getBroadcast(context, R.id.widget_power, toggle, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        )
        val open = Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }
        views.setOnClickPendingIntent(
            R.id.widget_background,
            PendingIntent.getActivity(context, R.id.widget_background, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        )

        val title = try {
            // 1.0.0 (#70): same address-based name as the server list when the remarks have no country
            MmkvManager.getSelectServer()?.let { guid -> MmkvManager.decodeServerConfig(guid)?.let { ServerGeo.titleFor(guid, it.remarks) } }
        } catch (_: Exception) {
            null
        }
        val state = WidgetState.of(isRunning, title)
        views.setTextViewText(R.id.widget_status, if (state.connected) context.getString(R.string.myvpn_widget_on) else context.getString(R.string.myvpn_widget_off))
        // 1.0.0 (#72): colour from resources (values-night = dark mode); on Android 12+ the launcher resolves it,
        // so it follows the phone's dark mode by itself
        val statusColor = if (state.connected) R.color.myvpn_widget_status_on else R.color.myvpn_widget_status_off
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(R.id.widget_status, "setTextColor", statusColor)
        } else {
            views.setTextColor(R.id.widget_status, context.getColor(statusColor))
        }
        views.setImageViewResource(R.id.widget_dot, if (state.connected) R.drawable.widget_dot_on else R.drawable.widget_dot_off)
        views.setInt(R.id.widget_background, "setBackgroundResource", if (state.connected) R.drawable.widget_myvpn_bg_on else R.drawable.widget_myvpn_bg_off)
        views.setInt(R.id.widget_power, "setBackgroundResource", if (state.connected) R.drawable.widget_myvpn_power_on else R.drawable.widget_myvpn_power_off)
        views.setTextViewText(R.id.widget_server, state.detail ?: context.getString(R.string.myvpn_widget_tap))

        if (state.connected) {
            val now = System.currentTimeMillis()
            var since = try {
                MmkvManager.decodeSettingsLong(KEY_CONNECTED_SINCE, 0L)
            } catch (_: Exception) {
                0L
            }
            if (since <= 0L || since > now) {
                since = now
                try {
                    MmkvManager.encodeSettings(KEY_CONNECTED_SINCE, since)
                } catch (_: Exception) {
                }
            }
            views.setChronometer(R.id.widget_timer, WidgetState.chronometerBase(since, now, SystemClock.elapsedRealtime()), null, true)
            views.setViewVisibility(R.id.widget_timer, View.VISIBLE)
            views.setViewVisibility(R.id.widget_sep, if (state.detail != null) View.VISIBLE else View.GONE)
        } else {
            views.setChronometer(R.id.widget_timer, SystemClock.elapsedRealtime(), null, false)
            views.setViewVisibility(R.id.widget_timer, View.GONE)
            views.setViewVisibility(R.id.widget_sep, View.GONE)
        }
        return views
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (AppConfig.BROADCAST_ACTION_WIDGET_CLICK == intent.action) {
            if (CoreServiceManager.isRunning()) {
                LauncherManager.stopService(context)
            } else {
                LauncherManager.startServiceFromToggle(context)
            }
        } else if (AppConfig.BROADCAST_ACTION_ACTIVITY == intent.action) {
            AppWidgetManager.getInstance(context)?.let { manager ->
                val ids = manager.getAppWidgetIds(ComponentName(context, WidgetProvider::class.java))
                when (intent.getIntExtra("key", 0)) {
                    AppConfig.MSG_STATE_RUNNING, AppConfig.MSG_STATE_START_SUCCESS -> updateWidgets(context, manager, ids, true)
                    AppConfig.MSG_STATE_NOT_RUNNING, AppConfig.MSG_STATE_START_FAILURE, AppConfig.MSG_STATE_STOP_SUCCESS -> updateWidgets(context, manager, ids, false)
                }
            }
        }
    }

    companion object {
        /** Same key the home screen uses for its connection timer. */
        const val KEY_CONNECTED_SINCE = "myvpn_connected_since"

        /**
         * #43 row «افزودن ویجت به صفحه اصلی»: opens the launcher's pin dialog.
         * @return false when the launcher cannot pin widgets (the caller shows the manual steps).
         */
        fun requestPin(context: Context): Boolean {
            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) return false
            return try {
                val manager = context.getSystemService(AppWidgetManager::class.java) ?: return false
                if (!manager.isRequestPinAppWidgetSupported) return false
                manager.requestPinAppWidget(ComponentName(context, WidgetProvider::class.java), null, null)
            } catch (_: Exception) {
                false
            }
        }
    }
}
