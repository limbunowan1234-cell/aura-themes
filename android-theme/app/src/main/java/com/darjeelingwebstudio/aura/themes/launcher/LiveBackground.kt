package com.darjeelingwebstudio.aura.themes.launcher

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.compose.runtime.withFrameNanos
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Animated, tilt-reactive background drawn by the launcher itself (the system wallpaper is
 * hidden while it's on). Runs only while the home screen is in front, to save battery.
 * [frozenSeconds] draws a fixed frame (screenshot tests).
 */
@Composable
/** [compact]: widgets are on screen, so the Text style's eclipse shrinks into the top-right corner. */
fun LiveBackground(style: HomeStyle, modifier: Modifier = Modifier, frozenSeconds: Float? = null, compact: Boolean = false) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val state by lifecycle.currentStateAsState()
    val resumed = state.isAtLeast(Lifecycle.State.RESUMED) && frozenSeconds == null
    var t by remember { mutableFloatStateOf(frozenSeconds ?: 0f) }
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(resumed) {
        if (!resumed) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) t += (now - last) / 1e9f
                last = now
            }
        }
    }
    DisposableEffect(resumed) {
        if (!resumed) return@DisposableEffect onDispose {}
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                // Smoothed tilt, -1..1.
                tiltX += ((-e.values[0] / 9.81f).coerceIn(-1f, 1f) - tiltX) * 0.08f
                tiltY += (((e.values[1] - 6f) / 9.81f).coerceIn(-1f, 1f) - tiltY) * 0.08f
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }

    val stars = remember { val r = Random(7); List(170) { floatArrayOf(r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat()) } }
    val rays = remember { val r = Random(11); List(110) { floatArrayOf(r.nextFloat(), r.nextFloat(), r.nextFloat()) } }
    val drops = remember { val r = Random(5); List(60) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.5f + r.nextFloat()) } }
    val accent = style.accent

    Canvas(modifier.fillMaxSize()) {
        when (style) {
            HomeStyle.HUD -> drawHud(t, tiltX, tiltY, accent)
            HomeStyle.TERMINAL -> drawRain(t, tiltX, drops, accent)
            HomeStyle.GLASS -> drawAurora(t, tiltX, tiltY)
            // Ring sits in each layout's empty space: under the clock for Text, behind the clock for Orbit.
            HomeStyle.TEXT -> if (compact) drawSpace(t, tiltX, tiltY, stars, rays, ringAt = 0.115f, radius = 0.085f, ringX = 0.8f)
                else drawSpace(t, tiltX, tiltY, stars, rays, ringAt = 0.47f, radius = 0.21f)
            HomeStyle.ORBIT -> drawSpace(t, tiltX, tiltY, stars, rays, ringAt = 0.36f)
            else -> drawSpace(t, tiltX, tiltY, stars, rays, ringAt = 0.27f)
        }
    }
}

private fun DrawScope.drawSpace(t: Float, tx: Float, ty: Float, stars: List<FloatArray>, rays: List<FloatArray>, ringAt: Float, radius: Float = 0.26f, ringX: Float = 0.5f) {
    drawRect(Color(0xFF020203))
    val w = size.width; val h = size.height
    for (s in stars) {
        val depth = 0.3f + s[2] * 0.7f
        val x = ((s[0] * w + t * 4f * depth + tx * 40f * depth) % w + w) % w
        val y = ((s[1] * h + ty * 40f * depth) % h + h) % h
        val twinkle = 0.45f + 0.55f * (0.5f + 0.5f * sin(t * (0.6f + s[3] * 1.8f) + s[3] * 20f))
        drawCircle(Color.White.copy(alpha = 0.18f + 0.6f * depth * twinkle), radius = 0.6f + 1.6f * depth, center = Offset(x, y))
    }
    val c = Offset(w * ringX + tx * 18f, h * ringAt + ty * 18f)
    val r = min(w, h) * radius
    drawCircle(
        Brush.radialGradient(listOf(Color(0x55FFF6E8), Color(0x18FFF6E8), Color.Transparent), center = c, radius = r * 2.6f),
        radius = r * 2.6f, center = c,
    )
    val spin = t * 0.02f
    for (ray in rays) {
        val a = (ray[0] * 2 * PI + spin).toFloat()
        val len = r * (1.15f + ray[1] * (0.9f + 0.25f * sin(t * 0.5f + ray[2] * 9f)))
        drawLine(
            Color(0xFFFFF3E0).copy(alpha = 0.05f + 0.10f * ray[2]),
            start = Offset(c.x + cos(a) * r, c.y + sin(a) * r),
            end = Offset(c.x + cos(a) * len, c.y + sin(a) * len),
            strokeWidth = 1f + ray[2] * 2f,
        )
    }
    drawCircle(Color.Black, radius = r, center = c)
    drawCircle(Color(0xFFFFF6E8), radius = r, center = c, style = Stroke(width = 3f))
    drawCircle(Color(0x66FFF6E8), radius = r + 4f, center = c, style = Stroke(width = 5f))
}

