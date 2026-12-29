package com.darjeelingwebstudio.aura.themes

import com.darjeelingwebstudio.aura.themes.widget.EclipseWidget
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogTest {
    private val main = File("src/main")
    private val shared = File("../../assets/wallpapers")
    private val catalog = Catalog.parse(JSONObject(File(main, "assets/catalog.json").readText()))

    private fun wallpaperExists(id: String, kind: String) =
        File(main, "assets/wallpapers/$kind/$id.jpg").exists() || File(shared, "$kind/$id.jpg").exists()

    @Test fun eclipseIsFirstAndAndroidOnly() {
        assertEquals("eclipse", catalog.themes.first().id)
        assertTrue(catalog.themes.first().androidOnly)
    }

    @Test fun everyWallpaperHasFullAndThumb() {
        assertTrue(catalog.wallpapers.size >= 100)
        catalog.wallpapers.forEach {
            assertTrue("missing full ${it.id}", wallpaperExists(it.id, "full"))
            assertTrue("missing thumb ${it.id}", wallpaperExists(it.id, "thumb"))
        }
    }

    @Test fun themeWallpapersAreInCatalog() {
        catalog.themes.forEach {
            assertTrue(it.homeWallpaper, catalog.wallpaper(it.homeWallpaper) != null)
            assertTrue(it.lockWallpaper, catalog.wallpaper(it.lockWallpaper) != null)
        }
    }

    @Test fun appfilterPointsAtRealDrawables() {
        val xml = File(main, "res/xml/appfilter.xml").readText()
        val drawables = Regex("drawable=\"([a-z0-9_]+)\"").findAll(xml).map { it.groupValues[1] }.toSet()
        assertTrue(drawables.size > 20)
        drawables.forEach { assertTrue("no png for $it", File(main, "res/drawable-nodpi/$it.png").exists()) }
        assertTrue(xml.contains("<iconback img1=\"iconback\""))
        assertEquals(xml, File(main, "assets/appfilter.xml").readText())
    }

    @Test fun everyIconSlotHasADrawable() {
        assertEquals(79, catalog.iconSlots.size)
        catalog.iconSlots.forEach { assertTrue(it.id, File(main, "res/drawable-nodpi/${it.id}.png").exists()) }
    }

    @Test fun greetingCoversTheDay() {
        assertEquals("Good morning", EclipseWidget.greeting(8))
        assertEquals("Good afternoon", EclipseWidget.greeting(14))
        assertEquals("Have a good evening", EclipseWidget.greeting(19))
        assertEquals("Good night", EclipseWidget.greeting(2))
    }
}
