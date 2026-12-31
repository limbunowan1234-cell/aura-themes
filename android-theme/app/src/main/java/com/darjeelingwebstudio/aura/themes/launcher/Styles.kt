package com.darjeelingwebstudio.aura.themes.launcher

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.darjeelingwebstudio.aura.themes.ui.Aura
import com.darjeelingwebstudio.aura.themes.ui.Inter
import com.darjeelingwebstudio.aura.themes.ui.Sora
import com.darjeelingwebstudio.aura.themes.widget.EclipseWidget
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Everything a home style needs to draw itself. */
class HomeUi(
    val style: HomeStyle,
    val now: Long,
    /** null = stats hidden. */
    val stats: Stats?,
    val favourites: List<AppEntry>,
    val appsLoaded: Boolean,
    val icons: IconProvider,
    val actions: AppActions,
    val animated: Boolean,
    /** The slideable widget stack, or null when there is nothing to show. */
    val widgets: (@Composable () -> Unit)?,
    val onSearch: () -> Unit,
    val onOpenDrawer: () -> Unit,
)

object Neon {
    val Cyan = Color(0xFF59E1FF)
    val Purple = Color(0xFF9B6BFF)
    val Pink = Color(0xFFFF5FB8)
    val Green = Color(0xFF3DFF7A)
    val Edge = Brush.linearGradient(listOf(Color(0xCC9B6BFF), Color(0x8859E1FF), Color(0x55FF5FB8)))
}

/** Whether this style's drawer shows icons (Text, HUD and Terminal are words only). */
val HomeStyle.iconic: Boolean get() = this == HomeStyle.ORBIT || this == HomeStyle.GLASS || this == HomeStyle.ECLIPSE

/** Monospace styles. */
val HomeStyle.mono: Boolean get() = this == HomeStyle.HUD || this == HomeStyle.TERMINAL

val HomeStyle.defaultAccent: Color get() = when (this) {
    HomeStyle.HUD -> Neon.Cyan
    HomeStyle.TERMINAL -> Neon.Green
    HomeStyle.GLASS -> Color.White
    else -> Aura.Ink
}

/** Accent colour the user picked (null = the style's own). */
val LocalAccent = androidx.compose.runtime.staticCompositionLocalOf<Color?> { null }

val HomeStyle.accent: Color
    @Composable get() = LocalAccent.current ?: defaultAccent

/** Accent choices (Material You-style "Wallpaper" uses the wallpaper's main colour). */
enum class Accent(val label: String, val color: Color?) {
    AUTO("Style", null),
    WHITE("White", Color(0xFFF2EFE9)),
    CYAN("Cyan", Color(0xFF59E1FF)),
    GREEN("Matrix", Color(0xFF3DFF7A)),
    AMBER("Amber", Color(0xFFFFC14D)),
    RED("Red", Color(0xFFFF5A5A)),
    VIOLET("Violet", Color(0xFFB18CFF)),
    PINK("Pink", Color(0xFFFF7AC6)),
    WALLPAPER("Wallpaper", null),
}

private val Mono = FontFamily.Monospace

fun clockText(context: Context, now: Long): String {
    val is24 = android.text.format.DateFormat.is24HourFormat(context)
    return SimpleDateFormat(if (is24) "HH:mm" else "h:mm", Locale.getDefault()).format(Date(now))
}

private fun dateText(now: Long, pattern: String = "EEEE, d MMMM") = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(now))

private fun hourOf(now: Long) = SimpleDateFormat("H", Locale.US).format(Date(now)).toInt()

@Composable
fun StyledHome(ui: HomeUi) {
    when (ui.style) {
        HomeStyle.TEXT -> TextHome(ui)
        HomeStyle.HUD -> HudHome(ui)
        HomeStyle.ORBIT -> OrbitHome(ui)
        HomeStyle.GLASS -> GlassHome(ui)
        HomeStyle.TERMINAL -> TerminalHome(ui)
        HomeStyle.ECLIPSE -> HomeBody(
            stack = { ui.widgets?.invoke() },
            dock = ui.favourites, appsLoaded = ui.appsLoaded, icons = ui.icons, actions = ui.actions,
            swipeArea = Modifier, onOpenDrawer = ui.onOpenDrawer, onSearch = ui.onSearch,
        )
    }
}

