package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.dto.LocateTarget
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.ServersCache
import com.v2ray.ang.extension.isComplexType
import com.v2ray.ang.extension.moveItem
import com.v2ray.ang.extension.nullIfBlank
import com.v2ray.ang.handler.AngConfigManager
import com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette
import com.v2ray.ang.ui.mobile.compose.MyVpnCardShape
import com.v2ray.ang.ui.mobile.compose.glass
import com.v2ray.ang.ui.mobile.compose.PingPill
import com.v2ray.ang.ui.mobile.compose.FavoriteStar
import com.v2ray.ang.handler.Favorites
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import com.v2ray.ang.ui.mobile.compose.ReorderableGridItem
import com.v2ray.ang.ui.mobile.compose.ReorderableListItem
import com.v2ray.ang.ui.mobile.compose.colorConfigType
import com.v2ray.ang.ui.mobile.compose.colorPing
import com.v2ray.ang.ui.mobile.compose.colorPingRed
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.vm.MainViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.math.abs

/** My VPN v3: setting "نمایش پینگ روی کارت سرورها". */
val LocalShowPing = androidx.compose.runtime.compositionLocalOf { true }

internal data class ServerRowUiModel(
    val guid: String,
    val profile: ProfileItem,
    val remarks: String,
    val statistics: String,
    val typeDescription: String,
    val testDelayMillis: Long,
    val subscriptionBadge: String,
)

internal data class ServerGroupUiState(
    val servers: List<ServersCache> = emptyList(),
    val rows: List<ServerRowUiModel> = emptyList(),
    val isFiltered: Boolean = false,
) {
    fun canReorder(groupId: String, searchQuery: String): Boolean =
        groupId.isNotEmpty() && searchQuery.isEmpty() && !isFiltered

    fun moveServer(fromGuid: String, toGuid: String): ServerGroupUiState? {
        if (isFiltered) return null
        val from = servers.indexOfFirst { it.guid == fromGuid }
        val to = servers.indexOfFirst { it.guid == toGuid }
        if (from == to || from < 0 || to < 0) return null
        return ServerGroupUiState(
            servers = servers.toMutableList().apply { moveItem(from, to) },
            rows = rows.toMutableList().apply { moveItem(from, to) }
        )
    }
}

internal fun buildServerRowUiModel(
    server: ServersCache,
    subscriptionRemarks: String,
): ServerRowUiModel {
    val profile = server.profile
    return ServerRowUiModel(
        guid = server.guid,
        profile = profile,
        remarks = profile.remarks,
        statistics = profile.description.nullIfBlank()
            ?: AngConfigManager.generateDescription(profile),
        typeDescription = serverProtocolDescription(profile),
        testDelayMillis = server.testDelayMillis,
        subscriptionBadge = subscriptionRemarks.firstOrNull()?.toString().orEmpty(),
    )
}

private fun serverProtocolDescription(profile: ProfileItem): String {
    if (profile.configType.isComplexType()) return profile.configType.name
    val parts = mutableListOf(profile.configType.name)
    profile.network?.let { network ->
        if (network.isNotBlank() && !network.equals("tcp", ignoreCase = true)) {
            parts.add(network)
        }
    }
    profile.security?.let { security ->
        if (security.isNotBlank()) {
            parts.add(
                if (profile.insecure == true && security.equals("tls", ignoreCase = true)) {
                    "$security insecure"
                } else {
                    security
                }
            )
        }
    }
    return parts.joinToString(" / ")
}

