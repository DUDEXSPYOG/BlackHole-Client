package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.getAccountTypeName
import com.movtery.zalithlauncher.game.account.isLocalAccount
import com.movtery.zalithlauncher.game.account.isMicrosoftAccount
import com.movtery.zalithlauncher.game.renderer.Renderers
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionFolders
import com.movtery.zalithlauncher.setting.ControlSettings
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.utils.platform.getMaxMemoryForSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val SCard = Color(0xE61D1F27)
private val SLine = Color(0xFF353842)
private val SGrey = Color(0xFFA4A7B0)
private val SWhite: Color get() = BlackholeAccent.color
private val SDark = Color(0xFF101014)

/** Blackhole settings and accounts screens. Added by DUDEXSPYOG's unofficial modified version. */
@Composable
fun BlackholeSettings(version: Version?, onOpen: (NormalNavKey.Settings) -> Unit) {
  val context = LocalContext.current
  val max = remember { getMaxMemoryForSettings(context).coerceAtLeast(512) }
  val renderers = remember { Renderers.getRenderers() }
  val selected = RendererSettings.renderer.state
  val options = remember(version) { version?.let { File(it.getGameDir(), "options.txt") } }
  var cap by remember(version) { mutableStateOf(readOption(options, "maxFps") ?: "120") }
  var vsync by remember(version) { mutableStateOf(readOption(options, "enableVsync") != "false") }

  Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp)) {
    Text("SETTINGS", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    Row(
      modifier = Modifier.padding(top = 6.dp).verticalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        BoostCard(version)
        Card("Renderer", "Graphics engine") {
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            renderers.forEach { renderer ->
              val id = renderer.getUniqueIdentifier()
              Pill(renderer.getRendererName(), id == selected) { RendererSettings.renderer.save(id) }
            }
          }
        }
        Toggle("Show FPS", "Counter in game", GameUiSettings.showFPS.state) { GameUiSettings.showFPS.save(it) }
        Toggle("Gyroscope aim", "Turn phone to look", ControlSettings.gyroscopeControl.state) {
          ControlSettings.gyroscopeControl.save(it)
        }
        AccentCard()
      }
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        SliderCard(
          "Resolution", "Lower gives more FPS",
          RendererSettings.resolutionRatio.state, 25, 100, "%",
          { RendererSettings.resolutionRatio.updateState(it) },
          { RendererSettings.resolutionRatio.save() }
        )
        Card("FPS limit", if (options == null) "Install a version first" else "Frame rate") {
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            listOf("60" to "60", "120" to "120", "Unlimited" to "260").forEach { (label, value) ->
              Pill(label, cap == value) {
                options?.let { writeOption(it, "maxFps", value) }
                cap = value
              }
            }
          }
        }
        Toggle("Show memory", "RAM use in game", GameUiSettings.showMemory.state) { GameUiSettings.showMemory.save(it) }
        SliderCard(
          "Button opacity", "On-screen buttons",
          GameUiSettings.controlsOpacity.state, 0, 100, "%",
          { GameUiSettings.controlsOpacity.updateState(it) },
          { GameUiSettings.controlsOpacity.save() }
        )
        Card("Advanced", "Java, language and more") {
          Button("JAVA") { onOpen(NormalNavKey.Settings.JavaManager) }
          Button("LANGUAGE & LAUNCHER") { onOpen(NormalNavKey.Settings.Launcher) }
          Button("GAMEPAD") { onOpen(NormalNavKey.Settings.Gamepad) }
          Button("GRAPHICS DRIVER") { onOpen(NormalNavKey.Settings.Renderer) }
          Button("GAME OPTIONS") { onOpen(NormalNavKey.Settings.Game) }
        }
      }
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        SliderCard(
          "RAM", "Memory for the game",
          GameSettings.ramAllocation.state ?: 1024, 256, max, " MB",
          { GameSettings.ramAllocation.updateState(it) },
          { GameSettings.ramAllocation.save() }
        )
        Toggle("VSync", if (options == null) "Install a version first" else "Off = not locked", vsync) {
          options?.let { file -> writeOption(file, "enableVsync", it.toString()) }
          vsync = it
        }
        Toggle("Full screen", "Use whole display", RendererSettings.gameFullScreen.state) {
          RendererSettings.gameFullScreen.save(it)
        }
        SliderCard(
          "Touch sensitivity", "Camera speed",
          ControlSettings.mouseCaptureSensitivity.state, 25, 300, "%",
          { ControlSettings.mouseCaptureSensitivity.updateState(it) },
          { ControlSettings.mouseCaptureSensitivity.save() }
        )
        Card("About and credits", "Version and licenses") {
          Button("OPEN") { onOpen(NormalNavKey.Settings.AboutInfo) }
        }
      }
    }
  }
}

