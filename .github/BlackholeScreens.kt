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
import com.movtery.zalithlauncher.setting.ControlSettings
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.utils.platform.getMaxMemoryForSettings
import java.io.File

private val SCard = Color(0xE61D1F27)
private val SLine = Color(0xFF353842)
private val SGrey = Color(0xFFA4A7B0)
private val SWhite = Color(0xFFF4F6FA)
private val SDark = Color(0xFF101014)

/** Blackhole settings and accounts screens. Added by DUDEXSPYOG's unofficial modified version. */
@Composable
fun BlackholeSettings(version: Version?, onEditControls: () -> Unit, onMore: () -> Unit) {
  var tab by remember { mutableStateOf("Video") }
  Page(
    title = "CLIENT SETTINGS",
    subtitle = "Changes are saved automatically",
    tabs = listOf("General", "Video", "Java & RAM", "Controls"),
    tab = tab,
    onTab = { tab = it }
  ) {
    when (tab) {
      "General" -> {
        Toggle("Show FPS in game", "FPS counter on the game screen", GameUiSettings.showFPS.state) {
          GameUiSettings.showFPS.save(it)
        }
        Toggle("Show memory in game", "RAM use on the game screen", GameUiSettings.showMemory.state) {
          GameUiSettings.showMemory.save(it)
        }
        Toggle("Game full screen", "Use the whole display", RendererSettings.gameFullScreen.state) {
          RendererSettings.gameFullScreen.save(it)
        }
        Card("Language, theme and more", "All other launcher options") {
          Button("MORE SETTINGS", onMore)
        }
      }
      "Video" -> VideoTab(version)
      "Java & RAM" -> JavaTab()
      else -> {
        SliderCard(
          "Touch sensitivity", "Camera swipe speed",
          ControlSettings.mouseCaptureSensitivity.state, 25, 300, "%",
          { ControlSettings.mouseCaptureSensitivity.updateState(it) },
          { ControlSettings.mouseCaptureSensitivity.save() }
        )
        SliderCard(
          "Button opacity", "On-screen buttons",
          GameUiSettings.controlsOpacity.state, 0, 100, "%",
          { GameUiSettings.controlsOpacity.updateState(it) },
          { GameUiSettings.controlsOpacity.save() }
        )
        Toggle("Gyroscope aim", "Turn the phone to look around", ControlSettings.gyroscopeControl.state) {
          ControlSettings.gyroscopeControl.save(it)
        }
        Toggle("Gesture control", "Tap and hold to use or attack", ControlSettings.gestureControl.state) {
          ControlSettings.gestureControl.save(it)
        }
        Card("Control layout", "Move and resize the game buttons") {
          Button("EDIT CONTROLS", onEditControls)
        }
      }
    }
  }
}

@Composable
private fun VideoTab(version: Version?) {
  val renderers = remember { Renderers.getRenderers() }
  val selected = RendererSettings.renderer.state
  Card("Graphics renderer", "Change it if the game crashes or is slow") {
    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      renderers.forEach { renderer ->
        val id = renderer.getUniqueIdentifier()
        Pill(renderer.getRendererName(), id == selected) { RendererSettings.renderer.save(id) }
      }
    }
  }
  SliderCard(
    "Resolution scale", "Lower gives more FPS",
    RendererSettings.resolutionRatio.state, 25, 100, "%",
    { RendererSettings.resolutionRatio.updateState(it) },
    { RendererSettings.resolutionRatio.save() }
  )

  if (version != null) {
    val options = remember(version) { File(version.getGameDir(), "options.txt") }
    var cap by remember(version) { mutableStateOf(readOption(options, "maxFps") ?: "120") }
    var vsync by remember(version) { mutableStateOf(readOption(options, "enableVsync") != "false") }
    Card("FPS limit", "For ${version.getVersionName()}") {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("30" to "30", "60" to "60", "120" to "120", "Unlimited" to "260").forEach { (label, value) ->
          Pill(label, cap == value) {
            writeOption(options, "maxFps", value)
            cap = value
          }
        }
      }
    }
    Toggle("VSync", "Turn off so FPS is not locked to the screen", vsync) {
      writeOption(options, "enableVsync", it.toString())
      vsync = it
    }
  }

  Toggle("Sustained performance", "Steadier speed when the phone gets hot", RendererSettings.sustainedPerformance.state) {
    RendererSettings.sustainedPerformance.save(it)
  }
  Toggle("Highest refresh rate", "Ask the screen for its fastest mode", RendererSettings.requestMaxRefreshRate.state) {
    RendererSettings.requestMaxRefreshRate.save(it)
  }
}

@Composable
private fun JavaTab() {
  val context = LocalContext.current
  val max = remember { getMaxMemoryForSettings(context).coerceAtLeast(512) }
  SliderCard(
    "Memory (RAM)", "Too much can make Android close the game",
    GameSettings.ramAllocation.state ?: 1024, 256, max, " MB",
    { GameSettings.ramAllocation.updateState(it) },
    { GameSettings.ramAllocation.save() }
  )
  Toggle("Pick Java automatically", "Use the right Java for each version", GameSettings.autoPickJavaRuntime.state) {
    GameSettings.autoPickJavaRuntime.save(it)
  }
  val args = GameSettings.jvmArgs.state
  Card("Extra JVM arguments", "G1GC boost flags are already added at every launch") {
    BasicTextField(
      value = args,
      onValueChange = { GameSettings.jvmArgs.save(it) },
      textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
      cursorBrush = SolidColor(Color.White),
      modifier = Modifier
        .fillMaxWidth()
        .border(BorderStroke(1.dp, SLine), RoundedCornerShape(8.dp))
        .padding(10.dp)
    )
  }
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
      .padding(horizontal = 16.dp, vertical = 8.dp)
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
private fun readOption(file: File, key: String): String? = runCatching {
  file.readLines().firstOrNull { it.startsWith("$key:") }?.substringAfter(':')
}.getOrNull()

private fun writeOption(file: File, key: String, value: String) {
  runCatching {
    val lines = if (file.exists()) file.readLines().filterNot { it.startsWith("$key:") } else emptyList()
    file.parentFile?.mkdirs()
    file.writeText((lines + "$key:$value").joinToString("\n", postfix = "\n"))
  }
}
