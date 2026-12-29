package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.ui.mobile.compose.LocalDarkTheme
import com.v2ray.ang.ui.mobile.compose.QRCodeDialog
import com.v2ray.ang.ui.mobile.compose.SubscriptionUpdateDialog
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    mainViewModel: MainViewModel,
    onAction: (MainAction) -> Unit,
    onNavigate: (MainDestination) -> Unit,
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val groups = uiState.groups
    val isLoading by mainViewModel.isLoading.collectAsStateWithLifecycle()
    val isRunning = uiState.isRunning
    val displayText = mainViewModel.formatStatus(uiState.status)
    val selectedGuid = uiState.selectedGuid
    val doubleColumnDisplay = uiState.doubleColumnDisplay
    val confirmRemove = uiState.confirmRemove
    val shareQRCodeBitmap = uiState.shareQRCodeBitmap

    val isDarkTheme = LocalDarkTheme.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showSearch by rememberSaveable { mutableStateOf(false) }
    val searchQuery = uiState.searchQuery
    var showDelAllConfirm by remember { mutableStateOf(false) }
    var showDelDuplicateConfirm by remember { mutableStateOf(false) }
    var showDelInvalidConfirm by remember { mutableStateOf(false) }
    var showSubscriptionUpdateDialog by remember { mutableStateOf(false) }
    var showRemoveConfirm by rememberSaveable(stateSaver = ServerDeleteTarget.Saver) {
        mutableStateOf<ServerDeleteTarget?>(null)
    }

    var shareTarget by remember { mutableStateOf<Triple<String, ProfileItem, Boolean>?>(null) }
    val removeServer: (String, String) -> Unit = { guid, profileName ->
        if (confirmRemove) {
            showRemoveConfirm = ServerDeleteTarget(guid, profileName)
        } else {
            onAction(MainAction.RemoveServer(guid))
        }
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { groups.size.coerceAtLeast(1) }
    )

    LaunchedEffect(groups, uiState.selectedGroupId) {
        if (groups.isEmpty()) return@LaunchedEffect
        val selectedIndex = groups.indexOfFirst { it.id == uiState.selectedGroupId }
            .takeIf { it >= 0 } ?: 0
        if (!pagerState.isScrollInProgress && pagerState.settledPage != selectedIndex) {
            pagerState.scrollToPage(selectedIndex)
        }
    }

    val latestGroups by rememberUpdatedState(groups)
    // Height of the floating connection bar, so the server lists can scroll clear of it.
    var bottomBarHeightPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val currentGroups = latestGroups
                if (page in currentGroups.indices) {
                    onAction(MainAction.SelectGroup(currentGroups[page].id))
                }
            }
    }

    MainDialogs(
        showDelAllConfirm = showDelAllConfirm,
        onDismissDelAll = { showDelAllConfirm = false },
        onConfirmDelAll = { showDelAllConfirm = false; onAction(MainAction.RemoveAllServers) },
        showDelDuplicateConfirm = showDelDuplicateConfirm,
        onDismissDelDuplicate = { showDelDuplicateConfirm = false },
        onConfirmDelDuplicate = { showDelDuplicateConfirm = false; onAction(MainAction.RemoveDuplicateServers) },
        showDelInvalidConfirm = showDelInvalidConfirm,
        onDismissDelInvalid = { showDelInvalidConfirm = false },
        onConfirmDelInvalid = { showDelInvalidConfirm = false; onAction(MainAction.RemoveInvalidServers) },
        showRemoveConfirm = showRemoveConfirm,
        onDismissRemove = { showRemoveConfirm = null },
        onConfirmRemove = { guid -> showRemoveConfirm = null; onAction(MainAction.RemoveServer(guid)) }
    )

    if (shareTarget != null) {
        val (guid, profile, more) = shareTarget!!
        ShareMethodDialog(
            guid = guid,
            profile = profile,
            more = more,
            onDismiss = { shareTarget = null },
            onAction = onAction,
            onRemove = removeServer,
        )
    }
    if (shareQRCodeBitmap != null) {
        QRCodeDialog(bitmap = shareQRCodeBitmap, onDismiss = { onAction(MainAction.DismissQRCodeDialog) })
    }
    if (showSubscriptionUpdateDialog) {
        SubscriptionUpdateDialog(
            onLoadingStateChanged = { loading -> mainViewModel.setLoading(loading) },
            onUpdated = {
                onAction(MainAction.RefreshGroups)
                mainViewModel.refreshSelectedGuid()
            },
            onDismiss = { showSubscriptionUpdateDialog = false }
        )
    }

    // 1.0.2 (#31): no search box any more, so an old saved search must not keep hiding servers
    LaunchedEffect(Unit) {
        if (searchQuery.isNotEmpty()) onAction(MainAction.Search(""))
    }

    // ---------- My VPN 1.0.1 home state ----------
    val context = androidx.compose.ui.platform.LocalContext.current
    var favoritesOnly by com.v2ray.ang.handler.MmkvManager.rememberMmkvBool(com.v2ray.ang.handler.MyVpnPrefs.PREF_FILTER_FAVORITES, false)
    var readyOnly by com.v2ray.ang.handler.MmkvManager.rememberMmkvBool(com.v2ray.ang.handler.MyVpnPrefs.PREF_FILTER_READY, false)
    var coachShown by com.v2ray.ang.handler.MmkvManager.rememberMmkvBool(com.v2ray.ang.handler.MyVpnPrefs.PREF_COACH_SHOWN, false)
    var powerBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var boltBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val sortedFastest = remember { com.v2ray.ang.handler.MmkvManager.decodeSettingsBool(com.v2ray.ang.AppConfig.PREF_AUTO_SORT_AFTER_TEST, true) }

    // connection timer start (kept across screens; set the first time the home sees the tunnel up)
    var connectedSince by remember { mutableLongStateOf(com.v2ray.ang.handler.MmkvManager.decodeSettingsLong(KEY_CONNECTED_SINCE, 0L)) }
    LaunchedEffect(isRunning) {
        if (isRunning) {
            if (connectedSince <= 0L) {
                connectedSince = System.currentTimeMillis()
                com.v2ray.ang.handler.MmkvManager.encodeSettings(KEY_CONNECTED_SINCE, connectedSince)
            }
        } else if (connectedSince != 0L) {
            connectedSince = 0L
            com.v2ray.ang.handler.MmkvManager.encodeSettings(KEY_CONNECTED_SINCE, 0L)
        }
    }
    // live timer + ↓/↑ speed from the app's own traffic counters (UI only, no core access)
    var live by remember { mutableStateOf(ConnectionLive(null, null, null, 0f)) }
    LaunchedEffect(isRunning, connectedSince) {
        if (!isRunning) {
            live = ConnectionLive(null, null, null, 0f)
            return@LaunchedEffect
        }
        val uid = android.os.Process.myUid()
        var lastRx = android.net.TrafficStats.getUidRxBytes(uid)
        var lastTx = android.net.TrafficStats.getUidTxBytes(uid)
        var lastT = android.os.SystemClock.elapsedRealtime()
        while (true) {
            val nowT = android.os.SystemClock.elapsedRealtime()
            val rx = android.net.TrafficStats.getUidRxBytes(uid)
            val tx = android.net.TrafficStats.getUidTxBytes(uid)
            val dt = (nowT - lastT).coerceAtLeast(1L)
            val supported = rx >= 0 && tx >= 0 && lastRx >= 0 && lastTx >= 0
            val down = if (supported) ((rx - lastRx).coerceAtLeast(0L) * 1000L / dt) else 0L
            val up = if (supported) ((tx - lastTx).coerceAtLeast(0L) * 1000L / dt) else 0L
            lastRx = rx; lastTx = tx; lastT = nowT
            live = ConnectionLive(
                timer = if (connectedSince > 0L) com.v2ray.ang.handler.ServerName.timer(System.currentTimeMillis() - connectedSince) else null,
                down = if (supported) com.v2ray.ang.handler.ServerName.speed(down) else null,
                up = if (supported) com.v2ray.ang.handler.ServerName.speed(up) else null,
                trafficLevel = trafficLevel(down + up)
            )
            kotlinx.coroutines.delay(1000L)
        }
    }
    // «اتصال‌های اخیر»: last servers that connected well (hidden recent list)
    var recent by remember { mutableStateOf<List<RecentServerUi>>(emptyList()) }
    LaunchedEffect(groups, isRunning, selectedGuid) {
        recent = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val all = com.v2ray.ang.handler.MmkvManager.decodeEnabledServerList()
                com.v2ray.ang.handler.RecentServers.recentGuids(all).take(3).mapNotNull { guid ->
                    val prof = com.v2ray.ang.handler.MmkvManager.decodeServerConfig(guid) ?: return@mapNotNull null
                    RecentServerUi(
                        guid = guid,
                        title = com.v2ray.ang.handler.ServerName.display(prof.remarks),
                        flag = com.v2ray.ang.handler.ServerFlag.flagOf(prof.remarks),
                        delayMillis = com.v2ray.ang.handler.MmkvManager.decodeServerAffiliationInfo(guid)?.testDelayMillis ?: 0L
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
    val drawerSelected = remember(selectedGuid, groups) { selectedGuid?.let { com.v2ray.ang.handler.MmkvManager.decodeServerConfig(it) } }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            MainDrawerContent(
                drawerState = drawerState,
                onNavigate = { route ->
                    scope.launch { drawerState.close() }
                    onNavigate(route)
                },
                status = DrawerStatus(
                    connected = isRunning,
                    label = drawerSelected?.let { com.v2ray.ang.handler.ServerName.display(it.remarks) },
                    connectedSince = connectedSince
                )
            )
        }
    ) {
        // #7g: the top area tints soft green while connected
        val tint by androidx.compose.animation.core.animateFloatAsState(if (isRunning) 1f else 0f, androidx.compose.animation.core.tween(700), label = "tint")
        Scaffold(
            modifier = Modifier.drawBehind {
                if (tint > 0f) drawRect(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(androidx.compose.ui.graphics.Color(0xFF2EE59D).copy(alpha = 0.30f * tint), androidx.compose.ui.graphics.Color.Transparent),
                        endY = size.height * 0.35f
                    )
                )
            },
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            topBar = {
                MainTopBar(
                    isLoading = isLoading,
                    showSearch = false,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { onAction(MainAction.Search(it)) },
                    onSearchClose = {
                        onAction(MainAction.Search(""))
                        showSearch = false
                    },
                    onSearchToggle = { show: Boolean -> showSearch = show },
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onAction = onAction,
                )
            },
            floatingActionButton = {},
        ) { innerPadding ->
            val layoutDirection = LocalLayoutDirection.current
            val bottomBarHeight = with(LocalDensity.current) { bottomBarHeightPx.toDp() }

            val decorOn = com.v2ray.ang.ui.mobile.compose.rememberDecorAnimationsOn()
            androidx.compose.runtime.CompositionLocalProvider(LocalShowPing provides uiState.showPing) {
            // 1.0.2 (#41): thin glowing frame with a light running slowly around it, only while connected
            Box(Modifier.fillMaxSize().connectedGlowFrame(isRunning, decorOn, innerPadding.calculateTopPadding())) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        // No bottom padding: the lists run behind the floating bottom bar.
                        .padding(
                            start = innerPadding.calculateStartPadding(layoutDirection),
                            top = innerPadding.calculateTopPadding(),
                            end = innerPadding.calculateEndPadding(layoutDirection)
                        )
                ) {
                    if (groups.size > 1) {
                        GroupTabBar(
                            groups = groups,
                            selectedTabIndex = pagerState.currentPage.coerceIn(0, groups.lastIndex),
                            mainViewModel = mainViewModel,
                            onTabClick = { targetIndex ->
                                scope.launch {
                                    pagerState.navigateToPageOptimized(
                                        targetPage = targetIndex,
                                        animateAdjacentPage = true
                                    )
                                }
                            }
                        )
                    }
                    if (groups.isEmpty()) {
                        com.v2ray.ang.ui.mobile.compose.MyVpnCard(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            androidx.compose.material3.Text(
                                stringResource(com.v2ray.ang.R.string.myvpn_no_servers),
                                color = com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette.current.sub
                            )
                        }
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            userScrollEnabled = true,
                            beyondViewportPageCount = 1,
                            key = { page -> groups.getOrNull(page)?.id ?: "group-page-$page" }
                        ) { page ->
                            val group = groups.getOrNull(page) ?: return@HorizontalPager

                            GroupPagerPage(
                                groupId = group.id,
                                mainViewModel = mainViewModel,
                                selectedGuid = selectedGuid,
                                locateTarget = uiState.locateTarget,
                                doubleColumnDisplay = doubleColumnDisplay,
                                searchQuery = searchQuery,
                                onSelectServer = { guid -> onAction(MainAction.SelectServer(guid)) },
                                onEditServer = { guid, profile -> onAction(MainAction.EditServer(guid, profile)) },
                                onShareServer = { guid, profile ->
                                    shareTarget = Triple(guid, profile, false)
                                },
                                onMoreServer = { guid, profile ->
                                    shareTarget = Triple(guid, profile, true)
                                },
                                onRemoveServer = removeServer,
                                onTestServer = { guid -> onAction(MainAction.TestServer(guid)) },
                                contentPadding = PaddingValues(
                                    start = 0.dp,
                                    top = 0.dp,
                                    end = 0.dp,
                                    bottom = bottomBarHeight + 56.dp
                                ),
                                favoritesOnly = favoritesOnly,
                                readyOnly = readyOnly,
                                header = {
                                    HomeHeader(
                                        group = group,
                                        mainViewModel = mainViewModel,
                                        favoritesOnly = favoritesOnly,
                                        readyOnly = readyOnly,
                                        searchQuery = searchQuery,
                                        recent = recent,
                                        sortedFastest = sortedFastest,
                                        onAction = onAction,
                                        onToggleFavorites = { favoritesOnly = !favoritesOnly },
                                        onToggleReady = { readyOnly = !readyOnly },
                                    )
                                }
                            )
                        }
                    }
                }
                // My VPN: floating connect bar (power = selected server, ⚡ = smart connect)
                val selectedProfile = remember(selectedGuid, groups) {
                    selectedGuid?.let { com.v2ray.ang.handler.MmkvManager.decodeServerConfig(it) }
                }
                val selectedPing = remember(selectedGuid, isRunning, uiState.isTesting, uiState.status, groups) {
                    val tested = (uiState.status as? com.v2ray.ang.ui.mobile.main.MainStatus.ConnectionTest)?.result?.delayMillis
                    if (tested != null && tested > 0L) tested
                    else selectedGuid?.let { com.v2ray.ang.handler.MmkvManager.decodeServerAffiliationInfo(it)?.testDelayMillis } ?: 0L
                }
                val serverFlag = remember(selectedProfile) { com.v2ray.ang.handler.ServerFlag.flagOf(selectedProfile?.remarks) }
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .onSizeChanged { bottomBarHeightPx = it.height },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (com.v2ray.ang.handler.ServerName.shouldSuggestFastest(isRunning, uiState.smartPhase != null, selectedPing)) {
                        SwitchFastestCapsule(onClick = { onAction(MainAction.SmartConnect) }, modifier = Modifier.padding(bottom = 2.dp))
                    }
                    MyVpnConnectBar(
                        isRunning = isRunning,
                        connecting = uiState.connecting,
                        smartPhase = uiState.smartPhase,
                        progressText = (uiState.status as? com.v2ray.ang.ui.mobile.main.MainStatus.TestProgress)?.let { displayText },
                        serverTitle = selectedProfile?.let { com.v2ray.ang.handler.ServerName.display(it.remarks) },
                        hasSelection = !selectedGuid.isNullOrEmpty(),
                        pingMillis = selectedPing,
                        flag = uiState.connectedFlag ?: serverFlag,
                        live = live,
                        showSmartButton = uiState.showSmartButton,
                        shimmer = isRunning && decorOn,
                        onAction = onAction,
                        onPowerLongPress = { android.widget.Toast.makeText(context, com.v2ray.ang.R.string.myvpn_power_hint, android.widget.Toast.LENGTH_LONG).show() },
                        onBoltLongPress = { android.widget.Toast.makeText(context, com.v2ray.ang.R.string.myvpn_bolt_hint, android.widget.Toast.LENGTH_LONG).show() },
                        onPowerBounds = { powerBounds = it },
                        onBoltBounds = { boltBounds = it },
                    )
                }
                // #8 (3): first-launch coach marks
                // 1.0.2 (#36): one tip at a time with a pointer at its own button
                if (!coachShown && powerBounds != null) {
                    CoachMarksOverlay(
                        powerBounds = powerBounds,
                        boltBounds = if (uiState.showSmartButton) boltBounds else null,
                        onDismiss = { coachShown = true }
                    )
                }
            }
            }
        }
    }

    // #11f: failure sheet
    val failure = uiState.failureMessage
    if (failure != null) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { onAction(MainAction.DismissFailure) },
            containerColor = if (isDarkTheme) androidx.compose.ui.graphics.Color(0xFF1C1C46) else androidx.compose.ui.graphics.Color(0xFFF7FBFF),
        ) {
            FailureSheetContent(
                message = failure,
                onSmartConnect = {
                    onAction(MainAction.DismissFailure)
                    onAction(MainAction.SmartConnect)
                },
                onClose = { onAction(MainAction.DismissFailure) }
            )
        }
    }
}

