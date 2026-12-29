package com.v2ray.ang.ui.mobile

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.v2ray.ang.handler.AppLocaleManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.ResetDefaults
import com.v2ray.ang.handler.SettingsChangeManager
import com.v2ray.ang.helper.BatteryOptimizationHelper
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.GlassRow
import com.v2ray.ang.ui.mobile.compose.IconTint
import com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette
import com.v2ray.ang.ui.mobile.compose.MyVpnCard
import com.v2ray.ang.ui.mobile.compose.MyVpnDims
import com.v2ray.ang.ui.mobile.compose.NavigationBarsSpacer
import com.v2ray.ang.ui.mobile.compose.SelectListDialog
import com.v2ray.ang.ui.mobile.compose.ThemeManager

/**
 * My VPN 1.0.1 (#24): «تنظیمات کلی برنامه» = 4 glass rows with coloured icon squares:
 * زبان برنامه، تنظیمات اولیه، تنظیمات پیشرفته، بازنشانی تنظیمات (red). The theme lives in the
 * header sun/moon switch and the ad blocker has its own page in the side menu.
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
        androidx.compose.runtime.key(resetCount.value) {
            GeneralSettingsScreen(
                batteryExempt = batteryExempt.value,
                onBatteryClicked = { BatteryOptimizationHelper.request(this) },
                onBack = { finish() },
                onBasic = { startActivity(Intent(this, BasicSettingsActivity::class.java)) },
                onAdvanced = { startActivity(Intent(this, SettingsActivity::class.java)) },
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
    onBasic: () -> Unit,
    onAdvanced: () -> Unit,
    onReset: () -> Unit,
) {
    var language by remember {
        mutableStateOf(MmkvManager.decodeSettingsString(AppConfig.PREF_LANGUAGE, "fa") ?: "fa")
    }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showLanguage by remember { mutableStateOf(false) }
    // My VPN 1.0.0 (#63): the picker offers only فارسی and English
    val allLanguages = Language.languageEntries.zip(Language.languageValues)
    val languageOptions = com.v2ray.ang.handler.MyVpn100.pickerLanguages().map { it.nativeName to it.code }
    val languageName = allLanguages.firstOrNull { it.second == language }?.first ?: language

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = { AppTopBar(title = stringResource(R.string.myvpn_general_title), onBackClick = onBack) }
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MyVpnDims.ScreenPadding, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(MyVpnDims.CardGap + 4.dp)
        ) {
            if (!batteryExempt) {
                BatteryWarningCard(onClick = onBatteryClicked)
            }
            GlassRow(
                title = stringResource(R.string.myvpn_language),
                subtitle = languageName,
                iconRes = R.drawable.ic_mv_lang_fa,
                tint = IconTint.Blue,
                onClick = { showLanguage = true }
            )
            GlassRow(
                title = stringResource(R.string.myvpn_basic_title),
                subtitle = stringResource(R.string.myvpn_basic_summary),
                iconRes = R.drawable.ic_mv_tune,
                tint = IconTint.Green,
                onClick = onBasic
            )
            GlassRow(
                title = stringResource(R.string.myvpn_advanced),
                subtitle = stringResource(R.string.myvpn_advanced_summary),
                iconRes = R.drawable.ic_settings_24dp,
                tint = IconTint.Slate,
                onClick = onAdvanced
            )
            GlassRow(
                title = stringResource(R.string.myvpn_reset_short),
                subtitle = stringResource(R.string.myvpn_reset_summary),
                iconRes = R.drawable.ic_mv_reset,
                tint = IconTint.Red,
                // My VPN 1.0.0 (#64): same white glass card as the others (dark title, chevron); only the icon is red
                onClick = { showResetConfirm = true }
            )
            Spacer(Modifier.height(16.dp))
            NavigationBarsSpacer()
        }
    }

    if (showLanguage) {
        SelectListDialog(
            title = stringResource(R.string.myvpn_language),
            options = languageOptions,
            optionText = { it.first },
            selectedOption = languageOptions.firstOrNull { it.second == language },
            onSelected = {
                showLanguage = false
                language = it.second
                AppLocaleManager.setApplicationLanguage(it.second)
            },
            onDismiss = { showLanguage = false },
            showRadio = true
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.myvpn_reset_short)) },
            text = { Text(stringResource(R.string.myvpn_reset_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onReset()
                }) { Text(stringResource(R.string.myvpn_ok), color = LocalMyVpnPalette.current.bad, fontWeight = FontWeight.Bold) }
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
