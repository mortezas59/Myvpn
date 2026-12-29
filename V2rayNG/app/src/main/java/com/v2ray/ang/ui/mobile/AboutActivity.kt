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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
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

/** 1.0.2 «تازه‌های نسخه 1.0.2» (string resources, one line each). */
internal val WHATS_NEW_102 = listOf(
    R.string.myvpn_new102_1, R.string.myvpn_new102_2, R.string.myvpn_new102_3, R.string.myvpn_new102_4,
    R.string.myvpn_new102_5, R.string.myvpn_new102_6, R.string.myvpn_new102_7, R.string.myvpn_new102_8,
)

/** 1.0.0 (#62): «تازه‌های نسخه 1.0.0» = the 10 simple feature lines (user-approved, whatsnew_1.0.0.png). */
internal val WHATS_NEW_100 = listOf(
    R.string.myvpn_new100_1, R.string.myvpn_new100_2, R.string.myvpn_new100_3, R.string.myvpn_new100_4, R.string.myvpn_new100_5,
    R.string.myvpn_new100_6, R.string.myvpn_new100_7, R.string.myvpn_new100_8, R.string.myvpn_new100_9, R.string.myvpn_new100_10,
)

/** Update badge states (#19). 1.0.2 (#42e): IDLE = no badge until «به‌روزرسانی برنامه» is tapped. */
internal enum class UpdateUi { IDLE, CHECKING, LATEST, AVAILABLE, FAILED }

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
    var updateUi by remember { mutableStateOf(UpdateUi.IDLE) }
    var updateUrl by remember { mutableStateOf<String?>(null) }
    var newVersion by remember { mutableStateOf("") }
    val shareText = stringResource(R.string.myvpn_share_text, myVpnDownloadLink(MyVpnPrefs.GITHUB_REPO))
    val shareTitle = stringResource(R.string.myvpn_share_app)
    val copiedText = stringResource(R.string.myvpn_version_copied)
    val firstVisit = remember {
        // 1.0.0 (#62): keyed by name AND versionCode, so 1.0.2 -> 1.0.0 still counts as new (no ordering)
        val seen = com.v2ray.ang.handler.MmkvManager.decodeSettingsString(MyVpnPrefs.PREF_WHATS_NEW_SEEN, "")
        com.v2ray.ang.handler.MyVpn100.isNewWhatsNew(seen, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE).also {
            com.v2ray.ang.handler.MmkvManager.encodeSettings(
                MyVpnPrefs.PREF_WHATS_NEW_SEEN,
                com.v2ray.ang.handler.MyVpn100.whatsNewKey(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)
            )
        }
    }
    // 1.0.2 (#42): collapsed so the page fits in one glance
    var whatsNewOpen by rememberSaveable { mutableStateOf(false) }
    @Suppress("UNUSED_VARIABLE") val seenNow = firstVisit
    val decorOn = com.v2ray.ang.ui.mobile.compose.rememberDecorAnimationsOn()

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
    // 1.0.2 (#42e): no automatic check; the badge appears only after «به‌روزرسانی برنامه» is tapped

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
            // 1.0.2 (#42, approved mockup about_1.0.2c.png): smaller logo moved up, small gap, «MY VPN»,
            // both with the slow shimmer; no version pill; update badge only after a tap
            Box(Modifier.size(128.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(128.dp)
                        .background(Brush.radialGradient(listOf(p.accent1.copy(alpha = 0.42f), p.accent2.copy(alpha = 0.16f), Color.Transparent)), CircleShape)
                )
                Image(
                    painterResource(R.drawable.myvpn_3d), contentDescription = null,
                    modifier = Modifier.size(100.dp).aboutShimmer(decorOn)
                )
            }
            Spacer(Modifier.height(6.dp))
            MyVpnWordmark(fontSize = 34.sp, showIcon = false, modifier = Modifier.aboutShimmer(decorOn))
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.myvpn_tagline), color = p.sub, fontSize = 15.sp, textAlign = TextAlign.Center)
            if (updateUi != UpdateUi.IDLE) {
                Spacer(Modifier.height(10.dp))
                when (updateUi) {
                    UpdateUi.CHECKING -> StatusBadge(stringResource(R.string.myvpn_update_checking), p.accent1, loading = true)
                    UpdateUi.LATEST -> StatusBadge(stringResource(R.string.myvpn_update_latest_badge), p.good, leading = "✓")
                    UpdateUi.AVAILABLE -> StatusBadge(
                        stringResource(R.string.myvpn_update_new_badge), Color(0xFFF47A16), leading = "↓",
                        onClick = { updateUrl?.let { Utils.openUri(context, it) } }
                    )
                    UpdateUi.FAILED -> StatusBadge(stringResource(R.string.myvpn_update_failed_badge), Color(0xFFF47A16), leading = "!", onClick = { runCheck() })
                    UpdateUi.IDLE -> Unit
                }
            }
            Spacer(Modifier.height(16.dp))

            // 1.0.0 (#65, about_1.0.0.png): 4 slim cards with ONE line each; a light streak flows down the cards
            // one after another (the icon tile flashes as it passes), then ~5 s rest; pauses in battery saver
            val wave = rememberAboutWave(decorOn)
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AboutCard(
                    text = stringResource(R.string.myvpn_about_line_telegram),
                    imageRes = R.drawable.myvpn_ic_telegram, colors = listOf(Color(0xFF1E74E0), Color(0xFF3FB8F5)),
                    wave = wave, index = 0,
                    onClick = { viewModel.openTelegramChannelUrl(context) }
                )
                AboutCard(
                    text = stringResource(R.string.myvpn_about_line_github),
                    imageRes = R.drawable.myvpn_ic_github, colors = listOf(Color(0xFF1E2433), Color(0xFF4A5368)),
                    wave = wave, index = 1,
                    onClick = {
                        val repo = MyVpnPrefs.GITHUB_REPO
                        Utils.openUri(context, if (repo.isBlank()) AppConfig.APP_URL else "https://github.com/$repo")
                    }
                )
                AboutCard(
                    text = stringResource(R.string.myvpn_about_line_update),
                    imageRes = R.drawable.myvpn_ic_update, colors = listOf(Color(0xFF0E9F73), Color(0xFF2BD49A)),
                    wave = wave, index = 2,
                    onClick = {
                        val url = updateUrl
                        if (updateUi == UpdateUi.AVAILABLE && url != null) Utils.openUri(context, url) else runCheck()
                    }
                )
                AboutCard(
                    text = stringResource(R.string.myvpn_about_line_share),
                    imageRes = R.drawable.myvpn_ic_share, colors = listOf(Color(0xFF6A3FE8), Color(0xFF9B7BFF)),
                    wave = wave, index = 3,
                    onClick = { share() }
                )
            }
            Spacer(Modifier.height(14.dp))

            // (4) what's new (open on the first visit after an update)
            MyVpnCard(onClick = { whatsNewOpen = !whatsNewOpen }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color(0xFFFFB020)))
                    Spacer(Modifier.width(10.dp))
                    // 1.0.2 (#42f): one-line title with the current version («تازه‌های نسخه 1.0.2»); long-press copies it
                    Text(
                        stringResource(R.string.myvpn_whats_new_version, BuildConfig.VERSION_NAME), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                        modifier = Modifier
                            .weight(1f)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { whatsNewOpen = !whatsNewOpen },
                                    onLongPress = {
                                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                        cm?.setPrimaryClip(android.content.ClipData.newPlainText("My VPN", BuildConfig.VERSION_NAME))
                                        Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                    )
                    Icon(
                        painterResource(R.drawable.ic_expand_more_24dp), contentDescription = null, tint = p.sub,
                        modifier = Modifier.rotate(if (whatsNewOpen) 180f else 0f)
                    )
                }
                androidx.compose.animation.AnimatedVisibility(visible = whatsNewOpen) {
                    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WHATS_NEW_100.forEach { res ->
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
            DesignerBar(decorOn)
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

/** 1.0.0 (#65): master clock of the About light wave (ms inside one cycle), or null when paused. */
@Composable
private fun rememberAboutWave(animate: Boolean): androidx.compose.runtime.State<Float>? {
    if (!animate) return null
    val period = com.v2ray.ang.handler.AboutWave.periodMs(4).toFloat()
    return androidx.compose.animation.core.rememberInfiniteTransition(label = "aboutWave").animateFloat(
        initialValue = 0f, targetValue = period,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(period.toInt(), easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "aboutWaveT"
    )
}

/**
 * 1.0.0 (#65b): slim full-width colourful card with ONE line of text; the static diagonal gloss (#52) is
 * replaced by a moving light streak (wave, #65) that also lights up the icon tile as it passes.
 */
@Composable
private fun AboutCard(text: String, imageRes: Int, colors: List<Color>, wave: androidx.compose.runtime.State<Float>?, index: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val density = androidx.compose.ui.platform.LocalDensity.current
    val iconCenterPx = with(density) { (12.dp + 22.dp).toPx() }
    val iconHalfPx = with(density) { 22.dp.toPx() }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .shadow(6.dp, shape, ambientColor = colors.first(), spotColor = colors.first())
            .clip(shape)
            .background(Brush.horizontalGradient(colors))
            .drawWithContent {
                drawContent()
                val t = wave?.value ?: return@drawWithContent
                val prog = com.v2ray.ang.handler.AboutWave.progress(t.toLong(), index) ?: return@drawWithContent
                // the streak travels from the start edge (icon side) to the end edge
                val x = com.v2ray.ang.handler.AboutWave.streakX(prog, size.width, rtl)
                val w = size.width * 0.16f
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
                        start = Offset(x - w, 0f), end = Offset(x + w, size.height)
                    )
                )
                // icon tile flash while the streak crosses it
                val iconX = if (rtl) size.width - iconCenterPx else iconCenterPx
                val flash = com.v2ray.ang.handler.AboutWave.flash(x, iconX, iconHalfPx + w)
                if (flash > 0f) {
                    drawRoundRect(
                        Color.White.copy(alpha = 0.42f * flash),
                        topLeft = Offset(iconX - iconHalfPx, size.height / 2f - iconHalfPx),
                        size = androidx.compose.ui.geometry.Size(iconHalfPx * 2f, iconHalfPx * 2f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(iconHalfPx * 0.55f)
                    )
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painterResource(imageRes), contentDescription = null,
            modifier = Modifier.size(44.dp).shadow(5.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp))
        )
        Spacer(Modifier.width(12.dp))
        com.v2ray.ang.ui.mobile.main.component.FitText(
            text, Color.White, maxSize = 16.5f, minSize = 11f, modifier = Modifier.weight(1f)
        )
        Icon(painterResource(R.drawable.ic_chevron_forward_24dp), contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

/** 1.0.2 (#42h): the designer bar's slow light sweep, drawn only over the logo / «MY VPN» pixels. */
@Composable
private fun Modifier.aboutShimmer(animate: Boolean): Modifier {
    if (!animate) return this
    val shift by androidx.compose.animation.core.rememberInfiniteTransition(label = "logoShimmer").animateFloat(
        initialValue = 1.3f, targetValue = -0.3f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(3200, easing = androidx.compose.animation.core.LinearEasing)),
        label = "logoShimmerX"
    )
    return this
        .graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val x = size.width * shift
            val w = size.width * 0.22f
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.6f), Color.Transparent),
                    start = Offset(x - w, 0f), end = Offset(x + w, size.height)
                ),
                blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop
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
private fun DesignerBar(animate: Boolean = true) {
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
                if (!animate) return@drawWithContent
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
