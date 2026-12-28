package com.v2ray.ang.ui.mobile

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.enums.Language
import com.v2ray.ang.handler.AdBlock
import com.v2ray.ang.handler.AppLocaleManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.MmkvManager.rememberMmkvBool
import com.v2ray.ang.handler.MmkvManager.rememberMmkvString
import com.v2ray.ang.handler.MyVpnPrefs
import com.v2ray.ang.handler.ResetDefaults
import com.v2ray.ang.handler.SettingsChangeManager
import com.v2ray.ang.helper.BatteryOptimizationHelper
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette
import com.v2ray.ang.ui.mobile.compose.MyVpnCard
import com.v2ray.ang.ui.mobile.compose.MyVpnSwitchCard
import com.v2ray.ang.ui.mobile.compose.NavigationBarsSpacer
import com.v2ray.ang.ui.mobile.compose.SettingsListItem
import com.v2ray.ang.ui.mobile.compose.ThemeManager

/**
 * My VPN v3: "تنظیمات کلی برنامه" (side menu). Order fixed by the user:
 * تم برنامه، زبان، تنظیمات پیشرفته، تنظیمات مسیریابی، مسدودسازی تبلیغات، اتصال مجدد خودکار،
 * به‌روزرسانی خودکار اشتراک، نمایش پینگ روی کارت سرورها، نمایش دکمه اتصال هوشمند، بازنشانی تنظیمات.
 */
class GeneralSettingsActivity : BaseComponentActivity() {

    private val batteryExempt = mutableStateOf(true)
    private val resetCount = mutableStateOf(0)

    override fun onResume() {
        super.onResume()
        batteryExempt.value = BatteryOptimizationHelper.isIgnoring(this)
    }

    @Composable
    override fun ScreenContent() {
        // Re-read every toggle after a reset
        androidx.compose.runtime.key(resetCount.value) {
            GeneralSettingsScreen(
                batteryExempt = batteryExempt.value,
                onBatteryClicked = { BatteryOptimizationHelper.request(this) },
                onBack = { finish() },
                onAdvanced = { startActivity(Intent(this, SettingsActivity::class.java)) },
                onRouting = { startActivity(Intent(this, RoutingSettingActivity::class.java)) },
                onReset = { resetToDefaults() },
            )
        }
    }

    private fun resetToDefaults() {
        ResetDefaults.reset()
        ThemeManager.refresh()
        SettingsChangeManager.makeRestartService()
        SettingsChangeManager.makeSetupGroupTab()
        Toast.makeText(this, R.string.myvpn_reset_done, Toast.LENGTH_SHORT).show()
        AppLocaleManager.setApplicationLanguage(MmkvManager.decodeSettingsString(AppConfig.PREF_LANGUAGE, "fa") ?: "fa")
        resetCount.value++
    }
}

