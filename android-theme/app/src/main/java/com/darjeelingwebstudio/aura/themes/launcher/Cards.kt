package com.darjeelingwebstudio.aura.themes.launcher

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import android.provider.CalendarContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.darjeelingwebstudio.aura.themes.ui.Aura
import com.darjeelingwebstudio.aura.themes.ui.Sora
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Built-in cards that can join the widget stack (Kvaesitso / Nothing-style). */
enum class CardKind(val id: String, val title: String, val blurb: String, val heightDp: Int = 150) {
    BIG_DATE("bigdate", "Big date", "Day, date and month in full, giant letters", 290),
    ANALOG("analog", "Analog clock", "Ticking hands in your accent colour", 230),
    WORLD("world", "World clock", "Times in up to 4 cities, tap to choose", 190),
    MONTH("month", "Month calendar", "This month with today marked", 260),
    COUNTDOWN("countdown", "Countdown", "Days left to an event you choose"),
    YEAR("year", "Year progress", "How much of the day, month and year is done", 170),
    SYSTEM("system", "System monitor", "Battery, RAM and storage rings + network", 180),
    TOGGLES("toggles", "Quick toggles", "Torch, Wi-Fi, Bluetooth, lock, camera, alarms", 130),
    WEATHER("weather", "Weather", "Temperature and sky where you are"),
    AGENDA("agenda", "Agenda", "Your next calendar events"),
    NOTE("note", "Quick note", "A note on your home screen"),
    SCREEN_TIME("screentime", "Screen time", "Today's phone use and top apps"),
    ;

    companion object { fun of(id: String) = entries.firstOrNull { it.id == id } }
}

data class AgendaItem(val title: String, val begin: Long, val allDay: Boolean, val uri: String)

data class ScreenTime(val totalMs: Long, val top: List<Pair<String, Long>>)

object CardData {
    fun has(context: Context, permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    /** Upcoming events (next [days] days); [query] filters by title for search. */
    fun events(context: Context, days: Int = 7, query: String? = null, limit: Int = 4): List<AgendaItem> {
        if (!has(context, Manifest.permission.READ_CALENDAR)) return emptyList()
        val now = System.currentTimeMillis()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, now)
            ContentUris.appendId(it, now + days * 86_400_000L)
        }.build()
        val out = mutableListOf<AgendaItem>()
        val sel = if (query != null) "${CalendarContract.Instances.TITLE} LIKE ?" else null
        val args = if (query != null) arrayOf("%$query%") else null
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.EVENT_ID),
                sel, args, "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                while (c.moveToNext() && out.size < limit) {
                    val title = c.getString(0)?.takeIf { it.isNotBlank() } ?: "(No title)"
                    out.add(AgendaItem(title, c.getLong(1), c.getInt(2) == 1,
                        ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, c.getLong(3)).toString()))
                }
            }
        }
        return out
    }

    fun whenText(item: AgendaItem, now: Long = System.currentTimeMillis()): String {
        val day = Calendar.getInstance().apply { timeInMillis = item.begin }
        val today = Calendar.getInstance().apply { timeInMillis = now }
        val sameDay = day.get(Calendar.YEAR) == today.get(Calendar.YEAR) && day.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
        val dayText = if (sameDay) "Today" else SimpleDateFormat("EEE d", Locale.getDefault()).format(Date(item.begin))
        return if (item.allDay) "$dayText · all day" else "$dayText " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.begin))
    }

    fun hasUsageAccess(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        @Suppress("DEPRECATION")
        val mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun screenTime(context: Context, labelOf: (String) -> String?): ScreenTime? {
        if (!hasUsageAccess(context)) return null
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return null
        val start = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }.timeInMillis
        val stats = runCatching { usm.queryAndAggregateUsageStats(start, System.currentTimeMillis()) }.getOrNull() ?: return null
        val perApp = stats.values
            .filter { it.packageName != context.packageName && it.totalTimeInForeground > 60_000 }
            .mapNotNull { s -> labelOf(s.packageName)?.let { it to s.totalTimeInForeground } }
            .sortedByDescending { it.second }
        return ScreenTime(perApp.sumOf { it.second }, perApp.take(3))
    }

    fun duration(ms: Long): String {
        val m = (ms / 60_000).toInt()
        return if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
    }

    fun temp(c: Double) = "${c.roundToInt()}°"
}

/** Card frame that matches the home style. */
@Composable
fun StyledCard(style: HomeStyle, onClick: (() -> Unit)? = null, height: Int = 150, content: @Composable ColumnScope.() -> Unit) {
    val accent = style.accent
    val click = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    val base = Modifier.padding(horizontal = 12.dp).fillMaxWidth().height(height.dp)
    when (style) {
        HomeStyle.GLASS -> GlassCard(base.then(click), padding = 18, content = content)
        HomeStyle.HUD, HomeStyle.TERMINAL -> Column(
            base.clip(RoundedCornerShape(4.dp)).background(accent.copy(alpha = 0.05f))
                .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(4.dp)).then(click).padding(16.dp),
            content = content,
        )
        HomeStyle.TEXT -> Column(
            base.clip(RoundedCornerShape(28.dp)).background(TextCardFill)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(28.dp)).then(click).padding(horizontal = 22.dp, vertical = 16.dp),
            content = content,
        )
        else -> Column(base.clip(RoundedCornerShape(22.dp)).background(Color(0xCC111113)).then(click).padding(18.dp), content = content)
    }
}

