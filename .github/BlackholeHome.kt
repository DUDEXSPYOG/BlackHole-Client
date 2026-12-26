package com.movtery.zalithlauncher.ui.screens.content

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.ui.guide.GuideKeys
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel
import kotlinx.coroutines.delay

private var startupShown = false
private val Panel = Color(0xFF15161B)
private val Line = Color(0xFF353842)
private val Grey = Color(0xFFA4A7B0)

/** Blackhole Client home screen. Added by DUDEXSPYOG's unofficial modified version. */
@Composable
fun BlackholeHome(
    backStackViewModel: ScreenBackStackViewModel,
    navigateToVersions: (Version) -> Unit,
    onLaunchGame: (Version?) -> Unit,
    onQuickPlayServer: (Version?, String) -> Unit,
    onOpenLink: (String) -> Unit,
    startGuideOnce: (GuideKeys.Keys) -> Unit,
) {
    val version by VersionsManager.currentVersion.collectAsStateWithLifecycle()
    val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()

    val toAccounts: () -> Unit = {
        backStackViewModel.mainScreen.navigateTo(
            screenKey = NestedNavKey.AccountManager(FirstLoginMenu.NONE),
            useClassEquality = true
        )
    }
    val toVersions: () -> Unit = {
        backStackViewModel.mainScreen.removeAndNavigateTo(
            remove = NestedNavKey.VersionSettings::class,
            screenKey = NormalNavKey.VersionsManager
        )
    }
    val toSettings: () -> Unit = {
        backStackViewModel.mainScreen.removeAndNavigateTo(
            removes = backStackViewModel.clearBeforeNavKeys,
            screenKey = backStackViewModel.settingsScreen
        )
    }
    val toControls: () -> Unit = {
        backStackViewModel.settingsScreen.navigateTo(NormalNavKey.Settings.ControlManager)
        toSettings()
    }
    var page by rememberSaveable { mutableStateOf("HOME") }
    BackHandler(enabled = page != "HOME") { page = "HOME" }

    var showStartup by remember { mutableStateOf(!startupShown) }
    LaunchedEffect(Unit) {
        if (showStartup) {
            delay(2500)
            startupShown = true
            showStartup = false
        }
    }
    if (showStartup) {
        Column(
            modifier = Modifier.fillMaxSize().background(Color.Black),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                modifier = Modifier.size(140.dp),
                painter = painterResource(R.drawable.bh_fg),
                contentDescription = null
            )
            Text("BLACKHOLE LAUNCHER", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Unofficial Modified Version", color = Grey, fontSize = 14.sp)
        }
        return
    }

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF050507))) {
        Column(modifier = Modifier.width(72.dp).fillMaxHeight().background(Panel)) {
            NavItem("HOME", R.drawable.ic_home_filled, selected = page == "HOME") { page = "HOME" }
            NavItem("MODS", R.drawable.ic_build_filled, selected = page == "MODS") { page = "MODS" }
            NavItem("CONTROLS", R.drawable.ic_videogame_asset_outlined, onClick = toControls)
            NavItem("SETTINGS", R.drawable.ic_settings_filled, selected = page == "SETTINGS") { page = "SETTINGS" }
            NavItem("ACCOUNTS", R.drawable.ic_group_filled, selected = page == "ACCOUNTS") { page = "ACCOUNTS" }
        }

        if (page != "HOME") {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (page) {
                    "MODS" -> BlackholeMods(
                        version = version,
                        onSetupVersion = { backStackViewModel.navigateToDownload() }
                    )
                    "SETTINGS" -> BlackholeSettings(version, onEditControls = toControls, onMore = toSettings)
                    else -> BlackholeAccounts(onManage = toAccounts)
                }
            }
        } else Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Image(
                    modifier = Modifier.fillMaxSize(),
                    painter = painterResource(R.drawable.bh_home),
                    contentDescription = null,
                    contentScale = ContentScale.Crop
                )

                Column(modifier = Modifier.padding(start = 20.dp, top = 14.dp)) {
                    Text("BLACKHOLE CLIENT", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("MOBILE JAVA EDITION", color = Grey, fontSize = 12.sp)
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    InfoCard(
                        modifier = Modifier.weight(1f),
                        label = "PERFORMANCE",
                        value = "FPS SETTINGS",
                        detail = "RAM, renderer and resolution scale",
                        onClick = { page = "SETTINGS" }
                    )
                    InfoCard(
                        modifier = Modifier.weight(1f),
                        label = "VERSION & ENGINE",
                        value = version?.getVersionName() ?: "NO VERSION",
                        detail = version?.takeIf { it.isValid() }?.getVersionSummary() ?: "Tap to install",
                        onClick = toVersions
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(Panel)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = if (version == null) "Install a version to start" else "Ready to launch",
                    color = Grey,
                    fontSize = 13.sp
                )
                Text(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .border(BorderStroke(1.dp, Line), RoundedCornerShape(9.dp))
                        .clickable(onClick = toVersions)
                        .width(180.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    text = (version?.getVersionName() ?: "Versions") + "  \u25BE",
                    color = Color.White,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .width(150.dp)
                        .height(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF4F6FA))
                        .clickable { onLaunchGame(null) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("PLAY", color = Color(0xFF101014), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Account name shown at the right of the top bar on the home screen */
@Composable
fun BlackholeAccountChip(onClick: () -> Unit) {
    val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Panel)
            .border(BorderStroke(1.dp, Line), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val current: Account? = account
        if (current != null) PlayerFace(account = current, avatarSize = 22.dp)
        Text(current?.username ?: "Add account", color = Color.White, fontSize = 13.sp)
    }
}

@Composable
private fun ColumnScope.NavItem(
    label: String,
    icon: Int,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFF24262E) else Color.Transparent)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            modifier = Modifier.size(22.dp),
            painter = painterResource(icon),
            contentDescription = label,
            tint = if (selected) Color.White else Grey
        )
        Text(label, color = if (selected) Color.White else Grey, fontSize = 9.sp, maxLines = 1)
    }
}

@Composable
private fun InfoCard(
    modifier: Modifier,
    label: String,
    value: String,
    detail: String,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xB820222A))
            .border(BorderStroke(1.dp, Color(0xFF4A4D58)), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Text(label, color = Grey, fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(detail, color = Grey, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
