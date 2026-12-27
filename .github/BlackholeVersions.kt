package com.movtery.zalithlauncher.ui.screens.content

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.addons.modloader.fabriclike.fabric.FabricVersions
import com.movtery.zalithlauncher.game.addons.modloader.forgelike.forge.ForgeVersions
import com.movtery.zalithlauncher.game.addons.modloader.optifine.OptiFineVersions
import com.movtery.zalithlauncher.game.download.game.GameDownloadInfo
import com.movtery.zalithlauncher.game.download.game.GameInstaller
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.game.versioninfo.MinecraftVersions
import com.movtery.zalithlauncher.ui.screens.content.elements.TitleTaskFlowDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.withContext

private val VPanel = Color(0xFF262931)
private val VLine = Color(0xFF454853)
private val VGrey = Color(0xFFB9BCC4)
private val VDark = Color(0xFF14151A)

/** Keeps a running install alive while the user looks at other pages */
object BlackholeInstall {
  private val scope = MainScope()
  var installer by mutableStateOf<GameInstaller?>(null)
    private set
  var message by mutableStateOf<String?>(null)

  fun start(context: Context, info: GameDownloadInfo) {
    if (installer != null) return
    installer = GameInstaller(context.applicationContext, info, scope).also {
      it.installGame(
        onInstalled = { name ->
          installer = null
          VersionsManager.refresh("[Blackhole] installed", name)
          message = "Installed $name"
        },
        onError = { error ->
          installer = null
          message = "Install failed: ${error.message ?: error.javaClass.simpleName}"
        },
        onGameAlreadyInstalled = {
          installer = null
          message = "This version is already installed"
        }
      )
    }
  }

  fun cancel() {
    installer?.cancelInstall()
    installer = null
  }
}

@Composable
fun BlackholeInstallDialog() {
  val view = LocalView.current
  val running = BlackholeInstall.installer
  DisposableEffect(running != null) {
    view.keepScreenOn = running != null
    onDispose { view.keepScreenOn = false }
  }
  if (running != null) {
    val tasks = running.tasksFlow.collectAsStateWithLifecycle()
    val log = running.logOutput.collectAsStateWithLifecycle()
    if (tasks.value.isNotEmpty()) {
      TitleTaskFlowDialog(
        title = "Installing Minecraft",
        tasks = tasks.value,
        onCancel = { BlackholeInstall.cancel() },
        logOutput = log.value
      )
    }
  }
  BlackholeInstall.message?.let { message ->
    Dialog(onDismissRequest = { BlackholeInstall.message = null }) {
      Column(Modifier.clip(RoundedCornerShape(14.dp)).background(VPanel).padding(18.dp)) {
        Text(message, color = Color.White, fontSize = 14.sp)
        Box(Modifier.padding(top = 14.dp)) {
          VButton("OK", true) { BlackholeInstall.message = null }
        }
      }
    }
  }
}

private class Build(val name: String, val detail: String, val info: (String) -> GameDownloadInfo)

private class Loader(val name: String, val detail: String, val icon: Int)

private val loaders = listOf(
  Loader("Vanilla", "Pure unmodded game \u2022 Official Mojang files", R.drawable.img_minecraft),
  Loader("Fabric", "Best for Sodium and high FPS", R.drawable.img_loader_fabric),
  Loader("Forge", "Classic mod loader \u2022 For traditional mods", R.drawable.img_anvil),
  Loader("OptiFine", "Built-in shader and zoom support", R.drawable.img_loader_optifine)
)

