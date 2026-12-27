package com.movtery.zalithlauncher.ui.screens.content

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionFolders
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

private val XPanel = Color(0xFF15161B)
private val XLine = Color(0xFF353842)
private val XGrey = Color(0xFFA4A7B0)

private fun prefs(context: Context) = context.getSharedPreferences("blackhole", Context.MODE_PRIVATE)

/** Blackhole extra features. Added by DUDEXSPYOG's unofficial modified version. */
object BlackholeAccent {
  val choices = listOf(
    "White" to Color(0xFFF4F6FA), "Purple" to Color(0xFFB794FF), "Blue" to Color(0xFF7CC4FF),
    "Red" to Color(0xFFFF8A8A), "Green" to Color(0xFF8CE6B0)
  )
  var index by mutableIntStateOf(0)
    private set
  val color: Color get() = choices[index].second

  fun load(context: Context) {
    index = prefs(context).getInt("accent", 0).coerceIn(0, choices.lastIndex)
  }

  fun save(context: Context, value: Int) {
    index = value
    prefs(context).edit().putInt("accent", value).apply()
  }
}

@Composable
fun AccentCard() {
  val context = LocalContext.current
  Column(
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(XPanel).padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Text("Theme color", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      BlackholeAccent.choices.forEachIndexed { i, (name, color) ->
        Text(
          if (i == BlackholeAccent.index) "\u2713 $name" else name,
          color = Color(0xFF101014), fontSize = 12.sp, fontWeight = FontWeight.Bold,
          modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color)
            .clickable { BlackholeAccent.save(context, i) }
            .padding(horizontal = 12.dp, vertical = 6.dp)
        )
      }
    }
  }
}

