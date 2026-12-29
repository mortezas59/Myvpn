package com.v2ray.ang.ui.mobile.main

import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.LauncherManager
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.enums.PermissionType
import com.v2ray.ang.extension.toast
import com.v2ray.ang.handler.SettingsChangeManager
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.helper.QRCodeScanContract
import com.v2ray.ang.ui.mobile.AboutActivity
import com.v2ray.ang.ui.mobile.BackupActivity
import com.v2ray.ang.ui.mobile.CheckUpdateActivity
import com.v2ray.ang.ui.mobile.LogcatActivity
import com.v2ray.ang.ui.mobile.PerAppProxyActivity
import com.v2ray.ang.ui.mobile.RoutingSettingActivity
import com.v2ray.ang.ui.mobile.SettingsActivity
import com.v2ray.ang.ui.mobile.SubSettingActivity
import com.v2ray.ang.ui.mobile.UserAssetActivity
import com.v2ray.ang.ui.mobile.base.HelperBaseComponentActivity
import com.v2ray.ang.ui.mobile.main.component.MainDestination
import com.v2ray.ang.ui.mobile.main.component.MainScreen
import com.v2ray.ang.ui.mobile.server.ProfileEditorResult
import com.v2ray.ang.ui.mobile.server.ServerCustomConfigActivity
import com.v2ray.ang.ui.mobile.server.ServerGroupActivity
import com.v2ray.ang.ui.mobile.server.ServerHttpActivity
import com.v2ray.ang.ui.mobile.server.ServerHysteria2Activity
import com.v2ray.ang.ui.mobile.server.ServerMasqueActivity
import com.v2ray.ang.ui.mobile.server.ServerProxyChainActivity
import com.v2ray.ang.ui.mobile.server.ServerShadowsocksActivity
import com.v2ray.ang.ui.mobile.server.ServerSocksActivity
import com.v2ray.ang.ui.mobile.server.ServerTrojanActivity
import com.v2ray.ang.ui.mobile.server.ServerVlessActivity
import com.v2ray.ang.ui.mobile.server.ServerVmessActivity
import com.v2ray.ang.ui.mobile.server.ServerWireguardActivity
import com.v2ray.ang.util.Base64Util
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.Utils
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope

open class MainActivity : HelperBaseComponentActivity() {

    protected val mainViewModel: MainViewModel by viewModels {
        MainViewModel.Factory(application)
    }

    private val qrScanner = registerForActivityResult(QRCodeScanContract()) { text ->
        if (text != null) mainViewModel.onAction(MainAction.ImportBatchConfig(text))
    }

