package com.darjeelingwebstudio.aura.themes.launcher

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.darjeelingwebstudio.aura.themes.R
import com.darjeelingwebstudio.aura.themes.ui.Aura
import com.darjeelingwebstudio.aura.themes.ui.Sora
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JTextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// ------------------------------------------------------------------ pure helpers (unit-tested)

object DateWords {
    private val ones = listOf("", "first", "second", "third", "fourth", "fifth", "sixth", "seventh", "eighth", "ninth", "tenth",
        "eleventh", "twelfth", "thirteenth", "fourteenth", "fifteenth", "sixteenth", "seventeenth", "eighteenth", "nineteenth")

    /** 1 → "FIRST", 22 → "TWENTY-SECOND", 30 → "THIRTIETH", 31 → "THIRTY-FIRST". */
    fun ordinal(day: Int): String {
        require(day in 1..31)
        val w = when {
            day < 20 -> ones[day]
            day == 20 -> "twentieth"
            day < 30 -> "twenty-" + ones[day - 20]
            day == 30 -> "thirtieth"
            else -> "thirty-" + ones[day - 30]
        }
        return w.uppercase()
    }
}

data class Progress(val day: Float, val month: Float, val year: Float, val dayOfYear: Int, val daysInYear: Int) {
    val daysLeft: Int get() = daysInYear - dayOfYear
}

object TimeMath {
    fun progress(now: ZonedDateTime): Progress {
        val secOfDay = now.toLocalTime().toSecondOfDay()
        val day = secOfDay / 86_400f
        val month = ((now.dayOfMonth - 1) + day) / now.toLocalDate().lengthOfMonth()
        val year = ((now.dayOfYear - 1) + day) / now.toLocalDate().lengthOfYear()
        return Progress(day, month, year, now.dayOfYear, now.toLocalDate().lengthOfYear())
    }

    /** "12 days", "5 h 20 m", "Today!", or "3 days ago". */
    fun countdown(now: ZonedDateTime, target: LocalDate): Pair<String, String> {
        val start = target.atStartOfDay(now.zone)
        val days = ChronoUnit.DAYS.between(now.toLocalDate(), target)
        return when {
            days > 1 -> "$days" to "days"
            days == 1L -> {
                val mins = ChronoUnit.MINUTES.between(now, start).coerceAtLeast(0)
                "${mins / 60} h ${mins % 60} m" to "to go"
            }
            days == 0L -> "Today" to "it's here"
            else -> "${-days}" to (if (days == -1L) "day ago" else "days ago")
        }
    }

    /** "+5:30", "−5:00", "+0". */
    fun offsetFrom(local: ZonedDateTime, zone: ZoneId): String {
        val diff = zone.rules.getOffset(local.toInstant()).totalSeconds - local.offset.totalSeconds
        if (diff == 0) return "same time"
        val sign = if (diff > 0) "+" else "−"
        val a = kotlin.math.abs(diff)
        val h = a / 3600; val m = (a % 3600) / 60
        return sign + h + (if (m != 0) ":%02d".format(m) else "") + " h"
    }
}

data class CountdownEvent(val title: String, val date: LocalDate) {
    fun encode() = "$title|$date"

    companion object {
        fun decode(raw: String?): CountdownEvent? = raw?.split('|')?.takeIf { it.size == 2 }?.let { (t, d) ->
            runCatching { CountdownEvent(t, LocalDate.parse(d)) }.getOrNull()
        }

        fun default(today: LocalDate) = CountdownEvent("New Year ${today.year + 1}", LocalDate.of(today.year + 1, 1, 1))
    }
}

/** Cities for the world clock. */
val WORLD_CITIES: List<Pair<String, String>> = listOf(
    "Darjeeling" to "Asia/Kolkata", "Kathmandu" to "Asia/Kathmandu", "Thimphu" to "Asia/Thimphu", "Dhaka" to "Asia/Dhaka",
    "Dubai" to "Asia/Dubai", "Singapore" to "Asia/Singapore", "Hong Kong" to "Asia/Hong_Kong", "Tokyo" to "Asia/Tokyo",
    "Seoul" to "Asia/Seoul", "Sydney" to "Australia/Sydney", "Auckland" to "Pacific/Auckland", "Moscow" to "Europe/Moscow",
    "Istanbul" to "Europe/Istanbul", "Berlin" to "Europe/Berlin", "Paris" to "Europe/Paris", "London" to "Europe/London",
    "Lagos" to "Africa/Lagos", "Nairobi" to "Africa/Nairobi", "São Paulo" to "America/Sao_Paulo", "New York" to "America/New_York",
    "Toronto" to "America/Toronto", "Chicago" to "America/Chicago", "Denver" to "America/Denver", "Los Angeles" to "America/Los_Angeles",
    "Honolulu" to "Pacific/Honolulu",
)
val DEFAULT_WORLD = listOf("London", "New York", "Dubai", "Tokyo")

