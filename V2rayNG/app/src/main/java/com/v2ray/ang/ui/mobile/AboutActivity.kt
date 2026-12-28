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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.animateFloat
import com.v2ray.ang.ui.mobile.compose.StatusBadge
import com.v2ray.ang.ui.mobile.compose.glass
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

/** 1.0.1 «تازه‌های این نسخه» (string resources, one line each). */
internal val WHATS_NEW_101 = listOf(
    R.string.myvpn_new_1, R.string.myvpn_new_2, R.string.myvpn_new_3, R.string.myvpn_new_4,
    R.string.myvpn_new_5, R.string.myvpn_new_6, R.string.myvpn_new_7, R.string.myvpn_new_8,
)

/** Update badge states (#19). */
internal enum class UpdateUi { CHECKING, LATEST, AVAILABLE, FAILED }

/**
 * My VPN 1.0.1 About (#16-#19): glowing embossed hero, version pill (tap = copy), smart update badge,
 * 2×2 colourful tiles (تلگرام، گیتهاب من، اشتراک‌گذاری، به‌روزرسانی), «تازه‌های این نسخه», glass
 * designer bar with a slow shimmer, and the licences footer.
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
    var updateUi by remember { mutableStateOf(UpdateUi.CHECKING) }
    var updateUrl by remember { mutableStateOf<String?>(null) }
    var newVersion by remember { mutableStateOf("") }
    val shareText = stringResource(R.string.myvpn_share_text, myVpnDownloadLink(MyVpnPrefs.GITHUB_REPO))
    val shareTitle = stringResource(R.string.myvpn_share_app)
    val copiedText = stringResource(R.string.myvpn_version_copied)
    val firstVisit = remember {
        val seen = com.v2ray.ang.handler.MmkvManager.decodeSettingsString(MyVpnPrefs.PREF_WHATS_NEW_SEEN, "")
        (seen != BuildConfig.VERSION_NAME).also {
            com.v2ray.ang.handler.MmkvManager.encodeSettings(MyVpnPrefs.PREF_WHATS_NEW_SEEN, BuildConfig.VERSION_NAME)
        }
    }
    var whatsNewOpen by rememberSaveable { mutableStateOf(firstVisit) }

    fun runCheck() {
        updateUi = UpdateUi.CHECKING
        scope.launch {
            when (val r = MyVpnUpdate.check()) {
                MyVpnUpdate.Result.Latest -> updateUi = UpdateUi.LATEST
                is MyVpnUpdate.Result.Available -> {
                    newVersion = r.version
                    updateUrl = r.url
                    updateUi = UpdateUi.AVAILABLE
                }
                else -> updateUi = UpdateUi.FAILED
            }
        }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { runCheck() }

    fun share() {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        try {
            context.startActivity(Intent.createChooser(send, shareTitle))
        } catch (_: Exception) {
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = Color.Transparent,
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
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // (1) glowing hero
            Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(190.dp)
                        .background(Brush.radialGradient(listOf(p.accent1.copy(alpha = 0.45f), p.accent2.copy(alpha = 0.18f), Color.Transparent)), CircleShape)
                )
                Image(painterResource(R.drawable.myvpn_3d), contentDescription = null, modifier = Modifier.size(150.dp))
            }
            MyVpnWordmark(fontSize = 40.sp, showIcon = false)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.myvpn_tagline), color = p.sub, fontSize = 16.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            // (6) version pill: tap to copy
            Row(
                Modifier
                    .shadow(8.dp, CircleShape, ambientColor = p.accent2, spotColor = p.accent2)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(Color(0xFF16B4FF), Color(0xFF3C6EFF))))
                    .clickable {
                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                        cm?.setPrimaryClip(android.content.ClipData.newPlainText("My VPN", BuildConfig.VERSION_NAME))
                        Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
                    }
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.myvpn_version_pill, BuildConfig.VERSION_NAME), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.width(10.dp))
                Icon(painterResource(R.drawable.ic_copy), contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(14.dp))
            // (3) smart update badge
            when (updateUi) {
                UpdateUi.CHECKING -> StatusBadge(stringResource(R.string.myvpn_update_checking), p.accent1, loading = true)
                UpdateUi.LATEST -> StatusBadge(stringResource(R.string.myvpn_update_latest_badge), p.good, leading = "✓")
                UpdateUi.AVAILABLE -> StatusBadge(
                    stringResource(R.string.myvpn_update_new_badge), Color(0xFFF47A16), leading = "↓",
                    onClick = { updateUrl?.let { Utils.openUri(context, it) } }
                )
                UpdateUi.FAILED -> StatusBadge(stringResource(R.string.myvpn_update_failed_badge), Color(0xFFF47A16), leading = "!", onClick = { runCheck() })
            }
            Spacer(Modifier.height(18.dp))

            // (2) 2-column colourful tiles
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AboutTile(
                    title = stringResource(R.string.myvpn_tile_telegram), subtitle = stringResource(R.string.myvpn_tile_telegram_sub),
                    imageRes = R.drawable.myvpn_ic_telegram, colors = listOf(Color(0xFF3FB8F5), Color(0xFF1E74E0)),
                    onClick = { viewModel.openTelegramChannelUrl(context) }, modifier = Modifier.weight(1f)
                )
                AboutTile(
                    title = stringResource(R.string.myvpn_tile_github), subtitle = stringResource(R.string.myvpn_tile_github_sub),
                    imageRes = R.drawable.myvpn_ic_github, colors = listOf(Color(0xFF4A5368), Color(0xFF1E2433)),
                    onClick = {
                        val repo = MyVpnPrefs.GITHUB_REPO
                        Utils.openUri(context, if (repo.isBlank()) AppConfig.APP_URL else "https://github.com/$repo")
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AboutTile(
                    title = stringResource(R.string.myvpn_tile_share), subtitle = stringResource(R.string.myvpn_tile_share_sub),
                    imageRes = R.drawable.myvpn_ic_share, colors = listOf(Color(0xFF9B7BFF), Color(0xFF6A3FE8)),
                    onClick = { share() }, modifier = Modifier.weight(1f)
                )
                AboutTile(
                    title = stringResource(R.string.myvpn_tile_update), subtitle = stringResource(R.string.myvpn_tile_update_sub),
                    imageRes = R.drawable.myvpn_ic_update, colors = listOf(Color(0xFF2BD49A), Color(0xFF0E9F73)),
                    onClick = {
                        val url = updateUrl
                        if (updateUi == UpdateUi.AVAILABLE && url != null) Utils.openUri(context, url) else runCheck()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(16.dp))

            // (4) what's new (open on the first visit after an update)
            MyVpnCard(onClick = { whatsNewOpen = !whatsNewOpen }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFFFFB020)))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.myvpn_whats_new), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    Icon(
                        painterResource(R.drawable.ic_expand_more_24dp), contentDescription = null, tint = p.sub,
                        modifier = Modifier.rotate(if (whatsNewOpen) 180f else 0f)
                    )
                }
                androidx.compose.animation.AnimatedVisibility(visible = whatsNewOpen) {
                    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WHATS_NEW_101.forEach { res ->
                            Row(verticalAlignment = Alignment.Top) {
                                Box(Modifier.padding(top = 7.dp).size(7.dp).clip(CircleShape).background(p.accent1))
                                Spacer(Modifier.width(10.dp))
                                Text(stringResource(res), color = p.fg, fontSize = 14.sp, lineHeight = 21.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))

            // designer credit: glass bar, gradient text, slow white shimmer right-to-left
            DesignerBar()
            Spacer(Modifier.height(14.dp))

            // (7) small licences footer
            Text(
                stringResource(R.string.myvpn_oss_footer),
                color = p.accent1, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { showOssDialog = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
            Spacer(Modifier.height(16.dp))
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

/** Colourful About tile: glossy gradient, app-style icon, title + subtitle. */
@Composable
private fun AboutTile(title: String, subtitle: String, imageRes: Int, colors: List<Color>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .height(132.dp)
            .shadow(8.dp, shape, ambientColor = colors.last(), spotColor = colors.last())
            .clip(shape)
            .background(Brush.linearGradient(colors))
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.14f), radius = size.width * 0.75f, center = Offset(size.width * 0.85f, -size.height * 0.45f))
            }
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Image(
            painterResource(imageRes), contentDescription = null,
            modifier = Modifier.size(50.dp).shadow(6.dp, RoundedCornerShape(13.dp)).clip(RoundedCornerShape(13.dp))
        )
        Spacer(Modifier.weight(1f))
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp, maxLines = 1)
        Text(subtitle, color = Color.White.copy(alpha = 0.92f), fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** «ساخته شده با ❤️ توسط مهندس صفی‌زاده»: glass bar, gradient text, slow shimmer moving right-to-left. */
@Composable
private fun DesignerBar() {
    val shift by androidx.compose.animation.core.rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 1.3f, targetValue = -0.3f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(3200, easing = androidx.compose.animation.core.LinearEasing)),
        label = "shimmerX"
    )
    val textBrush = Brush.horizontalGradient(listOf(Color(0xFF00A6FF), Color(0xFF5B4BFF), Color(0xFF00A6FF)))
    Box(
        Modifier
            .fillMaxWidth()
            .glass(CircleShape, border = Color(0xFF7CC4FF).copy(alpha = 0.7f))
            .drawWithContent {
                drawContent()
                val x = size.width * shift
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                        start = Offset(x - 90f, 0f), end = Offset(x + 90f, size.height)
                    )
                )
            }
            .padding(vertical = 16.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.myvpn_designer_made), style = TextStyle(brush = textBrush, fontWeight = FontWeight.Bold, fontSize = 17.sp))
            Text(" ❤️ ", fontSize = 16.sp)
            Text(stringResource(R.string.myvpn_designer_by), style = TextStyle(brush = textBrush, fontWeight = FontWeight.Bold, fontSize = 17.sp))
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
