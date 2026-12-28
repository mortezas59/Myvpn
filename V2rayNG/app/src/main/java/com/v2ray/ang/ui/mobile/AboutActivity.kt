package com.v2ray.ang.ui.mobile

import android.content.Intent
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.v2ray.ang.AppConfig
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.R
import com.v2ray.ang.handler.MyVpnPrefs
import com.v2ray.ang.handler.MyVpnUpdate
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette
import com.v2ray.ang.ui.mobile.compose.MyVpnCard
import com.v2ray.ang.ui.mobile.compose.MyVpnCardShape
import com.v2ray.ang.ui.mobile.compose.MyVpnWordmark
import com.v2ray.ang.ui.mobile.compose.NavigationBarsSpacer
import com.v2ray.ang.ui.mobile.compose.SettingsMenuItem
import com.v2ray.ang.util.Utils
import com.v2ray.ang.vm.AboutViewModel
import kotlinx.coroutines.launch

class AboutActivity : BaseComponentActivity() {

    private val viewModel: AboutViewModel by viewModels()

    @Composable
    override fun ScreenContent() {
        AboutScreen(
            viewModel = viewModel,
            onBackClick = { finish() },
        )
    }
}

/** Pure: text shared by "اشتراک‌گذاری برنامه" points to the download place. */
internal fun myVpnDownloadLink(repo: String): String =
    if (repo.isBlank()) AppConfig.TG_CHANNEL_URL else MyVpnUpdate.releasesPage(repo)

/**
 * My VPN v3 About: header card (icon, MY VPN, version pill, designer), big Telegram card with
 * "عضویت", check for update (GitHub Releases of My VPN), share app, then source code and licences.
 */
