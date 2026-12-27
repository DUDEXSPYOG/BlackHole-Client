package com.movtery.zalithlauncher.ui.screens.game.elements

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.ControlSettings
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.enums.MouseControlMode
import com.movtery.zalithlauncher.setting.enums.ResolutionRule
import com.movtery.zalithlauncher.ui.AndroidStringText
import com.movtery.zalithlauncher.ui.components.MenuState
import com.movtery.zalithlauncher.ui.control.gyroscope.isGyroscopeAvailable
import com.movtery.zalithlauncher.ui.screens.content.BlackholeAccent
import com.movtery.zalithlauncher.viewmodel.GamepadViewModel

/** The logo without its black square: brightness becomes opacity */
private val logoFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0f, 0f, 0f, 0f, 255f,
            0f, 0f, 0f, 0f, 255f,
            0f, 0f, 0f, 0f, 255f,
            0.36f, 0.7f, 0.14f, 0f, -20f
        )
    )
)

@Composable
fun BlackholeLogo(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.bh_fg),
        contentDescription = null,
        colorFilter = logoFilter,
        alpha = 0.85f,
        modifier = modifier.scale(1.5f)
    )
}

/**
 * Blackhole in-game menu. It takes the same values as the launcher menu it replaces,
 * some of which are no longer shown.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun BlackholeGameMenu(
    state: MenuState,
    controlMenuTabIndex: Int,
    onControlMenuTabChange: (Int) -> Unit,
    gamepadViewModel: GamepadViewModel,
    closeScreen: () -> Unit,
    onForceClose: () -> Unit,
    onSwitchLog: () -> Unit,
    onOpenNoteWeaver: () -> Unit,
    enableTerracotta: Boolean,
    onOpenTerracottaMenu: () -> Unit,
    onRefreshWindowSize: () -> Unit,
    onInputMethod: () -> Unit,
    onSendKeycode: () -> Unit,
    onReplacementControl: () -> Unit,
    onEditLayout: () -> Unit,
    onShowToast: (AndroidStringText, Int) -> Unit
) {
    val context = LocalContext.current
    remember { BlackholeAccent.load(context) }
    val gyroscope = remember { isGyroscopeAvailable(context) }
    val visible = state == MenuState.SHOW
    BackHandler(enabled = visible, onBack = closeScreen)

    fun closeThen(action: () -> Unit) {
        action()
        closeScreen()
    }

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = closeScreen
                    )
            )
            Panel(Modifier.align(Alignment.CenterStart)) {
                Text("CONTROLS", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Pair2(
                    { Tile(it, "Keyboard", "Open typing") { closeThen(onInputMethod) } },
                    { Tile(it, "Send key", "F3, Esc, Tab...") { closeThen(onSendKeycode) } }
                )
                Pair2(
                    { Tile(it, "Edit buttons", "Move, resize") { closeThen(onEditLayout) } },
                    { Tile(it, "Change layout", "Pick another") { closeThen(onReplacementControl) } }
                )
                Bar(
                    "Button opacity", GameUiSettings.controlsOpacity.state, 0, 100, "%",
                    { GameUiSettings.controlsOpacity.updateState(it) },
                    { GameUiSettings.controlsOpacity.save() }
                )
                Bar(
                    "Touch sensitivity", ControlSettings.mouseCaptureSensitivity.state, 25, 300, "%",
                    { ControlSettings.mouseCaptureSensitivity.updateState(it) },
                    { ControlSettings.mouseCaptureSensitivity.save() }
                )
                Pair2(
                    {
                        Switch(it, "Gyroscope", gyroscope && ControlSettings.gyroscopeControl.state) { on ->
                            if (gyroscope) ControlSettings.gyroscopeControl.save(on)
                        }
                    },
                    {
                        Switch(it, "Gesture", ControlSettings.gestureControl.state) { on ->
                            ControlSettings.gestureControl.save(on)
                        }
                    }
                )
            }
            Panel(Modifier.align(Alignment.CenterEnd)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BlackholeLogo(Modifier.size(30.dp))
                    Text("BLACKHOLE MENU", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Pair2(
                    { Switch(it, "Show FPS", GameUiSettings.showFPS.state) { on -> GameUiSettings.showFPS.save(on) } },
                    { Switch(it, "Show memory", GameUiSettings.showMemory.state) { on -> GameUiSettings.showMemory.save(on) } }
                )
                Pair2(
                    {
                        Switch(it, "Touchpad mode", ControlSettings.mouseControlMode.state == MouseControlMode.SLIDE) { on ->
                            ControlSettings.mouseControlMode.save(if (on) MouseControlMode.SLIDE else MouseControlMode.CLICK)
                        }
                    },
                    { Switch(it, "Hide mouse", ControlSettings.hideMouse.state) { on -> ControlSettings.hideMouse.save(on) } }
                )
                Bar(
                    "Resolution", RendererSettings.resolutionRatio.state, 25, 100, "%",
                    { RendererSettings.resolutionRatio.updateState(it) },
                    {
                        RendererSettings.resolutionRule.save(ResolutionRule.PERCENTAGE)
                        RendererSettings.resolutionRatio.save()
                        onRefreshWindowSize()
                    }
                )
                Bar(
                    "Mouse size", ControlSettings.mouseSize.state, 5, 50, " dp",
                    { ControlSettings.mouseSize.updateState(it) },
                    { ControlSettings.mouseSize.save() }
                )
                Wide("RESUME GAME", BlackholeAccent.color, Color(0xFF101014), closeScreen)
                Wide("FORCE CLOSE", Color(0xFF3A1620), Color.White, onForceClose)
            }
        }
    }
}

@Composable
private fun Panel(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .padding(8.dp)
            .width(250.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xEE0C0C12))
            .border(BorderStroke(1.dp, BlackholeAccent.color.copy(alpha = 0.4f)), RoundedCornerShape(16.dp))
            // taps inside the panel must not close the menu
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content
    )
}

@Composable
private fun Pair2(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        first(Modifier.weight(1f))
        second(Modifier.weight(1f))
    }
}

@Composable
private fun Tile(modifier: Modifier, title: String, detail: String, on: Boolean = false, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (on) BlackholeAccent.color.copy(alpha = 0.22f) else Color(0xFF1B1C25))
            .border(
                BorderStroke(1.dp, if (on) BlackholeAccent.color else Color(0xFF34364A)),
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp)
    ) {
        Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(detail, color = Color(0xFFA4A7B0), fontSize = 9.sp, maxLines = 1)
    }
}

@Composable
private fun Switch(modifier: Modifier, title: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Tile(modifier, title, if (value) "On" else "Off", value) { onChange(!value) }
}

@Composable
private fun Bar(
    title: String, value: Int, min: Int, max: Int, unit: String,
    onChange: (Int) -> Unit, onDone: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF1B1C25))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text("$title: $value$unit", color = Color.White, fontSize = 11.sp)
        Slider(
            value = value.coerceIn(min, max).toFloat(),
            onValueChange = { onChange(it.toInt()) },
            onValueChangeFinished = onDone,
            valueRange = min.toFloat()..max.toFloat(),
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = BlackholeAccent.color),
            modifier = Modifier.height(28.dp)
        )
    }
}

@Composable
private fun Wide(text: String, background: Color, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
