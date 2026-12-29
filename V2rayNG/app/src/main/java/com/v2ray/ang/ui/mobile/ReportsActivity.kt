package com.v2ray.ang.ui.mobile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.handler.EventLog
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette
import com.v2ray.ang.ui.mobile.compose.MyVpnCard
import com.v2ray.ang.ui.mobile.compose.NavigationBarsBottomPadding
import com.v2ray.ang.ui.mobile.compose.OutlinePillButton
import com.v2ray.ang.ui.mobile.compose.glass

/**
 * My VPN: "گزارشات" — timestamped plain-Persian events (connect / disconnect / errors / updates).
 * Filter all / errors only; copy, share and clear. The raw technical Logcat stays one tap away.
 */
class ReportsActivity : BaseComponentActivity() {
    @Composable
    override fun ScreenContent() {
        ReportsScreen(onBackClick = { finish() })
    }
}

/** Pure: the filter used by the screen. */
fun filterReports(entries: List<EventLog.Entry>, errorsOnly: Boolean): List<EventLog.Entry> =
    if (errorsOnly) entries.filter { it.typeEnum == EventLog.Type.ERROR } else entries

@Composable
fun ReportsScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val p = LocalMyVpnPalette.current
    var all by remember { mutableStateOf<List<EventLog.Entry>>(emptyList()) }
    LaunchedEffect(Unit) { all = withContext(Dispatchers.IO) { EventLog.read() } }
    var errorsOnly by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val shown = filterReports(all, errorsOnly)

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.myvpn_reports_title),
                onBackClick = onBackClick,
                actions = {
                    // My VPN 1.0.1 (#26): glossy coloured icon squares (blue copy, purple share, red delete)
                    HeaderIconSquare(R.drawable.ic_copy, com.v2ray.ang.ui.mobile.compose.IconTint.Blue, stringResource(R.string.myvpn_copy)) {
                        copyReports(context, SubBrandText(EventLog.export(shown)))
                    }
                    HeaderIconSquare(R.drawable.ic_share_24dp, com.v2ray.ang.ui.mobile.compose.IconTint.Purple, stringResource(R.string.myvpn_share)) {
                        // My VPN 1.0.0 (#59): copy the report, then open the channel's Direct Messages in Telegram
                        sendToSupport(context, SubBrandText(EventLog.export(shown)))
                    }
                    HeaderIconSquare(R.drawable.ic_delete_24dp, com.v2ray.ang.ui.mobile.compose.IconTint.Red, stringResource(R.string.myvpn_clear)) {
                        confirmClear = true
                    }
                    Spacer(Modifier.width(8.dp))
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = NavigationBarsBottomPadding()
        ) {
            item {
                // equal-width filter chips, one line each: همه / فقط خطاها / گزارش فنی (Logcat)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // My VPN 1.0.0 (#58): full Persian labels («گزارش فنی سیستم»), room by label length, shrink instead of «…»
                    val lAll = stringResource(R.string.myvpn_reports_all)
                    val lErr = stringResource(R.string.myvpn_reports_errors)
                    val lSys = stringResource(R.string.myvpn_reports_system)
                    com.v2ray.ang.ui.mobile.compose.SegmentChip(lAll, !errorsOnly, { errorsOnly = false }, Modifier.weight(com.v2ray.ang.handler.TextFit.chipWeight(lAll)))
                    com.v2ray.ang.ui.mobile.compose.SegmentChip(lErr, errorsOnly, { errorsOnly = true }, Modifier.weight(com.v2ray.ang.handler.TextFit.chipWeight(lErr)))
                    com.v2ray.ang.ui.mobile.compose.SegmentChip(
                        lSys, false,
                        { context.startActivity(Intent(context, LogcatActivity::class.java)) }, Modifier.weight(com.v2ray.ang.handler.TextFit.chipWeight(lSys))
                    )
                }
            }
            if (shown.isEmpty()) {
                item {
                    MyVpnCard(Modifier.padding(14.dp)) {
                        Text(stringResource(R.string.myvpn_reports_empty), color = p.sub, fontSize = 15.sp)
                    }
                }
            }
            items(shown, key = { "${it.time}-${it.title.hashCode()}-${it.detail.hashCode()}" }) { e ->
                val (icon, tint) = reportIcon(e)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .glass(androidx.compose.foundation.shape.RoundedCornerShape(18.dp), elevation = 3.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.v2ray.ang.ui.mobile.compose.GlossyIconSquare(icon, tint, size = 38.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                SubBrandText(e.title),
                                color = if (e.typeEnum == EventLog.Type.ERROR) p.bad else p.fg,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(EventLog.formatTime(e.time), color = p.sub, fontSize = 12.sp)
                        }
                        if (e.detail.isNotBlank()) {
                            Text(SubBrandText(e.detail), color = p.sub, fontSize = 12.sp, lineHeight = 17.sp)
                        }
                        Text(EventLog.formatDateTime(e.time).substring(0, 10), color = p.sub.copy(alpha = 0.7f), fontSize = 11.sp)
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            text = { Text(stringResource(R.string.myvpn_reports_clear_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    Thread { EventLog.clear() }.start()
                    all = emptyList()
                    confirmClear = false
                }) { Text(stringResource(R.string.myvpn_clear)) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.myvpn_cancel)) } }
        )
    }
}