// ------------------------------------------------------------------ shared bits

/** An app as a word. Tap opens, long-press shows the app menu. */
@Composable
fun AppText(
    app: AppEntry,
    actions: AppActions,
    size: TextUnit,
    color: Color = Aura.Ink,
    weight: FontWeight = FontWeight.Light,
    family: FontFamily? = null,
    prefix: String? = null,
    modifier: Modifier = Modifier,
    label: String = app.label,
) {
    var menu by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            Modifier.combinedClickable(onClick = { actions.launch(app) }, onLongClick = { menu = true })
                .padding(vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (prefix != null) Text(prefix, color = color.copy(alpha = 0.45f), fontSize = size * 0.6f, fontFamily = family, modifier = Modifier.padding(end = 12.dp))
            Text(
                label, color = color, fontSize = size, fontWeight = weight, fontFamily = family,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (app.isWork) Text("  work", color = Aura.Warn, fontSize = 11.sp)
        }
        AppMenu(menu, app, actions) { menu = false }
    }
}

@Composable
fun SearchPill(style: HomeStyle, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val accent = style.accent
    val shape = if (style.mono) RoundedCornerShape(2.dp) else RoundedCornerShape(28.dp)
    val base = modifier.fillMaxWidth().height(50.dp).clip(shape)
    val styled = when (style) {
        HomeStyle.HUD, HomeStyle.TERMINAL -> base.background(accent.copy(alpha = 0.06f)).border(1.dp, accent.copy(alpha = 0.55f), shape)
        HomeStyle.GLASS -> base.background(Color.White.copy(alpha = 0.08f)).border(1.dp, Neon.Edge, shape)
        HomeStyle.TEXT -> base.border(1.dp, Aura.Line, shape)
        else -> base.background(Color(0x66000000)).border(1.dp, Aura.Line, shape)
    }
    Row(styled.clickable(onClick = onClick).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        when (style) {
            HomeStyle.HUD -> Text("> search / command_", color = accent, fontFamily = Mono, fontSize = 14.sp)
            HomeStyle.TERMINAL -> Text("$ search or run a command █", color = accent, fontFamily = Mono, fontSize = 14.sp)
            else -> {
                Text("⌕", color = accent.copy(alpha = 0.8f), fontSize = 18.sp)
                Spacer(Modifier.width(12.dp))
                Text("Search, or try: torch · timer 5 min · 5 km in mi", color = accent.copy(alpha = 0.55f), fontSize = 14.sp, maxLines = 1)
            }
        }
    }
}

fun statsLine(s: Stats): String = buildList {
    if (s.battery >= 0) add("${s.battery}%" + if (s.charging) " ⚡" else "")
    if (s.ramPct >= 0) add("ram ${s.ramPct}%")
    if (s.storageFree >= 0) add("${StatsFormat.size(s.storageFree)} free")
    add("↓ ${StatsFormat.speed(s.down)}")
}.joinToString("  ·  ")

@Composable
private fun EmptyFavouritesHint(ui: HomeUi, color: Color = Aura.Dim) {
    if (ui.favourites.isEmpty() && ui.appsLoaded) {
        Text("Swipe up for apps · long-press one → Add to favourites", color = color, fontSize = 12.sp)
    }
}

// ------------------------------------------------------------------ TEXT

