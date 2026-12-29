package com.darjeelingwebstudio.aura.themes

import android.content.ComponentName
import android.content.Intent
import android.os.BatteryManager
import android.os.Process
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.test.core.app.ApplicationProvider
import com.darjeelingwebstudio.aura.themes.launcher.AppActions
import com.darjeelingwebstudio.aura.themes.launcher.AppDrawer
import com.darjeelingwebstudio.aura.themes.launcher.AppEntry
import com.darjeelingwebstudio.aura.themes.launcher.HomeBody
import com.darjeelingwebstudio.aura.themes.launcher.HomeMenu
import com.darjeelingwebstudio.aura.themes.launcher.HomeWidget
import com.darjeelingwebstudio.aura.themes.launcher.StackPage
import com.darjeelingwebstudio.aura.themes.launcher.WidgetStack
import com.darjeelingwebstudio.aura.themes.launcher.IconProvider
import com.darjeelingwebstudio.aura.themes.launcher.ProviderRow
import com.darjeelingwebstudio.aura.themes.launcher.WidgetPickerList
import com.darjeelingwebstudio.aura.themes.ui.AuraApp
import com.darjeelingwebstudio.aura.themes.ui.AuraAppTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders Launcher AD's real screens at Galaxy S24 size (1080x2340, 420dpi) into
 * build/screens/. Sample apps stand in for installed ones. Run:
 *   ./gradlew testDebugUnitTest --tests '*ScreensTest*' -Pscreens
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class ScreensTest {
    @get:Rule val rule = createComposeRule()
    private val out = "build/screens"

    private val sample = listOf(
        "Phone" to "com.samsung.android.dialer/com.samsung.android.dialer.DialtactsActivity",
        "Messages" to "com.samsung.android.messaging/com.android.mms.ui.ConversationComposer",
        "Camera" to "com.sec.android.app.camera/com.sec.android.app.camera.Camera",
        "Chrome" to "com.android.chrome/com.google.android.apps.chrome.Main",
        "Settings" to "com.android.settings/com.android.settings.Settings",
        "WhatsApp" to "com.whatsapp/com.whatsapp.Main",
        "Instagram" to "com.instagram.android/com.instagram.mainactivity.LauncherActivity",
        "YouTube" to "com.google.android.youtube/com.google.android.youtube.app.honeycomb.Shell\$HomeActivity",
        "Gmail" to "com.google.android.gm/com.google.android.gm.ConversationListActivityGmail",
        "Maps" to "com.google.android.apps.maps/com.google.android.maps.MapsActivity",
        "Gallery" to "com.sec.android.gallery3d/com.samsung.android.gallery.app.activity.GalleryActivity",
        "Calendar" to "com.samsung.android.calendar/com.samsung.android.app.calendar.activity.MainActivity",
        "Clock" to "com.sec.android.app.clockpackage/com.sec.android.app.clockpackage.ClockPackage",
        "Calculator" to "com.sec.android.app.popupcalculator/com.sec.android.app.popupcalculator.Calculator",
        "My Files" to "com.sec.android.app.myfiles/com.sec.android.app.myfiles.external.ui.MainActivity",
        "Samsung Notes" to "com.samsung.android.app.notes/com.samsung.android.app.notes.memolist.MemoListActivity",
        "Spotify" to "com.spotify.music/com.spotify.music.MainActivity",
        "Netflix" to "com.netflix.mediaclient/com.netflix.mediaclient.ui.launch.UIWebViewActivity",
        "Play Store" to "com.android.vending/com.android.vending.AssetBrowserActivity",
        "Facebook" to "com.facebook.katana/com.facebook.katana.LoginActivity",
        "Telegram" to "org.telegram.messenger/org.telegram.ui.LaunchActivity",
        "PhonePe" to "com.phonepe.app/com.phonepe.app.ui.activity.Navigator_MainActivity",
        "Google Pay" to "com.google.android.apps.nbu.paisa.user/com.google.nbu.paisa.flutter.gpay.app.LauncherActivity",
        "Zomato" to "com.application.zomato/com.application.zomato.activities.Splash",
        "Flipkart" to "com.flipkart.android/com.flipkart.android.activity.HomeFragmentHolderActivity",
        "Uber" to "com.ubercab/com.ubercab.presidio.app.core.root.RootActivity",
        "Weather" to "com.sec.android.daemonapp/com.sec.android.daemonapp.app.MainActivity",
        "Health" to "com.sec.android.app.shealth/com.sec.android.app.shealth.home.HomeActivity",
    ).map { (label, comp) ->
        AppEntry(label, ComponentName.unflattenFromString(comp)!!, Process.myUserHandle(), 0, null)
    }.sortedBy { it.label.lowercase() }

    private val dock = listOf("Phone", "Messages", "Camera", "Chrome", "Settings").map { n -> sample.first { it.label == n } }
    private val noop = AppActions({}, {}, {}, { it in dock }, {})

    @Before fun setUp() {
        assumeTrue("screenshots run only with -Pscreens", System.getProperty("aura.screens") == "1")
        // A battery level for the clock widget.
        ApplicationProvider.getApplicationContext<android.content.Context>().sendStickyBroadcast(
            Intent(Intent.ACTION_BATTERY_CHANGED)
                .putExtra(BatteryManager.EXTRA_LEVEL, 76).putExtra(BatteryManager.EXTRA_SCALE, 100)
                .putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_DISCHARGING),
        )
    }

    @Composable
    private fun Wallpaper(id: String = "eclipse") {
        val ctx = LocalContext.current
        val bmp = AssetImages.load(ctx, "wallpapers/full/$id.jpg", 1080)!!.asImageBitmap()
        Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }

    /** Home with the slideable stack: Eclipse clock first, then two widget pages. */
    @Composable
    private fun Home(icons: IconProvider, page: Int = 0) {
        val pages = listOf(StackPage.Clock, StackPage.Sample("weather", 150), StackPage.Sample("calendar", 150))
        HomeBody(
            stack = {
                WidgetStack(pages, initialPage = page) { p, _ ->
                    when {
                        p is StackPage.Clock -> HomeWidget(Modifier.padding(horizontal = 28.dp))
                        p.key == "weather" -> SampleWeather()
                    }
                }
            },
            dock = dock, appsLoaded = true, icons = icons, actions = noop, swipeArea = Modifier, onOpenDrawer = {},
        )
    }

    private fun settle() {
        repeat(6) { Thread.sleep(250); rule.waitForIdle() }
    }

    private fun shot(name: String) {
        settle()
        rule.onRoot().captureRoboImage("$out/$name.png")
    }

    @Test fun s01_home() {
        rule.setContent {
            AuraAppTheme {
                val icons = IconProvider(LocalContext.current)
                Box(Modifier.fillMaxSize()) {
                    Wallpaper()
                    Home(icons)
                }
            }
        }
        shot("01-home")
    }

    /** A stand-in for another app's weather widget, to show the stack slid to page 2. */
    @Composable
    private fun SampleWeather() {
        androidx.compose.foundation.layout.Column(
            Modifier.padding(horizontal = 12.dp).fillMaxWidth().height(150.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                .background(androidx.compose.ui.graphics.Color(0xCC1A1A1D)).padding(20.dp),
        ) {
            androidx.compose.material3.Text("Darjeeling", color = com.darjeelingwebstudio.aura.themes.ui.Aura.Ink, fontSize = 16.sp)
            androidx.compose.material3.Text("14°", color = com.darjeelingwebstudio.aura.themes.ui.Aura.Ink, fontSize = 48.sp)
            androidx.compose.material3.Text("Mist · H 16° L 9°  (sample widget)", color = com.darjeelingwebstudio.aura.themes.ui.Aura.Dim, fontSize = 13.sp)
        }
    }

    @Test fun s01b_homeWidgetPage() {
        rule.setContent {
            AuraAppTheme {
                val icons = IconProvider(LocalContext.current)
                Box(Modifier.fillMaxSize()) { Wallpaper(); Home(icons, page = 1) }
            }
        }
        shot("01b-home-widget-slid")
    }

    @Test fun s02_drawer() {
        rule.setContent {
            AuraAppTheme {
                val icons = IconProvider(LocalContext.current)
                Box(Modifier.fillMaxSize()) { Wallpaper(); AppDrawer(sample, icons, noop) {} }
            }
        }
        shot("02-all-apps")
    }

    @Test fun s03_homeMenu() {
        rule.setContent {
            AuraAppTheme {
                val icons = IconProvider(LocalContext.current)
                Box(Modifier.fillMaxSize()) {
                    Wallpaper()
                    Home(icons)
                    HomeMenu(true, true, {}, {}, {}, {}, {})
                }
            }
        }
        shot("03-long-press-menu")
    }

    @Test fun s04_widgetPicker() {
        rule.setContent {
            AuraAppTheme {
                val ctx = LocalContext.current
                fun icon(n: String) = android.graphics.BitmapFactory.decodeResource(ctx.resources, IconPack.drawableId(ctx, n)).asImageBitmap()
                val rows = listOf(
                    Triple("Calendar", "Calendar", "calendar"), Triple("Clock", "Digital clock", "clock"),
                    Triple("Gmail", "Inbox", "mail"), Triple("Google", "Search bar", "find"),
                    Triple("Launcher AD", "AD Eclipse", "weather"), Triple("Samsung Health", "Steps", "fitness"),
                    Triple("Spotify", "Now playing", "audio"), Triple("Weather", "Today's forecast", "weather"),
                ).map { (app, label, ic) -> ProviderRow("$app/$label", null, label, app, icon(ic)) }
                Box(Modifier.fillMaxSize()) { Wallpaper(); WidgetPickerList(rows, {}, {}) }
            }
        }
        shot("04-add-widget")
    }

    private fun settingsTab(tab: String?, name: String, isDefault: Boolean = true) {
        rule.setContent { AuraAppTheme { AuraApp(isDefaultHome = isDefault, onMakeDefault = {}) } }
        settle()
        if (tab != null) rule.onNodeWithText(tab).performClick()
        shot(name)
    }

    @Test fun s05_start() = settingsTab(null, "05-first-open", isDefault = false)
    @Test fun s06_themes() = settingsTab(null, "06-settings-themes")
    @Test fun s07_wallpapers() = settingsTab("Wallpapers", "07-settings-wallpapers")
    @Test fun s08_icons() = settingsTab("Icons", "08-settings-icons")

    @Test fun s09_wallpaperDetail() {
        rule.setContent { AuraAppTheme { AuraApp(isDefaultHome = true, onMakeDefault = {}) } }
        settle()
        rule.onNodeWithText("Wallpapers").performClick()
        settle()
        rule.onAllNodesWithText("Eclipse Rise")[0].performClick()
        shot("09-wallpaper-preview")
    }
}
