package com.movtery.zalithlauncher.ui.screens.content

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionFolders
import com.movtery.zalithlauncher.game.version.mod.AllModReader
import com.movtery.zalithlauncher.game.version.mod.LocalMod
import com.movtery.zalithlauncher.game.version.mod.isEnabled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

private val ModPanel = Color(0xFF15161B)
private val ModCard = Color(0xE61D1F27)
private val ModLine = Color(0xFF353842)
private val ModGrey = Color(0xFFA4A7B0)
private val ModWhite = Color(0xFFF4F6FA)
private val ModDark = Color(0xFF101014)

private class ModrinthHit(val id: String, val title: String, val description: String, val icon: String)

/** Blackhole mod manager. Added by DUDEXSPYOG's unofficial modified version. */
@Composable
fun BlackholeMods(version: Version?, onSetupVersion: () -> Unit) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val info = version?.getVersionInfo()
  val loader = info?.primaryLoader?.loader?.takeIf { it.isLoader }

  if (version == null || info == null || loader == null) {
    Column(
      modifier = Modifier.fillMaxSize().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Text("MOD MANAGER", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
      Text(
        if (version == null) "Install a Fabric version first."
        else "${version.getVersionName()} has no mod loader. Install a Fabric version to use mods.",
        color = ModGrey,
        fontSize = 13.sp,
        modifier = Modifier.padding(vertical = 10.dp)
      )
      SolidButton("INSTALL VERSION", onClick = onSetupVersion)
    }
    return
  }

  val modsDir = remember(version) { VersionFolders.MOD.getDir(version.getGameDir()) }
  var mods by remember(version) { mutableStateOf<List<LocalMod>>(emptyList()) }
  var reload by remember { mutableIntStateOf(0) }
  var loading by remember { mutableStateOf(true) }
  var query by remember { mutableStateOf("") }
  var filter by remember { mutableStateOf("All") }
  var showAdd by remember { mutableStateOf(false) }
  var toDelete by remember { mutableStateOf<LocalMod?>(null) }

  LaunchedEffect(version, reload) {
    loading = true
    mods = withContext(Dispatchers.IO) {
      AllModReader(modsDir).readAllLocals()
        .filter { !it.notMod || it.file.name.contains(".jar") }
        .sortedBy { it.name.lowercase() }
    }
    loading = false
  }

  val shown = mods.filter {
    it.name.contains(query, ignoreCase = true) && when (filter) {
      "Enabled" -> it.file.isEnabled()
      "Disabled" -> !it.file.isEnabled()
      else -> true
    }
  }

  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f)) {
        Text("MOD MANAGER", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
          "${loader.displayName} mods \u2022 ${info.minecraftVersion}",
          color = ModGrey, fontSize = 11.sp
        )
      }
      SearchBox(query, "Search installed mods...", Modifier.width(220.dp)) { query = it }
    }
    Row(
      modifier = Modifier.padding(vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      listOf("All", "Enabled", "Disabled").forEach { name ->
        Chip(name, filter == name) { filter = name }
      }
      Spacer(Modifier.weight(1f))
      SolidButton("+ ADD MOD") { showAdd = true }
    }

    if (shown.isEmpty()) {
      Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
          if (loading) "Loading..." else "No mods here. Tap + ADD MOD.",
          color = ModGrey, fontSize = 13.sp
        )
      }
    } else {
      LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        items(shown) { mod ->
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(ModCard)
              .border(BorderStroke(1.dp, ModLine), RoundedCornerShape(12.dp))
              .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            val bitmap = remember(mod.icon) {
              mod.icon?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }?.asImageBitmap()
            }
            if (bitmap != null) {
              Image(bitmap, null, Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)))
            } else {
              Letter(mod.name)
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
              OneLine(mod.name, Color.White, 14, FontWeight.Bold)
              OneLine(mod.description ?: mod.file.name, ModGrey, 11)
            }
            Text(
              "\u2715", color = ModGrey, fontSize = 15.sp,
              modifier = Modifier.clickable { toDelete = mod }.padding(8.dp)
            )
            Switch(
              checked = mod.file.isEnabled(),
              onCheckedChange = { on ->
                scope.launch {
                  withContext(Dispatchers.IO) {
                    if (on) mod.enable() else mod.disable()
                  }
                }
              },
              colors = SwitchDefaults.colors(
                checkedThumbColor = ModDark,
                checkedTrackColor = ModWhite
              )
            )
          }
        }
      }
    }
  }

  toDelete?.let { mod ->
    Dialog(onDismissRequest = { toDelete = null }) {
      Column(
        modifier = Modifier
          .clip(RoundedCornerShape(14.dp))
          .background(ModPanel)
          .padding(18.dp)
      ) {
        Text("Delete ${mod.name}?", color = Color.White, fontSize = 15.sp)
        Row(
          modifier = Modifier.padding(top = 14.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Chip("Cancel", false) { toDelete = null }
          SolidButton("DELETE") {
            mod.file.delete()
            toDelete = null
            reload++
          }
        }
      }
    }
  }

  if (showAdd) {
    AddModsDialog(
      context = context,
      modsDir = modsDir,
      minecraft = info.minecraftVersion,
      loader = loader.displayName.lowercase(),
      onChanged = { reload++ },
      onClose = { showAdd = false }
    )
  }
}

