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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.absoluteOffset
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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

/**
 * One-line text that shrinks to fit its width (tabs, chips, tiles).
 * 1.0.2 (#33 / #34): never ends in «…» any more: 1.0.1 used autoSize together with an ellipsis, so the
 * ellipsised text "fitted" and was never made smaller. Now the size steps down until the whole text fits.
 */
@Composable
fun FitText(text: String, color: Color, maxSize: Float = 14f, minSize: Float = 9f, bold: Boolean = true, modifier: Modifier = Modifier, maxLines: Int = 1) {
    var size by androidx.compose.runtime.remember(text, maxSize) { androidx.compose.runtime.mutableFloatStateOf(maxSize) }
    var ready by androidx.compose.runtime.remember(text, maxSize) { androidx.compose.runtime.mutableStateOf(false) }
    Text(
        text = text,
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        color = color,
        fontFamily = VazirFontFamily,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        fontSize = size.sp,
        lineHeight = (size * 1.35f).sp,
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Clip,
        onTextLayout = { r ->
            val next = com.v2ray.ang.handler.TextFit.nextSize(size, minSize, r.didOverflowWidth || r.didOverflowHeight)
            if (next != null) size = next else ready = true
        }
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

/**
 * My VPN 1.0.0 (#61): 4 separate text-only capsules «به‌روزرسانی» (blue), «آزمایش تاخیر» (purple),
 * «منتخب‌ها» (orange, toggle), «آماده اتصال» (green, toggle). A capsule is coloured while its toggle is
 * ON or while its action runs; otherwise it is white glass. Labels are always shown in full.
 */
@Composable
fun HomeChipsRow(
    favoritesActive: Boolean,
    readyActive: Boolean,
    updating: Boolean,
    testing: Boolean,
    onAction: (MainAction) -> Unit,
    onToggleFavorites: () -> Unit,
    onToggleReady: () -> Unit,
    modifier: Modifier = Modifier,
    onCard: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = if (onCard) 0.dp else 12.dp, vertical = if (onCard) 0.dp else 5.dp),
        // 1.0.0 / 806 (#73): on the card the 4 capsules are equal, 5 dp apart (mockup: gap 12 px of 1080)
        horizontalArrangement = Arrangement.spacedBy(if (onCard) 5.dp else 7.dp)
    ) {
        val l1 = stringResource(R.string.myvpn_chip_update)
        val l2 = stringResource(R.string.myvpn_chip_ping)
        val l3 = stringResource(R.string.myvpn_chip_favorites)
        val l4 = stringResource(R.string.myvpn_chip_ready)
        fun on(c: com.v2ray.ang.handler.MyVpn100.Chip) =
            com.v2ray.ang.handler.MyVpn100.chipColored(c, updating, testing, favoritesActive, readyActive)
        HomeCapsule(l1, ChipBlue, on(com.v2ray.ang.handler.MyVpn100.Chip.UPDATE), false, onCard, Modifier.weight(if (onCard) 1f else com.v2ray.ang.handler.TextFit.chipWeight(l1))) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onAction(MainAction.UpdateSubscriptions)
        }
        HomeCapsule(l2, ChipPurple, on(com.v2ray.ang.handler.MyVpn100.Chip.PING), false, onCard, Modifier.weight(if (onCard) 1f else com.v2ray.ang.handler.TextFit.chipWeight(l2))) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onAction(MainAction.TestAllServers)
        }
        HomeCapsule(l3, ChipOrange, on(com.v2ray.ang.handler.MyVpn100.Chip.FAVORITES), true, onCard, Modifier.weight(if (onCard) 1f else com.v2ray.ang.handler.TextFit.chipWeight(l3))) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleFavorites()
        }
        HomeCapsule(l4, ChipGreen, on(com.v2ray.ang.handler.MyVpn100.Chip.READY), true, onCard, Modifier.weight(if (onCard) 1f else com.v2ray.ang.handler.TextFit.chipWeight(l4))) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onToggleReady()
        }
    }
}

