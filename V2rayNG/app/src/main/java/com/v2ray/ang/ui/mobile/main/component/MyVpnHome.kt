package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.handler.SmartConnect
import com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette
import com.v2ray.ang.ui.mobile.compose.MyVpnCardShape
import com.v2ray.ang.ui.mobile.compose.MyVpnPalette
import com.v2ray.ang.ui.mobile.main.MainAction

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
private fun ageText(timeMillis: Long): String {
    val (unit, n) = ageOf(timeMillis, System.currentTimeMillis())
    return when (unit) {
        AgeUnit.NEVER -> stringResource(R.string.myvpn_never)
        AgeUnit.NOW -> stringResource(R.string.myvpn_ago_now)
        AgeUnit.MINUTES -> stringResource(R.string.myvpn_ago_minutes, n)
        AgeUnit.HOURS -> stringResource(R.string.myvpn_ago_hours, n)
        AgeUnit.DAYS -> stringResource(R.string.myvpn_ago_days, n)
    }
}

/** Ping colour: green fast, amber slow, red failed/very slow. */
internal fun pingColor(p: MyVpnPalette, delayMillis: Long): Color = when {
    delayMillis < 0L -> p.bad
    delayMillis <= 800L -> p.good
    delayMillis <= 1800L -> p.warn
    else -> p.bad
}

/** "۱۵۲ ms" pill tinted by speed; "✕" when the test failed; nothing when untested. */
@Composable
fun MyVpnPingPill(delayMillis: Long, modifier: Modifier = Modifier) {
    if (delayMillis == 0L) return
    val p = LocalMyVpnPalette.current
    val c = pingColor(p, delayMillis)
    Box(
        modifier
            .clip(CircleShape)
            .background(c.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            if (delayMillis < 0L) "✕" else "$delayMillis ms",
            color = c, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1
        )
    }
}

/** Speed-gauge glyph used beside the ping pill. */
@Composable
private fun GaugeIcon(color: Color, size: Dp = 18.dp) {
    Icon(painterResource(R.drawable.ic_speed_24dp), contentDescription = null, tint = color, modifier = Modifier.size(size))
}

/** Subscription info card: name, "N servers • updated X ago" and the four action chips. */
@Composable
fun SubscriptionInfoCard(
    title: String,
    serverCount: Int,
    lastUpdated: Long,
    showUpdated: Boolean,
    onAction: (MainAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalMyVpnPalette.current
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(MyVpnCardShape)
            .background(p.card)
            .padding(top = 14.dp, bottom = 10.dp)
    ) {
        Text(
            title, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 18.dp)
        )
        Text(
            if (showUpdated) stringResource(R.string.myvpn_sub_info, serverCount, ageText(lastUpdated))
            else stringResource(R.string.myvpn_sub_info, serverCount, "—"),
            color = p.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
        )
        Box(
            Modifier
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(p.sub.copy(alpha = 0.18f))
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ActionChip(R.drawable.ic_refresh_24dp, stringResource(R.string.myvpn_chip_update), p.accent1) {
                onAction(MainAction.UpdateSubscriptions)
            }
            ActionChip(R.drawable.ic_restart_24dp, stringResource(R.string.myvpn_chip_restart), p.accent1) {
                onAction(MainAction.RestartService)
            }
            ActionChip(R.drawable.ic_speed_24dp, stringResource(R.string.myvpn_chip_ping), p.accent1) {
                onAction(MainAction.TestAllServers)
            }
            ActionChip(R.drawable.ic_add_24dp, stringResource(R.string.myvpn_chip_clipboard), p.good) {
                onAction(MainAction.ImportClipboard)
            }
        }
    }
}

@Composable
private fun ActionChip(icon: Int, label: String, tint: Color, onClick: () -> Unit) {
    val p = LocalMyVpnPalette.current
    val haptic = LocalHapticFeedback.current
    Row(
        Modifier
            .clip(CircleShape)
            .background(p.sub.copy(alpha = 0.10f))
            .clickable(role = Role.Button) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(tint),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text(label, color = p.fg, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** 2-column server card: name + star, flag + protocol, gauge + ping. Tap = select, long-press = menu. */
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
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalMyVpnPalette.current
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(20.dp)
    var m = modifier
        .fillMaxWidth()
        .padding(horizontal = 5.dp, vertical = 5.dp)
    if (isSelected) m = m.shadow(10.dp, shape, ambientColor = p.accent1, spotColor = p.accent1)
    m = m.clip(shape)
        .background(
            if (isSelected) Brush.linearGradient(listOf(p.accent1.copy(alpha = 0.28f), p.accent2.copy(alpha = 0.30f)))
            else Brush.linearGradient(listOf(p.card, p.card))
        )
    if (isSelected) m = m.border(1.5.dp, p.accent1, shape)
    Column(
        m.combinedClickable(
            onClick = onClick,
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick()
            }
        ).padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                title,
                color = p.fg, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 6.dp)
            )
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable { onToggleFavorite() },
                contentAlignment = Alignment.Center
            ) {
                Text(if (isFavorite) "★" else "☆", color = if (isFavorite) p.star else p.sub, fontSize = 20.sp)
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (flag != null) {
                Text(flag, fontSize = 18.sp)
                Spacer(Modifier.width(6.dp))
            }
            Text(protocol, color = p.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (showPing && delayMillis != 0L) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GaugeIcon(p.warn)
                Spacer(Modifier.width(6.dp))
                MyVpnPingPill(delayMillis)
            }
        }
    }
}

