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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import com.movtery.zalithlauncher.setting.GameSettings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
    val toSettings: () -> Unit = {
        backStackViewModel.mainScreen.removeAndNavigateTo(
            removes = backStackViewModel.clearBeforeNavKeys,
            screenKey = backStackViewModel.settingsScreen
        )
    }
    var page by rememberSaveable { mutableStateOf("HOME") }
    BackHandler(enabled = page != "HOME") { page = "HOME" }

    val context = LocalContext.current
    remember { BlackholeAccent.load(context) }
    var picking by remember { mutableStateOf(false) }
    var showLogs by remember { mutableStateOf(false) }
    val freeSpace = remember { "%.1f GB free".format(context.filesDir.usableSpace / 1073741824.0) }
    val toOptions: (NormalNavKey.Settings) -> Unit = {
        backStackViewModel.settingsScreen.navigateTo(it)
        toSettings()
    }

    if (picking) BlackholeVersionDialog { picking = false }
    BlackholeInstallDialog()
    if (showLogs) LogDialog(version) { showLogs = false }

    Row(modifier = Modifier.fillMaxSize().background(Color(0xFF050507))) {
        Column(modifier = Modifier.width(72.dp).fillMaxHeight().background(Panel)) {
            NavItem("HOME", R.drawable.ic_home_filled, selected = page == "HOME") { page = "HOME" }
            NavItem("MODS", R.drawable.ic_build_filled, selected = page == "MODS") { page = "MODS" }
            NavItem("CONTROLS", R.drawable.ic_videogame_asset_outlined, selected = page == "CONTROLS") { page = "CONTROLS" }
            NavItem("SETTINGS", R.drawable.ic_settings_filled, selected = page == "SETTINGS") { page = "SETTINGS" }
            NavItem("ACCOUNTS", R.drawable.ic_group_filled, selected = page == "ACCOUNTS") { page = "ACCOUNTS" }
        }

        if (page != "HOME") {
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (page) {
                    "MODS" -> BlackholeMods(
                        version = version,
                        onSetupVersion = { picking = true }
                    )
                    "SETTINGS" -> BlackholeSettings(version, onOpen = toOptions)
                    "CONTROLS" -> BlackholeControls()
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

                // the title sits on the right so it does not cover the black hole
                Column(
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 20.dp, top = 12.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text("BLACKHOLE CLIENT", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("MOBILE JAVA EDITION", color = Grey, fontSize = 12.sp)
                    Text("Unofficial Modified Version", color = Grey, fontSize = 10.sp)
                    ProfileBanner()
                }

                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ServersButton { onQuickPlayServer(version, it) }
                    CrashHelper(version)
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
                        value = "BLACKHOLE BOOST",
                        detail = "One tap FPS setup",
                        onClick = { page = "SETTINGS" }
                    )
                    InfoCard(
                        modifier = Modifier.weight(1f),
                        label = "VERSION & ENGINE",
                        value = version?.getVersionName() ?: "NO VERSION",
                        detail = version?.takeIf { it.isValid() }?.getVersionSummary() ?: "Tap to install",
                        onClick = { picking = true }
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
                Column(modifier = Modifier.weight(1f)) {
                    val ready = if (version == null) "Install a version to start" else "Ready to launch"
                    Text("$ready  \u2022  Storage: $freeSpace", color = Grey, fontSize = 12.sp, maxLines = 1)
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        BarLink("CUSTOM CONTROLS") { page = "CONTROLS" }
                        BarLink("LOGS") { showLogs = true }
                    }
                }
                Text(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .border(BorderStroke(1.dp, Line), RoundedCornerShape(9.dp))
                        .clickable { picking = true }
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
                        .background(BlackholeAccent.color)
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
        val ram = GameSettings.ramAllocation.state
        if (ram != null) Text("RAM: $ram MB", color = Grey, fontSize = 10.sp)
    }
}

/** Logo and name at the left of the top bar */
@Composable
fun BlackholeTitle() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Image(painterResource(R.drawable.bh_fg), null, Modifier.size(30.dp))
        Text("BLACKHOLE CLIENT", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(
            "MOBILE", color = Grey, fontSize = 9.sp,
            modifier = Modifier
                .border(BorderStroke(1.dp, Line), RoundedCornerShape(5.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun BarLink(text: String, onClick: () -> Unit) {
    Text(text, color = Grey, fontSize = 11.sp, modifier = Modifier.clickable(onClick = onClick).padding(vertical = 4.dp))
}

/** The last lines of the game log of the selected version */
@Composable
private fun LogDialog(version: Version?, onClose: () -> Unit) {
    val text = remember(version) {
        runCatching { version?.getLatestLog()?.readLines()?.takeLast(120)?.joinToString("\n") }.getOrNull()
    }
    Dialog(onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Panel)
                .padding(14.dp)
                .verticalScroll(rememberScrollState())
        ) {
            BarLink("CLOSE", onClose)
            Text(text ?: "No log yet. Play the game once.", color = Color.White, fontSize = 9.sp)
        }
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
            .drawBehind {
                // white bar at the left of the selected item
                if (selected) drawRect(Color.White, size = Size(3.dp.toPx(), size.height))
            }
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            modifier = Modifier.size(22.dp),
            painter = painterResource(icon),
            contentDescription = label,
            tint = if (selected) BlackholeAccent.color else Grey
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