/** Pure: icon square of a report row by type (sub update blue refresh, connect green check, disconnect orange plug, error red ⚠). */
internal fun reportIcon(e: EventLog.Entry): Pair<Int, List<androidx.compose.ui.graphics.Color>> = when (e.typeEnum) {
    EventLog.Type.SUB_UPDATE -> R.drawable.ic_refresh_24dp to com.v2ray.ang.ui.mobile.compose.IconTint.Blue
    EventLog.Type.CONNECT -> R.drawable.ic_mv_check to com.v2ray.ang.ui.mobile.compose.IconTint.Green
    EventLog.Type.DISCONNECT -> R.drawable.ic_mv_plug to com.v2ray.ang.ui.mobile.compose.IconTint.Orange
    EventLog.Type.ERROR -> R.drawable.ic_mv_warning to com.v2ray.ang.ui.mobile.compose.IconTint.Red
    EventLog.Type.INFO -> R.drawable.ic_mv_info to com.v2ray.ang.ui.mobile.compose.IconTint.Slate
}

/** Old built-in subscription names are shown as الماس / یاقوت (#14). */
private fun SubBrandText(text: String): String = com.v2ray.ang.handler.SubBrand.displayText(text)

@Composable
private fun HeaderIconSquare(icon: Int, tint: List<androidx.compose.ui.graphics.Color>, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .padding(horizontal = 3.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .clickable(onClickLabel = description, onClick = onClick)
            .padding(2.dp)
    ) {
        com.v2ray.ang.ui.mobile.compose.GlossyIconSquare(icon, tint, size = 36.dp)
    }
}

@Composable
private fun FilterChipPill(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalMyVpnPalette.current
    Box(
        Modifier
            .clip(CircleShape)
            .then(if (selected) Modifier.background(p.accentHorizontal) else Modifier.background(p.card))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(text, color = if (selected) Color.White else p.fg, fontWeight = FontWeight.Medium, fontSize = 14.sp)
    }
}

private fun copyReports(context: Context, text: String) {
    if (text.isBlank()) return
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("My VPN", text))
    Toast.makeText(context, R.string.myvpn_reports_copied, Toast.LENGTH_SHORT).show()
}

/**
 * My VPN 1.0.0 (#59): Telegram cannot pre-fill a message, so the report goes to the clipboard and the
 * channel's Direct Messages (https://t.me/AIAppStudio?direct) open; the user pastes and sends.
 * Telegram opens the t.me link when installed, otherwise the browser does.
 */
private fun sendToSupport(context: Context, text: String) {
    val report = com.v2ray.ang.handler.MyVpn100.supportReport(
        com.v2ray.ang.BuildConfig.VERSION_NAME, com.v2ray.ang.BuildConfig.VERSION_CODE, android.os.Build.VERSION.RELEASE, text
    )
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("My VPN", report))
    Toast.makeText(context, R.string.myvpn_report_sent_hint, Toast.LENGTH_LONG).show()
    val uri = android.net.Uri.parse(com.v2ray.ang.handler.MyVpn100.SUPPORT_DIRECT_URL)
    val view = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val telegram = Intent(view).setPackage("org.telegram.messenger")
    val ok = runCatching { context.startActivity(telegram) }.isSuccess || runCatching { context.startActivity(view) }.isSuccess
    if (!ok) Toast.makeText(context, com.v2ray.ang.handler.MyVpn100.SUPPORT_DIRECT_URL, Toast.LENGTH_LONG).show()
}