// ------------------------------------------------------------------ shared drawing

/** One line of text, as large as fits the width. */
@Composable
fun FitText(text: String, style: TextStyle, maxSp: Float = 140f, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val measurer = rememberTextMeasurer()
        val maxW = constraints.maxWidth
        val size = remember(text, maxW, style) {
            var s = maxSp
            while (s > 10f && measurer.measure(text, style.copy(fontSize = s.sp), maxLines = 1, softWrap = false).size.width > maxW) s -= 2f
            s
        }
        Text(text, style = style.copy(fontSize = size.sp, lineHeight = (size * 1.02f).sp), maxLines = 1, softWrap = false)
    }
}

private fun zoned(now: Long) = ZonedDateTime.ofInstant(Instant.ofEpochMilli(now), ZoneId.systemDefault())

@Composable
private fun accentBrush(style: HomeStyle): Brush? =
    if (style == HomeStyle.GLASS && LocalAccent.current == null) Brush.linearGradient(listOf(Color.White, Neon.Cyan, Neon.Purple, Neon.Pink)) else null

// ------------------------------------------------------------------ BIG DATE

@Composable
fun BigDateCard(style: HomeStyle, now: Long) {
    val accent = style.accent
    val z = zoned(now)
    val family = if (style.mono) FontFamily.Monospace else Sora
    val brush = accentBrush(style)
    fun ts(weight: FontWeight, alpha: Float = 1f, spacing: Float = 0f) =
        if (brush != null) TextStyle(brush = brush, fontWeight = weight, fontFamily = family, letterSpacing = spacing.sp, alpha = alpha)
        else TextStyle(color = accent.copy(alpha = alpha), fontWeight = weight, fontFamily = family, letterSpacing = spacing.sp)
    StyledCard(style, height = CardKind.BIG_DATE.heightDp) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            FitText(z.dayOfWeek.getDisplayName(JTextStyle.FULL, Locale.ENGLISH).uppercase(), ts(FontWeight.Black), maxSp = 92f)
            FitText(DateWords.ordinal(z.dayOfMonth), ts(FontWeight.Thin), maxSp = 74f)
            FitText(
                z.month.getDisplayName(JTextStyle.FULL, Locale.ENGLISH).uppercase() + "  " + z.year,
                ts(FontWeight.Bold, alpha = 0.75f, spacing = 4f), maxSp = 46f,
            )
        }
    }
}

// ------------------------------------------------------------------ ANALOG

