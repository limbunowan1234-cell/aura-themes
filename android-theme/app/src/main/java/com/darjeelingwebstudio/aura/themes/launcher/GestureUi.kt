package com.darjeelingwebstudio.aura.themes.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.darjeelingwebstudio.aura.themes.ui.Aura

/**
 * Home-screen gestures on empty space: double-tap, long-press, swipes and drawn shapes.
 * Gestures that start on an app or a widget are left to them.
 */
fun Modifier.homeGestures(
    onTrail: (List<Offset>) -> Unit,
    onStroke: (List<Offset>) -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit,
): Modifier = pointerInput(Unit) {
    var lastTap = 0L
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val onChild = down.isConsumed
        val points = mutableListOf(down.position)
        var moved = false
        var up: PointerInputChange? = null
        var aborted = false
        while (true) {
            val event = if (!moved && !onChild) {
                val remaining = viewConfiguration.longPressTimeoutMillis - (android.os.SystemClock.uptimeMillis() - down.uptimeMillis)
                withTimeoutOrNull(remaining.coerceAtLeast(1)) { awaitPointerEvent() }
            } else {
                awaitPointerEvent()
            }
            if (event == null) {
                // Held still: long-press.
                onLongPress()
                aborted = true
                break
            }
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) { up = change; break }
            if (event.changes.size > 1) { aborted = true; break }
            if (change.isConsumed && !moved) { aborted = true; break }   // a child is scrolling / dragging
            points.add(change.position)
            if (!moved && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
            if (moved) { change.consume(); onTrail(points.toList()) }
        }
        if (aborted) {
            // Wait for the finger to lift so the next gesture starts clean.
            while (true) { val e = awaitPointerEvent(); if (e.changes.none { it.pressed }) break }
            onTrail(emptyList())
            return@awaitEachGesture
        }
        if (moved) {
            onStroke(points)
        } else if (!onChild && up != null) {
            val t = up.uptimeMillis
            if (t - lastTap < viewConfiguration.doubleTapTimeoutMillis) { lastTap = 0; onDoubleTap() } else lastTap = t
        }
    }
}