private const val KEY_CONNECTED_SINCE = "myvpn_connected_since"

/** Scrolling header of every subscription page: the three glass cards (#12), recents (#11c), title. */
@Composable
private fun HomeHeader(
    group: com.v2ray.ang.dto.GroupMapItem,
    mainViewModel: MainViewModel,
    favoritesOnly: Boolean,
    readyOnly: Boolean,
    searchQuery: String,
    recent: List<RecentServerUi>,
    sortedFastest: Boolean,
    onAction: (MainAction) -> Unit,
    onToggleFavorites: () -> Unit,
    onToggleReady: () -> Unit,
) {
    val p = com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette.current
    val serverFlow = remember(group.id, mainViewModel) { mainViewModel.serversForGroup(group.id) }
    val servers by serverFlow.collectAsStateWithLifecycle()
    val gem = remember(group.id, group.remarks) {
        val url = if (group.id.isEmpty()) null else com.v2ray.ang.handler.MmkvManager.decodeSubscription(group.id)?.url
        com.v2ray.ang.handler.SubBrand.gemOf(url, group.remarks)
    }
    Column(Modifier.padding(horizontal = 3.dp)) {
        SubscriptionInfoCard(
            title = group.remarks,
            gem = gem,
            serverCount = servers.size,
            lastUpdated = group.lastUpdated,
            showUpdated = group.id.isNotEmpty(),
        )
        HomeChipsCard(
            favoritesActive = favoritesOnly,
            readyActive = readyOnly,
            onAction = onAction,
            onToggleFavorites = onToggleFavorites,
            onToggleReady = onToggleReady,
        )
        // 1.0.2 (#31): the search box was removed from home
        RecentConnectionsRow(items = recent, onClick = { onAction(MainAction.ConnectRecent(it)) })
        androidx.compose.foundation.layout.Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            com.v2ray.ang.ui.mobile.compose.SectionTitle(stringResource(com.v2ray.ang.R.string.myvpn_servers))
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            if (sortedFastest) androidx.compose.material3.Text(stringResource(com.v2ray.ang.R.string.myvpn_sorted_fastest), color = p.sub, fontSize = 12.sp)
        }
    }
}