@Composable
private fun TextHome(ui: HomeUi) {
    val context = LocalContext.current
    val ink = ui.style.accent
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(16.dp))
        // The clock is a widget card, matching the cards in the stack below it.
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(TextCardFill)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(28.dp))
                .padding(horizontal = 22.dp, vertical = 18.dp),
        ) {
            Text(
                EclipseWidget.greeting(hourOf(ui.now)).uppercase(), color = ink.copy(alpha = 0.55f),
                fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 2.sp,
            )
            Text(clockText(context, ui.now), color = ink, fontFamily = Sora, fontSize = 80.sp, fontWeight = FontWeight.Light, lineHeight = 86.sp)
            Text(dateText(ui.now), color = ink.copy(alpha = 0.75f), fontFamily = Inter, fontSize = 16.sp, fontWeight = FontWeight.Normal)
            ui.stats?.let {
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
                Spacer(Modifier.height(10.dp))
                Text(statsLine(it), color = ink.copy(alpha = 0.55f), fontSize = 11.sp, fontFamily = Inter, letterSpacing = 0.3.sp, maxLines = 1)
            }
        }
        ui.widgets?.let {
            Spacer(Modifier.height(12.dp))
            // Cards carry 12dp side padding; widen by that so their edges line up with the clock card.
            Box(
                Modifier.layout { m, c ->
                    val p = 12.dp.roundToPx()
                    val w = c.maxWidth + 2 * p
                    val placeable = m.measure(c.copy(minWidth = w, maxWidth = w))
                    layout(c.maxWidth, placeable.height) { placeable.place(-p, 0) }
                },
            ) { it() }
        }
        Spacer(Modifier.weight(1f))
        Column(Modifier.padding(horizontal = 12.dp)) {
            ui.favourites.forEach { AppText(it, ui.actions, size = 28.sp, color = ink, family = Sora) }
        }
        EmptyFavouritesHint(ui)
        Spacer(Modifier.height(22.dp))
        SearchPill(HomeStyle.TEXT, ui.onSearch)
        Spacer(Modifier.height(14.dp))
    }
}

/** Charcoal from the brand palette, see-through so the eclipse glows behind it. */
internal val TextCardFill = Color(0xB82A2A2A)

// ------------------------------------------------------------------ HUD

private fun glow(c: Color) = Shadow(color = c.copy(alpha = 0.85f), blurRadius = 22f)

@Composable
private fun HudHome(ui: HomeUi) {
    val context = LocalContext.current
    val c = ui.style.accent
    val s = ui.stats
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(Aura.Good))
            Text("  LAUNCHER·AD // SYS ONLINE", color = c, fontFamily = Mono, fontSize = 11.sp, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text(dateText(ui.now, "yyyy.MM.dd"), color = c.copy(alpha = 0.6f), fontFamily = Mono, fontSize = 11.sp)
        }
        if (s != null) {
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Gauge("BATT", s.battery, if (s.charging) "CHARGING" else "${s.battery.coerceAtLeast(0)}%", c)
                Gauge("RAM", s.ramPct, "IN USE", c)
                Gauge("STOR", s.storagePct, StatsFormat.size(s.storageFree) + " FREE", c)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "NET  ↓ ${StatsFormat.speed(s.down)}   ↑ ${StatsFormat.speed(s.up)}",
                color = c.copy(alpha = 0.75f), fontFamily = Mono, fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        Spacer(Modifier.height(26.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                clockText(context, ui.now), color = c, fontFamily = Mono, fontSize = 72.sp, fontWeight = FontWeight.Light,
                lineHeight = 72.sp, style = TextStyle(shadow = glow(c)),
            )
            Text(":" + SimpleDateFormat("ss", Locale.US).format(Date(ui.now)), color = c.copy(alpha = 0.55f), fontFamily = Mono, fontSize = 24.sp, modifier = Modifier.padding(bottom = 10.dp, start = 4.dp))
        }
        Text(
            (dateText(ui.now, "EEE d MMM") + "  ·  " + EclipseWidget.greeting(hourOf(ui.now))).uppercase(),
            color = c.copy(alpha = 0.8f), fontFamily = Mono, fontSize = 12.sp, letterSpacing = 2.sp,
        )
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(c.copy(alpha = 0.7f), Color.Transparent))))
        ui.widgets?.let { Spacer(Modifier.height(16.dp)); Box(Modifier.offset(x = (-12).dp).fillMaxWidth()) { it() } }
        Spacer(Modifier.weight(1f))
        ui.favourites.forEachIndexed { i, app ->
            AppText(app, ui.actions, size = 19.sp, color = c, weight = FontWeight.Normal, family = Mono, prefix = "[%02d]".format(i + 1))
        }
        EmptyFavouritesHint(ui, c.copy(alpha = 0.6f))
        Spacer(Modifier.height(22.dp))
        HudFrame(c) { SearchPill(HomeStyle.HUD, ui.onSearch) }
        Spacer(Modifier.height(14.dp))
    }
}