private fun readOption(file: File?, key: String): String? = runCatching {
  file?.readLines()?.firstOrNull { it.startsWith("$key:") }?.substringAfter(':')
}.getOrNull()

private class Level(
  val name: String,
  val resolution: Int,
  val render: Int,
  val entities: String,
  val particles: Int
)

private val levels = listOf(
  Level("BALANCED", 80, 8, "1.0", 1),
  Level("BOOST", 70, 6, "0.75", 2),
  Level("MAX FPS", 50, 4, "0.5", 2)
)

private val boostMods = listOf("sodium", "lithium", "ferrite-core", "entityculling", "immediatelyfast")

/** One tap: launcher settings, Minecraft video settings and performance mods */
@Composable
private fun BoostCard(version: Version?) {
  val scope = rememberCoroutineScope()
  var busy by remember { mutableStateOf(false) }
  var status by remember { mutableStateOf("Pick a level. Close the game before changing it.") }

  Card("BLACKHOLE BOOST", "One tap FPS setup: resolution, video settings and performance mods") {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      levels.forEach { level ->
        Button(level.name) {
          if (busy) return@Button
          RendererSettings.resolutionRatio.save(level.resolution)
          RendererSettings.sustainedPerformance.save(true)
          if (version == null) {
            status = "Resolution set. Install a version, then tap again."
            return@Button
          }
          busy = true
          status = "Working..."
          scope.launch {
            status = withContext(Dispatchers.IO) { boost(version, level) }
            busy = false
          }
        }
      }
    }
    Text(status, color = SGrey, fontSize = 11.sp)
  }
}

private fun boost(version: Version, level: Level): String {
  val options = File(version.getGameDir(), "options.txt")
  listOf(
    "renderDistance" to level.render.toString(),
    "simulationDistance" to "5",
    "entityDistanceScaling" to level.entities,
    "particles" to level.particles.toString(),
    "maxFps" to "260",
    "enableVsync" to "false",
    "graphicsMode" to "0",
    "renderClouds" to "\"false\"",
    "entityShadows" to "false",
    "biomeBlendRadius" to "0",
    "mipmapLevels" to "0",
    "ao" to "false"
  ).forEach { (key, value) -> writeOption(options, key, value) }

  val info = version.getVersionInfo() ?: return "Video settings applied."
  val loader = info.primaryLoader?.loader?.displayName?.lowercase()
  if (loader != "fabric" && loader != "quilt") {
    return "Video settings applied. Use a Fabric version to also get performance mods."
  }
  val dir = VersionFolders.MOD.getDir(version.getGameDir())
  val present = dir.list()?.map { it.lowercase().replace("-", "") }.orEmpty()
  val failed = boostMods.filter { mod ->
    val key = mod.replace("-", "")
    present.none { it.startsWith(key) } && runCatching {
      install(mod, info.minecraftVersion, loader, dir, mutableSetOf())
    }.isFailure
  }
  return if (failed.isEmpty()) "Done. If the game crashes, switch Sodium off in MODS."
  else "Settings applied. Could not get: " + failed.joinToString()
}