/** Version, then mod loader, then loader version */
@Composable
fun BlackholeVersionDialog(onSettings: ((Version) -> Unit)? = null, onClose: () -> Unit) {
  var toDelete by remember { mutableStateOf<Version?>(null) }
  val context = LocalContext.current
  var step by remember { mutableIntStateOf(1) }
  var minecraft by remember { mutableStateOf("") }
  var loader by remember { mutableStateOf("Fabric") }
  var builds by remember { mutableStateOf<Map<String, List<Build>>>(emptyMap()) }
  var chosen by remember { mutableIntStateOf(0) }

  var query by remember { mutableStateOf("") }
  var tab by remember { mutableStateOf("All Releases") }
  var manifest by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
  var latest by remember { mutableStateOf("") }
  var status by remember { mutableStateOf("Loading versions...") }
  val installed by VersionsManager.versions.collectAsStateWithLifecycle()

  LaunchedEffect(Unit) {
    withContext(Dispatchers.IO) { runCatching { MinecraftVersions.getVersionManifest() } }
      .onSuccess {
        manifest = it.versions.map { v -> v.id to v.type }
        latest = it.latest.release
        status = ""
      }
      .onFailure { status = "Could not load versions. Check your internet." }
  }

  LaunchedEffect(minecraft) {
    if (minecraft.isEmpty()) return@LaunchedEffect
    builds = emptyMap()
    val mc = minecraft
    builds = builds + ("Vanilla" to listOf(
      Build("Minecraft $mc", "Official release") { GameDownloadInfo(gameVersion = mc, customVersionName = it) }
    ))
    val fabric = withContext(Dispatchers.IO) { runCatching { FabricVersions.fetchFabricLoaderList(mc) }.getOrNull() }
    builds = builds + ("Fabric" to fabric.orEmpty().take(25).mapIndexed { i, v ->
      val detail = if (i == 0) "Latest \u2022 Recommended" else if (v.stable) "Stable" else "Older"
      Build("Fabric Loader ${v.version}", detail) { GameDownloadInfo(gameVersion = mc, customVersionName = it, fabric = v) }
    })
    val forge = withContext(Dispatchers.IO) { runCatching { ForgeVersions.fetchForgeList(mc) }.getOrNull() }
    builds = builds + ("Forge" to forge.orEmpty().take(25).map { v ->
      val detail = if (v.isRecommended) "Recommended" else "Forge build"
      Build("Forge ${v.versionName}", detail) { GameDownloadInfo(gameVersion = mc, customVersionName = it, forge = v) }
    })
    val optifine = withContext(Dispatchers.IO) {
      runCatching { OptiFineVersions.fetchOptiFineList(gameVersion = mc) }.getOrNull()
    }
    builds = builds + ("OptiFine" to optifine.orEmpty().take(25).map { v ->
      Build(v.displayName, "OptiFine build") { GameDownloadInfo(gameVersion = mc, customVersionName = it, optifine = v) }
    })
  }

  fun download(build: Build) {
    val name = if (loader == "Vanilla") minecraft else "$minecraft-$loader"
    if (VersionsManager.isVersionExists(name)) VersionsManager.saveCurrentVersion(name)
    else BlackholeInstall.start(context, build.info(name))
    onClose()
  }

  val version = toDelete
  if (version != null) {
    Dialog(onDismissRequest = { toDelete = null }) {
      Column(Modifier.clip(RoundedCornerShape(14.dp)).background(VPanel).padding(18.dp)) {
        Text("Delete ${version.getVersionName()} and its files?", color = Color.White, fontSize = 14.sp)
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          VButton("CANCEL", false) { toDelete = null }
          VButton("DELETE", true) {
            VersionsManager.deleteVersion(version)
            toDelete = null
          }
        }
      }
    }
    return
  }

  Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
    Column(
      modifier = Modifier
        .width(460.dp)
        .fillMaxHeight(0.94f)
        .clip(RoundedCornerShape(14.dp))
        .background(VPanel)
        .border(BorderStroke(1.dp, VLine), RoundedCornerShape(14.dp))
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (step > 1) VButton("\u2190 Back", false) { step-- }
        Column(Modifier.weight(1f)) {
          Text(
            when (step) {
              1 -> "SELECT MINECRAFT VERSION"
              2 -> "CHOOSE MOD LOADER"
              else -> "SELECT ${loader.uppercase()} VERSION"
            },
            color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold
          )
          Text(
            when (step) {
              1 -> "Tap any version to choose loader"
              2 -> "Selected: Minecraft $minecraft"
              else -> "Minecraft $minecraft \u2022 $loader"
            },
            color = VGrey, fontSize = 11.sp
          )
        }
        VButton("\u2715", false, onClose)
      }

      when (step) {
        1 -> {
          BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
            cursorBrush = SolidColor(Color.White),
            modifier = Modifier
              .fillMaxWidth()
              .border(BorderStroke(1.dp, VLine), RoundedCornerShape(8.dp))
              .padding(horizontal = 12.dp, vertical = 8.dp),
            decorationBox = { field ->
              Box {
                if (query.isEmpty()) Text("Search version e.g. 1.21.4, 1.20.1, 1.8.9...", color = VGrey, fontSize = 13.sp)
                field()
              }
            }
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All Releases", "Installed", "Snapshots").forEach { name ->
              VButton(name, tab == name) { tab = name }
            }
          }
          if (tab == "Installed") {
            val list = installed.filter { it.getVersionName().contains(query, true) }
            if (list.isEmpty()) Text("No installed versions yet.", color = VGrey, fontSize = 12.sp)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
              items(list) { version ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Column(Modifier.weight(1f)) {
                    Text(version.getVersionName(), color = Color.White, fontSize = 13.sp)
                    Text(if (version.isValid()) version.getVersionSummary() else "Broken", color = VGrey, fontSize = 10.sp)
                  }
                  if (version.isValid()) {
                    VButton("SELECT", true) {
                      VersionsManager.saveCurrentVersion(version.getVersionName())
                      onClose()
                    }
                    if (onSettings != null) VButton("SETTINGS", false) { onSettings(version) }
                  }
                  VButton("DELETE", false) { toDelete = version }
                }
              }
            }
          } else {
            if (status.isNotEmpty()) Text(status, color = VGrey, fontSize = 12.sp)
            val type = if (tab == "Snapshots") "snapshot" else "release"
            val have = installed.mapNotNull { it.getVersionInfo()?.minecraftVersion }.toSet()
            LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
              items(manifest.filter { it.second == type && it.first.contains(query, true) }) { (id, _) ->
                val detail = when {
                  id in have -> "(Installed)"
                  id == latest -> "(Latest Release)"
                  else -> if (type == "release") "(Official Release)" else "(Snapshot)"
                }
                VersionRow("Minecraft $id", detail) {
                  minecraft = id
                  loader = "Fabric"
                  step = 2
                }
              }
            }
          }
        }
        2 -> {
          LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(loaders) { entry ->
              val list = builds[entry.name]
              val usable = !list.isNullOrEmpty()
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .outline(loader == entry.name)
                  .clickable(enabled = usable) { loader = entry.name }
                  .padding(9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Image(painterResource(entry.icon), null, Modifier.size(30.dp))
                Column(Modifier.weight(1f)) {
                  Text(entry.name, color = if (usable) Color.White else VGrey, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                  Text(
                    when {
                      list == null -> "Checking..."
                      !usable -> "Not available for $minecraft"
                      else -> entry.detail
                    },
                    color = VGrey, fontSize = 11.sp
                  )
                }
                if (entry.name == "Fabric" && usable) Text("RECOMMENDED FOR FPS", color = Color.White, fontSize = 9.sp)
                Radio(loader == entry.name)
              }
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Selected: $loader", color = VGrey, fontSize = 12.sp, modifier = Modifier.weight(1f))
            VButton("NEXT: LOADER VERSION \u25B6", true) {
              if (!builds[loader].isNullOrEmpty()) {
                chosen = 0
                step = 3
              }
            }
          }
        }
        else -> {
          val list = builds[loader].orEmpty()
          LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            items(list.withIndex().toList()) { (index, build) ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .outline(chosen == index)
                  .clickable { chosen = index }
                  .padding(9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Radio(chosen == index)
                Column(Modifier.weight(1f)) {
                  Text(build.name, color = Color.White, fontSize = 14.sp)
                  Text(build.detail, color = VGrey, fontSize = 11.sp)
                }
                VButton(if (chosen == index) "DOWNLOAD & INSTALL" else "DOWNLOAD", chosen == index) { download(build) }
              }
            }
          }
          Text(
            "Ready to download Minecraft $minecraft + $loader",
            color = VGrey, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally)
          )
        }
      }
    }
  }
}