@Composable
internal fun CardTitle(style: HomeStyle, text: String) {
    Text(
        if (style.mono) "// ${text.uppercase()}" else text, color = style.accent.copy(alpha = 0.6f),
        fontSize = 12.sp, fontFamily = if (style.mono) FontFamily.Monospace else null, letterSpacing = if (style.mono) 1.sp else 0.sp,
    )
}

@Composable
fun WeatherCard(style: HomeStyle, weather: WeatherNow?, allowed: Boolean, onAllow: () -> Unit) {
    val accent = style.accent
    val mono = if (style.mono) FontFamily.Monospace else null
    StyledCard(style, onClick = if (!allowed) onAllow else null) {
        CardTitle(style, weather?.place ?: "Weather")
        when {
            !allowed -> { Spacer(Modifier.height(10.dp)); Text("Tap to allow location for local weather", color = accent, fontSize = 16.sp, fontFamily = mono) }
            weather == null -> { Spacer(Modifier.height(10.dp)); Text("Getting weather…", color = accent.copy(alpha = 0.7f), fontSize = 16.sp, fontFamily = mono) }
            else -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(CardData.temp(weather.tempC), color = accent, fontSize = 54.sp, fontWeight = FontWeight.Light, fontFamily = mono ?: Sora)
                    Spacer(Modifier.width(14.dp))
                    Text(weather.glyph, color = accent, fontSize = 34.sp)
                }
                val hl = if (weather.highC != null && weather.lowC != null) "  ·  H ${CardData.temp(weather.highC)}  L ${CardData.temp(weather.lowC)}" else ""
                Text(weather.description + hl, color = accent.copy(alpha = 0.7f), fontSize = 13.sp, fontFamily = mono)
            }
        }
    }
}

@Composable
fun AgendaCard(style: HomeStyle, items: List<AgendaItem>?, allowed: Boolean, onAllow: () -> Unit, onOpen: (AgendaItem) -> Unit) {
    val accent = style.accent
    val mono = if (style.mono) FontFamily.Monospace else null
    StyledCard(style, onClick = if (!allowed) onAllow else null) {
        CardTitle(style, "Agenda")
        Spacer(Modifier.height(8.dp))
        when {
            !allowed -> Text("Tap to allow calendar", color = accent, fontSize = 16.sp, fontFamily = mono)
            items == null -> Text("Loading…", color = accent.copy(alpha = 0.7f), fontSize = 14.sp, fontFamily = mono)
            items.isEmpty() -> Text("Nothing in the next 7 days", color = accent.copy(alpha = 0.7f), fontSize = 16.sp, fontFamily = mono)
            else -> items.take(3).forEach { e ->
                Row(Modifier.fillMaxWidth().clickable { onOpen(e) }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(CardData.whenText(e), color = accent.copy(alpha = 0.6f), fontSize = 12.sp, fontFamily = mono, modifier = Modifier.width(96.dp))
                    Text(e.title, color = accent, fontSize = 15.sp, fontFamily = mono, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun NoteCard(style: HomeStyle, note: String, onEdit: () -> Unit) {
    val accent = style.accent
    StyledCard(style, onClick = onEdit) {
        CardTitle(style, "Note")
        Spacer(Modifier.height(8.dp))
        Text(
            note.ifBlank { "Tap to write a note · or type “note …” in search" },
            color = if (note.isBlank()) accent.copy(alpha = 0.5f) else accent, fontSize = 16.sp, lineHeight = 21.sp,
            fontFamily = if (style.mono) FontFamily.Monospace else null, maxLines = 4, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ScreenTimeCard(style: HomeStyle, data: ScreenTime?, allowed: Boolean, onAllow: () -> Unit) {
    val accent = style.accent
    val mono = if (style.mono) FontFamily.Monospace else null
    StyledCard(style, onClick = if (!allowed) onAllow else null) {
        CardTitle(style, "Screen time today")
        when {
            !allowed -> { Spacer(Modifier.height(10.dp)); Text("Tap to allow usage access", color = accent, fontSize = 16.sp, fontFamily = mono) }
            data == null -> { Spacer(Modifier.height(10.dp)); Text("Loading…", color = accent.copy(alpha = 0.7f), fontSize = 14.sp, fontFamily = mono) }
            else -> {
                Text(CardData.duration(data.totalMs), color = accent, fontSize = 44.sp, fontWeight = FontWeight.Light, fontFamily = mono ?: Sora)
                Text(
                    data.top.joinToString("  ·  ") { (n, ms) -> "$n ${CardData.duration(ms)}" }.ifEmpty { "No app use yet today" },
                    color = accent.copy(alpha = 0.7f), fontSize = 12.sp, fontFamily = mono, maxLines = 2,
                )
            }
        }
    }
}

/** Full-screen editor for the quick note. */
@Composable
fun NoteEditor(initial: String, onSave: (String) -> Unit, onCancel: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    Column(Modifier.fillMaxSize().background(Color(0xFA050506)).statusBarsPadding().navigationBarsPadding().imePadding().padding(20.dp)) {
        Text("Quick note", color = Aura.Ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp)).border(1.dp, Aura.Line, RoundedCornerShape(18.dp)).padding(16.dp),
        ) {
            if (text.isEmpty()) Text("Write something…", color = Aura.Faint, fontSize = 17.sp)
            BasicTextField(
                value = text, onValueChange = { text = it },
                textStyle = TextStyle(color = Aura.Ink, fontSize = 17.sp, lineHeight = 24.sp),
                cursorBrush = SolidColor(Aura.Ink), modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
            Button(
                onClick = { onSave(text.trim()) }, modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Aura.Ink, contentColor = Aura.Black),
            ) { Text("Save") }
        }
    }
}
