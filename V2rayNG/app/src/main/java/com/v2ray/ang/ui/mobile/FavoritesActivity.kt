package com.v2ray.ang.ui.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.core.LauncherManager
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.handler.AngConfigManager
import com.v2ray.ang.handler.Favorites
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.FavoriteStar
import com.v2ray.ang.ui.mobile.compose.LocalMyVpnPalette
import com.v2ray.ang.ui.mobile.compose.MyVpnCard
import com.v2ray.ang.ui.mobile.compose.MyVpnCardShape
import com.v2ray.ang.ui.mobile.compose.NavigationBarsBottomPadding
import com.v2ray.ang.ui.mobile.compose.PingPill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** My VPN: starred servers. Tap to select (applies right away when connected). */
class FavoritesActivity : BaseComponentActivity() {

    private data class FavRow(val guid: String, val profile: ProfileItem, val delay: Long, val description: String)

    @Composable
    override fun ScreenContent() {
        val p = LocalMyVpnPalette.current
        val favorites by Favorites.state.collectAsStateWithLifecycle()
        var rows by remember { mutableStateOf<List<FavRow>>(emptyList()) }
        var selected by remember { mutableStateOf(MmkvManager.getSelectServer()) }

        LaunchedEffect(favorites) {
            rows = withContext(Dispatchers.IO) {
                Favorites.favoriteGuids().mapNotNull { guid ->
                    val profile = MmkvManager.decodeServerConfig(guid) ?: return@mapNotNull null
                    FavRow(
                        guid, profile,
                        MmkvManager.decodeServerAffiliationInfo(guid)?.testDelayMillis ?: 0L,
                        profile.description?.takeIf { it.isNotBlank() } ?: AngConfigManager.generateDescription(profile)
                    )
                }
            }
        }
        LaunchedEffect(Unit) { Favorites.load() }

        Scaffold(
            contentWindowInsets = WindowInsets(0),
            topBar = { AppTopBar(title = stringResource(R.string.myvpn_favorites_title), onBackClick = { finish() }) }
        ) { padding ->
            LazyColumn(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = NavigationBarsBottomPadding()
            ) {
                item {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                        Text(stringResource(R.string.myvpn_favorites_hint), color = p.sub, fontSize = 13.sp)
                        Text(stringResource(R.string.myvpn_favorites_smart), color = p.sub, fontSize = 13.sp)
                    }
                }
                if (rows.isEmpty()) {
                    item {
                        MyVpnCard(Modifier.padding(14.dp)) {
                            Text(stringResource(R.string.myvpn_favorites_empty), color = p.fg, fontSize = 15.sp)
                        }
                    }
                }
                items(rows, key = { it.guid }) { row ->
                    val isSelected = row.guid == selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                            .clip(MyVpnCardShape)
                            .background(p.card)
                            .then(if (isSelected) Modifier.border(1.5.dp, p.accent1.copy(alpha = 0.8f), MyVpnCardShape) else Modifier)
                            .clickable {
                                if (row.guid != selected) {
                                    MmkvManager.setSelectServer(row.guid)
                                    selected = row.guid
                                    // Restarts only when the VPN is running, so the new server applies at once.
                                    LauncherManager.restartService(this@FavoritesActivity)
                                }
                            }
                            .padding(vertical = 10.dp),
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
                            Text(row.profile.remarks, color = p.fg, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(row.description, color = p.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        PingPill(row.delay)
                        FavoriteStar(true, onClick = { Favorites.toggle(row.profile) })
                        Spacer(Modifier.width(4.dp))
                    }
                }
                item { Spacer(Modifier.height(PaddingValues(12.dp).calculateTopPadding())) }
            }
        }
    }
}
