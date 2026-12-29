package com.v2ray.ang.ui.mobile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.handler.ErrorReport
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.NavigationBarsSpacer

class ErrorReportActivity : BaseComponentActivity() {
    @Composable
    override fun ScreenContent() {
        ErrorReportScreen(onBackClick = { finish() })
    }
}

@Composable
fun ErrorReportScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf(ErrorReport.read()) }
    val empty = text.isBlank()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = { AppTopBar(title = androidx.compose.ui.res.stringResource(R.string.title_error_report), onBackClick = onBackClick) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // My VPN 1.0.1 (#28): shared gradient / outlined buttons
                com.v2ray.ang.ui.mobile.compose.PrimaryButton(androidx.compose.ui.res.stringResource(R.string.myvpn_errrep_copy), enabled = !empty, onClick = { copyText(context, text) }, modifier = Modifier.weight(1f))
                com.v2ray.ang.ui.mobile.compose.PrimaryButton(androidx.compose.ui.res.stringResource(R.string.myvpn_errrep_send), enabled = !empty, onClick = { shareText(context, text) }, modifier = Modifier.weight(1f))
                com.v2ray.ang.ui.mobile.compose.SecondaryButton(androidx.compose.ui.res.stringResource(R.string.myvpn_errrep_clear), enabled = !empty, onClick = {
                    ErrorReport.clear()
                    text = ErrorReport.read()
                }, modifier = Modifier.weight(1f).align(Alignment.CenterVertically))
            }
            if (empty) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(androidx.compose.ui.res.stringResource(R.string.myvpn_errrep_empty), style = MaterialTheme.typography.titleMedium)
                }
            } else {
                SelectionContainer(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(text = text, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
            }
            NavigationBarsSpacer()
        }
    }
}

private fun copyText(context: Context, text: String) {
    try {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("error report", text))
        Toast.makeText(context, context.getString(R.string.myvpn_errrep_copied), Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
    }
}

private fun shareText(context: Context, text: String) {
    try {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.app_name) + " - " + context.getString(R.string.title_error_report))
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, context.getString(R.string.myvpn_errrep_send_title)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}
