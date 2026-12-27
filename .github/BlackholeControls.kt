package com.movtery.zalithlauncher.ui.screens.content

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.layer_controller.data.lang.createTranslatable
import com.movtery.layer_controller.layout.ControlLayout
import com.movtery.layer_controller.layout.EmptyControlLayout
import com.movtery.layer_controller.layout.EmptyLayoutInfo
import com.movtery.layer_controller.utils.newRandomFileName
import com.movtery.layer_controller.utils.saveToFile
import com.movtery.zalithlauncher.game.control.ControlData
import com.movtery.zalithlauncher.game.control.ControlManager
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.setting.ControlSettings
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.ui.activities.startEditorActivity
import com.movtery.zalithlauncher.utils.file.shareFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val CCard = Color(0xFF1D1F27)
private val CLine = Color(0xFF353842)
private val CGrey = Color(0xFFA4A7B0)

/** Blackhole controls page. Added by DUDEXSPYOG's unofficial modified version. */
@Composable
fun BlackholeControls() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val layouts by ControlManager.dataList.collectAsStateWithLifecycle()
  val selected by ControlManager.selectedLayout.collectAsStateWithLifecycle()
  var toDelete by remember { mutableStateOf<ControlData?>(null) }

  fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

  // Reload after coming back from the layout editor
  LifecycleResumeEffect(Unit) {
    ControlManager.checkDefaultAndRefresh(context)
    onPauseOrDispose {}
  }

  fun add(layout: ControlLayout) {
    scope.launch {
      withContext(Dispatchers.IO) {
        runCatching { layout.saveToFile(File(PathManager.DIR_CONTROL_LAYOUTS, "${newRandomFileName()}.json")) }
      }.onFailure { toast("Could not save: ${it.message}") }
      ControlManager.refresh()
    }
  }

  val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    scope.launch {
      runCatching {
        val stream = context.contentResolver.openInputStream(uri) ?: error("cannot open file")
        ControlManager.importControl(
          inputStream = stream,
          onSerializationError = { scope.launch { toast("This is not a control layout file") } },
          catchedError = { e -> scope.launch { toast("Import failed: ${e.message}") } },
          onFinished = { ControlManager.refresh() }
        )
      }.onFailure { toast("Import failed: ${it.message}") }
    }
  }

  Row(modifier = Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    Column(modifier = Modifier.width(200.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
      Text("CONTROLS", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
      LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(layouts) { data ->
          val info = remember(data) { data.controlLayout.pack().info }
          val active = data.file.name == selected?.file?.name
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(CCard)
              .border(
                BorderStroke(if (active) 2.dp else 1.dp, if (active) BlackholeAccent.color else CLine),
                RoundedCornerShape(10.dp)
              )
              .clickable { ControlManager.selectControl(data) }
              .padding(horizontal = 10.dp, vertical = 7.dp)
          ) {
            Text(
              info.name.translate().ifBlank { data.file.name } + if (active) "  \u2713" else "",
              color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1
            )
            Text(
              if (data.isSupport) "by ${info.author.translate()} \u2022 ${info.versionName}" else "Not supported",
              color = CGrey, fontSize = 10.sp, maxLines = 1
            )
          }
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CButton("+ NEW") {
          add(
            EmptyControlLayout.copy(
              info = EmptyLayoutInfo.copy(
                name = createTranslatable(default = "My layout ${layouts.size + 1}"),
                author = createTranslatable(default = "me"),
                versionName = "1.0"
              )
            )
          )
        }
        CButton("IMPORT") { picker.launch(arrayOf("*/*")) }
        CButton("RELOAD") { ControlManager.refresh() }
      }
    }

    Column(
      modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      val data = selected
      if (data == null) {
        Text("No layout selected", color = CGrey, fontSize = 13.sp)
      } else {
        Preview(data)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          CButton("\u270E EDIT LAYOUT", solid = true) { startEditorActivity(context, data.file) }
          CButton("COPY") { add(data.controlLayout.pack()) }
          CButton("SHARE") { shareFile(context, data.file) }
          CButton("DELETE") { toDelete = data }
        }
      }
      SettingSlider(
        "Button opacity", GameUiSettings.controlsOpacity.state, 0..100,
        { GameUiSettings.controlsOpacity.updateState(it) }, { GameUiSettings.controlsOpacity.save() }
      )
      SettingSlider(
        "Touch sensitivity", ControlSettings.mouseCaptureSensitivity.state, 25..300,
        { ControlSettings.mouseCaptureSensitivity.updateState(it) },
        { ControlSettings.mouseCaptureSensitivity.save() }
      )
    }
  }

  toDelete?.let { data ->
    Dialog(onDismissRequest = { toDelete = null }) {
      Column(Modifier.clip(RoundedCornerShape(14.dp)).background(CCard).padding(18.dp)) {
        Text("Delete this control layout?", color = Color.White, fontSize = 14.sp)
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          CButton("CANCEL") { toDelete = null }
          CButton("DELETE", solid = true) {
            ControlManager.deleteControl(data)
            toDelete = null
          }
        }
      }
    }
  }
}

