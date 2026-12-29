package com.v2ray.ang.ui.mobile.main.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.handler.ServerName
import com.v2ray.ang.ui.mobile.compose.GlassDivider
import com.v2ray.ang.ui.mobile.compose.GlassGroup
import com.v2ray.ang.ui.mobile.compose.GlassRow
import com.v2ray.ang.ui.mobile.compose.IconTint
import com.v2ray.ang.ui.mobile.compose.LocalDarkTheme
import com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette
import com.v2ray.ang.ui.mobile.compose.MyVpnWordmark
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import kotlinx.coroutines.delay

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
    GeneralSettings(R.drawable.ic_settings_24dp, R.string.myvpn_menu_general_settings),
    AdBlock(R.drawable.ic_mv_shield, R.string.myvpn_menu_adblock),
}

/** My VPN 1.0.1 drawer, card «اصلی» (favourites moved to the home «منتخب‌ها» chip, #10). */
internal val myVpnPrimaryDrawerItems = listOf(
    MainDestination.Subscriptions,
    MainDestination.IpTest,
    MainDestination.PerAppProxy,
    MainDestination.GeneralSettings,
)

/** Card «بیشتر» (#22 / #23). */
internal val myVpnMoreDrawerItems = listOf(
    MainDestination.Reports,
    MainDestination.BackupRestore,
    MainDestination.AdBlock,
    MainDestination.About,
)

internal val myVpnDrawerItems = myVpnPrimaryDrawerItems + myVpnMoreDrawerItems

/** Pure: label of a drawer row in the My VPN menu (a few rows use the menu's own wording). */
internal fun myVpnDrawerLabel(item: MainDestination): Int = when (item) {
    MainDestination.Reports -> R.string.myvpn_menu_reports
    MainDestination.About -> R.string.myvpn_menu_about
    MainDestination.Subscriptions -> R.string.myvpn_menu_subscriptions
    MainDestination.BackupRestore -> R.string.myvpn_menu_backup
    MainDestination.PerAppProxy -> R.string.myvpn_menu_per_app
    else -> item.labelRes
}

/** Pure: icon and colour of each drawer row (one colour per item, #22 (3)). */
internal fun myVpnDrawerIcon(item: MainDestination): Pair<Int, List<Color>> = when (item) {
    MainDestination.Subscriptions -> R.drawable.ic_mv_layers to IconTint.Blue
    MainDestination.IpTest -> R.drawable.ic_mv_globe to IconTint.Teal
    MainDestination.PerAppProxy -> R.drawable.ic_mv_apps to IconTint.Purple
    MainDestination.GeneralSettings -> R.drawable.ic_settings_24dp to IconTint.Slate
    MainDestination.Reports -> R.drawable.ic_mv_document to IconTint.Orange
    MainDestination.BackupRestore -> R.drawable.ic_mv_backup_restore to IconTint.Green
    MainDestination.AdBlock -> R.drawable.ic_mv_shield to IconTint.Indigo
    MainDestination.About -> R.drawable.ic_mv_info to IconTint.Pink
    else -> item.iconRes to IconTint.Blue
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

/** Status capsule data for the drawer header (#22 (1)). */
data class DrawerStatus(val connected: Boolean, val label: String?, val connectedSince: Long)

@Composable
fun MainDrawerContent(drawerState: DrawerState, onNavigate: (MainDestination) -> Unit, status: DrawerStatus? = null) {
    val drawerScrollState = rememberScrollState()
    val p = LocalMyVpnPalette.current
    val dark = LocalDarkTheme.current

    ModalDrawerSheet(
        drawerState = drawerState,
        modifier = Modifier.fillMaxWidth(0.80f),
        drawerContainerColor = Color.Transparent,
        drawerShape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 28.dp, bottomEnd = 28.dp)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    if (dark) Brush.verticalGradient(listOf(Color(0xFF14143A), Color(0xFF1A0C36)))
                    else Brush.verticalGradient(listOf(Color(0xFFEAF6FF), Color(0xFFDDEEFF)))
                )
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(drawerScrollState)
                    .verticalScrollbar(drawerScrollState)
                    .padding(bottom = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 36.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // same size as before, now embossed like the About hero (#22 (2))
                    Image(
                        painter = painterResource(R.drawable.myvpn_3d),
                        contentDescription = null,
                        modifier = Modifier.size(96.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    MyVpnWordmark(fontSize = 28.sp, showIcon = false)
                    // 1.0.0 (#67): status capsule removed; (#68) slogan with thin blue lines on both sides
                    Spacer(Modifier.height(8.dp))
                    DrawerSlogan()
                }
                GlassGroup(stringResource(R.string.myvpn_drawer_main), Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp)) {
                    DrawerRows(myVpnPrimaryDrawerItems, onNavigate)
                }
                GlassGroup(stringResource(R.string.myvpn_drawer_more), Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp)) {
                    DrawerRows(myVpnMoreDrawerItems, onNavigate)
                }
            }
        }
    }
}

@Composable
private fun DrawerRows(items: List<MainDestination>, onNavigate: (MainDestination) -> Unit) {
    items.forEachIndexed { index, item ->
        if (index > 0) GlassDivider()
        val (icon, tint) = myVpnDrawerIcon(item)
        GlassRow(
            title = stringResource(myVpnDrawerLabel(item)),
            iconRes = icon,
            tint = tint,
            onClick = { onNavigate(item) },
            standalone = false,
        )
    }
}

/** My VPN 1.0.0 (#68): «وصل به دنیا، رها از مرز», soft secondary colour, short blue gradient lines either side
 * (symmetric gradient, so it looks the same in RTL and LTR). */
@Composable
private fun DrawerSlogan() {
    val p = LocalMyVpnPalette.current
    val blue = Color(0xFF3C8CFF)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.width(34.dp).height(1.5.dp).clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(blue.copy(alpha = 0.45f), blue, blue.copy(alpha = 0.45f))))
        )
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(R.string.myvpn_drawer_slogan),
            color = p.sub,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.width(34.dp).height(1.5.dp).clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(blue.copy(alpha = 0.45f), blue, blue.copy(alpha = 0.45f))))
        )
    }
}
