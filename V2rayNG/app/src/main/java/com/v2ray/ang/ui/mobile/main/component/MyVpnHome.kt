package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.handler.ServerName
import com.v2ray.ang.handler.SmartConnect
import com.v2ray.ang.handler.SubBrand
import com.v2ray.ang.ui.mobile.compose.IconTint
import com.v2ray.ang.ui.mobile.compose.LocalDarkTheme
import com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette
import com.v2ray.ang.ui.mobile.compose.MyVpnChip
import com.v2ray.ang.ui.mobile.compose.MyVpnPalette
import com.v2ray.ang.ui.mobile.compose.PrimaryButton
import com.v2ray.ang.ui.mobile.compose.VazirFontFamily
import com.v2ray.ang.ui.mobile.compose.glass
import com.v2ray.ang.ui.mobile.main.MainAction
import kotlin.math.ln
import kotlin.math.roundToInt

/** Pure: "2 ساعت پیش"-style age of [timeMillis] in whole minutes/hours/days. */
internal enum class AgeUnit { NOW, MINUTES, HOURS, DAYS, NEVER }

internal fun ageOf(timeMillis: Long, now: Long): Pair<AgeUnit, Int> {
    if (timeMillis <= 0L) return AgeUnit.NEVER to 0
    val minutes = ((now - timeMillis).coerceAtLeast(0L) / 60_000L).toInt()
    return when {
        minutes < 1 -> AgeUnit.NOW to 0
        minutes < 60 -> AgeUnit.MINUTES to minutes
        minutes < 24 * 60 -> AgeUnit.HOURS to minutes / 60
        else -> AgeUnit.DAYS to minutes / (24 * 60)
    }
}

@Composable
internal fun ageText(timeMillis: Long): String {
    val (unit, n) = ageOf(timeMillis, System.currentTimeMillis())
    return when (unit) {
        AgeUnit.NEVER -> stringResource(R.string.myvpn_never)
        AgeUnit.NOW -> stringResource(R.string.myvpn_ago_now)
        AgeUnit.MINUTES -> stringResource(R.string.myvpn_ago_minutes, n)
        AgeUnit.HOURS -> stringResource(R.string.myvpn_ago_hours, n)
        AgeUnit.DAYS -> stringResource(R.string.myvpn_ago_days, n)
    }
}

/** #7b ping colour: <200 green, 200-500 yellow, >500 orange, failed red, untested grey. */
internal fun pingColor(p: MyVpnPalette, delayMillis: Long, dark: Boolean = false): Color = when (ServerName.speedOf(delayMillis)) {
    ServerName.Speed.FAST -> p.good
    ServerName.Speed.MEDIUM -> if (dark) Color(0xFFFFD54F) else Color(0xFFB88600)
    ServerName.Speed.SLOW -> if (dark) Color(0xFFFFA05C) else Color(0xFFE8650A)
    ServerName.Speed.FAILED -> p.bad
    ServerName.Speed.UNTESTED -> p.sub
}

/** "۱۵۲ ms" pill tinted by speed; "✕" when failed; grey "—" when untested (if [showUntested]). */
@Composable
fun MyVpnPingPill(delayMillis: Long, modifier: Modifier = Modifier, showUntested: Boolean = true) {
    if (delayMillis == 0L && !showUntested) return
    val p = LocalMyVpnPalette.current
    val c = pingColor(p, delayMillis, LocalDarkTheme.current)
    Box(
        modifier
            .clip(CircleShape)
            .background(c.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            when {
                delayMillis == 0L -> "—"
                delayMillis < 0L -> "✕"
                else -> ServerName.faDigits(delayMillis.toString()) + " ms"
            },
            color = c, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1
        )
    }
}

/** 💎 / red gem icon of the built-in subscriptions. */
@Composable
fun GemIcon(gem: SubBrand.Gem?, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    if (gem == null) return
    Image(
        painterResource(if (gem == SubBrand.Gem.DIAMOND) R.drawable.ic_mv_gem_diamond else R.drawable.ic_mv_gem_ruby),
        contentDescription = null,
        modifier = modifier.size(size)
    )
}