/** A simple picture of where the buttons of a layout sit */
@Composable
private fun Preview(data: ControlData) {
  val layout = remember(data) { data.controlLayout.pack() }
  BoxWithConstraints(
    modifier = Modifier
      .fillMaxWidth()
      .height(160.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(Brush.radialGradient(listOf(Color(0xFF000000), Color(0xFF1C1A28), Color(0xFF0C0C12))))
      .border(BorderStroke(1.dp, CLine), RoundedCornerShape(12.dp))
  ) {
    val width = maxWidth
    val height = maxHeight
    layout.layers.filter { !it.hide }.forEach { layer ->
      layer.joystickButtons.forEach { joystick ->
        Box(
          Modifier
            .offset((width - 56.dp) * (joystick.position.x / 10000f), (height - 56.dp) * (joystick.position.y / 10000f))
            .size(56.dp)
            .background(Color(0x22FFFFFF), CircleShape)
            .border(BorderStroke(1.dp, Color(0x66FFFFFF)), CircleShape)
        )
      }
      layer.normalButtons.forEach { button ->
        Box(
          modifier = Modifier
            .offset((width - 32.dp) * (button.position.x / 10000f), (height - 20.dp) * (button.position.y / 10000f))
            .size(32.dp, 20.dp)
            .background(Color(0x22FFFFFF), RoundedCornerShape(5.dp))
            .border(BorderStroke(1.dp, Color(0x55FFFFFF)), RoundedCornerShape(5.dp)),
          contentAlignment = Alignment.Center
        ) {
          Text(button.text.translate(), color = Color.White, fontSize = 7.sp, maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun SettingSlider(title: String, value: Int, range: IntRange, onChange: (Int) -> Unit, onDone: () -> Unit) {
  Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CCard).padding(horizontal = 10.dp, vertical = 4.dp)
  ) {
    Text("$title: $value%", color = Color.White, fontSize = 12.sp)
    Slider(
      value = value.toFloat(),
      onValueChange = { onChange(it.toInt()) },
      onValueChangeFinished = onDone,
      valueRange = range.first.toFloat()..range.last.toFloat(),
      colors = SliderDefaults.colors(thumbColor = BlackholeAccent.color, activeTrackColor = BlackholeAccent.color)
    )
  }
}

@Composable
private fun CButton(text: String, solid: Boolean = false, onClick: () -> Unit) {
  Text(
    text, color = if (solid) Color(0xFF101014) else Color.White, fontSize = 11.sp,
    fontWeight = FontWeight.Bold, maxLines = 1,
    modifier = Modifier
      .clip(RoundedCornerShape(7.dp))
      .background(if (solid) BlackholeAccent.color else CCard)
      .border(BorderStroke(1.dp, if (solid) Color.Transparent else CLine), RoundedCornerShape(7.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 9.dp, vertical = 7.dp)
  )
}
