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
                    IconButton(onClick = { copyReports(context, EventLog.export(shown)) }) {
                        Icon(painterResource(R.drawable.ic_copy), contentDescription = stringResource(R.string.myvpn_copy))
                    }
                    IconButton(onClick = { shareReports(context, EventLog.export(shown)) }) {
                        Icon(painterResource(R.drawable.ic_share_24dp), contentDescription = stringResource(R.string.myvpn_share))
                    }
                    IconButton(onClick = { confirmClear = true }) {
                        Icon(painterResource(R.drawable.ic_delete_24dp), contentDescription = stringResource(R.string.myvpn_clear))
                    }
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
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChipPill(stringResource(R.string.myvpn_reports_all), !errorsOnly) { errorsOnly = false }
                    FilterChipPill(stringResource(R.string.myvpn_reports_errors), errorsOnly) { errorsOnly = true }
                    Spacer(Modifier.weight(1f))
                    OutlinePillButton(
                        text = stringResource(R.string.myvpn_reports_raw),
                        onClick = { context.startActivity(Intent(context, LogcatActivity::class.java)) }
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
                val dot = when (e.typeEnum) {
                    EventLog.Type.ERROR -> p.bad
                    EventLog.Type.CONNECT -> p.good
                    EventLog.Type.DISCONNECT -> p.warn
                    else -> p.accent1
                }
                MyVpnCard(
                    Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dot)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            e.title,
                            color = if (e.typeEnum == EventLog.Type.ERROR) p.bad else p.fg,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(EventLog.formatTime(e.time), color = p.sub, fontSize = 12.sp)
                    }
                    if (e.detail.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(e.detail, color = p.sub, fontSize = 12.sp)
                    }
                    Text(EventLog.formatDateTime(e.time).substring(0, 10), color = p.sub.copy(alpha = 0.7f), fontSize = 11.sp)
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

private fun shareReports(context: Context, text: String) {
    if (text.isBlank()) return
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, null)) }
}