@Composable
fun GroupPagerPage(
    groupId: String,
    mainViewModel: MainViewModel,
    selectedGuid: String?,
    locateTarget: LocateTarget?,
    doubleColumnDisplay: Boolean,
    searchQuery: String,
    onSelectServer: (String) -> Unit,
    onEditServer: (String, ProfileItem) -> Unit,
    onShareServer: (String, ProfileItem) -> Unit,
    onMoreServer: (String, ProfileItem) -> Unit,
    onRemoveServer: (String, String) -> Unit,
    contentPadding: PaddingValues,
    onTestServer: (String) -> Unit = {},
    favoritesOnly: Boolean = false,
    readyOnly: Boolean = false,
    header: (@Composable () -> Unit)? = null,
    onShowAll: () -> Unit = {},
) {
    val groupStateFlow = remember(groupId) {
        mainViewModel.serverGroupState(groupId)
    }
    val groupState by groupStateFlow.collectAsStateWithLifecycle()
    // My VPN 1.0.1 (#10): «منتخب‌ها» / «آماده اتصال» filters (UI only; servers are never touched)
    val favorites by Favorites.state.collectAsStateWithLifecycle()
    // 1.0.2 (#40 / #49): just-imported servers carry «جدید» and stay visible through the filters
    val newGuids = remember(groupState.rows) { com.v2ray.ang.handler.NewServers.current().keys }
    val rows = remember(groupState.rows, favoritesOnly, readyOnly, favorites, newGuids) {
        groupState.rows.filter { row ->
            row.guid in newGuids || ((!favoritesOnly || Favorites.fingerprint(row.profile) in favorites) &&
                    (!readyOnly || row.testDelayMillis > 0L))
        }
    }
    val bestGuid = remember(groupState.rows) {
        com.v2ray.ang.handler.ServerName.fastest(groupState.rows, { it.testDelayMillis }, { it.guid })
    }
    // 1.0.0 (#70): servers without a country in their remarks are named from their address (display only)
    val hostGeo by com.v2ray.ang.handler.ServerGeo.hostGeo.collectAsStateWithLifecycle()
    LaunchedEffect(groupState.rows) {
        com.v2ray.ang.handler.ServerGeo.request(groupState.rows.mapNotNull { row ->
            if (com.v2ray.ang.handler.GeoName.needsGeo(row.remarks)) com.v2ray.ang.handler.ServerGeo.hostOf(row.profile.server) else null
        }.distinct())
    }
    val geoNames = remember(groupState.rows, hostGeo) {
        com.v2ray.ang.handler.GeoName.names(groupState.rows.map { row ->
            com.v2ray.ang.handler.GeoName.Item(
                row.guid, row.remarks,
                if (com.v2ray.ang.handler.GeoName.needsGeo(row.remarks)) com.v2ray.ang.handler.ServerGeo.geoOf(com.v2ray.ang.handler.ServerGeo.hostOf(row.profile.server)) else null
            )
        })
    }
    LaunchedEffect(geoNames) { com.v2ray.ang.handler.ServerGeo.publishNames(geoNames) }
    val canReorder = groupState.canReorder(groupId, searchQuery) && !favoritesOnly && !readyOnly
    // 1.0.0 (#50): the filters hid every server -> say so, with «نمایش همه» (turns both filters off)
    val filterEmpty = com.v2ray.ang.handler.MyVpn100.showFilterEmptyState(groupState.rows.size, rows.size, favoritesOnly, readyOnly)
    val groupLocateTarget = locateTarget?.takeIf { it.groupId == groupId }
    val actions = remember(
        onSelectServer,
        onEditServer,
        onShareServer,
        onMoreServer,
        onRemoveServer,
        onTestServer,
    ) {
        ServerRowActions(
            select = onSelectServer,
            edit = onEditServer,
            share = onShareServer,
            more = onMoreServer,
            remove = onRemoveServer,
            test = onTestServer,
        )
    }

    ServerListPage(
        rows = rows,
        bestGuid = bestGuid,
        newGuids = newGuids,
        geoNames = geoNames,
        header = header,
        emptyState = if (filterEmpty) ({ FilterEmptyState(onShowAll) }) else null,
        selectedGuid = selectedGuid,
        locateTarget = groupLocateTarget,
        canReorder = canReorder,
        doubleColumnDisplay = doubleColumnDisplay,
        actions = actions,
        onLocateHandled = { groupLocateTarget?.let { mainViewModel.onAction(MainAction.LocateHandled(it)) } },
        onMoveServer = { from, to ->
            mainViewModel.onAction(MainAction.MoveServer(groupId, from, to))
        },
        contentPadding = contentPadding
    )
}

private class ServerRowActions(
    val select: (String) -> Unit,
    val edit: (String, ProfileItem) -> Unit,
    val share: (String, ProfileItem) -> Unit,
    val more: (String, ProfileItem) -> Unit,
    val remove: (String, String) -> Unit,
    val test: (String) -> Unit = {},
)