/** Falling code: bright heads with fading tails, a few columns drifting with tilt. */
private fun DrawScope.drawRain(t: Float, tx: Float, drops: List<FloatArray>, color: Color) {
    drawRect(Color(0xFF000400))
    val cols = drops.size
    val colW = size.width / cols
    val tail = size.height * 0.28f
    drops.forEachIndexed { i, d ->
        val speed = size.height * 0.12f * d[2]
        val head = ((d[1] * (size.height + tail) + t * speed) % (size.height + tail)) - tail * 0.2f
        val x = i * colW + colW / 2 + tx * 12f * d[2]
        drawLine(
            Brush.verticalGradient(listOf(Color.Transparent, color.copy(alpha = 0.22f * d[2])), startY = head - tail, endY = head),
            Offset(x, head - tail), Offset(x, head), strokeWidth = 2.2f,
        )
        // Glyph-like dashes along the tail.
        var y = head - 14f
        var k = 0
        while (y > head - tail && k < 8) {
            drawLine(color.copy(alpha = 0.10f * d[2] * (1f - (head - y) / tail)), Offset(x - 4f, y), Offset(x + 4f, y), strokeWidth = 2f)
            y -= 22f; k++
        }
        drawCircle(color.copy(alpha = 0.7f * d[2].coerceAtMost(1f)), 2.4f, Offset(x, head))
    }
}

private fun DrawScope.drawHud(t: Float, tx: Float, ty: Float, HUD: Color) {
    drawRect(Color(0xFF01060A))
    val step = 48f
    val ox = (tx * 20f + t * 6f) % step
    val oy = (ty * 20f) % step
    var x = -step + ox
    while (x < size.width + step) { drawLine(HUD.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1f); x += step }
    var y = -step + oy
    while (y < size.height + step) { drawLine(HUD.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1f); y += step }
    // Scanning line.
    val scan = (t * 0.18f % 1f) * size.height
    drawRect(
        Brush.verticalGradient(listOf(Color.Transparent, HUD.copy(alpha = 0.10f), Color.Transparent), startY = scan - 60f, endY = scan + 60f),
        topLeft = Offset(0f, scan - 60f), size = androidx.compose.ui.geometry.Size(size.width, 120f),
    )
    drawCircle(
        Brush.radialGradient(listOf(HUD.copy(alpha = 0.10f), Color.Transparent), center = Offset(size.width / 2, size.height * 0.3f), radius = size.width),
        radius = size.width, center = Offset(size.width / 2, size.height * 0.3f),
    )
}

private fun DrawScope.drawAurora(t: Float, tx: Float, ty: Float) {
    drawRect(Color(0xFF07060F))
    val blobs = listOf(
        Triple(Color(0xFF7B3CFF), 0.25f, 0.20f),
        Triple(Color(0xFF00C2FF), 0.80f, 0.35f),
        Triple(Color(0xFFFF3DA6), 0.40f, 0.70f),
        Triple(Color(0xFF3D5AFE), 0.75f, 0.88f),
    )
    blobs.forEachIndexed { i, (color, bx, by) ->
        val c = Offset(
            size.width * (bx + 0.08f * sin(t * 0.15f + i * 1.7f)) + tx * 30f * (i + 1),
            size.height * (by + 0.05f * cos(t * 0.12f + i)) + ty * 30f * (i + 1),
        )
        val r = size.width * (0.55f + 0.08f * sin(t * 0.2f + i))
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.45f), Color.Transparent), center = c, radius = r), radius = r, center = c)
    }
}