@Composable
private fun AddModsDialog(
  context: Context,
  modsDir: File,
  minecraft: String,
  loader: String,
  onChanged: () -> Unit,
  onClose: () -> Unit
) {
  val scope = rememberCoroutineScope()
  var query by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("") }
  var hits by remember { mutableStateOf<List<ModrinthHit>>(emptyList()) }
  var status by remember { mutableStateOf("Loading...") }
  var busy by remember { mutableStateOf<String?>(null) }
  var installed by remember { mutableStateOf(setOf<String>()) }

  fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

  val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
    if (uris.isEmpty()) return@rememberLauncherForActivityResult
    scope.launch {
      val count = withContext(Dispatchers.IO) {
        uris.count { importJar(context, it, modsDir) }
      }
      toast("Imported $count of ${uris.size} file(s)")
      onChanged()
    }
  }

  LaunchedEffect(query, category) {
    delay(400)
    status = "Loading..."
    val result = withContext(Dispatchers.IO) {
      runCatching { search(query, category, minecraft, loader) }
    }
    hits = result.getOrDefault(emptyList())
    status = when {
      result.isFailure -> "Could not reach Modrinth. Check your internet."
      hits.isEmpty() -> "No mods found."
      else -> ""
    }
  }

  Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
    Column(
      modifier = Modifier
        .fillMaxWidth(0.82f)
        .fillMaxHeight(0.94f)
        .clip(RoundedCornerShape(16.dp))
        .background(ModPanel)
        .border(BorderStroke(1.dp, ModLine), RoundedCornerShape(16.dp))
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          "ADD MODS", color = Color.White, fontSize = 18.sp,
          fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
        )
        SolidButton("IMPORT .JAR") { picker.launch(arrayOf("*/*")) }
        Spacer(Modifier.width(8.dp))
        Chip("\u2715", false, onClose)
      }
      SearchBox(query, "Search Modrinth mods for $minecraft...", Modifier.fillMaxWidth()) { query = it }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
          "All" to "", "Performance" to "optimization",
          "Visuals" to "decoration", "Utilities" to "utility"
        ).forEach { (label, value) ->
          Chip(label, category == value) { category = value }
        }
      }
      if (status.isNotEmpty()) Text(status, color = ModGrey, fontSize = 12.sp)
      LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(hits) { hit ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(ModCard)
              .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (hit.icon.isBlank()) Letter(hit.title)
            else AsyncImage(hit.icon, null, Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)))
            Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
              OneLine(hit.title, Color.White, 14, FontWeight.Bold)
              OneLine(hit.description, ModGrey, 11)
            }
            val label = when {
              hit.id in installed -> "INSTALLED \u2713"
              busy == hit.id -> "..."
              else -> "INSTALL"
            }
            SolidButton(label) {
              if (busy != null || hit.id in installed) return@SolidButton
              busy = hit.id
              scope.launch {
                val result = withContext(Dispatchers.IO) {
                  runCatching {
                    install(hit.id, minecraft, loader, modsDir, mutableSetOf())
                  }
                }
                busy = null
                result.onSuccess {
                  installed = installed + hit.id
                  onChanged()
                }.onFailure {
                  toast("Install failed: ${it.message}")
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun Letter(name: String) {
  Box(
    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(ModLine),
    contentAlignment = Alignment.Center
  ) {
    Text(name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun OneLine(text: String, color: Color, size: Int, weight: FontWeight = FontWeight.Normal) {
  Text(
    text, color = color, fontSize = size.sp, fontWeight = weight,
    maxLines = 1, overflow = TextOverflow.Ellipsis
  )
}

@Composable
private fun SolidButton(text: String, onClick: () -> Unit) {
  Text(
    text, color = ModDark, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1,
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(ModWhite)
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 8.dp)
  )
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
  Text(
    text, color = if (selected) ModDark else Color.White, fontSize = 12.sp, maxLines = 1,
    modifier = Modifier
      .clip(RoundedCornerShape(20.dp))
      .background(if (selected) ModWhite else ModCard)
      .border(BorderStroke(1.dp, ModLine), RoundedCornerShape(20.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 6.dp)
  )
}

@Composable
private fun SearchBox(value: String, hint: String, modifier: Modifier, onChange: (String) -> Unit) {
  BasicTextField(
    value = value,
    onValueChange = onChange,
    singleLine = true,
    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
    cursorBrush = SolidColor(Color.White),
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(ModCard)
      .border(BorderStroke(1.dp, ModLine), RoundedCornerShape(10.dp))
      .padding(horizontal = 12.dp, vertical = 9.dp),
    decorationBox = { field ->
      Box {
        if (value.isEmpty()) Text(hint, color = ModGrey, fontSize = 13.sp, maxLines = 1)
        field()
      }
    }
  )
}

private fun openUrl(url: String): HttpURLConnection {
  val connection = URL(url).openConnection() as HttpURLConnection
  connection.setRequestProperty("User-Agent", "DUDEXSPYOG/BlackHole-Client")
  connection.connectTimeout = 15000
  connection.readTimeout = 30000
  if (connection.responseCode != 200) error("server answered ${connection.responseCode}")
  return connection
}

private fun getText(url: String): String =
  openUrl(url).inputStream.bufferedReader().use { it.readText() }

private fun encode(text: String): String = URLEncoder.encode(text, "UTF-8")

private fun search(query: String, category: String, minecraft: String, loader: String): List<ModrinthHit> {
  val facets = mutableListOf(
    "[\"project_type:mod\"]",
    "[\"versions:$minecraft\"]",
    "[\"categories:$loader\"]"
  )
  if (category.isNotEmpty()) facets.add("[\"categories:$category\"]")
  val url = "https://api.modrinth.com/v2/search?limit=30&query=" + encode(query) +
    "&facets=" + encode(facets.joinToString(",", "[", "]"))
  val array = JSONObject(getText(url)).getJSONArray("hits")
  return (0 until array.length()).map { i ->
    val o = array.getJSONObject(i)
    ModrinthHit(
      o.getString("project_id"), o.getString("title"),
      o.optString("description"), o.optString("icon_url").takeIf { it != "null" }.orEmpty()
    )
  }
}

/** Downloads the newest matching file, and any mods it says it requires */
private fun install(project: String, minecraft: String, loader: String, dir: File, done: MutableSet<String>) {
  if (!done.add(project)) return
  val loaders = if (loader == "quilt") "[\"quilt\",\"fabric\"]" else "[\"$loader\"]"
  val url = "https://api.modrinth.com/v2/project/$project/version?loaders=" + encode(loaders) +
    "&game_versions=" + encode("[\"$minecraft\"]")
  val versions = JSONArray(getText(url))
  if (versions.length() == 0) error("no file for $minecraft $loader")
  val chosen = versions.getJSONObject(0)

  val dependencies = chosen.getJSONArray("dependencies")
  for (i in 0 until dependencies.length()) {
    val d = dependencies.getJSONObject(i)
    val id = d.optString("project_id")
    if (d.optString("dependency_type") == "required" && id.isNotEmpty() && id != "null") {
      install(id, minecraft, loader, dir, done)
    }
  }

  val files = chosen.getJSONArray("files")
  var file = files.getJSONObject(0)
  for (i in 0 until files.length()) {
    if (files.getJSONObject(i).optBoolean("primary")) file = files.getJSONObject(i)
  }
  val name = File(file.getString("filename")).name
  val target = File(dir, name)
  // Already there, switched on or off: leave it alone
  if (target.exists() || File(dir, "$name.disabled").exists()) return

  dir.mkdirs()
  val part = File(dir, "$name.part")
  try {
    openUrl(file.getString("url")).inputStream.use { input ->
      part.outputStream().use { input.copyTo(it) }
    }
    val sha1 = MessageDigest.getInstance("SHA-1").digest(part.readBytes())
      .joinToString("") { "%02x".format(it) }
    if (sha1 != file.getJSONObject("hashes").getString("sha1")) error("download was damaged")
    if (!part.renameTo(target)) error("could not save $name")
  } finally {
    part.delete()
  }
}

private fun importJar(context: Context, uri: Uri, dir: File): Boolean = runCatching {
  val name = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
    val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
    if (cursor.moveToFirst() && column >= 0) cursor.getString(column) else null
  } ?: return@runCatching false
  if (!name.endsWith(".jar", ignoreCase = true)) return@runCatching false
  dir.mkdirs()
  context.contentResolver.openInputStream(uri)!!.use { input ->
    File(dir, File(name).name).outputStream().use { input.copyTo(it) }
  }
  true
}.getOrDefault(false)