@Composable
private fun ServerListPage(
    rows: List<ServerRowUiModel>,
    bestGuid: String?,
    newGuids: Set<String>,
    geoNames: Map<String, com.v2ray.ang.handler.GeoName.Named>,
    header: (@Composable () -> Unit)?,
    emptyState: (@Composable () -> Unit)? = null,
    selectedGuid: String?,
    locateTarget: LocateTarget?,
    canReorder: Boolean,
    doubleColumnDisplay: Boolean,
    actions: ServerRowActions,
    onLocateHandled: () -> Unit,
    onMoveServer: (String, String) -> Unit,
    contentPadding: PaddingValues
) {
    fun move(from: Any?, to: Any?) {
        if (from is String && to is String) onMoveServer(from, to)
    }

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    if (doubleColumnDisplay) {
        val reorderableGridState = if (canReorder) {
            rememberReorderableLazyGridState(gridState) { from, to ->
                move(from.key, to.key)
            }
        } else null

        LocateTargetEffect(locateTarget, rows, gridState, onLocateHandled, if (header != null) 1 else 0)

        LazyVerticalGrid(
            // 1.0.2 (#34): all servers as compact 3-column tiles
            columns = GridCells.Fixed(3),
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 7.dp)
                .verticalScrollbar(gridState),
            contentPadding = contentPadding
        ) {
            if (header != null) {
                item(key = "myvpn-header", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { header() }
            }
            if (emptyState != null) {
                item(key = "myvpn-filter-empty", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { emptyState() }
            }
            itemsIndexed(items = rows, key = { _, item -> item.guid }) { _, row ->
                val content: @Composable () -> Unit = {
                    ServerItemColumn(
                        row = row,
                        isSelected = row.guid == selectedGuid,
                        doubleColumnDisplay = true,
                        isBest = row.guid == bestGuid,
                        isNew = row.guid in newGuids,
                        named = geoNames[row.guid],
                        actions = actions
                    )
                }
                if (canReorder && reorderableGridState != null) {
                    ReorderableItem(
                        reorderableGridState,
                        key = row.guid
                    ) { isDragging ->
                        ReorderableGridItem(
                            scope = this,
                            isDragging = isDragging
                        ) { content() }
                    }
                } else {
                    content()
                }
            }
        }
    } else {
        val reorderableState = if (canReorder) {
            rememberReorderableLazyListState(listState) { from, to ->
                move(from.key, to.key)
            }
        } else null

        LocateTargetEffect(locateTarget, rows, listState, onLocateHandled, if (header != null) 1 else 0)

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .verticalScrollbar(listState),
            contentPadding = contentPadding
        ) {
            if (header != null) {
                item(key = "myvpn-header") { header() }
            }
            if (emptyState != null) {
                item(key = "myvpn-filter-empty") { emptyState() }
            }
            itemsIndexed(items = rows, key = { _, item -> item.guid }) { _, row ->
                if (canReorder && reorderableState != null) {
                    ReorderableItem(
                        reorderableState,
                        key = row.guid
                    ) { isDragging ->
                        val itemScope = this
                        // ReorderableItem is a Box, so a bare divider would be drawn over the top of the
                        // row (including the first one); the Column puts it below the row instead.
                        Column {
                            ReorderableListItem(
                                scope = itemScope,
                                isDragging = isDragging
                            ) {
                                ServerItemRow(
                                    row = row,
                                    isSelected = row.guid == selectedGuid,
                                    named = geoNames[row.guid],
                                    actions = actions
                                )
                            }
                                        }
                    }
                } else {
                    ServerItemRow(
                        row = row,
                        isSelected = row.guid == selectedGuid,
                        named = geoNames[row.guid],
                        actions = actions
                    )
                        }
            }
        }
    }
}

@Composable
private fun LocateTargetEffect(
    target: LocateTarget?,
    rows: List<ServerRowUiModel>,
    state: LazyListState,
    onHandled: () -> Unit,
    indexOffset: Int = 0,
) {
    if (target == null) return
    LaunchedEffect(target, rows) {
        val found = rows.indexOfFirst { it.guid == target.serverGuid }
        if (found < 0) return@LaunchedEffect
        val index = found + indexOffset
        val offset = if (index == 0) 0 else -state.layoutInfo.viewportSize.height / 3
        state.scrollToItem(index, offset)
        onHandled()
    }
}

@Composable
private fun LocateTargetEffect(
    target: LocateTarget?,
    rows: List<ServerRowUiModel>,
    state: LazyGridState,
    onHandled: () -> Unit,
    indexOffset: Int = 0,
) {
    if (target == null) return
    LaunchedEffect(target, rows) {
        val found = rows.indexOfFirst { it.guid == target.serverGuid }
        if (found < 0) return@LaunchedEffect
        val index = found + indexOffset
        val offset = if (index == 0) 0 else -state.layoutInfo.viewportSize.height / 3
        state.scrollToItem(index, offset)
        onHandled()
    }
}

@Composable
private fun ServerItemRow(
    row: ServerRowUiModel,
    isSelected: Boolean,
    named: com.v2ray.ang.handler.GeoName.Named? = null,
    actions: ServerRowActions
) {
    ServerListItem(
        row = row,
        isSelected = isSelected,
        doubleColumnDisplay = false,
        named = named,
        actions = actions
    )
}

