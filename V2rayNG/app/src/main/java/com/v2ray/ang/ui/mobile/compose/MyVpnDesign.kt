package com.v2ray.ang.ui.mobile.compose

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * My VPN 1.0.1 design system (#28): ONE set of components for every screen, in both the sky
 * (light) and neon (dark) themes. Same radius, spacing, type sizes and colours everywhere.
 */
object MyVpnDims {
    val CardRadius = 22.dp
    val RowRadius = 20.dp
    val IconSquare = 42.dp
    val IconRadius = 13.dp
    val ScreenPadding = 14.dp
    val CardGap = 10.dp
    val TitleSize = 16.sp
    val SubtitleSize = 13.sp
}

/** Gradient pairs for the glossy coloured icon squares (one colour per item). */
object IconTint {
    val Blue = listOf(Color(0xFF5CB2FF), Color(0xFF2563EB))
    val Teal = listOf(Color(0xFF4FE0CF), Color(0xFF0E9F9A))
    val Purple = listOf(Color(0xFFB79CFF), Color(0xFF7C3AED))
    val Slate = listOf(Color(0xFF9AA8BD), Color(0xFF475569))
    val Orange = listOf(Color(0xFFFFC27A), Color(0xFFF47A16))
    val Green = listOf(Color(0xFF5FE39A), Color(0xFF11A160))
    val Pink = listOf(Color(0xFFFF9EC4), Color(0xFFE23D6E))
    val Red = listOf(Color(0xFFFF8E8E), Color(0xFFDC2F3A))
    val Indigo = listOf(Color(0xFF8E9BFF), Color(0xFF4F46E5))
    val Amber = listOf(Color(0xFFFFD66B), Color(0xFFF2A100))
    val Cyan = listOf(Color(0xFF5FE1FF), Color(0xFF0891D1))
}

/** Semi-transparent "glass" fill + light border, per theme. */
@Composable
fun glassFill(): Color = if (LocalDarkTheme.current) Color(0xFF23235A).copy(alpha = 0.62f) else Color.White.copy(alpha = 0.74f)

@Composable
fun glassBorder(): Color = if (LocalDarkTheme.current) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.95f)

/**
 * Glass surface: translucent fill, a soft top highlight and a hairline light border.
 * No elevation shadow on purpose: Android draws shadows *through* translucent surfaces, which
 * would make glass cards look grey / dirty. [elevation] is kept for call-site compatibility.
 */
@Composable
fun Modifier.glass(shape: Shape = RoundedCornerShape(MyVpnDims.CardRadius), border: Color? = null, elevation: Dp = 0.dp): Modifier {
    val dark = LocalDarkTheme.current
    val highlight = if (dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.55f)
    return this
        .clip(shape)
        .background(glassFill())
        .background(Brush.verticalGradient(listOf(highlight, Color.Transparent)))
        .border(if (border != null) 1.5.dp else 1.dp, border ?: glassBorder(), shape)
}

/** Glossy rounded square with a gradient, a top highlight and a white icon. */
@Composable
fun GlossyIconSquare(
    iconRes: Int,
    tint: List<Color>,
    modifier: Modifier = Modifier,
    size: Dp = MyVpnDims.IconSquare,
    iconSize: Dp = size * 0.55f,
) {
    val shape = RoundedCornerShape(size * 0.31f)
    Box(
        modifier
            .size(size)
            .shadow(5.dp, shape, ambientColor = tint.last(), spotColor = tint.last())
            .clip(shape)
            .background(Brush.verticalGradient(tint))
            .drawBehind {
                // top gloss
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.0f)),
                        startY = 0f, endY = this.size.height * 0.55f
                    ),
                    cornerRadius = CornerRadius(this.size.minDimension * 0.31f)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(iconRes), contentDescription = null, tint = Color.White, modifier = Modifier.size(iconSize))
    }
}

/** The same glossy square showing an image (e.g. the GitHub / Telegram app icons). */
@Composable
fun GlossyImage(imageRes: Int, size: Dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(size * 0.24f)
    Image(
        painterResource(imageRes), contentDescription = null,
        modifier = modifier
            .size(size)
            .shadow(6.dp, shape)
            .clip(shape)
    )
}

