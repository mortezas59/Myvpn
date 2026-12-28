package com.v2ray.ang.ui.mobile

import androidx.compose.foundation.layout.Arrangement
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

    @Composable
    override fun ScreenContent() {
        val p = LocalMyVpnPalette.current
        var running by remember { mutableStateOf(true) }
        var connected by remember { mutableStateOf(false) }
        var result by remember { mutableStateOf<IpCheck.Result?>(null) }
        var round by remember { mutableIntStateOf(0) }
        var autoRefresh by rememberMmkvBool(MyVpnPrefs.PREF_AUTO_IP_REFRESH, true)

        LaunchedEffect(round) {
            running = true
            val (up, r) = withContext(Dispatchers.IO) {
                val up = isProxyUp()
                up to IpCheck.runFull(up)
            }
            connected = up
            result = r
            running = false
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0),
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
                // Exit IP card
                MyVpnCard {
                    Text(stringResource(R.string.myvpn_ip_exit), color = p.sub, fontSize = 13.sp)
                    val exit = result?.exit
                    when {
                        running -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.padding(8.dp), color = p.accent1)
                            Text(stringResource(R.string.myvpn_ip_testing), color = p.fg)
                        }

                        !connected -> Text(stringResource(R.string.myvpn_ip_not_connected), color = p.fg, fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp))
                        exit == null -> Text(stringResource(R.string.myvpn_ip_failed), color = p.bad, fontSize = 15.sp, modifier = Modifier.padding(top = 6.dp))
                        else -> {
                            Text(
                                exit.ip,
                                style = TextStyle(
                                    brush = Brush.horizontalGradient(listOf(p.accent1, p.accent2)),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = if (exit.ip.length > 18) 20.sp else 30.sp
                                )
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                stringResource(R.string.myvpn_ip_country, (IpCheck.flag(exit.countryCode) + " " + IpCheck.countryName(exit)).trim()),
                                color = p.fg, fontWeight = FontWeight.Bold, fontSize = 17.sp
                            )
                            if (exit.city.isNotBlank()) Text(stringResource(R.string.myvpn_ip_city, exit.city), color = p.sub, fontSize = 13.sp)
                            if (exit.isp.isNotBlank()) Text(stringResource(R.string.myvpn_ip_isp, exit.isp), color = p.sub, fontSize = 13.sp)
                            if (exit.latencyMs > 0) Text(stringResource(R.string.myvpn_ip_latency, exit.latencyMs), color = p.sub, fontSize = 13.sp)
                        }
                    }
                    result?.real?.let { real ->
                        if (!running) {
                            Spacer(Modifier.height(6.dp))
                            Text(stringResource(R.string.myvpn_ip_real, "${IpCheck.flag(real.countryCode)} ${real.ip}"), color = p.sub, fontSize = 12.sp)
                        }
                    }
                }

                // Leak card
                if (connected && !running) {
                    MyVpnCard {
                        Text(stringResource(R.string.myvpn_ip_leak_title), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Spacer(Modifier.height(8.dp))
                        LeakRow(stringResource(R.string.myvpn_ip_leak_ip), result?.ipLeak ?: IpCheck.Leak.UNKNOWN)
                        Spacer(Modifier.height(8.dp))
                        LeakRow(stringResource(R.string.myvpn_ip_leak_dns), result?.dnsLeak ?: IpCheck.Leak.UNKNOWN)
                        result?.dns?.let { dns ->
                            Text(stringResource(R.string.myvpn_ip_dns_resolver, "${dns.resolverIp} (${dns.geo})"), color = p.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }

                MyVpnSwitchCard(
                    title = stringResource(R.string.myvpn_auto_ip_title),
                    summary = stringResource(R.string.myvpn_auto_ip_summary),
                    checked = autoRefresh,
                    onCheckedChange = { autoRefresh = it }
                )

                GradientButton(
                    text = stringResource(R.string.myvpn_ip_retest),
                    onClick = { if (!running) round++ },
                    enabled = !running,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 30.dp)
                )
                NavigationBarsSpacer()
            }
        }
    }

    @Composable
    private fun LeakRow(label: String, leak: IpCheck.Leak) {
        val p = LocalMyVpnPalette.current
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = p.fg, fontSize = 15.sp, modifier = Modifier.weight(1f))
            when (leak) {
                IpCheck.Leak.NONE -> StatusChip(stringResource(R.string.myvpn_leak_none), p.good)
                IpCheck.Leak.LEAK -> StatusChip(stringResource(R.string.myvpn_leak_yes), p.bad)
                IpCheck.Leak.UNKNOWN -> StatusChip(stringResource(R.string.myvpn_leak_unknown), Color.Gray)
            }
        }
    }
}
