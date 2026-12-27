package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private var introPlayed = false
private const val SECONDS = 3.6f

private class Star(val angle: Float, val radius: Float, val speed: Float, val width: Float)

private fun part(value: Float) = value.coerceIn(0f, 1f)
private fun ease(value: Float) = 1f - (1f - part(value)).pow(3)

/**
 * Opening animation, shown once each time the app starts.
 * This is the startup screen, so it carries the notice the licence asks for.
 */
@Composable
fun BlackholeIntro() {
    var visible by remember { mutableStateOf(!introPlayed) }
    if (!visible) return

    // counted from real frames, so it also plays when animations are off on the phone
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (time.floatValue < SECONDS) {
            val now = withFrameNanos { it }
            // a slow first frame must not skip the animation
            time.floatValue += ((now - last) / 1e9f).coerceAtMost(0.05f)
            last = now
        }
        introPlayed = true
        visible = false
    }
    val wall = ImageBitmap.imageResource(R.drawable.bh_home)
    val stars = remember {
        val random = Random(3)
        List(220) {
            Star(random.nextFloat() * 6.283f, 90f + random.nextFloat() * 710f,
                0.7f + random.nextFloat() * 0.8f, 1f + random.nextFloat() * 1.6f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - part((time.floatValue - 3.05f) / 0.55f) }
            .background(Color.Black)
            // nothing behind the animation can be touched
            .pointerInput(Unit) { detectTapGestures {} }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val t = time.floatValue
            val z = ease(t / 2f)
            val fit = max(size.width / wall.width, size.height / wall.height)
            // the black hole inside the wallpaper
            val hole = Offset(
                0.255f * wall.width * fit - (wall.width * fit - size.width) / 2f,
                0.483f * wall.height * fit - (wall.height * fit - size.height) / 2f
            )
            val at = Offset(
                size.width / 2f + (hole.x - size.width / 2f) * z,
                size.height / 2f + (hole.y - size.height / 2f) * z
            )
            val zoom = 5.5f.pow(1f - z) * fit
            withTransform({
                translate(at.x - 0.255f * wall.width * zoom, at.y - 0.483f * wall.height * zoom)
                scale(zoom, zoom, Offset.Zero)
            }) {
                drawImage(wall, alpha = part(t / 0.7f))
            }
            val unit = size.height / 576f
            stars.forEach { star ->
                val progress = part(t * star.speed / 2.3f)
                if (progress < 1f) {
                    val points = List(7) { j ->
                        val q = part(progress - j * 0.012f)
                        val r = (star.radius * (1f - q * q) + 28f) * unit
                        val a = star.angle + q * q * 5f
                        Offset(at.x + r * cos(a), at.y + r * 0.45f * sin(a))
                    }
                    for (j in 0 until 6) {
                        drawLine(
                            Color(0xFFE1E8FF), points[j], points[j + 1], star.width * unit,
                            StrokeCap.Round, alpha = 0.9f * part(t / 0.4f) * (1f - progress)
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 24.dp)
                .graphicsLayer {
                    val a = ease((time.floatValue - 1.2f) / 0.8f)
                    alpha = a
                    translationX = (1f - a) * 90.dp.toPx()
                },
            horizontalAlignment = Alignment.End
        ) {
            Text("BLACKHOLE CLIENT", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text("MOBILE JAVA EDITION", color = Color(0xFFBEC2CD), fontSize = 13.sp)
        }
        Text(
            "Unofficial Modified Version",
            color = Color(0xFFC8C8D2),
            fontSize = 11.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .graphicsLayer { alpha = part((time.floatValue - 0.5f) / 0.6f) }
        )
    }
}