/** Shared switch colours (accent track, white thumb). */
@Composable
fun MyVpnSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, enabled: Boolean = true, modifier: Modifier = Modifier) {
    val p = LocalMyVpnPalette.current
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = p.accent1,
            checkedBorderColor = p.accent1,
            uncheckedThumbColor = p.sub,
            uncheckedTrackColor = p.sub.copy(alpha = 0.12f),
            uncheckedBorderColor = p.sub.copy(alpha = 0.55f),
        )
    )
}

/**
 * Glass row: coloured icon square, title + subtitle, and a chevron / switch / custom trailing.
 * [danger] paints the title red and the border red (e.g. «بازنشانی تنظیمات»).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassRow(
    title: String,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    tint: List<Color> = IconTint.Blue,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    danger: Boolean = false,
    chevron: Boolean = onClick != null,
    standalone: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val p = LocalMyVpnPalette.current
    val shape = RoundedCornerShape(MyVpnDims.RowRadius)
    var m = modifier.fillMaxWidth()
    if (standalone) m = m.glass(shape, border = if (danger) p.bad.copy(alpha = 0.6f) else null) else m = m.clip(shape)
    if (onClick != null || onLongClick != null) m = m.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
    Row(
        m.padding(horizontal = 14.dp, vertical = if (standalone) 14.dp else 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconRes != null) {
            GlossyIconSquare(iconRes, tint)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                // 1.0.2 (#38): titles and descriptions are always shown in full (no «…»)
                title, color = if (danger) p.bad else p.fg, fontWeight = FontWeight.Bold,
                fontSize = MyVpnDims.TitleSize
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = p.sub, fontSize = MyVpnDims.SubtitleSize, lineHeight = 19.sp)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        } else if (chevron) {
            Spacer(Modifier.width(8.dp))
            Icon(painterResource(com.v2ray.ang.R.drawable.ic_chevron_forward_24dp), contentDescription = null, tint = p.sub, modifier = Modifier.size(22.dp))
        }
    }
}

/** Glass row with a switch. */
@Composable
fun GlassSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    tint: List<Color> = IconTint.Blue,
    subtitle: String? = null,
    standalone: Boolean = true,
    enabled: Boolean = true,
) {
    GlassRow(
        title = title, modifier = modifier, iconRes = iconRes, tint = tint, subtitle = subtitle,
        onClick = { if (enabled) onCheckedChange(!checked) }, standalone = standalone, chevron = false,
        trailing = { MyVpnSwitch(checked, if (enabled) onCheckedChange else null, enabled) }
    )
}

/** Glass card holding several rows with a small section label ("اصلی" / "بیشتر") and dividers. */
@Composable
fun GlassGroup(
    label: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalMyVpnPalette.current
    Column(
        modifier
            .fillMaxWidth()
            .glass()
            .padding(vertical = 6.dp)
    ) {
        if (!label.isNullOrBlank()) {
            Text(label, color = p.sub, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 2.dp))
        }
        content()
    }
}

/** Thin divider used between rows inside a [GlassGroup]. */
@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    val p = LocalMyVpnPalette.current
    Box(
        modifier
            .padding(start = 72.dp, end = 18.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(p.sub.copy(alpha = 0.16f))
    )
}

/** Primary action: gradient pill, always white bold text on a real (opaque) gradient. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    iconRes: Int? = null,
    colors: List<Color>? = null,
) {
    val p = LocalMyVpnPalette.current
    val c = colors ?: listOf(p.accent1, p.accent2)
    Box(
        modifier
            .heightIn(min = 52.dp)
            .shadow(8.dp, CircleShape, ambientColor = c.last(), spotColor = c.last())
            .clip(CircleShape)
            .drawBehind {
                drawRect(Brush.linearGradient(c, start = Offset.Zero, end = Offset(size.width, size.height)))
            }
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = 26.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.alpha(if (enabled) 1f else 0.6f)) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
            } else if (iconRes != null) {
                Icon(painterResource(iconRes), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
        }
    }
}

/** Secondary action: outlined pill in the accent colour. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color? = null, enabled: Boolean = true) {
    val p = LocalMyVpnPalette.current
    val c = color ?: p.accent1
    Box(
        modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .background(c.copy(alpha = 0.08f))
            .border(1.3.dp, c.copy(alpha = 0.75f), CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = c, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Chip used for actions and toggles: coloured round icon + label; [active] fills it with the
 * chip colour (white text) so filters show their state.
 */