/** One-line text that shrinks to fit its width (tabs, chips). */
@Composable
fun FitText(text: String, color: Color, maxSize: Float = 14f, minSize: Float = 9f, bold: Boolean = true, modifier: Modifier = Modifier) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(color = color, fontFamily = VazirFontFamily, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, fontSize = maxSize.sp),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = minSize.sp, maxFontSize = maxSize.sp, stepSize = 0.5.sp)
    )
}

/** #12 card 1: subscription name (+ gem), "N servers • updated X ago". */
@Composable
fun SubscriptionInfoCard(
    title: String,
    gem: SubBrand.Gem?,
    serverCount: Int,
    lastUpdated: Long,
    showUpdated: Boolean,
    modifier: Modifier = Modifier,
) {
    val p = LocalMyVpnPalette.current
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .glass()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (gem != null) {
                Spacer(Modifier.width(8.dp))
                GemIcon(gem, 22.dp)
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            stringResource(R.string.myvpn_sub_info, serverCount, if (showUpdated) ageText(lastUpdated) else "—"),
            color = p.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

/** #10 / #12 card 2: «به‌روزرسانی»، «آزمایش تاخیر»، «منتخب‌ها» (toggle)، «آماده اتصال» (toggle). */
@Composable
fun HomeChipsCard(
    favoritesActive: Boolean,
    readyActive: Boolean,
    onAction: (MainAction) -> Unit,
    onToggleFavorites: () -> Unit,
    onToggleReady: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .glass()
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        HomeChip(stringResource(R.string.myvpn_chip_update), R.drawable.ic_refresh_24dp, IconTint.Blue, false, Modifier.weight(1f)) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onAction(MainAction.UpdateSubscriptions)
        }
        HomeChip(stringResource(R.string.myvpn_chip_ping), R.drawable.ic_speed_24dp, IconTint.Cyan, false, Modifier.weight(1f)) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onAction(MainAction.TestAllServers)
        }
        HomeChip(stringResource(R.string.myvpn_chip_favorites), R.drawable.ic_star_24dp, IconTint.Amber, favoritesActive, Modifier.weight(1f)) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleFavorites()
        }
        HomeChip(stringResource(R.string.myvpn_chip_ready), R.drawable.ic_mv_check, IconTint.Green, readyActive, Modifier.weight(1f)) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleReady()
        }
    }
}

@Composable
private fun HomeChip(label: String, icon: Int, tint: List<Color>, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalMyVpnPalette.current
    Row(
        modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(if (active) Brush.horizontalGradient(tint) else Brush.horizontalGradient(listOf(p.sub.copy(alpha = 0.08f), p.sub.copy(alpha = 0.08f))))
            .clickable(role = if (active) Role.Switch else Role.Button, onClick = onClick)
            .padding(start = 4.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (active) Brush.verticalGradient(listOf(Color.White, Color.White)) else Brush.verticalGradient(tint)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = if (active) tint.last() else Color.White, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(4.dp))
        FitText(label, if (active) Color.White else p.fg, maxSize = 13f, minSize = 8.5f, modifier = Modifier.weight(1f))
    }
}

/** #11g / #12 card 3: server search (country in Persian/English, protocol, remark). */
@Composable
fun HomeSearchCard(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalMyVpnPalette.current
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .glass()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_search_24dp), contentDescription = null, tint = p.sub, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) Text(stringResource(R.string.myvpn_search_hint), color = p.sub, fontSize = 14.sp, maxLines = 1)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = p.fg, fontSize = 15.sp, fontFamily = VazirFontFamily),
                cursorBrush = SolidColor(p.accent1),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                painterResource(R.drawable.ic_mv_close), contentDescription = stringResource(R.string.myvpn_clear), tint = p.sub,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") }
                    .padding(4.dp)
            )
        }
    }
}

/** One item of the «اتصال‌های اخیر» row. */
data class RecentServerUi(val guid: String, val title: String, val flag: String?, val delayMillis: Long)

/** #11c: last servers that connected well; one tap connects. */
@Composable
fun RecentConnectionsRow(items: List<RecentServerUi>, onClick: (String) -> Unit, modifier: Modifier = Modifier) {
    if (items.isEmpty()) return
    val p = LocalMyVpnPalette.current
    Column(modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.myvpn_recent_title), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 2.dp)
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                Row(
                    Modifier
                        .glass(CircleShape, elevation = 3.dp)
                        .clickable(role = Role.Button) { onClick(item.guid) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.flag != null) {
                        Text(item.flag, fontSize = 18.sp)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(item.title, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 120.dp))
                    Spacer(Modifier.width(8.dp))
                    MyVpnPingPill(item.delayMillis)
                }
            }
        }
    }
}

