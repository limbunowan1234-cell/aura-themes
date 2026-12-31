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
}