/**
 * Floating bottom bar: status (connected + ping + flag) on the start side, lightning smart-connect
 * button and the big glowing power button on the end side.
 */
@Composable
fun MyVpnConnectBar(
    isRunning: Boolean,
    smartPhase: SmartConnect.Phase?,
    progressText: String?,
    serverName: String?,
    pingMillis: Long,
    flag: String?,
    country: String?,
    showSmartButton: Boolean,
    onAction: (MainAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalMyVpnPalette.current
    val busy = smartPhase != null
    Row(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .shadow(16.dp, RoundedCornerShape(34.dp), ambientColor = p.accent2, spotColor = p.accent2)
            .clip(RoundedCornerShape(34.dp))
            .background(p.card)
            .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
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
                        .background(if (isRunning) p.good else if (busy) p.warn else p.sub)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    when {
                        busy -> stringResource(R.string.myvpn_status_connecting)
                        isRunning -> stringResource(R.string.myvpn_status_connected)
                        else -> stringResource(R.string.myvpn_status_disconnected)
                    },
                    color = if (isRunning) p.good else p.fg,
                    fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1
                )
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

                    isRunning -> {
                        if (flag != null) {
                            Text(flag, fontSize = 18.sp)
                            Spacer(Modifier.width(6.dp))
                        }
                        if (!country.isNullOrBlank()) {
                            Text(country, color = p.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false))
                            Spacer(Modifier.width(6.dp))
                        }
                        MyVpnPingPill(pingMillis)
                    }

                    else -> Text(
                        serverName ?: stringResource(R.string.myvpn_status_tap_hint),
                        color = p.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (showSmartButton) {
            SmartBoltButton(busy = busy, onClick = { onAction(MainAction.SmartConnect) })
            Spacer(Modifier.width(10.dp))
        }
        GlowPowerButton(
            isOn = isRunning,
            busy = busy,
            onClick = { onAction(MainAction.ToggleService) },
            contentDescription = stringResource(R.string.myvpn_connect_button)
        )
    }
}

@Composable
private fun SmartBoltButton(busy: Boolean, onClick: () -> Unit) {
    val p = LocalMyVpnPalette.current
    val haptic = LocalHapticFeedback.current
    val spin by rememberInfiniteTransition(label = "bolt").animateFloat(
        0.85f, 1.1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "boltScale"
    )
    Box(
        Modifier
            .size(56.dp)
            .scale(if (busy) spin else 1f)
            .clip(CircleShape)
            .background(p.accent2.copy(alpha = 0.16f))
            .border(2.dp, Brush.linearGradient(listOf(p.accent1, p.accent2)), CircleShape)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.myvpn_smart_button)) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.ic_bolt_24dp),
            contentDescription = stringResource(R.string.myvpn_smart_button),
            tint = if (busy) p.warn else p.accent1,
            modifier = Modifier.size(30.dp)
        )
    }
}

/**
 * Colourful gradient power button with a soft glow; colour by state (idle blue/violet, busy amber,
 * connected green) and pulsing rings while connecting. Haptic tick on press.
 */
@Composable
fun GlowPowerButton(
    isOn: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    size: Dp = 74.dp,
) {
    val p = LocalMyVpnPalette.current
    val haptic = LocalHapticFeedback.current
    val transition = rememberInfiniteTransition(label = "power")
    val ring by transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "ring"
    )
    val glow by transition.animateFloat(
        0.55f, 0.95f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "glow"
    )
    val colors = when {
        busy -> listOf(p.warn, Color(0xFFFF7A45))
        isOn -> listOf(p.good, p.accent1)
        else -> listOf(p.accent1, p.accent2)
    }
    Box(Modifier.size(size * 1.3f), contentAlignment = Alignment.Center) {
        // glow
        Box(
            Modifier
                .size(size * 1.3f)
                .alpha(if (isOn || busy) glow else 0.6f)
                .background(Brush.radialGradient(listOf(colors[0].copy(alpha = 0.55f), Color.Transparent)), CircleShape)
        )
        if (busy) {
            Canvas(Modifier.size(size * 1.3f)) {
                val base = this.size.minDimension / 2f * 0.72f
                for (k in 0..1) {
                    val t = (ring + k * 0.5f) % 1f
                    drawCircle(
                        color = colors[0].copy(alpha = (1f - t) * 0.8f),
                        radius = base + (this.size.minDimension / 2f - base) * t,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
        }
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.linearGradient(colors))
                .clickable(role = Role.Button, onClickLabel = contentDescription) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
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
