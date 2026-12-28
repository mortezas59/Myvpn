package com.v2ray.ang.ui.mobile.main.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.v2ray.ang.R
import com.v2ray.ang.ui.mobile.compose.AppDivider
import com.v2ray.ang.ui.mobile.compose.LocalDarkTheme
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar

enum class MainDestination(@DrawableRes val iconRes: Int, @StringRes val labelRes: Int) {
    Subscriptions(R.drawable.ic_subscriptions_24dp, R.string.title_sub_setting),
    PerAppProxy(R.drawable.ic_per_apps_24dp, R.string.per_app_proxy_settings),
    Routing(R.drawable.ic_routing_24dp, R.string.routing_settings_title),
    UserAssets(R.drawable.ic_file_24dp, R.string.title_user_asset_setting),
    Settings(R.drawable.ic_settings_24dp, R.string.title_settings),
    Promotion(R.drawable.ic_promotion_24dp, R.string.title_pref_promotion),
    Logcat(R.drawable.ic_logcat_24dp, R.string.title_logcat),
    ErrorReport(R.drawable.ic_logcat_24dp, R.string.title_error_report),
    CheckUpdate(R.drawable.ic_check_update_24dp, R.string.update_check_for_update),
    BackupRestore(R.drawable.ic_restore_24dp, R.string.title_configuration_backup_restore),
    About(R.drawable.ic_about_24dp, R.string.title_about),
    Reports(R.drawable.ic_logcat_24dp, R.string.myvpn_reports_title),
    Favorites(R.drawable.ic_star_24dp, R.string.myvpn_menu_favorites),
    IpTest(R.drawable.ic_ip_24dp, R.string.myvpn_menu_ip_test),
    GeneralSettings(R.drawable.ic_settings_24dp, R.string.myvpn_menu_general_settings)
}

/** My VPN v3 drawer (mobile): everything lives here now (no bottom tabs), in the user's order. */
internal val myVpnPrimaryDrawerItems = listOf(
    MainDestination.Subscriptions,
    MainDestination.Favorites,
    MainDestination.IpTest,
    MainDestination.PerAppProxy,
    MainDestination.GeneralSettings,
)

internal val myVpnDrawerItems = myVpnPrimaryDrawerItems + listOf(
    MainDestination.Reports,
    MainDestination.BackupRestore,
    MainDestination.About
)

/** Pure: label of a drawer row in the My VPN menu (a few rows use the menu's own wording). */
internal fun myVpnDrawerLabel(item: MainDestination): Int = when (item) {
    MainDestination.Reports -> R.string.myvpn_menu_reports
    MainDestination.About -> R.string.myvpn_menu_about
    MainDestination.Subscriptions -> R.string.myvpn_menu_subscriptions
    MainDestination.BackupRestore -> R.string.myvpn_menu_backup
    MainDestination.PerAppProxy -> R.string.myvpn_menu_per_app
    else -> item.labelRes
}

internal val primaryDrawerItems = listOf(
    MainDestination.Subscriptions,
    MainDestination.PerAppProxy,
    MainDestination.Routing,
    MainDestination.UserAssets,
    MainDestination.Settings
)

internal val drawerItems = primaryDrawerItems + listOf(
    MainDestination.Promotion,
    MainDestination.Logcat,
    MainDestination.ErrorReport,
    MainDestination.CheckUpdate,
    MainDestination.BackupRestore,
    MainDestination.About
)

@Composable
fun MainDrawerContent(drawerState: DrawerState, onNavigate: (MainDestination) -> Unit) {
    val drawerScrollState = rememberScrollState()
    val p = com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette.current

    ModalDrawerSheet(
        drawerState = drawerState,
        modifier = Modifier.fillMaxWidth(0.78f),
        drawerContainerColor = p.bg1
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(drawerScrollState)
                .verticalScrollbar(drawerScrollState)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(R.mipmap.ic_launcher),
                    contentDescription = null,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
                )
                androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
                com.v2ray.ang.ui.mobile.compose.MyVpnWordmark(fontSize = 26.sp, showIcon = false)
            }
            myVpnDrawerItems.forEachIndexed { index, item ->
                if (index == myVpnPrimaryDrawerItems.size) AppDivider(Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                NavigationDrawerItem(
                    label = { Text(stringResource(myVpnDrawerLabel(item)), fontWeight = FontWeight.Medium) },
                    selected = false,
                    onClick = { onNavigate(item) },
                    icon = { Icon(painterResource(item.iconRes), contentDescription = null, tint = p.accent1) },
                    // v3: chevron shows the row opens a screen (auto-mirrored: points left in Persian)
                    badge = { Icon(painterResource(R.drawable.ic_chevron_forward_24dp), contentDescription = null, tint = p.sub) },
                    colors = NavigationDrawerItemDefaults.colors(unselectedTextColor = p.fg),
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
            }
        }
    }
}