@Composable
fun OpeningAnimation() {
  val transition = rememberInfiniteTransition(label = "hole")
  val angle by transition.animateFloat(
    initialValue = 0f, targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "spin"
  )
  val pulse by transition.animateFloat(
    initialValue = 0.94f, targetValue = 1.06f,
    animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse"
  )
  Column(
    modifier = Modifier.fillMaxSize().background(Color.Black),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Box(contentAlignment = Alignment.Center) {
      Canvas(Modifier.size(170.dp)) {
        for (ring in 0..3) {
          val inset = ring * 7.dp.toPx()
          rotate(angle * (1f + ring * 0.25f)) {
            drawArc(
              color = BlackholeAccent.color.copy(alpha = 1f - ring * 0.2f),
              startAngle = ring * 90f, sweepAngle = 130f, useCenter = false,
              topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
              size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
              style = Stroke(width = 2.dp.toPx())
            )
          }
        }
      }
      Image(painterResource(R.drawable.bh_fg), null, Modifier.size((110 * pulse).dp))
    }
    Spacer(Modifier.height(10.dp))
    Text("BLACKHOLE LAUNCHER", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    Text("Unofficial Modified Version", color = XGrey, fontSize = 14.sp)
  }
}

@Composable
fun ProfileBanner() {
  val account by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
  val current = account ?: return
  Row(
    modifier = Modifier.padding(top = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    PlayerFace(account = current, avatarSize = 34.dp)
    Text("Welcome, ${current.username}", color = BlackholeAccent.color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun XButton(text: String, onClick: () -> Unit) {
  Text(
    text, color = Color(0xFF101014), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1,
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(BlackholeAccent.color)
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 8.dp)
  )
}

@Composable
private fun XDialog(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
  Dialog(onDismissRequest = onClose) {
    Column(
      modifier = Modifier
        .clip(RoundedCornerShape(14.dp))
        .background(XPanel)
        .padding(16.dp)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
      content()
    }
  }
}

@Composable
private fun XField(value: String, hint: String, onChange: (String) -> Unit) {
  BasicTextField(
    value = value,
    onValueChange = onChange,
    singleLine = true,
    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
    cursorBrush = SolidColor(Color.White),
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(XLine).padding(10.dp),
    decorationBox = { field ->
      Box {
        if (value.isEmpty()) Text(hint, color = XGrey, fontSize = 13.sp)
        field()
      }
    }
  )
}

@Composable
fun ServersButton(onJoin: (String) -> Unit) {
  val context = LocalContext.current
  var open by remember { mutableStateOf(false) }
  var servers by remember {
    mutableStateOf(prefs(context).getString("servers", "").orEmpty().split("\n").filter { it.isNotBlank() })
  }
  var address by remember { mutableStateOf("") }

  fun store(list: List<String>) {
    servers = list
    prefs(context).edit().putString("servers", list.joinToString("\n")).apply()
  }

  XButton("SERVERS") { open = true }
  if (open) {
    XDialog("QUICK SERVER", { open = false }) {
      servers.forEach { server ->
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(server, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
          Text("\u2715", color = XGrey, modifier = Modifier.clickable { store(servers - server) }.padding(10.dp))
          XButton("JOIN") {
            open = false
            onJoin(server)
          }
        }
      }
      XField(address, "Server address, e.g. play.example.net") { address = it.trim() }
      XButton("SAVE SERVER") {
        if (address.isNotEmpty() && address !in servers) store(servers + address)
        address = ""
      }
    }
  }
}

/** Newest crash report or game log, and what it most likely means */
private class Crash(val time: Long, val reason: String)

private fun findCrash(version: Version): Crash? = runCatching {
  val report = File(version.getGameDir(), "crash-reports").listFiles()?.maxByOrNull { it.lastModified() }
  val log = version.getLatestLog()
  val useReport = report != null && report.lastModified() >= log.lastModified() - 60_000
  val file = if (useReport) report!! else log
  if (!file.exists()) return@runCatching null
  val text = file.readText().takeLast(200_000)
  fun has(vararg marks: String) = marks.any { text.contains(it) }
  val reason = when {
    has("OutOfMemoryError", "Could not reserve enough space") ->
      "Memory problem. Change RAM in Settings (try 1024 to 1536 MB)."
    has("Incompatible mods found", "ModResolutionException") ->
      "A mod needs another mod, or is made for a different version."
    has("Mixin apply failed", "InvalidMixinException", "MixinTransformerError") ->
      "Two mods are fighting, or one mod does not fit this version."
    has("UnsupportedClassVersionError") -> "Wrong Java version. Turn on automatic Java."
    has("Failed to create window", "Pixel format not accelerated", "GLFW error 65542") ->
      "Graphics problem. Pick another renderer in Settings."
    useReport -> "The game crashed. Turn off the newest mod and try again."
    else -> null
  }
  reason?.let { Crash(file.lastModified(), it) }
}.getOrNull()

private fun disableNewestMod(version: Version): String {
  val newest = VersionFolders.MOD.getDir(version.getGameDir()).listFiles()
    ?.filter { it.name.endsWith(".jar") && !it.name.startsWith("fabric-api") }
    ?.maxByOrNull { it.lastModified() }
    ?: return "No mod to turn off."
  return if (newest.renameTo(File(newest.path + ".disabled"))) "Turned off ${newest.name}"
  else "Could not turn off ${newest.name}"
}

/** Opens by itself once after a new crash, or from the CRASH HELP button */
@Composable
fun CrashHelper(version: Version?) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var crash by remember(version) { mutableStateOf<Crash?>(null) }
  var open by remember { mutableStateOf(false) }
  var result by remember { mutableStateOf("") }

  LaunchedEffect(version) {
    crash = version?.let { withContext(Dispatchers.IO) { findCrash(it) } }
    val found = crash ?: return@LaunchedEffect
    if (found.time > prefs(context).getLong("crashSeen", 0)) open = true
  }

  XButton("CRASH HELP") { open = true }
  if (open) {
    val close = {
      crash?.let { prefs(context).edit().putLong("crashSeen", it.time).apply() }
      open = false
    }
    XDialog("CRASH HELP", close) {
      Text(crash?.reason ?: "No crash found in the last game.", color = Color.White, fontSize = 13.sp)
      if (result.isNotEmpty()) Text(result, color = XGrey, fontSize = 12.sp)
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (crash != null && version != null) {
          XButton("TURN OFF NEWEST MOD") {
            scope.launch { result = withContext(Dispatchers.IO) { disableNewestMod(version) } }
          }
        }
        XButton("CLOSE") { close() }
      }
    }
  }
}

private fun sha1(file: File): String =
  MessageDigest.getInstance("SHA-1").digest(file.readBytes()).joinToString("") { "%02x".format(it) }

private fun connect(url: String): HttpURLConnection {
  val connection = URL(url).openConnection() as HttpURLConnection
  connection.setRequestProperty("User-Agent", "DUDEXSPYOG/BlackHole-Client")
  connection.connectTimeout = 15000
  connection.readTimeout = 30000
  return connection
}

/** Updates every switched-on mod that Modrinth recognises */
private fun updateMods(dir: File, minecraft: String, loader: String): String {
  val jars = dir.listFiles()?.filter { it.isFile && it.name.endsWith(".jar") }.orEmpty()
  if (jars.isEmpty()) return "No mods to update."
  val byHash = jars.associateBy { sha1(it) }
  val body = JSONObject()
    .put("hashes", JSONArray(byHash.keys.toList()))
    .put("algorithm", "sha1")
    .put("loaders", JSONArray(listOf(loader)))
    .put("game_versions", JSONArray(listOf(minecraft)))
  val request = connect("https://api.modrinth.com/v2/version_files/update")
  request.requestMethod = "POST"
  request.doOutput = true
  request.setRequestProperty("Content-Type", "application/json")
  request.outputStream.use { it.write(body.toString().toByteArray()) }
  if (request.responseCode != 200) error("server answered ${request.responseCode}")
  val answer = JSONObject(request.inputStream.bufferedReader().use { it.readText() })

  var updated = 0
  var failed = 0
  byHash.forEach { (hash, old) ->
    val files = answer.optJSONObject(hash)?.getJSONArray("files") ?: return@forEach
    var file = files.getJSONObject(0)
    for (i in 0 until files.length()) {
      if (files.getJSONObject(i).optBoolean("primary")) file = files.getJSONObject(i)
    }
    val wanted = file.getJSONObject("hashes").getString("sha1")
    if (wanted in byHash) return@forEach
    val part = File(dir, old.name + ".part")
    runCatching {
      connect(file.getString("url")).inputStream.use { input ->
        part.outputStream().use { input.copyTo(it) }
      }
      if (sha1(part) != wanted) error("damaged download")
      val target = File(dir, File(file.getString("filename")).name)
      if (!old.delete()) error("could not remove old file")
      if (!part.renameTo(target)) error("could not save")
      updated++
    }.onFailure { failed++ }
    part.delete()
  }
  return "Updated $updated mod(s)" + if (failed > 0) ", $failed failed" else ""
}

@Composable
fun UpdateModsButton(dir: File, minecraft: String, loader: String, onDone: () -> Unit) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var busy by remember { mutableStateOf(false) }
  XButton(if (busy) "UPDATING..." else "UPDATE ALL") {
    if (busy) return@XButton
    busy = true
    scope.launch {
      val message = withContext(Dispatchers.IO) {
        runCatching { updateMods(dir, minecraft, loader) }.getOrElse { "Update failed: ${it.message}" }
      }
      busy = false
      Toast.makeText(context, message, Toast.LENGTH_LONG).show()
      onDone()
    }
  }
}
