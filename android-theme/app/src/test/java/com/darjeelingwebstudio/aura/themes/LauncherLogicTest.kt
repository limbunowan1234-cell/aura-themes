package com.darjeelingwebstudio.aura.themes

import com.darjeelingwebstudio.aura.themes.launcher.DOCK_SIZE
import com.darjeelingwebstudio.aura.themes.launcher.DockCodec
import com.darjeelingwebstudio.aura.themes.launcher.PlacedWidget
import com.darjeelingwebstudio.aura.themes.launcher.WIDGET_HEIGHTS_DP
import com.darjeelingwebstudio.aura.themes.launcher.WidgetCodec
import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherLogicTest {
    @Test fun dockRoundTripsAndCaps() {
        val keys = (1..7).map { "pkg$it/.Main|0" }
        var dock = emptyList<String>()
        keys.forEach { dock = DockCodec.add(dock, it) }
        assertEquals(DOCK_SIZE, dock.size)
        assertEquals(keys.takeLast(DOCK_SIZE), dock)
        assertEquals(dock, DockCodec.decode(DockCodec.encode(dock)))
        assertEquals(dock, DockCodec.add(dock, dock.first()))
        assertEquals(DOCK_SIZE - 1, DockCodec.remove(dock, dock[2]).size)
        assertEquals(emptyList<String>(), DockCodec.decode(null))
    }

    @Test fun widgetsRoundTripAndIgnoreJunk() {
        val list = listOf(PlacedWidget(5, 180), PlacedWidget(9, 360))
        assertEquals(list, WidgetCodec.decode(WidgetCodec.encode(list)))
        assertEquals(listOf(PlacedWidget(3, 180)), WidgetCodec.decode("x:1,3,3:110"))
        assertEquals(emptyList<PlacedWidget>(), WidgetCodec.decode(""))
    }

    @Test fun widgetHeightsCycleAndFit() {
        assertEquals(180, WidgetCodec.nextHeight(110))
        assertEquals(WIDGET_HEIGHTS_DP.first(), WidgetCodec.nextHeight(WIDGET_HEIGHTS_DP.last()))
        assertEquals(110, WidgetCodec.defaultHeight(40))
        assertEquals(260, WidgetCodec.defaultHeight(200))
        assertEquals(360, WidgetCodec.defaultHeight(900))
    }
}