/** Corner brackets around content, like a targeting reticle. */
@Composable
private fun HudFrame(color: Color, content: @Composable () -> Unit) {
    Box {
        content()
        Canvas(Modifier.matchParentSize()) {
            val l = 14.dp.toPx(); val w = 2.dp.toPx(); val c = color
            listOf(Offset(0f, 0f) to Offset(1f, 1f), Offset(size.width, 0f) to Offset(-1f, 1f),
                Offset(0f, size.height) to Offset(1f, -1f), Offset(size.width, size.height) to Offset(-1f, -1f)).forEach { (p, d) ->
                drawLine(c, p, Offset(p.x + l * d.x, p.y), w)
                drawLine(c, p, Offset(p.x, p.y + l * d.y), w)
            }
        }
    }
}

@Composable
private fun Gauge(label: String, pct: Int, sub: String, c: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(88.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 5.dp.toPx()
                val inset = stroke
                val arc = Size(size.width - inset * 2, size.height - inset * 2)
                drawArc(c.copy(alpha = 0.15f), 135f, 270f, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
                if (pct >= 0) drawArc(c, 135f, 270f * pct / 100f, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
                // Tick marks.
                val r1 = size.minDimension / 2 - stroke * 2.6f
                val r2 = r1 - 4.dp.toPx()
                for (i in 0..10) {
                    val a = Math.toRadians(135.0 + 27.0 * i)
                    val cx = size.width / 2; val cy = size.height / 2
                    drawLine(c.copy(alpha = 0.35f), Offset(cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1).toFloat()),
                        Offset(cx + (cos(a) * r2).toFloat(), cy + (sin(a) * r2).toFloat()), 1.dp.toPx())
                }
            }
            Text(if (pct >= 0) "$pct" else "–", color = c, fontFamily = Mono, fontSize = 22.sp, style = TextStyle(shadow = glow(c)))
        }
        Text(label, color = c, fontFamily = Mono, fontSize = 11.sp, letterSpacing = 1.5.sp)
        Text(sub, color = c.copy(alpha = 0.55f), fontFamily = Mono, fontSize = 9.sp)
    }
}

// ------------------------------------------------------------------ TERMINAL

@Composable
private fun TerminalHome(ui: HomeUi) {
    val context = LocalContext.current
    val c = ui.style.accent
    val s = ui.stats
    @Composable
    fun Prompt(cmd: String) {
        Text("you@launcher-ad:~$ $cmd", color = c.copy(alpha = 0.55f), fontFamily = Mono, fontSize = 13.sp)
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(14.dp))
        Text("LAUNCHER-AD TERMINAL v2 · ${android.os.Build.MODEL.lowercase()} · tty1", color = c.copy(alpha = 0.4f), fontFamily = Mono, fontSize = 11.sp)
        Spacer(Modifier.height(18.dp))
        Prompt("date")
        Text(
            clockText(context, ui.now), color = c, fontFamily = Mono, fontSize = 68.sp, fontWeight = FontWeight.Light,
            lineHeight = 70.sp, style = TextStyle(shadow = glow(c)),
        )
        Text(dateText(ui.now, "EEE d MMM yyyy  HH:mm:ss"), color = c.copy(alpha = 0.85f), fontFamily = Mono, fontSize = 13.sp)
        if (s != null) {
            Spacer(Modifier.height(14.dp))
            Prompt("status")
            Text(
                "bat  ${s.battery.coerceAtLeast(0)}%${if (s.charging) " +chg" else ""}   ram ${s.ramPct.coerceAtLeast(0)}%\n" +
                    "disk ${StatsFormat.size(s.storageFree)} free\nnet  ↓ ${StatsFormat.speed(s.down)}  ↑ ${StatsFormat.speed(s.up)}",
                color = c.copy(alpha = 0.85f), fontFamily = Mono, fontSize = 13.sp, lineHeight = 19.sp,
            )
        }
        ui.widgets?.let { Spacer(Modifier.height(16.dp)); Box(Modifier.offset(x = (-12).dp).fillMaxWidth()) { it() } }
        Spacer(Modifier.weight(1f))
        Prompt("ls ~/favourites")
        ui.favourites.forEach { app ->
            AppText(
                app, ui.actions, size = 18.sp, color = c, weight = FontWeight.Normal, family = Mono,
                prefix = "./", label = app.label.lowercase().replace(' ', '-'),
            )
        }
        EmptyFavouritesHint(ui, c.copy(alpha = 0.6f))
        Spacer(Modifier.height(18.dp))
        SearchPill(HomeStyle.TERMINAL, ui.onSearch)
        Spacer(Modifier.height(14.dp))
    }
}