@Composable
fun GeneralSettingsScreen(
    batteryExempt: Boolean,
    onBatteryClicked: () -> Unit,
    onBack: () -> Unit,
    onAdvanced: () -> Unit,
    onRouting: () -> Unit,
    onReset: () -> Unit,
) {
    val p = LocalMyVpnPalette.current
    var uiModeNight by rememberMmkvString(AppConfig.PREF_UI_MODE_NIGHT, MyVpnPrefs.DEFAULT_UI_MODE)
    var language by remember {
        mutableStateOf(MmkvManager.decodeSettingsString(AppConfig.PREF_LANGUAGE, "fa") ?: "fa")
    }
    var adBlock by rememberMmkvBool(AdBlock.PREF_ENABLED, false)
    var autoReconnect by rememberMmkvBool(AppConfig.PREF_AUTO_RECONNECT, true)
    var autoUpdateSub by rememberMmkvBool(AppConfig.PREF_UPDATE_SUBSCRIPTION, true)
    var showPing by rememberMmkvBool(MyVpnPrefs.PREF_SHOW_PING, true)
    var showSmart by rememberMmkvBool(MyVpnPrefs.PREF_SHOW_SMART_BUTTON, true)
    var showResetConfirm by remember { mutableStateOf(false) }

    val themeEntries = listOf(stringResource(R.string.myvpn_theme_light), stringResource(R.string.myvpn_theme_dark))
    val themeValues = listOf("1", "2")
    val cardPad = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { AppTopBar(title = stringResource(R.string.myvpn_general_title), onBackClick = onBack) }
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            if (!batteryExempt) {
                BatteryWarningCard(onClick = onBatteryClicked, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
            }
            MyVpnCard(cardPad, contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingsListItem(
                    title = stringResource(R.string.myvpn_theme_app),
                    entries = themeEntries,
                    values = themeValues,
                    selectedValue = MyVpnPrefs.normalizeUiMode(uiModeNight),
                    onSelected = {
                        uiModeNight = it
                        ThemeManager.setThemeMode(it)
                    }
                )
                SettingsListItem(
                    title = stringResource(R.string.myvpn_language),
                    entries = Language.languageEntries,
                    values = Language.languageValues,
                    selectedValue = language,
                    onSelected = {
                        language = it
                        AppLocaleManager.setApplicationLanguage(it)
                    }
                )
            }
            ChevronCard(stringResource(R.string.myvpn_advanced), stringResource(R.string.myvpn_advanced_summary), onAdvanced, cardPad)
            ChevronCard(stringResource(R.string.myvpn_routing), null, onRouting, cardPad)
            MyVpnSwitchCard(
                title = stringResource(R.string.myvpn_adblock_title),
                summary = stringResource(R.string.myvpn_adblock_summary),
                checked = adBlock,
                onCheckedChange = { adBlock = it },
                modifier = cardPad
            )
            MyVpnSwitchCard(
                title = stringResource(R.string.title_pref_auto_reconnect),
                summary = stringResource(R.string.summary_pref_auto_reconnect),
                checked = autoReconnect,
                onCheckedChange = { autoReconnect = it },
                modifier = cardPad
            )
            MyVpnSwitchCard(
                title = stringResource(R.string.myvpn_auto_update_title),
                summary = stringResource(R.string.myvpn_auto_update_summary),
                checked = autoUpdateSub,
                onCheckedChange = { autoUpdateSub = it },
                modifier = cardPad
            )
            MyVpnSwitchCard(
                title = stringResource(R.string.myvpn_show_ping_title),
                summary = stringResource(R.string.myvpn_show_ping_summary),
                checked = showPing,
                onCheckedChange = { showPing = it },
                modifier = cardPad
            )
            MyVpnSwitchCard(
                title = stringResource(R.string.myvpn_show_smart_title),
                summary = stringResource(R.string.myvpn_show_smart_summary),
                checked = showSmart,
                onCheckedChange = { showSmart = it },
                modifier = cardPad
            )
            Spacer(Modifier.height(8.dp))
            MyVpnCard(
                modifier = cardPad,
                onClick = { showResetConfirm = true },
                border = p.bad.copy(alpha = 0.6f)
            ) {
                Text(stringResource(R.string.myvpn_reset_title_v3), color = p.bad, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(stringResource(R.string.myvpn_reset_summary), color = p.sub, fontSize = 13.sp)
            }
            Spacer(Modifier.height(24.dp))
            NavigationBarsSpacer()
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.myvpn_reset_title_v3)) },
            text = { Text(stringResource(R.string.myvpn_reset_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onReset()
                }) { Text(stringResource(R.string.myvpn_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(stringResource(R.string.myvpn_cancel)) }
            }
        )
    }
}

/** Card row that opens another screen; the chevron points left in Persian (auto-mirrored). */
@Composable
fun ChevronCard(title: String, summary: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalMyVpnPalette.current
    MyVpnCard(modifier = modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (!summary.isNullOrBlank()) Text(summary, color = p.sub, fontSize = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
            Icon(painterResource(R.drawable.ic_chevron_forward_24dp), contentDescription = null, tint = p.sub, modifier = Modifier.size(22.dp))
        }
    }
}