/**
 * #4 / #7: compact glass server card: flag + «آلمان ۵۷» + star, protocol, ping pill and the
 * "⚡ بهترین" badge on the fastest server. Tap = select, long-press = menu (original remarks there).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MyVpnServerCard(
    title: String,
    flag: String?,
    protocol: String,
    delayMillis: Long,
    showPing: Boolean,
    isSelected: Boolean,
    isFavorite: Boolean,
    isBest: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalMyVpnPalette.current
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(18.dp)
    var m = modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp, vertical = 3.dp)
    m = if (isSelected) {
        m.clip(shape)
            .background(glassFillColor())
            .background(Brush.linearGradient(listOf(p.accent1.copy(alpha = 0.18f), p.accent2.copy(alpha = 0.20f))))
            .border(1.8.dp, Brush.linearGradient(listOf(p.accent1, p.accent2)), shape)
    } else {
        m.glass(shape, elevation = 3.dp)
    }
    Column(
        m.combinedClickable(
            onClick = onClick,
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick()
            }
        ).padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (flag != null) {
                Text(flag, fontSize = 22.sp)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                title, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
            if (isBest) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(IconTint.Orange))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("⚡", fontSize = 10.sp, color = Color.White)
                    Text(stringResource(R.string.myvpn_best), fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable { onToggleFavorite() },
                contentAlignment = Alignment.Center
            ) {
                Text(if (isFavorite) "★" else "☆", color = if (isFavorite) p.star else p.sub, fontSize = 19.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                protocol.uppercase(), color = p.sub, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
            if (showPing) {
                Spacer(Modifier.width(4.dp))
                MyVpnPingPill(delayMillis, Modifier.padding(end = 6.dp))
            }
        }
    }
}

/** #11b: «این سرور کنده — اتصال به سریع‌ترین». */
@Composable
fun SwitchFastestCapsule(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val orange = Color(0xFFF47A16)
    Row(
        modifier
            .shadow(6.dp, CircleShape, ambientColor = orange, spotColor = orange)
            .clip(CircleShape)
            .background(Color(0xFFFFF3E6))
            .border(1.2.dp, orange.copy(alpha = 0.6f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(Brush.verticalGradient(IconTint.Orange)), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_bolt_24dp), contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.myvpn_slow_switch), color = Color(0xFFB44A00), fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
    }
}

/** Live numbers of the connected bar. */
data class ConnectionLive(val timer: String?, val down: String?, val up: String?, val trafficLevel: Float)

/**
 * #5 #7 #8 #11a: floating glass bottom bar. Status, timer, server + ping and live ↓/↑ on the start
 * side; the glowing lightning (smart connect) and the big power button (selected server) on the end.
 */