// ------------------------------------------------------------------ ORBIT

/** Ring centre as a fraction of screen height; matches [LiveBackground]'s orbit frame. */
private const val ORBIT_Y = 0.36f

@Composable
private fun OrbitHome(ui: HomeUi) {
    val context = LocalContext.current
    var rotation by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val ring = min(wPx, hPx) * 0.26f          // eclipse radius (same as the background)
        val orbit = ring * 1.55f                    // where the icons travel
        val cx = wPx / 2
        val cy = hPx * ORBIT_Y
        val iconPx = with(density) { 58.dp.toPx() }

        // Orbit path + (without the live background) the eclipse itself.
        Canvas(Modifier.fillMaxSize()) {
            if (!ui.animated) {
                drawCircle(Brush.radialGradient(listOf(Color(0x44FFF6E8), Color.Transparent), Offset(cx, cy), ring * 2.2f), ring * 2.2f, Offset(cx, cy))
                drawCircle(Color.Black, ring, Offset(cx, cy))
                drawCircle(Color(0xFFFFF6E8), ring, Offset(cx, cy), style = Stroke(3f))
            }
            drawCircle(Color.White.copy(alpha = 0.18f), orbit, Offset(cx, cy),
                style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 10f), rotation * orbit)))
        }
        // Drag anywhere around the ring to spin the apps.
        Box(
            Modifier.offset { IntOffset((cx - orbit - iconPx).roundToInt(), (cy - orbit - iconPx).roundToInt()) }
                .size(with(density) { ((orbit + iconPx) * 2).toDp() })
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val p = change.position - Offset(size.width / 2f, size.height / 2f)
                        // Tangential drag → rotation, so it follows the finger around the circle.
                        val cross = p.x * drag.y - p.y * drag.x
                        rotation += cross / (p.getDistance().coerceAtLeast(1f) * orbit)
                    }
                },
        )
        Column(
            Modifier.offset { IntOffset(0, (cy - with(density) { 46.dp.toPx() }).roundToInt()) }.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(clockText(context, ui.now), color = Aura.Ink, fontSize = 48.sp, fontWeight = FontWeight.ExtraLight, lineHeight = 50.sp, fontFamily = Sora)
            Text(dateText(ui.now, "EEE d MMM").uppercase(), color = Aura.Dim, fontSize = 11.sp, letterSpacing = 2.sp)
            ui.stats?.let { if (it.battery >= 0) Text("${it.battery}%" + if (it.charging) " ⚡" else "", color = Aura.Faint, fontSize = 11.sp) }
        }
        val n = ui.favourites.size
        ui.favourites.forEachIndexed { i, app ->
            val a = rotation + (2 * PI * i / n.coerceAtLeast(1)).toFloat() - (PI / 2).toFloat()
            val x = cx + cos(a) * orbit - iconPx / 2
            val y = cy + sin(a) * orbit - iconPx / 2
            Box(Modifier.offset { IntOffset(x.roundToInt(), y.roundToInt()) }) {
                AppIcon(app, ui.icons, ui.actions, showLabel = false, size = 50.dp)
            }
        }
        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 24.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ui.widgets?.let { it(); Spacer(Modifier.height(16.dp)) }
            ui.stats?.let {
                Text(statsLine(it), color = Aura.Dim, fontSize = 11.sp, fontFamily = Mono, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
            }
            if (n == 0 && ui.appsLoaded) Text("Long-press an app → Add to favourites to put it in orbit", color = Aura.Dim, fontSize = 12.sp)
            Text("drag around the ring to spin", color = Aura.Faint, fontSize = 11.sp)
            Spacer(Modifier.height(14.dp))
            SearchPill(HomeStyle.ORBIT, ui.onSearch)
            Spacer(Modifier.height(14.dp))
        }
    }
}