private fun Modifier.outline(selected: Boolean): Modifier = this
  .clip(RoundedCornerShape(10.dp))
  .background(Color(0x14FFFFFF))
  .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Color.White else VLine), RoundedCornerShape(10.dp))

@Composable
private fun VersionRow(title: String, detail: String, onSelect: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onSelect).padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Image(painterResource(R.drawable.img_minecraft), null, Modifier.size(28.dp))
    Column(Modifier.weight(1f)) {
      Text(title, color = Color.White, fontSize = 13.sp)
      Text(detail, color = VGrey, fontSize = 10.sp)
    }
    VButton("SELECT \u25B8", true, onSelect)
  }
}

@Composable
private fun Radio(selected: Boolean) {
  Box(
    modifier = Modifier.size(18.dp).border(BorderStroke(2.dp, if (selected) Color.White else VLine), CircleShape),
    contentAlignment = Alignment.Center
  ) {
    if (selected) Box(Modifier.size(9.dp).background(Color.White, CircleShape))
  }
}

@Composable
private fun VButton(text: String, solid: Boolean, onClick: () -> Unit) {
  Text(
    text, color = if (solid) VDark else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(if (solid) BlackholeAccent.color else Color(0x14FFFFFF))
      .border(BorderStroke(1.dp, if (solid) Color.Transparent else VLine), RoundedCornerShape(8.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 11.dp, vertical = 7.dp)
  )
}
