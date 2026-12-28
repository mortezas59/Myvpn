package com.v2ray.ang.ui.mobile

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.LauncherManager
import com.v2ray.ang.handler.MmkvManager.rememberMmkvBool
import com.v2ray.ang.handler.MyVpnPrefs
import com.v2ray.ang.handler.SettingsChangeManager
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.GlassRow
import com.v2ray.ang.ui.mobile.compose.GlassSwitchRow
import com.v2ray.ang.ui.mobile.compose.IconTint
import com.v2ray.ang.ui.mobile.compose.MyVpnDims
import com.v2ray.ang.ui.mobile.compose.NavigationBarsSpacer

/**
 * My VPN 1.0.1 (#24): «تنظیمات اولیه»: routing, auto-reconnect, subscription auto-update, auto test
 * after update (#2), ping on cards, smart button, and «راه‌اندازی مجدد سرویس» (moved from home, #10).
 */
class BasicSettingsActivity : BaseComponentActivity() {
    @Composable
    override fun ScreenContent() {
        BasicSettingsScreen(onBack = { finish() })
    }
}

@Composable
fun BasicSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var autoReconnect by rememberMmkvBool(AppConfig.PREF_AUTO_RECONNECT, true)
    var autoUpdateSub by rememberMmkvBool(AppConfig.PREF_UPDATE_SUBSCRIPTION, true)
    var autoTest by rememberMmkvBool(AppConfig.PREF_AUTO_TEST_AFTER_UPDATE_SUBSCRIPTION, true)
    var showPing by rememberMmkvBool(MyVpnPrefs.PREF_SHOW_PING, true)
    var showSmart by rememberMmkvBool(MyVpnPrefs.PREF_SHOW_SMART_BUTTON, true)

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = { AppTopBar(title = stringResource(R.string.myvpn_basic_title), onBackClick = onBack) }
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MyVpnDims.ScreenPadding, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(MyVpnDims.CardGap)
        ) {
            GlassRow(
                title = stringResource(R.string.myvpn_routing),
                iconRes = R.drawable.ic_routing_24dp,
                tint = IconTint.Teal,
                onClick = { context.startActivity(Intent(context, RoutingSettingActivity::class.java)) }
            )
            GlassSwitchRow(
                title = stringResource(R.string.title_pref_auto_reconnect),
                subtitle = stringResource(R.string.summary_pref_auto_reconnect),
                checked = autoReconnect,
                onCheckedChange = { autoReconnect = it },
                iconRes = R.drawable.ic_mv_plug,
                tint = IconTint.Green
            )
            GlassSwitchRow(
                title = stringResource(R.string.myvpn_auto_update_title),
                subtitle = stringResource(R.string.myvpn_auto_update_summary),
                checked = autoUpdateSub,
                onCheckedChange = { autoUpdateSub = it },
                iconRes = R.drawable.ic_refresh_24dp,
                tint = IconTint.Blue
            )
            GlassSwitchRow(
                title = stringResource(R.string.title_pref_auto_test_after_update_subscription),
                subtitle = stringResource(R.string.myvpn_auto_test_summary),
                checked = autoTest,
                onCheckedChange = { autoTest = it },
                iconRes = R.drawable.ic_speed_24dp,
                tint = IconTint.Cyan
            )
            GlassSwitchRow(
                title = stringResource(R.string.myvpn_show_ping_title),
                subtitle = stringResource(R.string.myvpn_show_ping_summary),
                checked = showPing,
                onCheckedChange = { showPing = it; SettingsChangeManager.makeSetupGroupTab() },
                iconRes = R.drawable.ic_stopwatch_24dp,
                tint = IconTint.Orange
            )
            GlassSwitchRow(
                title = stringResource(R.string.myvpn_show_smart_title),
                subtitle = stringResource(R.string.myvpn_show_smart_summary),
                checked = showSmart,
                onCheckedChange = { showSmart = it },
                iconRes = R.drawable.ic_bolt_24dp,
                tint = IconTint.Purple
            )
            GlassRow(
                title = stringResource(R.string.myvpn_restart_service),
                subtitle = stringResource(R.string.myvpn_restart_service_summary),
                iconRes = R.drawable.ic_restart_24dp,
                tint = IconTint.Indigo,
                chevron = false,
                onClick = {
                    LauncherManager.restartService(context)
                    Toast.makeText(context, R.string.myvpn_restart_service_done, Toast.LENGTH_SHORT).show()
                }
            )
            Spacer(Modifier.height(16.dp))
            NavigationBarsSpacer()
        }
    }
}