@Composable
private fun ServerItemColumn(
    row: ServerRowUiModel,
    isSelected: Boolean,
    doubleColumnDisplay: Boolean,
    isBest: Boolean = false,
    isNew: Boolean = false,
    named: com.v2ray.ang.handler.GeoName.Named? = null,
    actions: ServerRowActions
) {
    // 1.0.2: compact tile «آلمان ۵۷» + flag (original remarks stay in the server editor)
    val favorites by Favorites.state.collectAsStateWithLifecycle()
    val isFavorite = remember(row.profile, favorites) { Favorites.fingerprint(row.profile) in favorites }
    // 1.0.0 (#70): name from the address when the remarks have no country (Cloudflare: no flag)
    val flag = remember(row.remarks, named) { if (named != null) named.flag else com.v2ray.ang.handler.ServerFlag.flagOf(row.remarks) }
    val title = remember(row.remarks, named) { named?.title ?: com.v2ray.ang.handler.ServerName.display(row.remarks) }
    val selectedStateDescription = if (isSelected) stringResource(R.string.acc_selected_server) else null
    MyVpnServerTile(
        title = title,
        flag = flag,
        delayMillis = row.testDelayMillis,
        showPing = LocalShowPing.current,
        isSelected = isSelected,
        isFavorite = isFavorite,
        isBest = isBest,
        isNew = isNew,
        onClick = { actions.select(row.guid) },
        onToggleFavorite = { Favorites.toggle(row.profile) },
        onTest = { actions.test(row.guid) },
        onShare = { actions.share(row.guid, row.profile) },
        onDelete = { actions.remove(row.guid, row.profile.remarks) },
        modifier = Modifier.semantics {
            if (selectedStateDescription != null) stateDescription = selectedStateDescription
        }
    )
}

@Composable
private fun ServerListItem(
    row: ServerRowUiModel,
    isSelected: Boolean,
    doubleColumnDisplay: Boolean,
    named: com.v2ray.ang.handler.GeoName.Named? = null,
    actions: ServerRowActions
) {
    val p = LocalMyVpnPalette.current
    val favorites by Favorites.state.collectAsStateWithLifecycle()
    val isFavorite = remember(row.profile, favorites) { Favorites.fingerprint(row.profile) in favorites }
    val selectedStateDescription = if (isSelected) {
        stringResource(R.string.acc_selected_server)
    } else {
        null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .glass(MyVpnCardShape, elevation = 3.dp)
            .then(if (isSelected) Modifier.border(1.5.dp, p.accent1.copy(alpha = 0.8f), MyVpnCardShape) else Modifier)
            .semantics {
                if (selectedStateDescription != null) {
                    stateDescription = selectedStateDescription
                }
            }
            .clickable { actions.select(row.guid) }
            .padding(top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .padding(start = 10.dp)
                .width(4.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (isSelected) p.accent1 else p.sub.copy(alpha = 0.15f))
        )
        Column(
            Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 6.dp)
        ) {
            Text(
                if (named != null) (named.flag?.let { "$it " } ?: "") + named.title
                else com.v2ray.ang.handler.ServerFlag.flagOf(row.remarks).orEmpty() + " " + com.v2ray.ang.handler.ServerName.display(row.remarks),
                style = MaterialTheme.typography.bodyLarge.copy(lineBreak = LineBreak.Paragraph),
                fontWeight = FontWeight.Bold,
                color = p.fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                row.statistics,
                style = MaterialTheme.typography.bodySmall,
                color = p.sub,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!doubleColumnDisplay) {
                Text(
                    row.typeDescription,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorConfigType,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (LocalShowPing.current) MyVpnPingPill(row.testDelayMillis)
        FavoriteStar(isFavorite, onClick = { Favorites.toggle(row.profile) })
        IconButton(onClick = { actions.more(row.guid, row.profile) }, Modifier.size(36.dp)) {
            Icon(
                painterResource(R.drawable.ic_more_vert_24dp),
                stringResource(R.string.acc_more),
                Modifier.size(22.dp),
                tint = p.sub
            )
        }
    }
}

internal suspend fun PagerState.navigateToPageOptimized(
    targetPage: Int,
    animateAdjacentPage: Boolean = true
) {
    if (pageCount <= 0) return
    val target = targetPage.coerceIn(0, pageCount - 1)
    val current = settledPage.coerceIn(0, pageCount - 1)
    if (target == current) return

    if (abs(target - current) == 1 && animateAdjacentPage) {
        animateScrollToPage(target)
    } else {
        scrollToPage(target)
    }
}


/** My VPN 1.0.0 (#50): «با فیلترهای فعلی سروری نیست» + «نمایش همه», centred in the server area. */
@Composable
private fun FilterEmptyState(onShowAll: () -> Unit) {
    val p = com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 300.dp)
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        androidx.compose.material3.Text(
            androidx.compose.ui.res.stringResource(com.v2ray.ang.R.string.myvpn_filter_empty),
            color = p.fg, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        androidx.compose.foundation.layout.Spacer(Modifier.height(14.dp))
        com.v2ray.ang.ui.mobile.compose.PrimaryButton(
            androidx.compose.ui.res.stringResource(com.v2ray.ang.R.string.myvpn_filter_show_all),
            onClick = onShowAll
        )
    }
}
