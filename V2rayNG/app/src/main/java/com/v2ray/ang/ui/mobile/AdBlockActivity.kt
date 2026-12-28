package com.v2ray.ang.ui.mobile

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.handler.AdBlock
import com.v2ray.ang.handler.AdBlockStats
import com.v2ray.ang.handler.GeoSiteSubset
import com.v2ray.ang.handler.MmkvManager.rememberMmkvBool
import com.v2ray.ang.handler.ServerName
import com.v2ray.ang.handler.SettingsChangeManager
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.GlassSwitchRow
import com.v2ray.ang.ui.mobile.compose.GlossyIconSquare
import com.v2ray.ang.ui.mobile.compose.IconTint
import com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette
import com.v2ray.ang.ui.mobile.compose.MyVpnCard
import com.v2ray.ang.ui.mobile.compose.MyVpnDims
import com.v2ray.ang.ui.mobile.compose.NavigationBarsSpacer
import com.v2ray.ang.ui.mobile.compose.PrimaryButton
import com.v2ray.ang.ui.mobile.compose.SecondaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * My VPN 1.0.1 (#20 / #23): «مسدودسازی تبلیغات» page (side menu, card «بیشتر»): switch, blocked
 * domain count (counted at runtime from myvpn-adblock.dat), last update, lists, manual update and a
 * local check that common ad / tracker hosts are in the rule file (#21). Same pref as before.
 */
class AdBlockActivity : BaseComponentActivity() {
    @Composable
    override fun ScreenContent() {
        AdBlockScreen(onBack = { finish() })
    }
}

/** Pure: «۱۲۰٬۴۰۳» */
internal fun faGrouped(n: Int): String = ServerName.faDigits(String.format(Locale.US, "%,d", n)).replace(',', '٬')

/** Hosts checked by «آزمایش فهرست» (YouTube / Google ads, trackers, Iranian ad networks). */
internal val ADBLOCK_SAMPLE_HOSTS = listOf(
    "doubleclick.net", "googleads.g.doubleclick.net", "pagead2.googlesyndication.com", "adservice.google.com",
    "s.youtube.com", "yektanet.com", "tapsell.ir", "app-measurement.com",
)

/** Pure: is [host] (or a parent domain) one of the rule-file domains? */
internal fun hostListed(host: String, domains: Set<String>): Boolean {
    var h = host.lowercase()
    while (true) {
        if (h in domains) return true
        val i = h.indexOf('.')
        if (i < 0) return false
        h = h.substring(i + 1)
    }
}

/** Persian (Jalali) date + time for «آخرین به‌روزرسانی», Gregorian if ICU is unavailable. */
internal fun faDateTime(time: Long): String = try {
    val fmt = android.icu.text.SimpleDateFormat("yyyy/MM/dd  •  HH:mm", android.icu.util.ULocale("fa_IR@calendar=persian"))
    fmt.format(java.util.Date(time))
} catch (_: Throwable) {
    ServerName.faDigits(java.text.SimpleDateFormat("yyyy/MM/dd  •  HH:mm", Locale.US).format(java.util.Date(time)))
}

@Composable
fun AdBlockScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val p = LocalMyVpnPalette.current
    val scope = rememberCoroutineScope()
    var enabled by rememberMmkvBool(AdBlock.PREF_ENABLED, false)
    var stats by remember { mutableStateOf<AdBlockStats.Count?>(null) }
    var lastUpdate by remember { mutableLongStateOf(0L) }
    var updating by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var checks by remember { mutableStateOf<List<Pair<String, Boolean>>?>(null) }
    var checking by remember { mutableStateOf(false) }
    val okText = stringResource(R.string.myvpn_adblock_updated)
    val failText = stringResource(R.string.myvpn_adblock_update_failed)

    LaunchedEffect(refresh) {
        val (s, t) = withContext(Dispatchers.IO) { AdBlock.stats(context) to AdBlock.lastUpdateTime(context) }
        stats = s
        lastUpdate = t
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = Color.Transparent,
        topBar = { AppTopBar(title = stringResource(R.string.myvpn_menu_adblock), onBackClick = onBack) }
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MyVpnDims.ScreenPadding, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(MyVpnDims.CardGap + 2.dp)
        ) {
            // switch + small count pill
            GlassSwitchRow(
                title = stringResource(R.string.myvpn_adblock_title),
                subtitle = stats?.let { stringResource(R.string.myvpn_adblock_count_pill, faGrouped(it.total)) } ?: stringResource(R.string.myvpn_adblock_summary),
                checked = enabled,
                onCheckedChange = {
                    enabled = it
                    SettingsChangeManager.makeRestartService()
                },
                iconRes = R.drawable.ic_mv_shield,
                tint = IconTint.Indigo
            )

            // big number card
            MyVpnCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 22.dp, horizontal = 18.dp)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    GlossyIconSquare(R.drawable.ic_mv_shield, if (enabled) IconTint.Green else IconTint.Slate, size = 60.dp)
                    Spacer(Modifier.height(12.dp))
                    val total = stats?.total ?: 0
                    Text(
                        if (stats == null) "…" else faGrouped(total),
                        style = TextStyle(
                            brush = Brush.horizontalGradient(listOf(p.accent1, p.accent2)),
                            fontWeight = FontWeight.ExtraBold, fontSize = 38.sp
                        )
                    )
                    Text(stringResource(R.string.myvpn_adblock_domains), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.myvpn_adblock_last_update, if (lastUpdate > 0) faDateTime(lastUpdate) else "—"),
                        color = p.sub, fontSize = 13.sp, textAlign = TextAlign.Center
                    )
                    stats?.let {
                        Text(
                            stringResource(R.string.myvpn_adblock_lists, ServerName.faDigits("${it.listsPresent}/${it.listsTotal}")),
                            color = p.sub, fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton(
                        text = stringResource(R.string.myvpn_chip_update),
                        loading = updating,
                        iconRes = R.drawable.ic_refresh_24dp,
                        onClick = {
                            updating = true
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    try {
                                        AdBlock.updateIfDue(context.applicationContext, force = true, requireEnabled = false)
                                    } catch (_: Exception) {
                                        false
                                    }
                                }
                                updating = false
                                if (ok) SettingsChangeManager.makeRestartService()
                                Toast.makeText(context, if (ok) okText else failText, Toast.LENGTH_SHORT).show()
                                refresh++
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.myvpn_adblock_auto_note), color = p.sub, fontSize = 12.sp)
                }
            }

            // local test: are common ad / tracker hosts in the rule file?
            MyVpnCard {
                Text(stringResource(R.string.myvpn_adblock_test_title), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.myvpn_adblock_test_summary), color = p.sub, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                AnimatedVisibility(visible = checks != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        checks?.forEach { (host, listed) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (listed) p.good else p.warn),
                                    contentAlignment = Alignment.Center
                                ) { Text(if (listed) "✓" else "!", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                                Spacer(Modifier.width(10.dp))
                                Text(host, color = p.fg, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                Text(
                                    stringResource(if (listed) R.string.myvpn_adblock_listed else R.string.myvpn_adblock_not_listed),
                                    color = if (listed) p.good else p.warn, fontSize = 12.sp, fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
                SecondaryButton(
                    text = stringResource(if (checking) R.string.myvpn_update_checking else R.string.myvpn_adblock_test_button),
                    enabled = !checking,
                    onClick = {
                        checking = true
                        scope.launch {
                            checks = withContext(Dispatchers.IO) {
                                try {
                                    val f = AdBlock.datFile(context)
                                    val data = if (f.exists()) f.readBytes() else ByteArray(0)
                                    val domains = HashSet<String>()
                                    AdBlock.TAGS.forEach { tag -> GeoSiteSubset.domains(data, tag).forEach { domains.add(it.lowercase()) } }
                                    ADBLOCK_SAMPLE_HOSTS.map { it to hostListed(it, domains) }
                                } catch (_: Exception) {
                                    ADBLOCK_SAMPLE_HOSTS.map { it to false }
                                }
                            }
                            checking = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.myvpn_adblock_youtube_note), color = p.sub, fontSize = 12.sp)
            }
            Spacer(Modifier.height(16.dp))
            NavigationBarsSpacer()
        }
    }
}