@Composable
fun AnalogClockCard(style: HomeStyle, now: Long) {
    val accent = style.accent
    val z = zoned(now)
    StyledCard(style, height = CardKind.ANALOG.heightDp) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.fillMaxHeight().width(196.dp)) {
                val r = min(size.width, size.height) / 2 * 0.95f
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(accent.copy(alpha = 0.06f), r, c)
                drawCircle(accent.copy(alpha = 0.35f), r, c, style = Stroke(1.5f))
                for (i in 0 until 60) {
                    val a = Math.toRadians(i * 6.0 - 90)
                    val major = i % 5 == 0
                    val r1 = r * if (major) 0.84f else 0.9f
                    drawLine(
                        accent.copy(alpha = if (major) 0.9f else 0.3f),
                        Offset(c.x + (cos(a) * r1).toFloat(), c.y + (sin(a) * r1).toFloat()),
                        Offset(c.x + (cos(a) * r * 0.96f).toFloat(), c.y + (sin(a) * r * 0.96f).toFloat()),
                        strokeWidth = if (major) 4f else 1.5f, cap = StrokeCap.Round,
                    )
                }
                fun hand(angleDeg: Double, len: Float, width: Float, color: Color) {
                    val a = Math.toRadians(angleDeg - 90)
                    drawLine(color, Offset(c.x - (cos(a) * r * 0.12f).toFloat(), c.y - (sin(a) * r * 0.12f).toFloat()),
                        Offset(c.x + (cos(a) * r * len).toFloat(), c.y + (sin(a) * r * len).toFloat()), strokeWidth = width, cap = StrokeCap.Round)
                }
                val sec = z.second
                val min = z.minute + sec / 60.0
                val hour = (z.hour % 12) + min / 60.0
                hand(hour * 30, 0.5f, 10f, accent)
                hand(min * 6, 0.76f, 6f, accent.copy(alpha = 0.9f))
                hand(sec * 6.0, 0.86f, 2.5f, if (style == HomeStyle.GLASS) Neon.Pink else Neon.Pink.copy(alpha = 0.95f))
                drawCircle(accent, 8f, c)
                drawCircle(Color.Black, 3.5f, c)
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(z.dayOfWeek.getDisplayName(JTextStyle.FULL, Locale.getDefault()), color = accent.copy(alpha = 0.7f), fontSize = 14.sp,
                    fontFamily = if (style.mono) FontFamily.Monospace else null)
                Text("${z.dayOfMonth}", color = accent, fontSize = 56.sp, fontWeight = FontWeight.Light, lineHeight = 58.sp,
                    fontFamily = if (style.mono) FontFamily.Monospace else Sora)
                Text(z.month.getDisplayName(JTextStyle.FULL, Locale.getDefault()), color = accent.copy(alpha = 0.7f), fontSize = 14.sp,
                    fontFamily = if (style.mono) FontFamily.Monospace else null)
            }
        }
    }
}

// ------------------------------------------------------------------ WORLD

@Composable
fun WorldClockCard(style: HomeStyle, now: Long, cities: List<String>, onEdit: () -> Unit) {
    val accent = style.accent
    val mono = if (style.mono) FontFamily.Monospace else null
    val local = zoned(now)
    val fmt = DateTimeFormatter.ofPattern("HH:mm")
    StyledCard(style, onClick = onEdit, height = CardKind.WORLD.heightDp) {
        CardTitle(style, "World clock")
        Spacer(Modifier.height(6.dp))
        cities.mapNotNull { name -> WORLD_CITIES.firstOrNull { it.first == name } }.take(4).forEach { (name, zoneId) ->
            val zone = ZoneId.of(zoneId)
            val t = local.withZoneSameInstant(zone)
            val dayDiff = ChronoUnit.DAYS.between(local.toLocalDate(), t.toLocalDate())
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(name, color = accent, fontSize = 16.sp, fontFamily = mono, modifier = Modifier.weight(1f), maxLines = 1)
                Text(
                    TimeMath.offsetFrom(local, zone) + when (dayDiff) { 1L -> " · tomorrow"; -1L -> " · yesterday"; else -> "" },
                    color = accent.copy(alpha = 0.5f), fontSize = 11.sp, fontFamily = mono,
                )
                Spacer(Modifier.width(12.dp))
                Text(t.format(fmt), color = accent, fontSize = 22.sp, fontWeight = FontWeight.Light, fontFamily = mono ?: Sora)
            }
        }
    }
}