@Composable
fun MyVpnConnectBar(
    isRunning: Boolean,
    connecting: Boolean,
    smartPhase: SmartConnect.Phase?,
    progressText: String?,
    serverTitle: String?,
    hasSelection: Boolean,
    pingMillis: Long,
    flag: String?,
    live: ConnectionLive,
    showSmartButton: Boolean,
    onAction: (MainAction) -> Unit,
    onPowerLongPress: () -> Unit,
    onBoltLongPress: () -> Unit,
    onPowerBounds: (Rect) -> Unit,
    onBoltBounds: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalMyVpnPalette.current
    val busy = smartPhase != null
    val shape = RoundedCornerShape(34.dp)
    Row(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .glass(shape, elevation = 14.dp)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier
                .weight(1f)
                .clickable(enabled = isRunning) { onAction(MainAction.TestCurrentServer) }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(if (isRunning) p.good else if (busy || connecting) p.warn else p.sub)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    when {
                        busy -> stringResource(R.string.myvpn_status_connecting)
                        isRunning -> stringResource(R.string.myvpn_status_connected)
                        connecting -> stringResource(R.string.myvpn_status_connecting_one)
                        else -> stringResource(R.string.myvpn_status_disconnected)
                    },
                    color = if (isRunning) p.good else p.fg,
                    fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isRunning && live.timer != null) {
                    Spacer(Modifier.weight(1f))
                    Text(live.timer, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                }
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                when {
                    busy -> Text(
                        progressText ?: stringResource(
                            if (smartPhase == SmartConnect.Phase.FAVORITES) R.string.myvpn_smart_testing_favorites
                            else R.string.myvpn_smart_testing_all
                        ),
                        color = p.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )

                    serverTitle != null -> {
                        if (flag != null) {
                            Text(flag, fontSize = 17.sp)
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(serverTitle, color = p.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(6.dp))
                        if (isRunning) MyVpnPingPill(pingMillis, showUntested = false)
                    }

                    else -> Text(stringResource(R.string.myvpn_status_tap_hint), color = p.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (isRunning && live.down != null && live.up != null) {
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(p.accent1.copy(alpha = 0.10f))
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("↓ " + live.down, color = p.accent2, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    Spacer(Modifier.width(8.dp))
                    Text("↑ " + live.up, color = p.accent2, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }
        if (showSmartButton) {
            Box(Modifier.onBounds(onBoltBounds)) {
                SmartBoltButton(busy = busy, attention = !hasSelection && !isRunning && !busy, onClick = { onAction(MainAction.SmartConnect) }, onLongClick = onBoltLongPress)
            }
            Spacer(Modifier.width(4.dp))
        }
        Box(Modifier.onBounds(onPowerBounds)) {
            GlowPowerButton(
                isOn = isRunning,
                busy = busy || connecting,
                dimmed = !hasSelection && !isRunning && !busy,
                trafficLevel = live.trafficLevel,
                onClick = { onAction(MainAction.ToggleService) },
                onLongClick = onPowerLongPress,
                contentDescription = stringResource(R.string.myvpn_connect_button)
            )
        }
    }
}

private fun Modifier.onBounds(cb: (Rect) -> Unit): Modifier =
    this.onGloballyPositioned { cb(it.boundsInRoot()) }

/** Lightning (smart connect): glowing gradient ring; pulses to draw attention when no server is selected. */
@Composable
private fun glassFillColor(): Color = com.v2ray.ang.ui.mobile.compose.glassFill()

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SmartBoltButton(busy: Boolean, attention: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val p = LocalMyVpnPalette.current
    val haptic = LocalHapticFeedback.current
    val t = rememberInfiniteTransition(label = "bolt")
    val pulse by t.animateFloat(0.92f, 1.08f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "boltScale")
    val glow by t.animateFloat(0.35f, 0.85f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "boltGlow")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "boltSpin")
    val colors = listOf(Color(0xFF8B7BFF), Color(0xFF5B4BFF))
    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(64.dp)
                .alpha(if (attention || busy) glow else 0.45f)
                .background(Brush.radialGradient(listOf(Color(0xFF8B7BFF).copy(alpha = 0.7f), Color.Transparent)), CircleShape)
        )
        Canvas(Modifier.size(58.dp).rotate(if (busy) spin else 0f)) {
            drawCircle(
                brush = Brush.sweepGradient(listOf(p.accent1, Color(0xFF8B7BFF), p.accent2, p.accent1)),
                style = Stroke(width = 3.dp.toPx())
            )
        }
        Box(
            Modifier
                .size(48.dp)
                .scale(if (attention || busy) pulse else 1f)
                .shadow(8.dp, CircleShape, ambientColor = colors.last(), spotColor = colors.last())
                .clip(CircleShape)
                .background(Brush.linearGradient(colors))
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.myvpn_smart_button),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_bolt_24dp),
                contentDescription = stringResource(R.string.myvpn_smart_button),
                tint = Color(0xFFFFE14D),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

/**
 * Big neon power button. Idle: blue gradient; no server selected: dimmed grey; connecting: two
 * glowing rings rotating; connected: green with a calm pulse and a traffic ring that grows and
 * spins faster with more traffic.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlowPowerButton(
    isOn: Boolean,
    busy: Boolean,
    dimmed: Boolean,
    trafficLevel: Float,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    contentDescription: String,
    size: Dp = 74.dp,
) {
    val p = LocalMyVpnPalette.current
    val haptic = LocalHapticFeedback.current
    val transition = rememberInfiniteTransition(label = "power")
    val spin by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "spin")
    val slowSpin by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "slowSpin")
    val pulse by transition.animateFloat(0.55f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "pulse")
    val level by animateFloatAsState(trafficLevel.coerceIn(0f, 1f), tween(600), label = "traffic")
    val colors = when {
        dimmed -> listOf(Color(0xFFB7C2D3), Color(0xFF8A97AB))
        busy -> listOf(Color(0xFF39C6FF), Color(0xFF7B5CFF))
        isOn -> listOf(Color(0xFF2EE59D), Color(0xFF0BA8C9))
        else -> listOf(Color(0xFF1FC8FF), Color(0xFF2F62FF))
    }
    Box(Modifier.size(size * 1.42f), contentAlignment = Alignment.Center) {
        // soft glow
        Box(
            Modifier
                .size(size * 1.42f)
                .alpha(if (dimmed) 0.15f else if (isOn) 0.45f + 0.5f * pulse * (0.5f + level / 2f) else if (busy) 0.85f else 0.5f)
                .background(Brush.radialGradient(listOf(colors[0].copy(alpha = 0.65f), Color.Transparent)), CircleShape)
        )
        if (busy) {
            // two glowing rings rotating in opposite directions
            Canvas(Modifier.size(size * 1.28f).rotate(spin)) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color.Transparent, colors[0], colors[1])),
                    startAngle = 0f, sweepAngle = 300f, useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Canvas(Modifier.size(size * 1.14f).rotate(-spin * 0.8f)) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color.Transparent, colors[1], Color(0xFFB99CFF))),
                    startAngle = 90f, sweepAngle = 220f, useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        } else if (isOn) {
            // traffic ring: base track + arc sized by traffic, spinning faster with more traffic
            Canvas(Modifier.size(size * 1.24f).rotate(slowSpin * (1f + 3f * level))) {
                drawCircle(color = colors[0].copy(alpha = 0.18f), style = Stroke(width = 4.dp.toPx()))
                drawArc(
                    brush = Brush.sweepGradient(listOf(colors[1].copy(alpha = 0.2f), colors[0], Color.White.copy(alpha = 0.9f))),
                    startAngle = 0f, sweepAngle = 70f + 270f * level, useCenter = false,
                    style = Stroke(width = (3f + 3f * level).dp.toPx(), cap = StrokeCap.Round)
                )
            }
        } else if (!dimmed) {
            Canvas(Modifier.size(size * 1.2f)) {
                drawCircle(brush = Brush.sweepGradient(listOf(colors[0], colors[1], colors[0])), alpha = 0.55f, style = Stroke(width = 3.dp.toPx()))
            }
        }
        Box(
            Modifier
                .size(size)
                .shadow(if (dimmed) 2.dp else 12.dp, CircleShape, ambientColor = colors[1], spotColor = colors[1])
                .clip(CircleShape)
                .background(Brush.linearGradient(colors))
                .border(2.dp, Color.White.copy(alpha = if (dimmed) 0.35f else 0.55f), CircleShape)
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = contentDescription,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(size * 0.44f)) {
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

/** Pure: 0..1 ring level from bytes/s (log scale, 1 MB/s ≈ 0.85). */
internal fun trafficLevel(bytesPerSecond: Long): Float {
    if (bytesPerSecond <= 1024) return 0f
    val v = (ln(bytesPerSecond / 1024.0) / ln(2048.0)).toFloat()
    return v.coerceIn(0f, 1f)
}

/** #8 (3): first-launch coach marks over the two buttons, closed with «فهمیدم». */
@Composable
fun CoachMarksOverlay(powerBounds: Rect?, boltBounds: Rect?, onDismiss: () -> Unit) {
    val density = LocalDensity.current
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = {}, indication = null, interactionSource = null)
    ) {
        val maxW = with(density) { maxWidth.toPx() }
        val bubbleW = with(density) { 210.dp.toPx() }
        fun xFor(r: Rect): Int = (r.center.x - bubbleW / 2f).coerceIn(with(density) { 8.dp.toPx() }, maxW - bubbleW - with(density) { 8.dp.toPx() }).roundToInt()
        val gap = with(density) { 12.dp.toPx() }
        var topMost = Float.MAX_VALUE
        if (powerBounds != null) {
            val y = powerBounds.top - gap - with(density) { 118.dp.toPx() }
            topMost = minOf(topMost, y)
            CoachBubble(stringResource(R.string.myvpn_coach_power_title), stringResource(R.string.myvpn_coach_power), Modifier.offset { IntOffset(xFor(powerBounds), y.roundToInt()) })
        }
        if (boltBounds != null) {
            val y = boltBounds.top - gap - with(density) { 118.dp.toPx() } - with(density) { 130.dp.toPx() }
            topMost = minOf(topMost, y)
            CoachBubble(stringResource(R.string.myvpn_coach_bolt_title), stringResource(R.string.myvpn_coach_bolt), Modifier.offset { IntOffset(xFor(boltBounds), y.roundToInt()) })
        }
        val btnY = if (topMost == Float.MAX_VALUE) with(density) { 200.dp.toPx() } else topMost - with(density) { 70.dp.toPx() }
        Box(Modifier.fillMaxWidth().offset { IntOffset(0, btnY.roundToInt()) }, contentAlignment = Alignment.Center) {
            PrimaryButton(text = stringResource(R.string.myvpn_got_it), onClick = onDismiss, modifier = Modifier.width(180.dp))
        }
    }
}

@Composable
private fun CoachBubble(title: String, text: String, modifier: Modifier) {
    val p = LocalMyVpnPalette.current
    Column(
        modifier
            .width(210.dp)
            .heightIn(min = 100.dp)
            .shadow(10.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(if (LocalDarkTheme.current) Color(0xFF26265A) else Color.White)
            .padding(14.dp)
    ) {
        Text(title, color = p.accent2, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(4.dp))
        Text(text, color = p.fg, fontSize = 13.sp, lineHeight = 19.sp)
    }
}

/** #9: sun / moon pill in the header; tap switches the theme at once. */
@Composable
fun ThemeToggle(dark: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    // sun on the left, moon on the right in every language (like the approved mockup)
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
        ThemeToggleLtr(dark, onToggle, modifier)
    }
}

@Composable
private fun ThemeToggleLtr(dark: Boolean, onToggle: () -> Unit, modifier: Modifier) {
    val p = LocalMyVpnPalette.current
    val knob by animateFloatAsState(if (dark) 1f else 0f, tween(260), label = "knob")
    val w = 64.dp
    val h = 32.dp
    Box(
        modifier
            .size(w, h)
            .clip(CircleShape)
            .background(if (dark) Color(0xFF2A2A5E) else Color.White.copy(alpha = 0.9f))
            .border(1.dp, if (dark) Color.White.copy(alpha = 0.15f) else Color(0xFFDCE8F5), CircleShape)
            .clickable(role = Role.Switch, onClickLabel = stringResource(R.string.myvpn_theme_toggle), onClick = onToggle)
            .padding(3.dp)
    ) {
        // inactive glyphs
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_mv_sun), null, tint = Color(0xFFFFB020).copy(alpha = if (dark) 0.45f else 0f), modifier = Modifier.padding(start = 4.dp).size(18.dp))
            Spacer(Modifier.weight(1f))
            Icon(painterResource(R.drawable.ic_mv_moon), null, tint = p.sub.copy(alpha = if (dark) 0f else 0.8f), modifier = Modifier.padding(end = 4.dp).size(18.dp))
        }
        val travel = w - h
        Box(
            Modifier
                .offset(x = travel * knob)
                .size(h - 6.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(if (dark) Brush.linearGradient(listOf(Color(0xFF7B6CFF), Color(0xFF3F3AC9))) else Brush.linearGradient(listOf(Color(0xFFFFD45C), Color(0xFFFF9F1C)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(if (dark) R.drawable.ic_mv_moon else R.drawable.ic_mv_sun), null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

/** Two-line failure explanation text used by the failure sheet. */
@Composable
fun FailureSheetContent(message: String, onSmartConnect: () -> Unit, onClose: () -> Unit) {
    val p = LocalMyVpnPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        com.v2ray.ang.ui.mobile.compose.GlossyIconSquare(R.drawable.ic_mv_warning, IconTint.Orange, size = 56.dp)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.myvpn_fail_title), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 19.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, color = p.sub, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 21.sp)
        Spacer(Modifier.height(18.dp))
        PrimaryButton(text = stringResource(R.string.myvpn_smart_button), onClick = onSmartConnect, iconRes = R.drawable.ic_bolt_24dp, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        com.v2ray.ang.ui.mobile.compose.SecondaryButton(text = stringResource(R.string.myvpn_close), onClick = onClose, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
    }
}