/** Glowing line that follows a drawn gesture. */
@Composable
fun GestureTrail(points: List<Offset>, color: Color) {
    if (points.size < 2) return
    Canvas(Modifier.fillMaxSize()) {
        val path = Path().apply { moveTo(points[0].x, points[0].y); points.drop(1).forEach { lineTo(it.x, it.y) } }
        drawPath(path, color.copy(alpha = 0.18f), style = Stroke(22.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, color.copy(alpha = 0.35f), style = Stroke(10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

fun List<Offset>.toPts() = map { Pt(it.x, it.y) }

/** Mini drawing of a saved gesture. */
@Composable
fun GesturePreview(points: List<Pt>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (points.size < 2) return@Canvas
        val minX = points.minOf { it.x }; val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }; val maxY = points.maxOf { it.y }
        val scale = minOf(size.width / (maxX - minX).coerceAtLeast(1f), size.height / (maxY - minY).coerceAtLeast(1f)) * 0.8f
        val ox = (size.width - (maxX - minX) * scale) / 2; val oy = (size.height - (maxY - minY) * scale) / 2
        val path = Path().apply {
            points.forEachIndexed { i, p ->
                val x = ox + (p.x - minX) * scale; val y = oy + (p.y - minY) * scale
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, 3.dp.toPx(), Offset(ox + (points[0].x - minX) * scale, oy + (points[0].y - minY) * scale))
    }
}

@Composable
private fun Panel(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(Color(0xFA050506)).statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Aura.Ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Close", color = Aura.Dim, modifier = Modifier.clickable(onClick = onClose).padding(8.dp))
        }
        content()
    }
}

@Composable
fun AppChooser(title: String, apps: List<AppEntry>, onPick: (AppEntry) -> Unit, onClose: () -> Unit) {
    Panel(title, onClose) {
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            items(apps, key = { it.key }) { app ->
                Text(app.label, color = Aura.Ink, fontSize = 20.sp, fontWeight = FontWeight.Light,
                    modifier = Modifier.fillMaxWidth().clickable { onPick(app) }.padding(vertical = 10.dp))
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, sub: String?, trailing: @Composable () -> Unit, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Aura.Ink, fontSize = 17.sp)
            if (sub != null) Text(sub, color = Aura.Dim, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}

@Composable
fun GestureSettings(
    actions: List<Pair<GestureSlot, String>>,
    lockServiceOn: Boolean,
    gestures: List<Pair<String, SavedGesture>>,
    onPick: (GestureSlot) -> Unit,
    onOpenAccessibility: () -> Unit,
    onAddGesture: () -> Unit,
    onDeleteGesture: (SavedGesture) -> Unit,
    onClose: () -> Unit,
) {
    val needsLock = actions.any { it.second.endsWith("lock") } && !lockServiceOn
    Panel("Gestures", onClose) {
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(actions, key = { it.first.key }) { (slot, label) ->
                SettingRow(slot.label, label, trailing = { Text("Change", color = Aura.Dim) }, onClick = { onPick(slot) })
            }
            if (needsLock) item {
                Column(
                    Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(16.dp)).background(Aura.Surface)
                        .border(1.dp, Aura.Line, RoundedCornerShape(16.dp)).padding(14.dp),
                ) {
                    Text("Lock screen needs one switch", color = Aura.Ink, fontSize = 15.sp)
                    Text(
                        "1. Tap Turn on → Installed apps → Launcher AD Lock → On.\n" +
                            "2. If Android says “Restricted setting”: open Settings → Apps → Launcher AD → ⋮ → Allow restricted settings, then try again. " +
                            "Android does this for every app installed from an APK.\n" +
                            "It only turns the screen off; it doesn't read anything on screen.",
                        color = Aura.Dim, fontSize = 12.sp, lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onOpenAccessibility) { Text("Turn on") }
                }
            }
            item {
                Spacer(Modifier.height(18.dp))
                Text("DRAWN GESTURES", color = Aura.Faint, fontSize = 11.sp, letterSpacing = 1.5.sp)
                Text(
                    "Draw a shape on an empty part of the home screen to open an app. Straight lines are swipes; any other shape is matched to these.",
                    color = Aura.Dim, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(vertical = 6.dp),
                )
            }
            items(gestures, key = { it.second.appKey + it.second.points.size + it.second.points.first().x }) { (label, g) ->
                SettingRow(label, null, trailing = {
                    GesturePreview(g.points, Aura.Ink, Modifier.size(44.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("Delete", color = Aura.Dim, modifier = Modifier.clickable { onDeleteGesture(g) }.padding(6.dp))
                })
            }
            item {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onAddGesture, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Aura.Ink, contentColor = Aura.Black),
                ) { Text("Add drawn gesture") }
            }
        }
    }
}

/** Pick what a gesture does: a built-in action or any app. */
@Composable
fun ActionChooser(title: String, apps: List<AppEntry>, onPick: (String) -> Unit, onClose: () -> Unit) {
    Panel(title, onClose) {
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item { Text("ACTIONS", color = Aura.Faint, fontSize = 11.sp, letterSpacing = 1.5.sp, modifier = Modifier.padding(vertical = 6.dp)) }
            items(GestureActions.LABELS.entries.toList(), key = { it.key }) { (name, label) ->
                Text(label, color = Aura.Ink, fontSize = 20.sp, fontWeight = FontWeight.Light,
                    modifier = Modifier.fillMaxWidth().clickable { onPick(name) }.padding(vertical = 10.dp))
            }
            item { Text("OPEN AN APP", color = Aura.Faint, fontSize = 11.sp, letterSpacing = 1.5.sp, modifier = Modifier.padding(top = 18.dp, bottom = 6.dp)) }
            items(apps, key = { it.key }) { app ->
                Text(app.label, color = Aura.Ink, fontSize = 20.sp, fontWeight = FontWeight.Light,
                    modifier = Modifier.fillMaxWidth().clickable { onPick("app:" + app.key) }.padding(vertical = 10.dp))
            }
        }
    }
}

/** Full-screen pad to record the shape for [appLabel]. */
@Composable
fun DrawPad(
    appLabel: String,
    similarTo: (List<Pt>) -> String?,
    onSave: (List<Pt>) -> Unit,
    onCancel: () -> Unit,
) {
    val points = remember { mutableStateListOf<Offset>() }
    var done by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val minShape = with(density) { 120.dp.toPx() }
    val minSwipe = with(density) { 60.dp.toPx() }
    val kind = if (done) Unistroke.classify(points.toPts(), minSwipe, minShape) else StrokeKind.NONE
    val clash = if (done && kind == StrokeKind.SHAPE) similarTo(points.toPts()) else null

    Column(Modifier.fillMaxSize().background(Color(0xFF050506)).statusBarsPadding().navigationBarsPadding().padding(20.dp)) {
        Text("Draw a shape for", color = Aura.Dim, fontSize = 14.sp)
        Text(appLabel, color = Aura.Ink, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
        Text(
            when {
                !done -> "One stroke, e.g. a letter, a zigzag or a circle."
                kind == StrokeKind.SHAPE && clash != null -> "Looks like your gesture for $clash. Try a different shape."
                kind == StrokeKind.SHAPE -> "Looks good. Save it, or draw again."
                kind == StrokeKind.NONE -> "Too small. Draw bigger."
                else -> "Straight lines are swipes. Draw a shape instead."
            },
            color = if (done && (kind != StrokeKind.SHAPE || clash != null)) Aura.Warn else Aura.Dim, fontSize = 13.sp,
        )
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp).clip(RoundedCornerShape(24.dp))
                .border(1.dp, Aura.Line, RoundedCornerShape(24.dp))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { points.clear(); done = false; points.add(it) },
                        onDragEnd = { done = true },
                    ) { change, _ -> change.consume(); points.add(change.position) }
                },
        ) {
            GestureTrail(points.toList(), Aura.Ink)
            if (points.isEmpty()) Text("draw here", color = Aura.Faint, modifier = Modifier.align(Alignment.Center))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
            Button(
                onClick = { onSave(Unistroke.resample(points.toPts(), 64)) },
                enabled = done && kind == StrokeKind.SHAPE && clash == null,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Aura.Ink, contentColor = Aura.Black),
            ) { Text("Save") }
        }
    }
}