@Composable
fun WorldCityChooser(selected: List<String>, onSave: (List<String>) -> Unit, onClose: () -> Unit) {
    var chosen by remember { mutableStateOf(selected) }
    Column(Modifier.fillMaxSize().background(Color(0xFA050506)).statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("World clock", color = Aura.Ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                Text("Pick up to 4 cities (${chosen.size}/4)", color = Aura.Dim, fontSize = 13.sp)
            }
            Text("Save", color = Aura.Ink, modifier = Modifier.clickable { onSave(chosen) }.padding(8.dp))
            Text("Close", color = Aura.Dim, modifier = Modifier.clickable(onClick = onClose).padding(8.dp))
        }
        LazyColumn {
            items(WORLD_CITIES, key = { it.first }) { (name, _) ->
                val on = name in chosen
                Row(
                    Modifier.fillMaxWidth().clickable {
                        chosen = if (on) chosen - name else if (chosen.size < 4) chosen + name else chosen
                    }.padding(vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, color = if (on) Aura.Ink else Aura.Dim, fontSize = 19.sp, modifier = Modifier.weight(1f))
                    if (on) Text("✓", color = Aura.Ink, fontSize = 18.sp)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ MONTH

@Composable
fun MonthCard(style: HomeStyle, now: Long) {
    val accent = style.accent
    val mono = if (style.mono) FontFamily.Monospace else null
    val today = zoned(now).toLocalDate()
    val first = today.withDayOfMonth(1)
    val weekStart = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    val lead = (first.dayOfWeek.value - weekStart.value + 7) % 7
    val cells = List(lead) { 0 } + (1..today.lengthOfMonth()).toList()
    StyledCard(style, height = CardKind.MONTH.heightDp) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(today.month.getDisplayName(JTextStyle.FULL, Locale.getDefault()), color = accent, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = mono)
            Spacer(Modifier.width(8.dp))
            Text("${today.year}", color = accent.copy(alpha = 0.5f), fontSize = 16.sp, fontFamily = mono)
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            (0 until 7).forEach { i ->
                val d = weekStart.plus(i.toLong())
                Text(d.getDisplayName(JTextStyle.NARROW, Locale.getDefault()), color = accent.copy(alpha = 0.45f), fontSize = 11.sp,
                    fontFamily = mono, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                (0 until 7).forEach { i ->
                    val d = week.getOrNull(i) ?: 0
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (d > 0) {
                            val isToday = d == today.dayOfMonth
                            Box(
                                Modifier.size(26.dp).clip(RoundedCornerShape(13.dp)).background(if (isToday) accent else Color.Transparent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("$d", color = if (isToday) Color.Black else accent.copy(alpha = if (d < today.dayOfMonth) 0.45f else 0.9f),
                                    fontSize = 13.sp, fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal, fontFamily = mono)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ COUNTDOWN

@Composable
fun CountdownCard(style: HomeStyle, now: Long, event: CountdownEvent, onEdit: () -> Unit) {
    val accent = style.accent
    val mono = if (style.mono) FontFamily.Monospace else null
    val (big, unit) = TimeMath.countdown(zoned(now), event.date)
    StyledCard(style, onClick = onEdit, height = CardKind.COUNTDOWN.heightDp) {
        CardTitle(style, event.title)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(big, color = accent, fontSize = 58.sp, fontWeight = FontWeight.Light, fontFamily = mono ?: Sora, lineHeight = 60.sp)
            Spacer(Modifier.width(10.dp))
            Text(unit, color = accent.copy(alpha = 0.6f), fontSize = 18.sp, fontFamily = mono, modifier = Modifier.padding(bottom = 10.dp))
        }
        Text(event.date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.getDefault())), color = accent.copy(alpha = 0.5f), fontSize = 12.sp, fontFamily = mono)
    }
}

@Composable
fun CountdownEditor(initial: CountdownEvent, onSave: (CountdownEvent) -> Unit, onCancel: () -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var date by remember { mutableStateOf(initial.date.toString()) }
    val parsed = runCatching { LocalDate.parse(date.trim()) }.getOrNull()
    @Composable
    fun Field(label: String, value: String, onChange: (String) -> Unit) {
        Text(label, color = Aura.Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.dp, Aura.Line, RoundedCornerShape(14.dp)).padding(14.dp)) {
            BasicTextField(value, onChange, singleLine = true, textStyle = TextStyle(color = Aura.Ink, fontSize = 18.sp), cursorBrush = SolidColor(Aura.Ink), modifier = Modifier.fillMaxWidth())
        }
    }
    Column(Modifier.fillMaxSize().background(Color(0xFA050506)).statusBarsPadding().navigationBarsPadding().imePadding().padding(20.dp)) {
        Text("Countdown", color = Aura.Ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        Field("What are you counting down to?", title) { title = it }
        Field("Date (year-month-day, e.g. 2027-03-14)", date) { date = it }
        if (parsed == null) Text("Use the format 2027-03-14", color = Aura.Warn, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
            Button(
                onClick = { parsed?.let { onSave(CountdownEvent(title.trim().ifEmpty { "Countdown" }.replace("|", "/"), it)) } },
                enabled = parsed != null, modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Aura.Ink, contentColor = Aura.Black),
            ) { Text("Save") }
        }
    }
}

// ------------------------------------------------------------------ YEAR PROGRESS

@Composable
fun YearProgressCard(style: HomeStyle, now: Long) {
    val accent = style.accent
    val mono = if (style.mono) FontFamily.Monospace else null
    val z = zoned(now)
    val p = TimeMath.progress(z)
    @Composable
    fun Bar(label: String, f: Float) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
            Text(label, color = accent.copy(alpha = 0.6f), fontSize = 12.sp, fontFamily = mono, modifier = Modifier.width(52.dp))
            Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(accent.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxWidth(f.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(accent))
            }
            Text("%.0f%%".format(f * 100), color = accent, fontSize = 12.sp, fontFamily = mono, modifier = Modifier.width(44.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
    }
    StyledCard(style, height = CardKind.YEAR.heightDp) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${z.year}", color = accent, fontSize = 34.sp, fontWeight = FontWeight.Light, fontFamily = mono ?: Sora)
            Spacer(Modifier.width(10.dp))
            Text("is %.1f%% done · day ${p.dayOfYear} of ${p.daysInYear}".format(p.year * 100), color = accent.copy(alpha = 0.6f),
                fontSize = 12.sp, fontFamily = mono, modifier = Modifier.padding(bottom = 7.dp))
        }
        Bar("Today", p.day)
        Bar(z.month.getDisplayName(JTextStyle.SHORT, Locale.getDefault()), p.month)
        Bar("Year", p.year)
    }
}

// ------------------------------------------------------------------ SYSTEM

@Composable
fun SystemCard(style: HomeStyle, s: Stats) {
    val accent = style.accent
    val mono = if (style.mono) FontFamily.Monospace else null
    @Composable
    fun Ring(label: String, pct: Int, sub: String) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(78.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 7.dp.toPx()
                    drawCircle(accent.copy(alpha = 0.12f), size.minDimension / 2 - w / 2, style = Stroke(w))
                    if (pct >= 0) drawArc(accent, -90f, 360f * pct / 100f, false, Offset(w / 2, w / 2),
                        androidx.compose.ui.geometry.Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
                }
                Text(if (pct >= 0) "$pct%" else "–", color = accent, fontSize = 16.sp, fontWeight = FontWeight.Medium, fontFamily = mono)
            }
            Text(label, color = accent, fontSize = 12.sp, fontFamily = mono)
            Text(sub, color = accent.copy(alpha = 0.5f), fontSize = 10.sp, fontFamily = mono, maxLines = 1)
        }
    }
    StyledCard(style, height = CardKind.SYSTEM.heightDp) {
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Ring("Battery", s.battery, if (s.charging) "charging" else "on battery")
            Ring("RAM", s.ramPct, "in use")
            Ring("Storage", s.storagePct, StatsFormat.size(s.storageFree) + " free")
        }
        Text("↓ ${StatsFormat.speed(s.down)}    ↑ ${StatsFormat.speed(s.up)}", color = accent.copy(alpha = 0.7f), fontSize = 12.sp, fontFamily = mono,
            modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

// ------------------------------------------------------------------ TOGGLES

data class Toggle(val label: String, @param:DrawableRes val icon: Int, val on: Boolean = false, val action: () -> Unit)

@Composable
fun TogglesRow(style: HomeStyle, toggles: List<Toggle>) {
    val accent = style.accent
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        toggles.forEach { t ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = t.action).padding(4.dp)) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(if (style.mono) 6.dp else 26.dp))
                        .background(if (t.on) accent else accent.copy(alpha = 0.1f))
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(if (style.mono) 6.dp else 26.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(painterResource(t.icon), t.label, colorFilter = ColorFilter.tint(if (t.on) Color.Black else accent), modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(t.label, color = accent.copy(alpha = 0.75f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    fontFamily = if (style.mono) FontFamily.Monospace else null)
            }
        }
    }
}

@Composable
fun TogglesCard(style: HomeStyle, toggles: List<Toggle>) {
    StyledCard(style, height = CardKind.TOGGLES.heightDp) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { TogglesRow(style, toggles.take(5)) }
    }
}

/** Standard quick toggles, shared by the card and the Control Center. */
fun standardToggles(torchOn: Boolean, run: (String) -> Unit): List<Toggle> = listOf(
    Toggle("Torch", R.drawable.flashlight, torchOn) { run("torch") },
    Toggle("Wi-Fi", R.drawable.cloud) { run("wifi") },
    Toggle("Bluetooth", R.drawable.audio) { run("bluetooth") },
    Toggle("Lock", R.drawable.security) { run("lock") },
    Toggle("Camera", R.drawable.camera) { run("camera") },
    Toggle("Alarms", R.drawable.alarm) { run("alarms") },
    Toggle("Display", R.drawable.lights) { run("display") },
    Toggle("Settings", R.drawable.settings) { run("settings") },
)