private val ChipBlue = listOf(Color(0xFF00AAFF), Color(0xFF3C6EFF))
private val ChipPurple = listOf(Color(0xFFA05AFF), Color(0xFF6E3CE6))
private val ChipOrange = listOf(Color(0xFFFFBE28), Color(0xFFFF821E))
private val ChipGreen = listOf(Color(0xFF1EC878), Color(0xFF0A965A))

@Composable
private fun HomeCapsule(label: String, tint: List<Color>, colored: Boolean, toggle: Boolean, onCard: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalMyVpnPalette.current
    val shape = CircleShape
    // 1.0.0 / 806 (#73): capsules on the card are exactly 34 dp high (mockup 90 px of 1080)
    val base = if (onCard) modifier.height(34.dp) else modifier.heightIn(min = 44.dp)
    // 1.0.0 (#71): on the coloured subscription card: OFF = translucent white + white outline,
    // ON / running = solid white with the capsule's own colour as text
    val m = if (onCard) {
        if (colored) base.shadow(4.dp, shape).clip(shape).background(Color.White)
        else base.clip(shape).background(Color.White.copy(alpha = 0.18f)).border(0.8.dp, Color.White.copy(alpha = 0.55f), shape)
    } else if (colored) {
        base.shadow(6.dp, shape, ambientColor = tint.last(), spotColor = tint.last())
            .clip(shape)
            .background(Brush.horizontalGradient(tint))
    } else {
        base.glass(shape)
    }
    Box(
        m.clickable(role = if (toggle) Role.Switch else Role.Button, onClick = onClick)
            .padding(horizontal = if (onCard) 5.dp else 6.dp, vertical = if (onCard) 0.dp else 6.dp),
        contentAlignment = Alignment.Center
    ) {
        val textColor = when {
            onCard && colored -> tint.last()
            onCard -> Color.White
            colored -> Color.White
            else -> p.fg
        }
        // 1.0.0 / 806 (#73): card capsule label 11.5 sp (mockup 30 px)
        FitText(label, textColor, maxSize = if (onCard) 11.5f else 14f, minSize = 8f)
    }
}

/** 1.0.0 (#71): card colours: the built-in gems keep their own, other subscriptions take a fixed palette by order. */
// 1.0.0 / 806 (#73): mockup gradient cyan (0,190,255) -> blue/violet (70,80,240), left -> right
private val CardDiamond = listOf(Color(0xFF00BEFF), Color(0xFF4650F0))
private val CardRuby = listOf(Color(0xFFFF5A78), Color(0xFFE8304F), Color(0xFFB81D4A))
private val CardPalette = listOf(
    listOf(Color(0xFFB46BFF), Color(0xFF7C4DFF), Color(0xFF5B3CE0)),
    listOf(Color(0xFF2BD9C5), Color(0xFF14A6A0), Color(0xFF0E7C8C)),
    listOf(Color(0xFFFFB347), Color(0xFFFF7E3A), Color(0xFFF0532E)),
    listOf(Color(0xFFFF7BC5), Color(0xFFE8509C), Color(0xFFB8327E)),
    listOf(Color(0xFF6C8CFF), Color(0xFF4F5BEA), Color(0xFF3A3AB8)),
    listOf(Color(0xFF3EDC8E), Color(0xFF16B36E), Color(0xFF0B8A5A)),
)

internal fun subCardColors(gem: SubBrand.Gem?, order: Int): List<Color> = when (gem) {
    SubBrand.Gem.DIAMOND -> CardDiamond
    SubBrand.Gem.RUBY -> CardRuby
    null -> CardPalette[com.v2ray.ang.handler.SubCardStats.paletteIndex(order, CardPalette.size)]
}

/**
 * My VPN 1.0.0 (#71): the selected subscription's card, filled with its own gradient: big gem icon, its own
 * name (shrinks to fit) + «به‌روزرسانی: …», three glass mini-stats (servers / ready / best ping) and the
 * four capsules inside the bottom of the card.
 */
