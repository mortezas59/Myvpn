package com.v2ray.ang.ui.mobile

import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.LauncherManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.GradientButton
import com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette
import com.v2ray.ang.ui.mobile.compose.MyVpnCard
import com.v2ray.ang.ui.mobile.compose.NavigationBarsBottomPadding
import com.v2ray.ang.ui.mobile.compose.OutlinePillButton
import com.v2ray.ang.ui.mobile.compose.SectionTitle

/**
 * My VPN: simple per-app screen.
 * Mode radios ("only selected" / "all except selected"), a button that opens the existing
 * app picker (with search) and a selected-count line. Uses the same upstream settings keys
 * (PREF_PER_APP_PROXY / PREF_BYPASS_APPS / PREF_PER_APP_PROXY_SET) that CoreVpnService reads;
 * on every change a running VPN is restarted so the new selection applies at once.
 */
class PerAppProxyActivity : BaseComponentActivity() {

    private val bypass = mutableStateOf(false)
    private val selected = mutableStateOf<Set<String>>(emptySet())

    private val pickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        val picked = AppPickerActivity.getSelectedPackages(result.data).toSet()
        if (picked != selected.value) {
            selected.value = picked
            PerAppSettings.saveSelection(picked)
            applyNow()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bypass.value = MmkvManager.decodeSettingsBool(AppConfig.PREF_BYPASS_APPS, false)
        selected.value = MmkvManager.decodeSettingsStringSet(AppConfig.PREF_PER_APP_PROXY_SET)?.toSet().orEmpty()
    }

    /** Restarts the VPN only when it is running (no-op otherwise). */
    private fun applyNow() {
        LauncherManager.restartService(this)
    }

    @Composable
    override fun ScreenContent() {
        val p = LocalMyVpnPalette.current
        val count = selected.value.size
        Scaffold(
            contentWindowInsets = WindowInsets(0),
            topBar = { AppTopBar(title = stringResource(R.string.myvpn_perapp_title), onBackClick = { finish() }) }
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(NavigationBarsBottomPadding())
                    .padding(horizontal = 14.dp)
            ) {
                SectionTitle(stringResource(R.string.myvpn_perapp_mode), Modifier.padding(top = 8.dp, bottom = 6.dp))
                MyVpnCard {
                    ModeRow(
                        title = stringResource(R.string.myvpn_perapp_only),
                        desc = stringResource(R.string.myvpn_perapp_only_desc),
                        checked = !bypass.value,
                        onClick = { setBypass(false) }
                    )
                    Spacer(Modifier.height(6.dp))
                    ModeRow(
                        title = stringResource(R.string.myvpn_perapp_except),
                        desc = stringResource(R.string.myvpn_perapp_except_desc),
                        checked = bypass.value,
                        onClick = { setBypass(true) }
                    )
                }
                Spacer(Modifier.height(16.dp))
                GradientButton(
                    text = stringResource(R.string.myvpn_perapp_pick),
                    onClick = {
                        pickerLauncher.launch(
                            AppPickerActivity.createIntent(this@PerAppProxyActivity, selected.value, getString(R.string.myvpn_perapp_pick))
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    if (count > 0) stringResource(R.string.myvpn_perapp_count, count) else stringResource(R.string.myvpn_perapp_none),
                    color = if (count > 0) p.fg else p.sub,
                    fontWeight = if (count > 0) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.myvpn_perapp_applied), color = p.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 6.dp))
                if (count > 0) {
                    Spacer(Modifier.height(12.dp))
                    OutlinePillButton(
                        text = stringResource(R.string.myvpn_perapp_clear),
                        onClick = {
                            selected.value = emptySet()
                            PerAppSettings.saveSelection(emptySet())
                            applyNow()
                        },
                        color = p.bad
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    private fun setBypass(value: Boolean) {
        if (bypass.value == value) return
        bypass.value = value
        PerAppSettings.saveMode(value)
        applyNow()
    }

    @Composable
    private fun ModeRow(title: String, desc: String, checked: Boolean, onClick: () -> Unit) {
        val p = LocalMyVpnPalette.current
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = checked,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = p.accent1, unselectedColor = p.sub)
            )
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier)
                Text(desc, color = p.sub, fontSize = 12.sp)
            }
        }
    }
}

/** My VPN: per-app settings writes (same keys CoreVpnService.configurePerAppProxy reads). */
object PerAppSettings {
    /** Per-app routing is on whenever at least one app is selected (empty = every app uses the VPN). */
    fun saveSelection(packages: Set<String>) {
        MmkvManager.encodeSettings(AppConfig.PREF_PER_APP_PROXY_SET, packages.toMutableSet())
        MmkvManager.encodeSettings(AppConfig.PREF_PER_APP_PROXY, packages.isNotEmpty())
    }

    fun saveMode(bypassSelected: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_BYPASS_APPS, bypassSelected)
    }
}