@Composable
fun MyVpnChip(
    label: String,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    tint: List<Color> = IconTint.Blue,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val p = LocalMyVpnPalette.current
    val bg = if (active) Brush.horizontalGradient(tint) else Brush.horizontalGradient(listOf(p.sub.copy(alpha = 0.09f), p.sub.copy(alpha = 0.09f)))
    Row(
        modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 5.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (iconRes != null) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (active) Brush.verticalGradient(listOf(Color.White, Color.White)) else Brush.verticalGradient(tint)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(iconRes), contentDescription = null, tint = if (active) tint.last() else Color.White, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label, color = if (active) Color.White else p.fg, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

/** Filter chip («همه / فقط خطاها / …»): one line, shrinks to fit. */
@Composable
fun SegmentChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalMyVpnPalette.current
    Box(
        modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .then(if (selected) Modifier.background(p.accentHorizontal) else Modifier.glass(CircleShape, elevation = 2.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        // My VPN 1.0.0 (#58): the label shrinks until it fits in full (never «…»)
        var size by remember(label) { androidx.compose.runtime.mutableFloatStateOf(13f) }
        var ready by remember(label) { mutableStateOf(false) }
        Text(
            label, color = if (selected) Color.White else p.fg, fontWeight = FontWeight.Bold, fontSize = size.sp,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
            modifier = Modifier.drawWithContent { if (ready) drawContent() },
            onTextLayout = { r ->
                val next = com.v2ray.ang.handler.TextFit.nextSize(size, 8f, r.didOverflowWidth)
                if (next != null) size = next else ready = true
            }
        )
    }
}

/** Coloured status badge (green ok / orange warning / red error) with an optional spinner. */
@Composable
fun StatusBadge(text: String, color: Color, modifier: Modifier = Modifier, loading: Boolean = false, onClick: (() -> Unit)? = null, leading: String? = null) {
    Row(
        modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(16.dp), color = color, strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        } else if (leading != null) {
            Box(Modifier.size(22.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                Text(leading, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = color, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

/** Slowly rotating value 0..360 for glowing rings. */
@Composable
fun rememberSpin(durationMs: Int = 2400): Float {
    val t = rememberInfiniteTransition(label = "spin")
    val v by t.animateFloat(0f, 360f, infiniteRepeatable(tween(durationMs, easing = LinearEasing), RepeatMode.Restart), label = "spinValue")
    return v
}

/** Full-screen content column used by the simple pages (same side padding everywhere). */
val ScreenContentPadding = PaddingValues(horizontal = MyVpnDims.ScreenPadding, vertical = 6.dp)

@Composable
fun FillBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) { content() }
}

/**
 * My VPN 1.0.2 (#46): decorative animations (home shimmer, rotating frame, About shimmer) run only
 * while Android's battery saver is off. Updates live when battery saver is switched on or off.
 */
@Composable
fun rememberDecorAnimationsOn(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    val pm = remember(context) { context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager }
    var saver by remember { androidx.compose.runtime.mutableStateOf(pm?.isPowerSaveMode == true) }
    androidx.compose.runtime.DisposableEffect(context) {
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: android.content.Context?, i: android.content.Intent?) {
                saver = pm?.isPowerSaveMode == true
            }
        }
        val filter = android.content.IntentFilter(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        try {
            androidx.core.content.ContextCompat.registerReceiver(context, receiver, filter, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
        } catch (_: Exception) {
        }
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }
    return com.v2ray.ang.handler.DecorAnimations.allowed(saver)
}
