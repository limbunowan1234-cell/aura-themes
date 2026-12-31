package com.darjeelingwebstudio.aura.themes

import android.content.ComponentName
import android.os.Process
import com.darjeelingwebstudio.aura.themes.launcher.AppCategory
import com.darjeelingwebstudio.aura.themes.launcher.AppEntry
import com.darjeelingwebstudio.aura.themes.launcher.Calc
import com.darjeelingwebstudio.aura.themes.launcher.Command
import com.darjeelingwebstudio.aura.themes.launcher.Commands
import com.darjeelingwebstudio.aura.themes.launcher.GestureCodec
import com.darjeelingwebstudio.aura.themes.launcher.Pt
import com.darjeelingwebstudio.aura.themes.launcher.SavedGesture
import com.darjeelingwebstudio.aura.themes.launcher.StatsFormat
import com.darjeelingwebstudio.aura.themes.launcher.StrokeKind
import com.darjeelingwebstudio.aura.themes.launcher.Unistroke
import com.darjeelingwebstudio.aura.themes.launcher.Units
import com.darjeelingwebstudio.aura.themes.launcher.DateWords
import com.darjeelingwebstudio.aura.themes.launcher.TimeMath
import com.darjeelingwebstudio.aura.themes.launcher.CountdownEvent
import com.darjeelingwebstudio.aura.themes.launcher.QuickActions
import com.darjeelingwebstudio.aura.themes.launcher.Usage
import com.darjeelingwebstudio.aura.themes.launcher.WeatherCodes
import com.darjeelingwebstudio.aura.themes.launcher.LauncherPrefs
import com.darjeelingwebstudio.aura.themes.launcher.GestureSlot
import com.darjeelingwebstudio.aura.themes.launcher.HomeStyle
import com.darjeelingwebstudio.aura.themes.launcher.Accent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.cos
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NewFeaturesTest {
    @Test fun calculator() {
        assertEquals("14", Calc.answer("2+3*4"))
        assertEquals("20", Calc.answer("(2+3)*4"))
        assertEquals("441", Calc.answer("18% of 2450"))
        assertEquals("17400", Calc.answer("1450 x 12"))
        assertEquals("2.5", Calc.answer("5/2"))
        assertEquals("1024", Calc.answer("2^10"))
        assertEquals("-3", Calc.answer("-1-2"))
        assertNull(Calc.answer("whatsapp"))
        assertNull(Calc.answer("2024"))
        assertNull(Calc.answer("1/0"))
        assertNull(Calc.answer("2+"))
    }

    private fun app(label: String, pkg: String) =
        AppEntry(label, ComponentName(pkg, "$pkg.Main"), Process.myUserHandle(), 0, null)

    @Test fun commandSearch() {
        val apps = listOf(app("WhatsApp", "com.whatsapp"), app("Wallet", "com.samsung.android.spay"), app("Google Maps", "com.google.android.apps.maps"), app("Gallery", "g"))
        val r = Commands.search("wa", apps, emptyList(), contactsAllowed = false)
        assertEquals(listOf("Wallet", "WhatsApp"), r.take(2).map { (it as Command.App).app.label })
        assertTrue(Commands.score("YouTube", "yt") >= 50)
        assertEquals("WhatsApp", (Commands.search("wh", apps, emptyList(), true)[0] as Command.App).app.label)
        assertTrue(r.any { it is Command.Setting && it.label == "Wallpaper" })
        assertTrue(r.contains(Command.AllowContacts))
        assertTrue(r.last() is Command.Web)
        // Initials and in-order letters.
        assertEquals("Google Maps", (Commands.search("gm", apps, emptyList(), true)[0] as Command.App).app.label)
        assertTrue(Commands.score("WhatsApp", "wtsp") > 0)
        // Maths comes first.
        assertTrue(Commands.search("12*12", apps, emptyList(), true)[0] == Command.Answer("12*12", "144"))
        // Settings by keyword.
        assertTrue(Commands.search("brightness", apps, emptyList(), true).any { it is Command.Setting && it.label == "Display" })
    }

    private fun circle(n: Int = 40, r: Float = 200f, start: Double = 0.0) =
        (0..n).map { val a = start + it.toDouble() / n * 2 * Math.PI; Pt((300 + r * cos(a)).toFloat(), (300 + r * sin(a)).toFloat()) }

    private fun zigzag() = listOf(Pt(0f, 0f), Pt(100f, 200f), Pt(200f, 0f), Pt(300f, 200f), Pt(400f, 0f))

    @Test fun strokes() {
        assertEquals(StrokeKind.UP, Unistroke.classify(listOf(Pt(100f, 800f), Pt(105f, 500f), Pt(110f, 200f)), 150f, 300f))
        assertEquals(StrokeKind.LEFT, Unistroke.classify(listOf(Pt(800f, 300f), Pt(400f, 310f)), 150f, 300f))
        assertEquals(StrokeKind.SHAPE, Unistroke.classify(circle(), 150f, 300f))
        assertEquals(StrokeKind.NONE, Unistroke.classify(listOf(Pt(0f, 0f), Pt(20f, 20f)), 150f, 300f))
    }

    @Test fun recognizer() {
        val templates = listOf("circle" to Unistroke.normalize(circle()), "zigzag" to Unistroke.normalize(zigzag()))
        // A smaller, shifted, wobbly circle drawn from a different point still matches.
        val drawn = circle(55, 120f, 0.4).mapIndexed { i, p -> Pt(p.x + 80 + (i % 3) * 3f, p.y + 40 - (i % 2) * 4f) }
        val m = Unistroke.recognize(drawn, templates)!!
        assertEquals("circle", m.first)
        assertTrue("score ${m.second}", m.second >= Unistroke.MATCH)
        val z = Unistroke.recognize(zigzag().map { Pt(it.x * 0.6f + 50, it.y * 0.7f + 90) }, templates)!!
        assertEquals("zigzag", z.first)
        assertTrue(z.second >= Unistroke.MATCH)
    }

    @Test fun gestureCodec() {
        val g = listOf(SavedGesture("com.whatsapp/com.whatsapp.Main|0", listOf(Pt(1f, 2f), Pt(3.5f, 4f))))
        assertEquals(g, GestureCodec.decode(GestureCodec.encode(g)))
        assertEquals(emptyList<SavedGesture>(), GestureCodec.decode("garbage"))
    }

    @Test fun categoriesAndFormats() {
        assertEquals("Chat", AppCategory.of(-1, "com.whatsapp"))
        assertEquals("Money", AppCategory.of(-1, "com.phonepe.app"))
        assertEquals("Games", AppCategory.of(0, "com.example.x"))
        assertEquals(AppCategory.OTHER, AppCategory.of(-1, "com.example.x"))
        assertEquals("1.2 MB/s", StatsFormat.speed(1_250_000))
        assertEquals("40 KB/s", StatsFormat.speed(41_000))
        assertEquals("82 GB", StatsFormat.size(82L shl 30))
    }

    @Test fun units() {
        assertEquals("3.107 mi", Units.convert("5 km in mi"))
        assertEquals("86 f", Units.convert("30 c to f"))
        assertEquals("154.324 lb", Units.convert("70 kg = lb"))
        assertEquals("2048 mb", Units.convert("2 gb in mb"))
        assertEquals("182.88 cm", Units.convert("6 ft to cm"))
        assertNull(Units.convert("5 km in kg"))
        assertNull(Units.convert("hello"))
    }

    @Test fun quickActions() {
        assertEquals(Command.Torch, QuickActions.parse("Torch"))
        assertEquals(Command.Timer(300, "5 min"), QuickActions.parse("timer 5 min"))
        assertEquals(Command.Timer(300, "5 min"), QuickActions.parse("timer 5"))
        assertEquals(Command.Timer(90, "90 sec"), QuickActions.parse("90 sec"))
        assertEquals(Command.Timer(7200, "2 hr"), QuickActions.parse("2 hours timer"))
        assertEquals(Command.Alarm(6, 30), QuickActions.parse("alarm 6:30"))
        assertEquals(Command.Alarm(19, 0), QuickActions.parse("alarm 7pm"))
        assertEquals(Command.Alarm(0, 15), QuickActions.parse("wake me at 12:15 am"))
        assertEquals(Command.Note("Buy milk"), QuickActions.parse("note Buy milk"))
        assertNull(QuickActions.parse("whatsapp"))
        assertNull(QuickActions.parse("2024"))
        assertNull(QuickActions.parse("alarm 25:00"))
        // In search, quick actions come first.
        assertEquals(Command.Torch, Commands.search("torch", emptyList(), emptyList(), true)[0])
        assertEquals(Command.Answer("5 km in mi", "3.107 mi"), Commands.search("5 km in mi", emptyList(), emptyList(), true)[0])
    }

    @Test fun usageSuggestions() {
        val m = mutableMapOf<String, IntArray>()
        repeat(5) { Usage.record(m, "news", 8) }       // morning
        repeat(3) { Usage.record(m, "netflix", 21) }   // evening
        Usage.record(m, "netflix", 9)
        assertEquals(listOf("news", "netflix"), Usage.suggest(m, listOf("news", "netflix", "never"), 9))
        assertEquals(listOf("netflix", "news"), Usage.suggest(m, listOf("news", "netflix", "never"), 22))
        val back = Usage.decode(Usage.encode(m))
        assertEquals(m.keys, back.keys)
        assertTrue(m.getValue("news").contentEquals(back.getValue("news")))
    }

    @Test fun weatherParsing() {
        val json = """{"current":{"temperature_2m":13.6,"weather_code":45},"daily":{"temperature_2m_max":[16.2],"temperature_2m_min":[8.9]}}"""
        val w = WeatherCodes.parse(json, "Darjeeling", 1L)!!
        assertEquals(13.6, w.tempC, 0.001)
        assertEquals("Fog", w.description)
        assertEquals(16.2, w.highC!!, 0.001)
        assertEquals(w, WeatherCodes.decode(WeatherCodes.encode(w)))
        assertNull(WeatherCodes.parse("{}", null, 1L))
    }

    @Test fun backupRestoreAndMigration() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = LauncherPrefs(ctx)
        prefs.style = HomeStyle.TERMINAL
        prefs.accent = Accent.AMBER
        prefs.note = "hello"
        prefs.setAction(GestureSlot.SWIPE_LEFT, "torch")
        val json = prefs.exportJson()
        prefs.style = HomeStyle.TEXT; prefs.accent = Accent.AUTO; prefs.note = ""; prefs.setAction(GestureSlot.SWIPE_LEFT, "none")
        assertTrue(prefs.importJson(json))
        assertEquals(HomeStyle.TERMINAL, prefs.style)
        assertEquals(Accent.AMBER, prefs.accent)
        assertEquals("hello", prefs.note)
        assertEquals("torch", prefs.action(GestureSlot.SWIPE_LEFT))
        assertTrue(!prefs.importJson("{\"app\":\"Other\"}"))
        // Older versions stored a bare app key for swipes.
        ctx.getSharedPreferences("launcher_ad", 0).edit().putString("swipe_right", "com.whatsapp/com.whatsapp.Main|0").commit()
        assertEquals("app:com.whatsapp/com.whatsapp.Main|0", prefs.action(GestureSlot.SWIPE_RIGHT))
        assertEquals("drawer", prefs.action(GestureSlot.SWIPE_UP))
    }

    @Test fun dateWordsAndTime() {
        assertEquals("FIRST", DateWords.ordinal(1))
        assertEquals("TWELFTH", DateWords.ordinal(12))
        assertEquals("TWENTIETH", DateWords.ordinal(20))
        assertEquals("TWENTY-SECOND", DateWords.ordinal(22))
        assertEquals("THIRTY-FIRST", DateWords.ordinal(31))
        val zone = java.time.ZoneId.of("Asia/Kolkata")
        val noon = java.time.ZonedDateTime.of(2026, 12, 31, 12, 0, 0, 0, zone)
        val p = TimeMath.progress(noon)
        assertEquals(0.5f, p.day, 0.001f)
        assertEquals(365, p.dayOfYear); assertEquals(0, p.daysLeft)
        assertTrue(p.year > 0.99f)
        assertEquals("9" to "days", TimeMath.countdown(noon, java.time.LocalDate.of(2027, 1, 9)))
        assertEquals("12 h 0 m" to "to go", TimeMath.countdown(noon, java.time.LocalDate.of(2027, 1, 1)))
        assertEquals("Today" to "it's here", TimeMath.countdown(noon, java.time.LocalDate.of(2026, 12, 31)))
        assertEquals("+0:15 h", TimeMath.offsetFrom(noon, java.time.ZoneId.of("Asia/Kathmandu")))
        assertEquals("−5:30 h", TimeMath.offsetFrom(noon, java.time.ZoneId.of("UTC")))
        assertEquals("same time", TimeMath.offsetFrom(noon, zone))
        val ev = CountdownEvent("Dashain", java.time.LocalDate.of(2027, 10, 9))
        assertEquals(ev, CountdownEvent.decode(ev.encode()))
        assertNull(CountdownEvent.decode("broken"))
    }
}