@Composable
fun BlackholeAccounts(onManage: () -> Unit) {
  val accounts by AccountsManager.accountsFlow.collectAsStateWithLifecycle()
  val current by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
  var tab by remember { mutableStateOf("All") }
  val shown = accounts.filter {
    when (tab) {
      "Offline" -> it.isLocalAccount()
      "Microsoft" -> it.isMicrosoftAccount()
      "Other" -> !it.isLocalAccount() && !it.isMicrosoftAccount()
      else -> true
    }
  }
  Page(
    title = "ACCOUNT MANAGER",
    subtitle = "${accounts.size} saved",
    tabs = listOf("All", "Offline", "Microsoft", "Other"),
    tab = tab,
    onTab = { tab = it }
  ) {
    shown.forEach { account ->
      val active = account.uniqueUUID == current?.uniqueUUID
      Row(
        modifier = Modifier.cardStyle(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        PlayerFace(account = account, avatarSize = 36.dp)
        Column(modifier = Modifier.weight(1f)) {
          Text(account.username, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
          Text(getAccountTypeName(account), color = SGrey, fontSize = 11.sp)
        }
        if (active) Text("ACTIVE", color = Color(0xFF7EE2A0), fontSize = 12.sp)
        else Button("SWITCH") { AccountsManager.setCurrentAccount(account) }
      }
    }
    Card("Add, remove or change skin", "Opens the account and skin manager") {
      Button("+ ADD / MANAGE", onManage)
    }
  }
}

@Composable
private fun Page(
  title: String,
  subtitle: String,
  tabs: List<String>,
  tab: String,
  onTab: (String) -> Unit,
  content: @Composable ColumnScope.() -> Unit
) {
  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
    Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    Text(subtitle, color = SGrey, fontSize = 11.sp)
    Row(
      modifier = Modifier.padding(vertical = 8.dp).horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      tabs.forEach { name -> Pill(name, tab == name) { onTab(name) } }
    }
    key(tab) {
      Column(
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
      )
    }
  }
}

private fun Modifier.cardStyle(): Modifier = this
  .fillMaxWidth()
  .clip(RoundedCornerShape(12.dp))
  .background(SCard)
  .border(BorderStroke(1.dp, SLine), RoundedCornerShape(12.dp))
  .padding(12.dp)

@Composable
private fun Card(title: String, detail: String, content: @Composable () -> Unit) {
  Column(modifier = Modifier.cardStyle(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    Text(detail, color = SGrey, fontSize = 11.sp)
    content()
  }
}

@Composable
private fun Toggle(title: String, detail: String, value: Boolean, onChange: (Boolean) -> Unit) {
  Row(modifier = Modifier.cardStyle(), verticalAlignment = Alignment.CenterVertically) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
      Text(detail, color = SGrey, fontSize = 11.sp)
    }
    Switch(
      checked = value,
      onCheckedChange = onChange,
      colors = SwitchDefaults.colors(checkedThumbColor = SDark, checkedTrackColor = SWhite)
    )
  }
}

@Composable
private fun SliderCard(
  title: String,
  detail: String,
  value: Int,
  min: Int,
  max: Int,
  unit: String,
  onChange: (Int) -> Unit,
  onDone: () -> Unit
) {
  Card("$title: $value$unit", detail) {
    Slider(
      value = value.coerceIn(min, max).toFloat(),
      onValueChange = { onChange(it.toInt()) },
      onValueChangeFinished = onDone,
      valueRange = min.toFloat()..max.toFloat(),
      colors = SliderDefaults.colors(thumbColor = SWhite, activeTrackColor = SWhite)
    )
  }
}

@Composable
private fun Button(text: String, onClick: () -> Unit) {
  Text(
    text, color = SDark, fontSize = 12.sp, fontWeight = FontWeight.Bold,
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(SWhite)
      .clickable(onClick = onClick)
      .padding(horizontal = 9.dp, vertical = 7.dp)
  )
}

@Composable
private fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
  Text(
    text, color = if (selected) SDark else Color.White, fontSize = 12.sp, maxLines = 1,
    modifier = Modifier
      .clip(RoundedCornerShape(20.dp))
      .background(if (selected) SWhite else SCard)
      .border(BorderStroke(1.dp, SLine), RoundedCornerShape(20.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 6.dp)
  )
}

/** options.txt is Minecraft's own settings file, one "key:value" per line */
private fun writeOption(file: File, key: String, value: String) {
  runCatching {
    val lines = if (file.exists()) file.readLines().filterNot { it.startsWith("$key:") } else emptyList()
    file.parentFile?.mkdirs()
    file.writeText((lines + "$key:$value").joinToString("\n", postfix = "\n"))
  }
}