@Composable
fun AboutScreen(
    viewModel: AboutViewModel,
    onBackClick: () -> Unit,
) {
    val context = LocalContext.current
    val p = LocalMyVpnPalette.current
    val scope = rememberCoroutineScope()
    var showOssDialog by rememberSaveable { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var updateText by remember { mutableStateOf<String?>(null) }
    var updateUrl by remember { mutableStateOf<String?>(null) }
    val latestText = stringResource(R.string.myvpn_update_latest)
    val unavailableText = stringResource(R.string.myvpn_update_unavailable)
    val failedText = stringResource(R.string.myvpn_update_failed)
    val availableFormat = stringResource(R.string.myvpn_update_available, "%s")
    val shareText = stringResource(R.string.myvpn_share_text, myVpnDownloadLink(MyVpnPrefs.GITHUB_REPO))
    val shareTitle = stringResource(R.string.myvpn_share_app)

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.myvpn_about_title),
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
        ) {
            // Header card
            MyVpnCard(Modifier.padding(vertical = 6.dp), contentPadding = PaddingValues(vertical = 20.dp, horizontal = 16.dp)) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(R.mipmap.ic_launcher),
                        contentDescription = null,
                        modifier = Modifier
                            .size(96.dp)
                            .shadow(14.dp, RoundedCornerShape(26.dp), ambientColor = p.accent2, spotColor = p.accent2)
                            .clip(RoundedCornerShape(26.dp))
                    )
                    Spacer(Modifier.height(12.dp))
                    MyVpnWordmark(fontSize = 34.sp, showIcon = false)
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(p.accentHorizontal)
                            .padding(horizontal = 22.dp, vertical = 5.dp)
                    ) {
                        Text(
                            stringResource(R.string.myvpn_version_pill, BuildConfig.VERSION_NAME),
                            color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.myvpn_designer),
                        color = p.accent1, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center
                    )
                }
            }

            // Telegram channel card
            Column(
                Modifier
                    .padding(vertical = 8.dp)
                    .fillMaxWidth()
                    .clip(MyVpnCardShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF2AABEE), Color(0xFF1E6FD9))))
                    .clickable { viewModel.openTelegramChannelUrl(context) }
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_telegram_24dp), contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.myvpn_tg_designer), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text(stringResource(R.string.myvpn_tg_channel_sub), color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { viewModel.openTelegramChannelUrl(context) }
                        .padding(horizontal = 40.dp, vertical = 8.dp)
                ) {
                    Text(stringResource(R.string.myvpn_join), color = Color(0xFF1E6FD9), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            // Check for update
            AboutRow(
                iconRes = R.drawable.ic_refresh_24dp,
                title = stringResource(R.string.myvpn_check_update),
                subtitle = when {
                    checking -> stringResource(R.string.myvpn_update_checking)
                    updateText != null -> updateText
                    else -> stringResource(R.string.myvpn_check_update_sub)
                },
                trailing = {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(p.accent1.copy(alpha = 0.14f))
                            .clickable(enabled = !checking) {
                                val url = updateUrl
                                if (url != null) {
                                    Utils.openUri(context, url)
                                    return@clickable
                                }
                                checking = true
                                scope.launch {
                                    val r = MyVpnUpdate.check()
                                    checking = false
                                    when (r) {
                                        MyVpnUpdate.Result.Latest -> updateText = latestText
                                        MyVpnUpdate.Result.Unavailable -> updateText = unavailableText
                                        MyVpnUpdate.Result.Failed -> updateText = failedText
                                        is MyVpnUpdate.Result.Available -> {
                                            updateText = availableFormat.format(r.version)
                                            updateUrl = r.url
                                        }
                                    }
                                    Toast.makeText(context, updateText, Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(horizontal = 18.dp, vertical = 7.dp)
                    ) {
                        Text(
                            stringResource(if (updateUrl != null) R.string.myvpn_download else R.string.myvpn_check),
                            color = p.accent1, fontWeight = FontWeight.Bold, fontSize = 14.sp
                        )
                    }
                },
                onClick = null
            )

            // Share app
            AboutRow(
                iconRes = R.drawable.ic_share_24dp,
                title = shareTitle,
                subtitle = stringResource(R.string.myvpn_share_app_sub),
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    try {
                        context.startActivity(Intent.createChooser(send, shareTitle))
                    } catch (_: Exception) {
                    }
                }
            )

            // Source code + licences
            MyVpnCard(Modifier.padding(vertical = 8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                SettingsMenuItem(
                    icon = painterResource(R.drawable.ic_source_code_24dp),
                    title = stringResource(R.string.myvpn_source_code),
                    onClick = {
                        val repo = MyVpnPrefs.GITHUB_REPO
                        Utils.openUri(context, if (repo.isBlank()) AppConfig.APP_URL else "https://github.com/$repo")
                    }
                )
                SettingsMenuItem(
                    icon = painterResource(R.drawable.license_24px),
                    title = stringResource(R.string.myvpn_oss),
                    onClick = { showOssDialog = true }
                )
            }
            NavigationBarsSpacer()
        }
    }

    if (showOssDialog) {
        var scrollOffset by rememberSaveable { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { showOssDialog = false },
            title = { Text(stringResource(R.string.title_oss_license)) },
            text = {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            restoreScrollAfterLoad(scrollOffset)
                            setOnScrollChangeListener { _, _, y, _, _ -> scrollOffset = y }
                            loadUrl("file:///android_asset/open_source_licenses.html")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 300.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = { showOssDialog = false }) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.padding(bottom = 60.dp)
        )
    }
}

@Composable
private fun AboutRow(
    iconRes: Int,
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)?,
    trailing: (@Composable () -> Unit)? = null,
) {
    val p = LocalMyVpnPalette.current
    MyVpnCard(Modifier.padding(vertical = 6.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(p.accent1.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(iconRes), contentDescription = null, tint = p.accent1, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (!subtitle.isNullOrBlank()) Text(subtitle, color = p.sub, fontSize = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
            if (trailing != null) trailing()
            else Icon(painterResource(R.drawable.ic_chevron_forward_24dp), contentDescription = null, tint = p.sub)
        }
    }
}

private fun WebView.restoreScrollAfterLoad(offset: Int) {
    if (offset == 0) return
    webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) {
            if (newProgress != 100) return
            view.webChromeClient = null
            // WebView can still shift the scroll position between load completion and the first rendered frame.
            view.postVisualStateCallback(0, object : WebView.VisualStateCallback() {
                override fun onComplete(requestId: Long) {
                    view.scrollTo(0, offset)
                }
            })
        }
    }
}
