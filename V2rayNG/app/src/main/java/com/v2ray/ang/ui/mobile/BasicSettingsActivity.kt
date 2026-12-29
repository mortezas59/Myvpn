package com.v2ray.ang.ui.mobile

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.sp
import com.v2ray.ang.ui.mobile.compose.glass
import kotlinx.coroutines.launch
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
 * My VPN 1.0.1 (#24) / 1.0.2 (#43, #44): «تنظیمات اولیه»: widget row, Iranian sites direct, auto-reconnect, subscription auto-update, auto test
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
            // 1.0.2 (#43): home-screen widget row (same glass row as the others)
            GlassRow(
                title = stringResource(R.string.myvpn_widget_row_title),
                subtitle = stringResource(R.string.myvpn_widget_row_summary),
                iconRes = R.drawable.ic_mv_widgets,
                tint = IconTint.Pink,
                onClick = {
                    if (!com.v2ray.ang.receiver.WidgetProvider.requestPin(context)) {
                        Toast.makeText(context, R.string.myvpn_widget_unsupported, Toast.LENGTH_LONG).show()
                    }
                }
            )
            // 1.0.2 (#44 / #47): «سایت‌های ایرانی مستقیم» (default off); routing row moved to تنظیمات پیشرفته
            IranDirectCard()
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

/**
 * 1.0.2 (#44 / #47): «سایت‌های ایرانی مستقیم» card: switch (default off), green subtitle, warning line,
 * expandable explanation and the «آماده • <date>» footer with «به‌روزرسانی» (rule lists).
 */
@Composable
fun IranDirectCard() {
    val context = LocalContext.current
    val p = com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var enabled by rememberMmkvBool(com.v2ray.ang.handler.IranDirect.PREF_ENABLED, false)
    var expanded by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    var updating by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var listsTime by androidx.compose.runtime.remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        listsTime = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.v2ray.ang.handler.IranDirect.listsTime(context) }
    }
    val warn = if (com.v2ray.ang.ui.mobile.compose.LocalDarkTheme.current) androidx.compose.ui.graphics.Color(0xFFFFB86B) else androidx.compose.ui.graphics.Color(0xFFC2560A)
    androidx.compose.foundation.layout.Column(
        Modifier
            .fillMaxWidth()
            .glass(androidx.compose.foundation.shape.RoundedCornerShape(MyVpnDims.RowRadius))
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            com.v2ray.ang.ui.mobile.compose.GlossyIconSquare(R.drawable.ic_mv_split, IconTint.Green)
            Spacer(Modifier.width(14.dp))
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                androidx.compose.material3.Text(
                    stringResource(R.string.myvpn_iran_title), color = p.fg,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = com.v2ray.ang.ui.mobile.compose.MyVpnDims.TitleSize
                )
                Spacer(Modifier.height(2.dp))
                androidx.compose.material3.Text(
                    stringResource(R.string.myvpn_iran_sub), color = p.good,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, fontSize = com.v2ray.ang.ui.mobile.compose.MyVpnDims.SubtitleSize
                )
            }
            androidx.compose.material3.Icon(
                androidx.compose.ui.res.painterResource(R.drawable.ic_expand_more_24dp),
                contentDescription = stringResource(R.string.myvpn_iran_more),
                tint = p.sub,
                modifier = Modifier
                    .size(36.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .clickable { expanded = !expanded }
                    .padding(6.dp)
                    .rotate(if (expanded) 180f else 0f)
            )
            com.v2ray.ang.ui.mobile.compose.MyVpnSwitch(
                checked = enabled,
                onCheckedChange = {
                    enabled = it
                    // the routing of a running tunnel changes only after a restart
                    if (com.v2ray.ang.core.CoreServiceManager.isRunning()) LauncherManager.restartService(context)
                }
            )
        }
        Spacer(Modifier.height(8.dp))
        androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.Top) {
            androidx.compose.material3.Text("⚠", color = warn, fontSize = 13.sp)
            Spacer(Modifier.width(6.dp))
            androidx.compose.material3.Text(stringResource(R.string.myvpn_iran_warning), color = warn, fontSize = 13.sp, lineHeight = 19.sp)
        }
        androidx.compose.animation.AnimatedVisibility(visible = expanded) {
            androidx.compose.foundation.layout.Column(Modifier.padding(top = 10.dp)) {
                androidx.compose.material3.Text(stringResource(R.string.myvpn_iran_detail), color = p.sub, fontSize = 14.sp, lineHeight = 21.sp)
                Spacer(Modifier.height(12.dp))
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    androidx.compose.material3.Text(
                        stringResource(R.string.myvpn_iran_ready, formatIranDate(listsTime)),
                        color = p.sub, fontSize = 13.sp, modifier = Modifier.weight(1f)
                    )
                    androidx.compose.foundation.layout.Row(
                        Modifier
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .clickable(enabled = !updating) {
                                updating = true
                                scope.launch {
                                    val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        com.v2ray.ang.handler.IranDirect.updateLists(context.applicationContext)
                                    }
                                    updating = false
                                    if (ok) {
                                        listsTime = System.currentTimeMillis()
                                        if (enabled && com.v2ray.ang.core.CoreServiceManager.isRunning()) LauncherManager.restartService(context)
                                    }
                                    Toast.makeText(context, if (ok) R.string.myvpn_iran_updated else R.string.myvpn_iran_update_failed, Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        if (updating) {
                            androidx.compose.material3.CircularProgressIndicator(Modifier.size(16.dp), color = p.good, strokeWidth = 2.dp)
                        } else {
                            androidx.compose.material3.Icon(
                                androidx.compose.ui.res.painterResource(R.drawable.ic_mv_download), contentDescription = null,
                                tint = p.good, modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        androidx.compose.material3.Text(
                            stringResource(R.string.myvpn_iran_update), color = p.good,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

/** «۲۷ دسامبر»-style date of the rule lists (or «—»). */
internal fun formatIranDate(time: Long): String =
    if (time <= 0L) "—" else java.text.SimpleDateFormat("d MMMM", java.util.Locale("fa")).format(java.util.Date(time))
