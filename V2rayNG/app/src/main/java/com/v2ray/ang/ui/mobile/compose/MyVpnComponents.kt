package com.v2ray.ang.ui.mobile.compose

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R

val MyVpnCardShape = RoundedCornerShape(22.dp)

/** Rounded themed card. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MyVpnCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    border: Color? = null,
    background: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalMyVpnPalette.current
    var m = modifier
        .fillMaxWidth()
        .clip(MyVpnCardShape)
        .background(background ?: p.card)
    if (border != null) m = m.border(1.5.dp, border, MyVpnCardShape)
    if (onClick != null || onLongClick != null) {
        m = m.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
    }
    Column(m.padding(contentPadding), content = content)
}

/** Pill button with the accent gradient. */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val p = LocalMyVpnPalette.current
    Box(
        modifier
            .heightIn(min = 52.dp)
            .clip(CircleShape)
            .background(p.accentHorizontal)
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 28.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
    }
}

/** Small outlined pill button. */
@Composable
fun OutlinePillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color? = null) {
    val p = LocalMyVpnPalette.current
    val c = color ?: p.accent1
    Box(
        modifier
            .clip(CircleShape)
            .border(1.2.dp, c.copy(alpha = 0.7f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = c, fontWeight = FontWeight.Medium, fontSize = 14.sp)
    }
}

/** "102 ms" gradient pill; red when the test failed; nothing when untested. */
@Composable
fun PingPill(delayMillis: Long, modifier: Modifier = Modifier) {
    val p = LocalMyVpnPalette.current
    if (delayMillis == 0L) return
    val failed = delayMillis < 0L
    Box(
        modifier
            .clip(CircleShape)
            .background(if (failed) Brush.horizontalGradient(listOf(p.bad, p.bad.copy(alpha = 0.8f))) else p.accentHorizontal)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            if (failed) "✕" else "$delayMillis ms",
            color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1
        )
    }
}

@Composable
fun FavoriteStar(isFavorite: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalMyVpnPalette.current
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            if (isFavorite) "★" else "☆",
            color = if (isFavorite) p.star else p.sub,
            fontSize = 24.sp
        )
    }
}

/** Status chip such as "بدون نشت ✓". */
@Composable
fun StatusChip(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.22f))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

/** App icon + "MY VPN" wordmark in Montserrat ExtraBold with the blue gradient. */
@Composable
fun MyVpnWordmark(iconSize: Dp = 34.dp, fontSize: TextUnit = 24.sp, modifier: Modifier = Modifier, showIcon: Boolean = true) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (showIcon) Image(
            painter = painterResource(R.mipmap.ic_launcher),
            contentDescription = null,
            modifier = Modifier
                .size(iconSize)
                .clip(RoundedCornerShape(iconSize / 4))
        )
        if (showIcon) Spacer(Modifier.width(8.dp))
        Text(
            "MY VPN",
            style = TextStyle(
                brush = Brush.horizontalGradient(listOf(Color(0xFF00AAFF), Color(0xFF143CBE))),
                fontFamily = WordmarkFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
            ),
            maxLines = 1
        )
    }
}

/** Card with a title, a short description and a switch. */
@Composable
fun MyVpnSwitchCard(
    title: String,
    summary: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val p = LocalMyVpnPalette.current
    MyVpnCard(modifier = modifier, onClick = { if (enabled) onCheckedChange(!checked) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (!summary.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(summary, color = p.sub, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = p.accent1,
                    uncheckedThumbColor = p.sub,
                    uncheckedTrackColor = p.card,
                    uncheckedBorderColor = p.sub.copy(alpha = 0.6f),
                )
            )
        }
    }
}

/** Card row that opens something. */
@Composable
fun MyVpnNavCard(title: String, summary: String? = null, trailing: String? = null, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalMyVpnPalette.current
    MyVpnCard(modifier = modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (!summary.isNullOrBlank()) Text(summary, color = p.sub, fontSize = 13.sp)
            }
            if (trailing != null) Text(trailing, color = p.accent1, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(6.dp))
            Icon(painterResource(R.drawable.ic_chevron_forward_24dp), contentDescription = null, tint = p.sub)
        }
    }
}

/** Big round gradient power button with a soft glow; pulses while [busy]. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PowerButton(
    isOn: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
) {
    val p = LocalMyVpnPalette.current
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.92f, targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulseScale"
    )
    val glowScale = if (busy) pulse else 1f
    val brush = if (isOn) Brush.linearGradient(listOf(p.good, p.accent1)) else p.accentBrush
    Box(modifier.size(size * 1.32f), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size * 1.3f)
                .scale(glowScale)
                .background(
                    Brush.radialGradient(listOf((if (isOn) p.good else p.accent1).copy(alpha = 0.45f), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(brush)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick, onClickLabel = contentDescription),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(size * 0.42f)) {
                val w = this.size.width
                val stroke = w * 0.13f
                drawArc(
                    color = Color.White,
                    startAngle = -60f, sweepAngle = 300f, useCenter = false,
                    topLeft = Offset(stroke / 2, stroke / 2 + w * 0.06f),
                    size = Size(w - stroke, w - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawLine(
                    color = Color.White,
                    start = Offset(w / 2, 0f), end = Offset(w / 2, w * 0.48f),
                    strokeWidth = stroke, cap = StrokeCap.Round
                )
            }
        }
    }
}

enum class MyVpnTab(val labelRes: Int) {
    Home(R.string.myvpn_nav_home),
    Favorites(R.string.myvpn_nav_favorites),
    IpTest(R.string.myvpn_nav_ip),
    Settings(R.string.myvpn_nav_settings),
}

/** Floating rounded bottom navigation (خانه / علاقه‌مندی / تست آی‌پی / تنظیمات). */
@Composable
fun MyVpnBottomNav(selected: MyVpnTab, onSelect: (MyVpnTab) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalMyVpnPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(p.card)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        MyVpnTab.entries.forEach { tab ->
            val active = tab == selected
            val color = if (active) p.accent1 else p.sub
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelect(tab) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .size(if (active) 9.dp else 7.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(Modifier.height(4.dp))
                Text(stringResource(tab.labelRes), color = color, fontSize = 12.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

/** Small section title ("سرورها"). */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    val p = LocalMyVpnPalette.current
    Text(text, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = modifier)
}

@Composable
fun MyVpnIcon(res: Int, tint: Color, modifier: Modifier = Modifier) {
    Icon(painterResource(res), contentDescription = null, tint = tint, modifier = modifier)
}

@Composable
fun MaterialAccent(): Color = MaterialTheme.colorScheme.primary