    private val requestVpnPermission =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == RESULT_OK) startV2Ray()
        }

    private val profileEditorLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode != RESULT_OK) return@registerForActivityResult
            val data = result.data ?: return@registerForActivityResult
            val action = data.getStringExtra(ProfileEditorResult.EXTRA_ACTION)
                ?: return@registerForActivityResult
            if (action != ProfileEditorResult.ACTION_SAVED &&
                action != ProfileEditorResult.ACTION_DELETED
            ) return@registerForActivityResult
            val restartService = data.getBooleanExtra(
                ProfileEditorResult.EXTRA_RESTART_SERVICE, false
            )
            val selectedProfileSaved = action == ProfileEditorResult.ACTION_SAVED &&
                    data.getStringExtra(ProfileEditorResult.EXTRA_GUID) == mainViewModel.uiState.value.selectedGuid
            mainViewModel.onAction(MainAction.RefreshGroups)
            if (restartService || selectedProfileSaved) LauncherManager.restartService(this)
        }

    protected val settingsActivityLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            val restartService = SettingsChangeManager.consumeRestartService()
            val refreshGroups = SettingsChangeManager.consumeSetupGroupTab()
            mainViewModel.refreshUiSettings()
            // My VPN: favourites / selection may have changed on another screen
            com.v2ray.ang.handler.Favorites.load()
            mainViewModel.refreshSelectedGuid()
            if (refreshGroups) mainViewModel.onAction(MainAction.RefreshGroups)
            if (restartService) LauncherManager.restartService(this)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mainViewModel.onAction(MainAction.Initialize)
        if (com.v2ray.ang.handler.DefaultSubscriptions.ensure()) {
            com.v2ray.ang.handler.SubscriptionUpdater.sync(this, forceReschedule = true)
            mainViewModel.onAction(MainAction.RefreshGroups)
            mainViewModel.updateSubscriptionsOnly()
        }

        checkAndRequestPermission(PermissionType.POST_NOTIFICATIONS) {}
        handleRefreshIntent(intent)

        // My VPN
        com.v2ray.ang.handler.Favorites.load()
        com.v2ray.ang.helper.BatteryOptimizationHelper.requestOnFirstLaunch(this)
        lifecycleScope.launch {
            mainViewModel.smartStartRequests.collect {
                // My VPN v3: smart connect also switches the server while connected
                if (mainViewModel.uiState.value.isRunning) {
                    mainViewModel.markExpectedStop()
                    LauncherManager.restartService(this@MainActivity)
                } else requestServiceStart()
            }
        }
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                com.v2ray.ang.handler.AdBlock.updateIfDue(applicationContext)
            } catch (_: Exception) {
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleRefreshIntent(intent)
    }

    private fun handleRefreshIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(AppConfig.EXTRA_REFRESH_AFTER_IMPORT, false) == true) {
            intent.removeExtra(AppConfig.EXTRA_REFRESH_AFTER_IMPORT)
            mainViewModel.onAction(MainAction.RefreshGroups)
        }
    }

    @Composable
    override fun ScreenContent() {
        BackHandler { moveTaskToBack(false) }
        MainContent(mainViewModel, ::handleMainAction, ::navigateTo)
    }

    @Composable
    protected open fun MainContent(
        mainViewModel: MainViewModel,
        onAction: (MainAction) -> Unit,
        onNavigate: (MainDestination) -> Unit
    ) {
        MainScreen(mainViewModel, onAction, onNavigate)
    }

    private fun handleMainAction(action: MainAction) {
        when (action) {
            MainAction.ToggleService -> handleFabAction()
            MainAction.SmartConnect -> handleSmartConnect()
            MainAction.ConnectSelected -> if (!mainViewModel.uiState.value.isRunning) requestServiceStart()
            is MainAction.ConnectRecent -> connectRecent(action.guid)
            MainAction.TestCurrentServer -> handleLayoutTestClick()
            MainAction.ImportQRcode -> qrScanner.launch(Unit)
            MainAction.ImportConfigLocal -> importConfigLocal()
            is MainAction.ImportManually -> importManually(action.type)
            MainAction.RestartService -> LauncherManager.restartServiceOrStart(this, ::requestServiceStart)
            MainAction.LocateSelectedServer -> mainViewModel.triggerLocateSelectedServer()
            MainAction.Exit -> {
                LauncherManager.stopService(this)
                finishAndRemoveTask()
            }

            is MainAction.SelectServer -> setSelectServer(action.guid)
            is MainAction.EditServer -> editServer(action.guid, action.profile)
            else -> mainViewModel.onAction(action)
        }
    }

    private fun navigateTo(destination: MainDestination) {
        val intent = when (destination) {
            MainDestination.Subscriptions -> Intent(this, SubSettingActivity::class.java)
            MainDestination.PerAppProxy -> Intent(this, PerAppProxyActivity::class.java)
            MainDestination.Routing -> Intent(this, RoutingSettingActivity::class.java)
            MainDestination.UserAssets -> Intent(this, UserAssetActivity::class.java)
            MainDestination.Settings -> Intent(this, SettingsActivity::class.java)
            MainDestination.Logcat -> Intent(this, LogcatActivity::class.java)
            MainDestination.CheckUpdate -> Intent(this, CheckUpdateActivity::class.java)
            MainDestination.BackupRestore -> Intent(this, BackupActivity::class.java)
            MainDestination.About -> Intent(this, AboutActivity::class.java)
            MainDestination.ErrorReport -> Intent(this, com.v2ray.ang.ui.mobile.ReportsActivity::class.java)
            MainDestination.Reports -> Intent(this, com.v2ray.ang.ui.mobile.ReportsActivity::class.java)
            MainDestination.Favorites -> Intent(this, com.v2ray.ang.ui.mobile.FavoritesActivity::class.java)
            MainDestination.IpTest -> Intent(this, com.v2ray.ang.ui.mobile.IpTestActivity::class.java)
            MainDestination.GeneralSettings -> Intent(this, com.v2ray.ang.ui.mobile.GeneralSettingsActivity::class.java)
            MainDestination.AdBlock -> Intent(this, com.v2ray.ang.ui.mobile.AdBlockActivity::class.java)
            MainDestination.Promotion -> {
                Utils.openUri(
                    this,
                    "${Base64Util.decode(AppConfig.APP_PROMOTION_URL)}?t=${System.currentTimeMillis()}"
                )
                return
            }
        }
        settingsActivityLauncher.launch(intent)
    }

    /** My VPN v3: lightning button = smart connect (tap again to cancel). */
    private fun handleSmartConnect() {
        // My VPN 1.0.1 (#6): no internet -> do not even try
        if (!mainViewModel.isSmartConnecting && noInternetBlocks()) return
        mainViewModel.smartConnect()
    }

    /** My VPN 1.0.1 (#6): true (and a message) when a connect must not start because there is no internet. */
    private fun noInternetBlocks(): Boolean {
        val block = com.v2ray.ang.handler.ConnectGuard.blockConnect(
            isRunning = mainViewModel.uiState.value.isRunning,
            hasInternet = com.v2ray.ang.handler.ConnectGuard.hasInternet(this)
        )
        if (block) toast(R.string.myvpn_no_internet)
        return block
    }

    /** My VPN 1.0.1 (#11c): one tap on a recent server selects it and connects. */
    private fun connectRecent(guid: String) {
        if (noInternetBlocks()) return
        val running = mainViewModel.uiState.value.isRunning
        if (guid != mainViewModel.uiState.value.selectedGuid) {
            mainViewModel.updateSelectedGuid(guid)
            if (running) {
                mainViewModel.markExpectedStop()
                LauncherManager.restartService(this)
            }
        }
        if (!running) requestServiceStart()
    }

    /**
     * My VPN #75: the ONE smart button. Connected / connecting / smart-testing -> stop it; otherwise the
     * selected server is connected, and with no server selected smart connect picks the best one (that
     * server then becomes the selected one and is shown in the list).
     */
    private fun handleFabAction() {
        val state = mainViewModel.uiState.value
        when (com.v2ray.ang.handler.SmartButton.tapAction(
            isRunning = state.isRunning,
            isSmartConnecting = mainViewModel.isSmartConnecting,
            connecting = state.connecting,
            selectedGuid = state.selectedGuid
        )) {
            com.v2ray.ang.handler.SmartButton.TapAction.CANCEL_SMART -> mainViewModel.cancelSmartConnect()
            com.v2ray.ang.handler.SmartButton.TapAction.DISCONNECT -> {
                mainViewModel.markExpectedStop()
                LauncherManager.stopService(this)
            }
            com.v2ray.ang.handler.SmartButton.TapAction.STOP_CONNECTING -> {
                mainViewModel.setConnecting(false)
                mainViewModel.markExpectedStop()
                LauncherManager.stopService(this)
            }
            com.v2ray.ang.handler.SmartButton.TapAction.CONNECT_SELECTED -> if (!noInternetBlocks()) requestServiceStart()
            com.v2ray.ang.handler.SmartButton.TapAction.SMART_CONNECT -> handleSmartConnect()
        }
    }

    private fun requestServiceStart() {
        if (!SettingsManager.isVpnMode()) {
            startV2Ray()
            return
        }
        val intent = VpnService.prepare(this)
        if (intent == null) startV2Ray() else requestVpnPermission.launch(intent)
    }

    private fun handleLayoutTestClick() {
        if (mainViewModel.uiState.value.isRunning) {
            mainViewModel.testCurrentServerRealPing()
        }
    }

    private fun startV2Ray() {
        if (mainViewModel.uiState.value.selectedGuid.isNullOrEmpty()) {
            toast(R.string.myvpn_pick_server_hint)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN
        ) {
            checkAndRequestPermission(PermissionType.ACCESS_LOCAL_NETWORK) {}
        }
        mainViewModel.setConnecting(true)
        LauncherManager.startService(this)
    }

    private fun importManually(createConfigType: Int) {
        val intent = when (createConfigType) {
            EConfigType.POLICYGROUP.value -> Intent(this, ServerGroupActivity::class.java)
            EConfigType.PROXYCHAIN.value -> Intent(this, ServerProxyChainActivity::class.java)
            EConfigType.VMESS.value -> Intent(this, ServerVmessActivity::class.java)
            EConfigType.VLESS.value -> Intent(this, ServerVlessActivity::class.java)
            EConfigType.SHADOWSOCKS.value -> Intent(this, ServerShadowsocksActivity::class.java)
            EConfigType.SOCKS.value -> Intent(this, ServerSocksActivity::class.java)
            EConfigType.HTTP.value -> Intent(this, ServerHttpActivity::class.java)
            EConfigType.TROJAN.value -> Intent(this, ServerTrojanActivity::class.java)
            EConfigType.WIREGUARD.value -> Intent(this, ServerWireguardActivity::class.java)
            EConfigType.HYSTERIA2.value -> Intent(this, ServerHysteria2Activity::class.java)
            EConfigType.MASQUE.value -> Intent(this, ServerMasqueActivity::class.java)
            else -> Intent(this, ServerHttpActivity::class.java).apply {
                putExtra("createConfigType", createConfigType)
            }
        }.apply {
            putExtra("subscriptionId", mainViewModel.uiState.value.selectedGroupId)
        }
        profileEditorLauncher.launch(intent)
    }

    private fun importConfigLocal() {
        launchFileChooser { uri ->
            if (uri == null) return@launchFileChooser
            try {
                contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                    mainViewModel.onAction(MainAction.ImportBatchConfig(reader.readText()))
                }
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Failed to read content from URI", e)
            }
        }
    }

    private fun editServer(guid: String, profile: ProfileItem) {
        val activityClass = when (profile.configType) {
            EConfigType.CUSTOM, EConfigType.CUSTOM_OUTBOUND -> ServerCustomConfigActivity::class.java
            EConfigType.POLICYGROUP -> ServerGroupActivity::class.java
            EConfigType.PROXYCHAIN -> ServerProxyChainActivity::class.java
            EConfigType.VMESS -> ServerVmessActivity::class.java
            EConfigType.VLESS -> ServerVlessActivity::class.java
            EConfigType.SHADOWSOCKS -> ServerShadowsocksActivity::class.java
            EConfigType.SOCKS -> ServerSocksActivity::class.java
            EConfigType.HTTP -> ServerHttpActivity::class.java
            EConfigType.TROJAN -> ServerTrojanActivity::class.java
            EConfigType.WIREGUARD -> ServerWireguardActivity::class.java
            EConfigType.HYSTERIA2 -> ServerHysteria2Activity::class.java
            EConfigType.MASQUE -> ServerMasqueActivity::class.java
            else -> ServerHttpActivity::class.java
        }
        val intent = Intent(this, activityClass).apply {
            putExtra("guid", guid)
            putExtra("isRunning", mainViewModel.uiState.value.isRunning)
            putExtra("createConfigType", profile.configType.value)
            putExtra("subscriptionId", mainViewModel.uiState.value.selectedGroupId)
        }
        profileEditorLauncher.launch(intent)
    }

    private fun setSelectServer(guid: String) {
        val state = mainViewModel.uiState.value
        // My VPN #75: tapping the selected server again (while not connected) un-selects it
        when (com.v2ray.ang.handler.SmartButton.selectAction(
            tappedGuid = guid,
            selectedGuid = state.selectedGuid,
            isRunning = state.isRunning,
            isSmartConnecting = mainViewModel.isSmartConnecting,
            connecting = state.connecting
        )) {
            com.v2ray.ang.handler.SmartButton.SelectAction.SELECT -> {
                mainViewModel.updateSelectedGuid(guid)
                if (mainViewModel.uiState.value.isRunning) mainViewModel.markExpectedStop()
                LauncherManager.restartService(this)
            }
            com.v2ray.ang.handler.SmartButton.SelectAction.UNSELECT -> mainViewModel.clearSelectedGuid()
            com.v2ray.ang.handler.SmartButton.SelectAction.NONE -> Unit
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BUTTON_B) {
            moveTaskToBack(false)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