@Composable
fun SubscriptionHeroCard(
    title: String,
    gem: SubBrand.Gem?,
    order: Int,
    stats: com.v2ray.ang.handler.SubCardStats.Stats,
    lastUpdated: Long,
    showUpdated: Boolean,
    modifier: Modifier = Modifier,
    capsules: @Composable () -> Unit,
) {
    // 1.0.0 / 806 (#73): geometry of the approved mockup home_next_v1.png (1080 px wide = 411 dp, 1 px = 0.38 dp):
    // card 190 dp high (500 px), same side edges as the tabs bar, corner 21 dp (56 px), side padding 15 dp (40 px);
    // header 10 + 54 dp, stats 46 dp high at 76 dp (530-650 px), capsules 34 dp high at 137 dp (690-780 px),
    // bottom padding 19 dp (50 px). Gradient left -> right with a soft white ellipse highlight at the gem's corner.
    val dark = LocalDarkTheme.current
    val colors = subCardColors(gem, order)
    val shape = RoundedCornerShape(21.dp)
    Column(
        modifier
            .fillMaxWidth()
            // grid padding 7 dp + header column 3 dp + 2 dp = 12 dp = the tabs bar's side edges
            .padding(horizontal = 2.dp, vertical = 6.dp)
            .shadow(10.dp, shape, ambientColor = colors[1], spotColor = colors[1])
            .clip(shape)
            .background(Brush.horizontalGradient(colors))
            .drawBehind {
                if (dark) drawRect(Color.Black.copy(alpha = 0.16f))
                val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                // mockup ellipse [x1-520, y0-260, x1+200, y0+200] on a 1000 x 500 card
                val rx = size.width * 0.36f
                val ry = size.height * 0.46f
                val cx = if (rtl) size.width * 0.84f else size.width * 0.16f
                val cy = -size.height * 0.06f
                drawOval(
                    Color.White.copy(alpha = if (dark) 0.11f else 0.18f),
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f)
                )
            }
            .height(190.dp)
            .padding(start = 15.dp, end = 15.dp, top = 10.dp, bottom = 19.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(47.dp)
                    .drawBehind {
                        // soft white glow behind the gem
                        drawCircle(
                            Brush.radialGradient(listOf(Color.White.copy(alpha = 0.30f), Color.Transparent)),
                            radius = size.minDimension * 0.75f
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (gem != null) {
                    GemIcon(gem, 47.dp)
                } else {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))
                            .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_subscriptions_24dp), contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                FitText(title, Color.White, maxSize = 22f, minSize = 12f)
                Text(
                    stringResource(R.string.myvpn_card_updated, if (showUpdated) ageText(lastUpdated) else "—"),
                    color = Color(0xFFE1F0FF), fontFamily = VazirFontFamily, fontWeight = FontWeight.Medium,
                    fontSize = 11.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(46.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CardStat(ServerName.faDigits(stats.total.toString()), stringResource(R.string.myvpn_card_servers), Modifier.weight(1f))
            CardStat(ServerName.faDigits(stats.ready.toString()), stringResource(R.string.myvpn_card_ready), Modifier.weight(1f))
            CardStat(
                stats.bestMs?.let { ServerName.faDigits(it.toString()) + " ms" } ?: "—",
                stringResource(R.string.myvpn_card_best), Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(15.dp))
        capsules()
    }
}

@Composable
private fun CardStat(value: String, label: String, modifier: Modifier) {
    // 1.0.0 / 806 (#73): 46 dp high (120 px), corner 11 dp (30 px), number 17 sp (44 px), label 10 sp (26 px)
    val shape = RoundedCornerShape(11.dp)
    Column(
        modifier
            .fillMaxHeight()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.22f))
            .border(0.8.dp, Color.White.copy(alpha = 0.43f), shape)
            .padding(horizontal = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        FitText(value, Color.White, maxSize = 17f, minSize = 9f)
        FitText(label, Color(0xFFE6F2FF), maxSize = 10f, minSize = 7f, bold = false)
    }
}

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

/**
 * 1.0.2 (#34 / #48 / #49): compact 3-column server tile (approved mockup home_1.0.2_v1.png):
 * flag + full name, «بهترین» / «جدید» badge, ping pill and star. Long-press opens a small menu:
 * تست / منتخب / اشتراک‌گذاری / حذف.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MyVpnServerTile(
    title: String,
    flag: String?,
    delayMillis: Long,
    showPing: Boolean,
    isSelected: Boolean,
    isFavorite: Boolean,
    isBest: Boolean,
    isNew: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTest: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalMyVpnPalette.current
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(16.dp)
    var menuOpen by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var m = modifier
        .fillMaxWidth()
        .padding(horizontal = 3.dp, vertical = 3.dp)
    m = if (isSelected) {
        // 1.0.0 / 807 (#75): selected tile = green frame (+ «انتخابی» badge below)
        m.clip(shape)
            .background(glassFillColor())
            .background(SelectedGreen.copy(alpha = 0.06f))
            .border(3.dp, SelectedGreen, shape)
    } else if (isNew) {
        m.glass(shape, border = Color(0xFFF47A16).copy(alpha = 0.75f))
    } else {
        m.glass(shape, elevation = 3.dp)
    }
    Box {
        Column(
            m.combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuOpen = true
                }
            ).height(TILE_HEIGHT).padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 4.dp)
        ) {
            // 1.0.0 (#55): fixed-height rows so every tile is the same height; the «بهترین» / «جدید» badge sits
            // on the top row and is measured before the name, so it is never cut; long names shrink (and may
            // use two small lines when there is no flag) instead of stretching the tile.
            val cleanTitle = androidx.compose.runtime.remember(title) { com.v2ray.ang.handler.MyVpn100.tileTitle(title) }
            Row(Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically) {
                if (flag != null) {
                    Text(flag, fontSize = 17.sp, maxLines = 1, softWrap = false)
                    Spacer(Modifier.width(4.dp))
                }
                FitText(
                    cleanTitle, p.fg, maxSize = 14f, minSize = 7f,
                    maxLines = com.v2ray.ang.handler.MyVpn100.tileTitleLines(cleanTitle, flag != null),
                    modifier = Modifier.weight(1f)
                )
                when {
                    isSelected -> TileBadge(stringResource(R.string.myvpn_selected_badge), listOf(SelectedGreen, SelectedGreen))
                    isNew -> TileBadge(stringResource(R.string.myvpn_new_badge), IconTint.Orange)
                    isBest -> TileBadge(stringResource(R.string.myvpn_best), IconTint.Orange)
                }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically) {
                if (showPing) MyVpnPingPill(delayMillis)
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable { onToggleFavorite() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isFavorite) "★" else "☆", color = if (isFavorite) p.star else p.sub, fontSize = 16.sp)
                }
            }
        }
        androidx.compose.material3.DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = if (LocalDarkTheme.current) Color(0xFF26265A) else Color.White,
        ) {
            TileMenuItem(stringResource(R.string.myvpn_menu_test), R.drawable.ic_speed_24dp, IconTint.Cyan) { menuOpen = false; onTest() }
            TileMenuItem(
                stringResource(if (isFavorite) R.string.myvpn_menu_unfavorite else R.string.myvpn_menu_favorite),
                R.drawable.ic_star_24dp, IconTint.Amber
            ) { menuOpen = false; onToggleFavorite() }
            TileMenuItem(stringResource(R.string.myvpn_menu_share), R.drawable.ic_share_24dp, IconTint.Purple) { menuOpen = false; onShare() }
            TileMenuItem(stringResource(R.string.myvpn_menu_delete), R.drawable.ic_delete_24dp, IconTint.Red, danger = true) { menuOpen = false; onDelete() }
        }
    }
}

private val TILE_HEIGHT = 66.dp

/** 1.0.0 / 807 (#75): frame + badge colour of the selected server. */
internal val SelectedGreen = Color(0xFF14BE78)

@Composable
private fun TileBadge(text: String, tint: List<Color>) {
    Box(
        Modifier
            .padding(start = 3.dp)
            .clip(CircleShape)
            .background(Brush.horizontalGradient(tint))
            .padding(horizontal = 6.dp, vertical = 1.dp)
    ) {
        Text(text, fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun TileMenuItem(text: String, icon: Int, tint: List<Color>, danger: Boolean = false, onClick: () -> Unit) {
    val p = LocalMyVpnPalette.current
    androidx.compose.material3.DropdownMenuItem(
        text = { Text(text, color = if (danger) p.bad else p.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        leadingIcon = { com.v2ray.ang.ui.mobile.compose.GlossyIconSquare(icon, tint, size = 30.dp) },
        onClick = onClick
    )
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
 * side; on the end the ONE smart button (1.0.0 / 807 #75: selected server, or smart connect when none is selected).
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
    shimmer: Boolean = false,
    onAction: (MainAction) -> Unit,
    onPowerLongPress: () -> Unit,
    onPowerBounds: (Rect) -> Unit,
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
            .frostedBar(shape)
            .shimmerSweep(shimmer)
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
                        isRunning -> stringResource(R.string.myvpn_bar_connected)
                        connecting -> stringResource(R.string.myvpn_status_connecting_one)
                        else -> stringResource(R.string.myvpn_status_disconnected)
                    },
                    // 1.0.2 (#33): the state is measured first and never shortened («مت» in 1.0.1)
                    color = if (isRunning) p.good else p.fg,
                    fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, softWrap = false
                )
                Spacer(Modifier.weight(1f))
                if (isRunning && live.timer != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(live.timer, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, softWrap = false)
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
                        // 1.0.0 (#51): the server name shrinks to fit instead of «آلمان…»
                        FitText(serverTitle, p.sub, maxSize = 13f, minSize = 8f, bold = false, modifier = Modifier.weight(1f, fill = false))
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
        // 1.0.0 / 807 (#75): ONE smart button (the lightning button is gone); it stays where the power button was
        Box(Modifier.onBounds(onPowerBounds)) {
            SmartConnectButton(
                isOn = isRunning,
                busy = busy || connecting,
                trafficLevel = live.trafficLevel,
                onClick = { onAction(MainAction.ToggleService) },
                onLongClick = onPowerLongPress,
                contentDescription = stringResource(R.string.myvpn_connect_button)
            )
        }
    }
}

/**
 * My VPN 1.0.0 (#56): frosted / matte connection card: ~92% opaque fill (tiles behind it no longer show
 * through), a soft milky top highlight, a soft glass edge and a gentle shadow; both themes.
 * Note: Compose has no backdrop blur here, so the "strong blur" look comes from the near-opaque frosted fill.
 */
@Composable
private fun Modifier.frostedBar(shape: androidx.compose.ui.graphics.Shape): Modifier {
    val dark = LocalDarkTheme.current
    val fill = if (dark) Color(0xFF1F1F4E).copy(alpha = 0.93f) else Color(0xFFF8FBFF).copy(alpha = 0.92f)
    val highlight = if (dark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.75f)
    val edge = if (dark) Color.White.copy(alpha = 0.16f) else Color.White
    return this
        .shadow(14.dp, shape, ambientColor = Color(0xFF2A4A8A).copy(alpha = 0.35f), spotColor = Color(0xFF2A4A8A).copy(alpha = 0.35f))
        .clip(shape)
        .background(fill)
        .background(Brush.verticalGradient(listOf(highlight, Color.Transparent)))
        .border(1.2.dp, Brush.verticalGradient(listOf(edge, edge.copy(alpha = if (dark) 0.06f else 0.55f))), shape)
}

private fun Modifier.onBounds(cb: (Rect) -> Unit): Modifier =
    this.onGloballyPositioned { cb(it.boundsInRoot()) }

@Composable
private fun glassFillColor(): Color = com.v2ray.ang.ui.mobile.compose.glassFill()

/**
 * 1.0.0 / 807 (#75, approved mockup home_smart_v1.png): the ONE smart button. Outer ring with a
 * teal -> cyan -> blue sweep gradient, a thin white gap, a glossy green core with a soft white highlight,
 * a white power icon and a small gold sparkle badge at the top-right (= smart). Same size as the old power
 * button. Disconnected: calm (static soft glow). Connecting / smart testing: the ring spins fast with a
 * bright running light. Connected: bright, pulsing glow and the ring turns faster with more traffic.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SmartConnectButton(
    isOn: Boolean,
    busy: Boolean,
    trafficLevel: Float,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    contentDescription: String,
    size: Dp = 74.dp,
) {
    val dark = LocalDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val transition = rememberInfiniteTransition(label = "smartPower")
    val spin by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "spin")
    val slowSpin by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "slowSpin")
    val pulse by transition.animateFloat(0.55f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "pulse")
    val level by animateFloatAsState(trafficLevel.coerceIn(0f, 1f), tween(600), label = "traffic")
    val teal = Color(0xFF1EE6AA)
    val cyan = Color(0xFF28C8FF)
    val blue = Color(0xFF5A78FF)
    val ringWidth = 4.dp
    val gap = 3.dp
    val ringSize = size + (gap + ringWidth) * 2
    val boxSize = size * 1.42f
    val glowAlpha = when {
        busy -> 0.85f
        isOn -> 0.50f + 0.45f * pulse * (0.5f + level / 2f)
        else -> if (dark) 0.34f else 0.40f
    }
    val ringRotation = when {
        busy -> spin
        isOn -> slowSpin * (1f + 3f * level)
        else -> 0f
    }
    Box(Modifier.size(boxSize), contentAlignment = Alignment.Center) {
        // soft teal / cyan glow
        Box(
            Modifier
                .size(boxSize)
                .alpha(glowAlpha)
                .background(
                    Brush.radialGradient(listOf(teal.copy(alpha = 0.70f), cyan.copy(alpha = 0.32f), Color.Transparent)),
                    CircleShape
                )
        )
        // outer gradient ring (+ running light while busy / connected) and the thin white gap
        Canvas(Modifier.size(ringSize)) {
            val ringPx = ringWidth.toPx()
            val r = this.size.minDimension / 2f
            drawCircle(
                color = Color.White.copy(alpha = if (dark) 0.88f else 0.96f),
                radius = r - ringPx + 0.5f
            )
            rotate(ringRotation) {
                drawCircle(
                    // as the mockup: teal at the top -> cyan on the right -> blue at the lower left -> teal
                    brush = Brush.sweepGradient(0f to cyan, 0.5f to blue, 0.75f to teal, 1f to cyan),
                    radius = r - ringPx / 2f,
                    style = Stroke(width = ringPx)
                )
                if (busy || isOn) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0f), Color.White.copy(alpha = if (busy) 0.95f else 0.55f + 0.35f * level))
                        ),
                        startAngle = 0f, sweepAngle = if (busy) 300f else 70f + 250f * level, useCenter = false,
                        topLeft = Offset(ringPx / 2f, ringPx / 2f),
                        size = Size(this.size.width - ringPx, this.size.height - ringPx),
                        style = Stroke(width = ringPx * 0.7f, cap = StrokeCap.Round)
                    )
                }
            }
        }
        // glossy green core with the white power icon
        Box(
            Modifier
                .size(size)
                .shadow(if (isOn || busy) 12.dp else 7.dp, CircleShape, ambientColor = Color(0xFF0A9682), spotColor = Color(0xFF0A9682))
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF3CEBB4), Color(0xFF0A9682)),
                        start = Offset(0f, 0f),
                        end = Offset(0f, Float.POSITIVE_INFINITY)
                    )
                )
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
            // soft white highlight on top (gloss)
            Canvas(Modifier.fillMaxSize()) {
                val w = this.size.width
                drawOval(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (isOn || busy) 0.50f else 0.42f), Color.White.copy(alpha = 0f)),
                        startY = w * 0.06f, endY = w * 0.50f
                    ),
                    topLeft = Offset(w * 0.17f, w * 0.06f),
                    size = Size(w * 0.66f, w * 0.40f)
                )
            }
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
        // small gold sparkle badge at the top-right of the ring (= smart); absolute so RTL keeps it on the right
        val badgeOffset = (ringSize / 2) * 0.7071f
        Box(
            Modifier
                .absoluteOffset(x = badgeOffset, y = -badgeOffset)
                .size(26.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(26.dp)
                    .alpha(if (isOn || busy) 0.75f else 0.5f)
                    .background(Brush.radialGradient(listOf(Color(0xFFFFC83C).copy(alpha = 0.6f), Color.Transparent)), CircleShape)
            )
            Canvas(Modifier.size(20.dp)) {
                val r = this.size.minDimension / 2f
                val c = center
                drawCircle(Color.White, radius = r)
                drawCircle(Color(0xFFFFC83C), radius = r - 0.9.dp.toPx(), style = Stroke(width = 1.8.dp.toPx()))
                val outer = r * 0.62f
                val inner = outer * 0.30f
                val star = androidx.compose.ui.graphics.Path().apply {
                    for (i in 0 until 8) {
                        val ang = Math.toRadians(-90.0 + i * 45.0)
                        val rad = if (i % 2 == 0) outer else inner
                        val x = c.x + (rad * kotlin.math.cos(ang)).toFloat()
                        val y = c.y + (rad * kotlin.math.sin(ang)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(star, Brush.linearGradient(listOf(Color(0xFFFFD75A), Color(0xFFF5A623)), start = Offset(c.x, c.y - outer), end = Offset(c.x, c.y + outer)))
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

/**
 * 1.0.2 (#36, approved mockup coach_1.0.2.png): first-launch tips one at a time. Dim overlay, the
 * button of the current tip highlighted with a yellow ring, a white bubble that always fits on the
 * screen with a pointer at that button, «رد کردن» / «۱ از ۲» + dots / «بعدی», last tip «فهمیدم».
 */
@Composable
fun CoachMarksOverlay(powerBounds: Rect?, boltBounds: Rect?, onDismiss: () -> Unit) {
    val steps = com.v2ray.ang.handler.CoachSteps.steps(hasBolt = boltBounds != null, hasPower = powerBounds != null)
    if (steps.isEmpty()) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onDismiss() }
        return
    }
    var index by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }
    val step = steps[index.coerceIn(0, steps.lastIndex)]
    val target = (if (step == com.v2ray.ang.handler.CoachSteps.Step.BOLT) boltBounds else powerBounds) ?: return
    val density = LocalDensity.current
    val dark = LocalDarkTheme.current
    val p = LocalMyVpnPalette.current
    val bubbleBg = if (dark) Color(0xFF26265A) else Color.White
    var bubbleH by androidx.compose.runtime.remember(step) { androidx.compose.runtime.mutableIntStateOf(0) }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .clickable(onClick = {}, indication = null, interactionSource = null)
    ) {
        val maxW = with(density) { maxWidth.toPx() }
        val margin = with(density) { 16.dp.toPx() }
        val pointer = with(density) { 12.dp.toPx() }
        val ringPad = with(density) { 6.dp.toPx() }
        // dim + highlighted hole + yellow ring
        Canvas(Modifier.fillMaxSize().graphicsLayer(compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen)) {
            drawRect(Color.Black.copy(alpha = 0.58f))
            val r = maxOf(target.width, target.height) / 2f + ringPad
            drawCircle(Color.Transparent, radius = r, center = target.center, blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
            drawCircle(Color(0xFFFFE066), radius = r, center = target.center, style = Stroke(width = 3.dp.toPx()))
        }
        val bubbleTop = target.top - ringPad - pointer - bubbleH
        // bubble
        Column(
            Modifier
                .offset { IntOffset(margin.roundToInt(), bubbleTop.roundToInt().coerceAtLeast(margin.roundToInt())) }
                .width(with(density) { (maxW - 2 * margin).toDp() })
                .alpha(if (bubbleH > 0) 1f else 0f)
                .onGloballyPositioned { bubbleH = it.size.height }
                .shadow(12.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(bubbleBg)
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (step == com.v2ray.ang.handler.CoachSteps.Step.BOLT) {
                    Icon(painterResource(R.drawable.ic_bolt_24dp), contentDescription = null, tint = Color(0xFFFFB020), modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    stringResource(if (step == com.v2ray.ang.handler.CoachSteps.Step.BOLT) R.string.myvpn_coach_bolt_title2 else R.string.myvpn_coach_power_title),
                    color = p.accent2, fontWeight = FontWeight.Bold, fontSize = 18.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(if (step == com.v2ray.ang.handler.CoachSteps.Step.BOLT) R.string.myvpn_coach_bolt else R.string.myvpn_coach_power),
                color = p.fg, fontSize = 15.sp, lineHeight = 23.sp
            )
            Spacer(Modifier.height(14.dp))
            val last = index >= steps.lastIndex
            Row(verticalAlignment = Alignment.CenterVertically) {
                PrimaryButton(
                    text = stringResource(if (last) R.string.myvpn_got_it else R.string.myvpn_coach_next),
                    onClick = { if (last) onDismiss() else index++ },
                    modifier = Modifier.width(120.dp)
                )
                Spacer(Modifier.width(12.dp))
                if (steps.size > 1) {
                    steps.indices.forEach { i ->
                        Box(
                            Modifier
                                .padding(horizontal = 2.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (i == index) p.accent2 else p.sub.copy(alpha = 0.35f))
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.myvpn_coach_step, ServerName.faDigits((index + 1).toString()), ServerName.faDigits(steps.size.toString())),
                        color = p.sub, fontSize = 13.sp, maxLines = 1, softWrap = false
                    )
                }
                Spacer(Modifier.weight(1f))
                if (!last) {
                    Text(
                        stringResource(R.string.myvpn_coach_skip), color = p.sub, fontSize = 14.sp, maxLines = 1, softWrap = false,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onDismiss() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }
        // pointer (triangle) at the button's centre, just under the bubble
        if (bubbleH > 0) {
            val tipX = target.center.x.coerceIn(margin + pointer * 2, maxW - margin - pointer * 2)
            val baseY = bubbleTop.coerceAtLeast(margin) + bubbleH
            Canvas(Modifier.fillMaxSize()) {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(tipX - pointer, baseY - 1f)
                    lineTo(tipX + pointer, baseY - 1f)
                    lineTo(tipX, baseY + pointer)
                    close()
                }
                drawPath(path, bubbleBg)
            }
        }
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

/**
 * 1.0.2 (#35): slow light sweep going left↔right across the connection bar while connected
 * (same look as the About designer bar). Off when [on] is false (disconnected or battery saver).
 */
@Composable
fun Modifier.shimmerSweep(on: Boolean): Modifier {
    if (!on) return this
    val dark = LocalDarkTheme.current
    val x by rememberInfiniteTransition(label = "barShimmer").animateFloat(
        initialValue = -0.25f, targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Reverse),
        label = "barShimmerX"
    )
    val alpha = if (dark) 0.22f else 0.6f
    return this.drawWithContent {
        drawContent()
        val cx = size.width * x
        val half = size.width * 0.18f
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = alpha), Color(0xFF7CF5C8).copy(alpha = alpha * 0.45f), Color.Transparent),
                start = Offset(cx - half, 0f), end = Offset(cx + half, size.height)
            )
        )
    }
}

/**
 * 1.0.2 (#41): thin glowing green-blue frame around the home content (sub tabs -> bottom bar) with a
 * light that runs slowly around it. Drawn only while connected and when [animate] is allowed.
 */
@Composable
fun Modifier.connectedGlowFrame(connected: Boolean, animate: Boolean, topInset: Dp): Modifier {
    if (!connected) return this
    val density = LocalDensity.current
    val navBottom = WindowInsets.navigationBars.getBottom(density)
    val phase = if (animate) {
        val v by rememberInfiniteTransition(label = "frame").animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
            label = "framePhase"
        )
        v
    } else 0.125f
    return this.drawWithContent {
        drawContent()
        val inset = 3.dp.toPx()
        val top = topInset.toPx() + 1.dp.toPx()
        val bottom = size.height - navBottom - 2.dp.toPx()
        if (bottom - top < 100f) return@drawWithContent
        val rect = Rect(inset, top, size.width - inset, bottom)
        val corner = androidx.compose.ui.geometry.CornerRadius(28.dp.toPx())
        val stops = com.v2ray.ang.handler.GlowFrame.stops(phase).map { (f, a) ->
            f to androidx.compose.ui.graphics.lerp(Color(0xFF2EE59D).copy(alpha = 0.28f), Color(0xFF39C6FF), a).copy(alpha = 0.28f + 0.67f * a)
        }.toTypedArray()
        val brush = Brush.sweepGradient(*stops, center = rect.center)
        // soft outer glow + crisp line
        drawRoundRect(brush, topLeft = rect.topLeft, size = rect.size, cornerRadius = corner, style = Stroke(width = 6.dp.toPx()), alpha = 0.28f)
        drawRoundRect(brush, topLeft = rect.topLeft, size = rect.size, cornerRadius = corner, style = Stroke(width = 1.8.dp.toPx()))
    }
}
