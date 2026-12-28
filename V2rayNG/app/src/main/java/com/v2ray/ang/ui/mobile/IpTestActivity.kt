package com.v2ray.ang.ui.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.handler.IpCheck
import com.v2ray.ang.handler.MmkvManager.rememberMmkvBool
import com.v2ray.ang.handler.MyVpnPrefs
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.GradientButton
import com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette
import com.v2ray.ang.ui.mobile.compose.MyVpnCard
import com.v2ray.ang.ui.mobile.compose.MyVpnSwitchCard
import com.v2ray.ang.ui.mobile.compose.NavigationBarsSpacer
import com.v2ray.ang.ui.mobile.compose.StatusChip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

/** My VPN: exit IP, country and leak checks. */
class IpTestActivity : BaseComponentActivity() {

    /** The VPN is up when the local proxy port accepts connections. */
    private fun isProxyUp(): Boolean = try {
        Socket().use { it.connect(InetSocketAddress(AppConfig.LOOPBACK, SettingsManager.getSocksPort()), 400) }
        true
    } catch (_: Exception) {
        false
    }

    private val vpnPermission = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) startCoreAndRetest()
    }
    private val retestRequest = androidx.compose.runtime.mutableIntStateOf(0)

    /** «اتصال و تست»: connect the selected server, then test again once the tunnel is up. */
    private fun connectAndTest() {
        if (com.v2ray.ang.handler.MmkvManager.getSelectServer().isNullOrEmpty()) {
            android.widget.Toast.makeText(this, R.string.myvpn_pick_server_hint, android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        if (!com.v2ray.ang.handler.ConnectGuard.hasInternet(this)) {
            android.widget.Toast.makeText(this, R.string.myvpn_no_internet, android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        if (SettingsManager.isVpnMode()) {
            val intent = android.net.VpnService.prepare(this)
            if (intent != null) {
                vpnPermission.launch(intent)
                return
            }
        }
        startCoreAndRetest()
    }

    private fun startCoreAndRetest() {
        com.v2ray.ang.core.LauncherManager.startService(this)
        retestRequest.intValue++
    }

    @Composable
    override fun ScreenContent() {
        val p = LocalMyVpnPalette.current
        var running by remember { mutableStateOf(true) }
        var connected by remember { mutableStateOf(false) }
        var result by remember { mutableStateOf<IpCheck.Result?>(null) }
        var round by remember { mutableIntStateOf(0) }
        var autoRefresh by rememberMmkvBool(MyVpnPrefs.PREF_AUTO_IP_REFRESH, true)
        val retest = retestRequest.intValue

        LaunchedEffect(round, retest) {
            running = true
            val (up, r) = withContext(Dispatchers.IO) {
                // after «اتصال و تست» wait up to ~15 s for the tunnel
                var up = isProxyUp()
                if (!up && retest > 0) {
                    repeat(15) {
                        if (!up) {
                            kotlinx.coroutines.delay(1000)
                            up = isProxyUp()
                        }
                    }
                }
                up to IpCheck.runFull(up)
            }
            connected = up
            result = r
            running = false
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0),
            containerColor = Color.Transparent,
            topBar = { AppTopBar(title = stringResource(R.string.myvpn_ip_title), onBackClick = { finish() }) }
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val exit = result?.exit
                val ipLeak = result?.ipLeak ?: IpCheck.Leak.UNKNOWN
                // (1) big result shield
                MyVpnCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 20.dp, horizontal = 16.dp)) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        val hidden = connected && exit != null && ipLeak != IpCheck.Leak.LEAK
                        val (tint, text) = when {
                            running -> com.v2ray.ang.ui.mobile.compose.IconTint.Blue to stringResource(R.string.myvpn_ip_testing)
                            !connected -> com.v2ray.ang.ui.mobile.compose.IconTint.Red to stringResource(R.string.myvpn_ip_visible)
                            exit == null -> com.v2ray.ang.ui.mobile.compose.IconTint.Orange to stringResource(R.string.myvpn_ip_failed)
                            hidden -> com.v2ray.ang.ui.mobile.compose.IconTint.Green to stringResource(R.string.myvpn_ip_hidden)
                            else -> com.v2ray.ang.ui.mobile.compose.IconTint.Red to stringResource(R.string.myvpn_ip_visible)
                        }
                        if (running) {
                            CircularProgressIndicator(Modifier.size(64.dp), color = p.accent1)
                        } else {
                            com.v2ray.ang.ui.mobile.compose.GlossyIconSquare(R.drawable.ic_mv_shield, tint, size = 72.dp)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(text, color = tint.last(), fontWeight = FontWeight.Bold, fontSize = 20.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        if (!running && exit != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                exit.ip,
                                style = TextStyle(
                                    brush = Brush.horizontalGradient(listOf(p.accent1, p.accent2)),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (exit.ip.length > 18) 16.sp else 22.sp
                                )
                            )
                        }
                        if (!running && !connected) {
                            Spacer(Modifier.height(14.dp))
                            // (6) not connected: one button instead of the long text
                            com.v2ray.ang.ui.mobile.compose.PrimaryButton(
                                text = stringResource(R.string.myvpn_ip_connect_and_test),
                                iconRes = R.drawable.ic_bolt_24dp,
                                onClick = { connectAndTest() },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // (2) two tiles: real / with VPN
                if (!running) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IpTile(stringResource(R.string.myvpn_ip_tile_real), result?.real, R.drawable.ic_mv_home, com.v2ray.ang.ui.mobile.compose.IconTint.Orange, Modifier.weight(1f))
                        IpTile(stringResource(R.string.myvpn_ip_tile_vpn), if (connected) exit else null, R.drawable.ic_mv_globe, com.v2ray.ang.ui.mobile.compose.IconTint.Teal, Modifier.weight(1f))
                    }
                }

                // (3) leak badges
                if (connected && !running) {
                    LeakBadge(stringResource(R.string.myvpn_ip_leak_ip), ipLeak, stringResource(R.string.myvpn_ip_leak_ip_fix))
                    LeakBadge(stringResource(R.string.myvpn_ip_leak_dns), result?.dnsLeak ?: IpCheck.Leak.UNKNOWN, stringResource(R.string.myvpn_ip_leak_dns_fix))
                }

                com.v2ray.ang.ui.mobile.compose.GlassSwitchRow(
                    title = stringResource(R.string.myvpn_auto_ip_title),
                    subtitle = stringResource(R.string.myvpn_auto_ip_summary),
                    checked = autoRefresh,
                    onCheckedChange = { autoRefresh = it },
                    iconRes = R.drawable.ic_refresh_24dp,
                    tint = com.v2ray.ang.ui.mobile.compose.IconTint.Blue
                )

                com.v2ray.ang.ui.mobile.compose.PrimaryButton(
                    text = stringResource(R.string.myvpn_ip_retest),
                    onClick = { if (!running) round++ },
                    enabled = !running,
                    loading = running,
                    iconRes = R.drawable.ic_refresh_24dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                )
                Spacer(Modifier.height(8.dp))
                NavigationBarsSpacer()
            }
        }
    }

    @Composable
    private fun IpTile(title: String, info: IpCheck.IpInfo?, icon: Int, tint: List<Color>, modifier: Modifier) {
        val p = LocalMyVpnPalette.current
        MyVpnCard(modifier, contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.v2ray.ang.ui.mobile.compose.GlossyIconSquare(icon, tint, size = 34.dp)
                Spacer(Modifier.width(8.dp))
                Text(title, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(10.dp))
            if (info == null) {
                Text("—", color = p.sub, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            } else {
                Text(IpCheck.flag(info.countryCode).ifBlank { "🌐" }, fontSize = 30.sp)
                Text(IpCheck.countryName(info), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                if (info.city.isNotBlank()) Text(info.city, color = p.sub, fontSize = 13.sp, maxLines = 1)
                if (info.isp.isNotBlank()) Text(info.isp, color = p.sub, fontSize = 12.sp, maxLines = 2)
            }
        }
    }

    @Composable
    private fun LeakBadge(label: String, leak: IpCheck.Leak, fix: String) {
        val p = LocalMyVpnPalette.current
        val orange = Color(0xFFF47A16)
        val (color, state) = when (leak) {
            IpCheck.Leak.NONE -> p.good to stringResource(R.string.myvpn_leak_safe)
            IpCheck.Leak.LEAK -> orange to stringResource(R.string.myvpn_leak_yes)
            IpCheck.Leak.UNKNOWN -> p.sub to stringResource(R.string.myvpn_leak_unknown)
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                .background(color.copy(alpha = 0.12f))
                .border(1.dp, color.copy(alpha = 0.35f), androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text("$label: $state", color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            if (leak == IpCheck.Leak.LEAK) {
                Spacer(Modifier.height(4.dp))
                Text(fix, color = p.fg, fontSize = 13.sp)
            }
        }
    }
}
