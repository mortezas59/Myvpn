package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import com.v2ray.ang.ui.mobile.compose.glass
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.dto.GroupMapItem
import com.v2ray.ang.dto.entities.ServersCache
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.flow.StateFlow

private val TAB_BAR_PADDING = 3.dp
private val TAB_SPACING = 2.dp
private val TAB_HEIGHT = 44.dp
private val SELECTED_TAB_MARGIN = 12.dp

/**
 * Subscription group tabs: a floating rounded bar whose selected tab is a tinted pill and whose
 * server count is a small badge.
 *
 * While all tabs fit, they share the bar width equally (like Telegram's folder tabs); once they
 * no longer fit, they keep their natural width and the bar scrolls horizontally, keeping the
 * selected tab in view.
 */
@Composable
fun GroupTabBar(
    groups: List<GroupMapItem>,
    selectedTabIndex: Int,
    mainViewModel: MainViewModel,
    onTabClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIndex = selectedTabIndex.coerceIn(0, groups.lastIndex)
    // My VPN 1.0.0 (#54): every tab keeps its full name + count. While they all fit, the spare width is
    // shared out; when they don't, the row scrolls left/right (swipe) and the selected tab scrolls into view.
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val tabBounds = remember { androidx.compose.runtime.mutableStateMapOf<Int, Pair<Int, Int>>() }
    var contentWidth by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .glass(CircleShape)
            .padding(TAB_BAR_PADDING)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val available = constraints.maxWidth
            LaunchedEffect(selectedIndex, tabBounds[selectedIndex], contentWidth, available) {
                val b = tabBounds[selectedIndex] ?: return@LaunchedEffect
                val target = com.v2ray.ang.handler.MyVpn100.tabScrollTarget(
                    tabLeft = b.first, tabWidth = b.second, contentWidth = contentWidth,
                    viewportWidth = available, rtl = rtl
                )
                if (target != scroll.value) scroll.animateScrollTo(target.coerceIn(0, scroll.maxValue))
            }
            Box(Modifier.fillMaxWidth().horizontalScroll(scroll)) {
                FitOrScrollRow(
                    availableWidth = available,
                    spacing = with(density) { TAB_SPACING.roundToPx() },
                    minTab = with(density) { 72.dp.roundToPx() },
                    onContentWidth = { contentWidth = it }
                ) {
                    groups.forEachIndexed { index, group ->
                        key(group.id) {
                            val serverFlow = remember(group.id, mainViewModel) {
                                mainViewModel.serversForGroup(group.id)
                            }
                            GroupTabItem(
                                group = group,
                                selected = index == selectedIndex,
                                serverFlow = serverFlow,
                                onClick = { onTabClick(index) },
                                modifier = Modifier.onGloballyPositioned { c ->
                                    tabBounds[index] = c.positionInParent().x.toInt() to c.size.width
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Lays the tabs out at their natural width (name + count never shrink); when they are narrower than
 * [availableWidth] together, the spare width is shared out equally so the bar stays full.
 */
@Composable
private fun FitOrScrollRow(
    availableWidth: Int,
    spacing: Int,
    minTab: Int,
    onContentWidth: (Int) -> Unit,
    content: @Composable () -> Unit,
) {
    Layout(content) { measurables, constraints ->
        val h = constraints.maxHeight.takeIf { it != Constraints.Infinity }
        val natural = measurables.map { maxOf(it.maxIntrinsicWidth(h ?: Constraints.Infinity), minTab) }
        val widths = com.v2ray.ang.handler.MyVpn100.tabWidths(natural, spacing, availableWidth)
        val placeables = measurables.mapIndexed { i, m ->
            m.measure(Constraints(minWidth = widths[i], maxWidth = widths[i], minHeight = 0, maxHeight = h ?: Constraints.Infinity))
        }
        val total = widths.sum() + spacing * (widths.size - 1).coerceAtLeast(0)
        val width = maxOf(total, minOf(availableWidth, constraints.maxWidth))
        val height = placeables.maxOfOrNull { it.height } ?: 0
        onContentWidth(width)
        layout(width, height) {
            var x = 0
            placeables.forEach { pl ->
                pl.placeRelative(x, (height - pl.height) / 2)
                x += pl.width + spacing
            }
        }
    }
}

@Composable
private fun GroupTabItem(
    group: GroupMapItem,
    selected: Boolean,
    serverFlow: StateFlow<List<ServersCache>>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val servers by serverFlow.collectAsStateWithLifecycle()
    // The default group (empty id) never showed a count.
    val count = if (group.id.isEmpty()) 0 else servers.size
    val palette = com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette.current
    val gem = remember(group.id, group.remarks) {
        val url = if (group.id.isEmpty()) null else com.v2ray.ang.handler.MmkvManager.decodeSubscription(group.id)?.url
        com.v2ray.ang.handler.SubBrand.gemOf(url, group.remarks)
    }

    // One selectable node: name, count and selected state are announced together.
    Row(
        modifier = modifier
            .height(TAB_HEIGHT)
            .clip(CircleShape)
            .then(if (selected) Modifier.background(palette.accentHorizontal) else Modifier.background(Color.Transparent))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (gem != null) {
            GemIcon(gem, 20.dp)
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = group.remarks,
            color = if (selected) Color.White else palette.fg.copy(alpha = 0.75f),
            fontFamily = com.v2ray.ang.ui.mobile.compose.VazirFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            maxLines = 1,
            softWrap = false
        )
        if (count > 0) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 22.dp, minHeight = 20.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color.White.copy(alpha = 0.28f) else palette.sub.copy(alpha = 0.16f))
                    .padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = com.v2ray.ang.handler.ServerName.faDigits(count.toString()),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold),
                    color = if (selected) Color.White else palette.fg.copy(alpha = 0.75f),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