// ------------------------------------------------------------------ GLASS

@Composable
fun GlassCard(modifier: Modifier = Modifier, padding: Int = 16, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier.clip(shape).background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.05f))))
            .border(1.dp, Neon.Edge, shape).padding(padding.dp),
        content = content,
    )
}

@Composable
private fun NeonBar(fraction: Float) {
    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.12f))) {
        Box(
            Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(2.dp))
                .background(Brush.horizontalGradient(listOf(Neon.Purple, Neon.Cyan))),
        )
    }
}

@Composable
private fun GlassHome(ui: HomeUi) {
    val context = LocalContext.current
    val s = ui.stats
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(16.dp))
        GlassCard(Modifier.fillMaxWidth(), padding = 22) {
            Text(EclipseWidget.greeting(hourOf(ui.now)), color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
            Text(
                clockText(context, ui.now), color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.ExtraLight, lineHeight = 78.sp, fontFamily = Sora,
                style = TextStyle(shadow = Shadow(Neon.Purple.copy(alpha = 0.8f), blurRadius = 30f)),
            )
            Text(dateText(ui.now), color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp)
            if (s != null && s.battery >= 0) {
                Spacer(Modifier.height(14.dp))
                Row { Text("Battery", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp); Spacer(Modifier.weight(1f)); Text("${s.battery}%" + if (s.charging) " ⚡" else "", color = Color.White, fontSize = 12.sp) }
                Spacer(Modifier.height(6.dp))
                NeonBar(s.battery / 100f)
            }
        }
        if (s != null) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassStat("RAM", "${s.ramPct.coerceAtLeast(0)}%", s.ramPct / 100f, Modifier.weight(1f))
                GlassStat("Storage", StatsFormat.size(s.storageFree), s.storagePct / 100f, Modifier.weight(1f), "free")
                GlassStat("Network", StatsFormat.speed(s.down), null, Modifier.weight(1f), "↑ " + StatsFormat.speed(s.up))
            }
        }
        ui.widgets?.let { Spacer(Modifier.height(12.dp)); Box(Modifier.offset(x = (-12).dp).fillMaxWidth()) { it() } }
        Spacer(Modifier.weight(1f))
        SearchPill(HomeStyle.GLASS, ui.onSearch)
        Spacer(Modifier.height(12.dp))
        GlassCard(Modifier.fillMaxWidth(), padding = 10) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                ui.favourites.forEach { AppIcon(it, ui.icons, ui.actions, showLabel = false, size = 50.dp) }
                if (ui.favourites.isEmpty()) EmptyFavouritesHint(ui, Color.White.copy(alpha = 0.6f))
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun GlassStat(label: String, value: String, fraction: Float?, modifier: Modifier, sub: String? = null) {
    GlassCard(modifier, padding = 14) {
        Text(label, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        Spacer(Modifier.height(6.dp))
        if (fraction != null && fraction >= 0f) NeonBar(fraction) else if (sub != null) Text(sub, color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, maxLines = 1)
        if (fraction != null && sub != null) Text(sub, color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp)
    }
}
