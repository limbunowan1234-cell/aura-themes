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
import com.darjeelingwebstudio.aura.themes.launcher.AppCategory
import com.darjeelingwebstudio.aura.themes.launcher.Accent
import com.darjeelingwebstudio.aura.themes.launcher.AgendaCard
import com.darjeelingwebstudio.aura.themes.launcher.AnalogClockCard
import com.darjeelingwebstudio.aura.themes.launcher.BigDateCard
import com.darjeelingwebstudio.aura.themes.launcher.ControlCenter
import com.darjeelingwebstudio.aura.themes.launcher.CountdownCard
import com.darjeelingwebstudio.aura.themes.launcher.CountdownEvent
import com.darjeelingwebstudio.aura.themes.launcher.DEFAULT_WORLD
import com.darjeelingwebstudio.aura.themes.launcher.MonthCard
import com.darjeelingwebstudio.aura.themes.launcher.SystemCard
import com.darjeelingwebstudio.aura.themes.launcher.TogglesCard
import com.darjeelingwebstudio.aura.themes.launcher.WorldClockCard
import com.darjeelingwebstudio.aura.themes.launcher.YearProgressCard
import com.darjeelingwebstudio.aura.themes.launcher.standardToggles
import com.darjeelingwebstudio.aura.themes.launcher.AgendaItem
import com.darjeelingwebstudio.aura.themes.launcher.CardKind
import com.darjeelingwebstudio.aura.themes.launcher.GestureSlot
import com.darjeelingwebstudio.aura.themes.launcher.LocalAccent
import com.darjeelingwebstudio.aura.themes.launcher.NoteCard
import com.darjeelingwebstudio.aura.themes.launcher.ScreenTime
import com.darjeelingwebstudio.aura.themes.launcher.ScreenTimeCard
import com.darjeelingwebstudio.aura.themes.launcher.WeatherCard
import com.darjeelingwebstudio.aura.themes.launcher.WeatherNow
import com.darjeelingwebstudio.aura.themes.launcher.Command
import com.darjeelingwebstudio.aura.themes.launcher.CommandDrawer
import com.darjeelingwebstudio.aura.themes.launcher.GestureSettings
import com.darjeelingwebstudio.aura.themes.launcher.GestureTrail
import com.darjeelingwebstudio.aura.themes.launcher.HomeStyle
import com.darjeelingwebstudio.aura.themes.launcher.HomeUi
import com.darjeelingwebstudio.aura.themes.launcher.LiveBackground
import com.darjeelingwebstudio.aura.themes.launcher.Pt
import com.darjeelingwebstudio.aura.themes.launcher.SavedGesture
import com.darjeelingwebstudio.aura.themes.launcher.Stats
import com.darjeelingwebstudio.aura.themes.launcher.StyledHome
import com.darjeelingwebstudio.aura.themes.launcher.accent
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
        val cn = ComponentName.unflattenFromString(comp)!!
        AppEntry(label, cn, Process.myUserHandle(), 0, null, AppCategory.of(-1, cn.packageName))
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
            dock = dock, appsLoaded = true, icons = icons, actions = noop, swipeArea = Modifier, onOpenDrawer = {}, onSearch = {},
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

    private val stats = Stats(76, false, 54, 82L shl 30, 256L shl 30, 1_250_000, 41_000)
    private val text = listOf("Phone", "WhatsApp", "Camera", "Spotify", "Maps").map { n -> sample.first { it.label == n } }

    private val now = 1798731780000L
    private val sampleWeather = WeatherNow(14.0, 45, 16.0, 9.0, "Darjeeling", now)
    private val sampleAgenda = listOf(
        AgendaItem("Client call · GorkhaTV", now + 3_600_000, false, ""),
        AgendaItem("KhabarDarjeeling edit", now + 7_200_000, false, ""),
        AgendaItem("New Year's Eve", now + 20_000_000, true, ""),
    )

    @Composable
    private fun Card(style: HomeStyle, kind: CardKind) {
        when (kind) {
            CardKind.WEATHER -> WeatherCard(style, sampleWeather, true) {}
            CardKind.AGENDA -> AgendaCard(style, sampleAgenda, true, {}, {})
            CardKind.NOTE -> NoteCard(style, "Send GorkhaTV invoice\nBuy milk on the way home") {}
            CardKind.BIG_DATE -> BigDateCard(style, now)
            CardKind.ANALOG -> AnalogClockCard(style, now)
            CardKind.WORLD -> WorldClockCard(style, now, DEFAULT_WORLD) {}
            CardKind.MONTH -> MonthCard(style, now)
            CardKind.COUNTDOWN -> CountdownCard(style, now, CountdownEvent("Dashain", java.time.LocalDate.of(2027, 10, 9))) {}
            CardKind.YEAR -> YearProgressCard(style, now)
            CardKind.SYSTEM -> SystemCard(style, stats)
            CardKind.TOGGLES -> TogglesCard(style, standardToggles(true) {})
            CardKind.SCREEN_TIME -> ScreenTimeCard(style, ScreenTime(8_040_000, listOf("WhatsApp" to 2_880_000L, "YouTube" to 1_860_000L, "Chrome" to 1_200_000L)), true) {}
        }
    }

    @Composable
    private fun Styled(style: HomeStyle, favs: List<AppEntry> = dock, card: CardKind? = null, accent: androidx.compose.ui.graphics.Color? = null) {
        val icons = IconProvider(LocalContext.current)
        androidx.compose.runtime.CompositionLocalProvider(LocalAccent provides accent) {
            Box(Modifier.fillMaxSize()) {
                LiveBackground(style, frozenSeconds = 40f, compact = card != null)
                val pages = if (card == null) emptyList() else listOf(StackPage.Card(card), StackPage.Sample("x", 150), StackPage.Sample("y", 150))
                StyledHome(
                    HomeUi(
                        style = style, now = now, stats = stats, favourites = favs, appsLoaded = true,
                        icons = icons, actions = noop, animated = true,
                        widgets = if (card == null) null else { { WidgetStack(pages) { p, _ -> if (p is StackPage.Card) Card(style, p.kind) } } },
                        onSearch = {}, onOpenDrawer = {},
                    ),
                )
            }
        }
    }

    private fun styleShot(style: HomeStyle, name: String, favs: List<AppEntry> = dock, card: CardKind? = null, accent: androidx.compose.ui.graphics.Color? = null) {
        rule.setContent { AuraAppTheme { Styled(style, favs, card, accent) } }
        shot(name)
    }

    /** Several cards stacked vertically, to show many widgets in one screenshot. */
    private fun gallery(style: HomeStyle, name: String, kinds: List<CardKind>, accent: androidx.compose.ui.graphics.Color? = null) {
        rule.setContent {
            AuraAppTheme {
                androidx.compose.runtime.CompositionLocalProvider(LocalAccent provides accent) {
                    Box(Modifier.fillMaxSize()) {
                        LiveBackground(style, frozenSeconds = 40f, compact = true)
                        androidx.compose.foundation.layout.Column(
                            Modifier.fillMaxSize().padding(top = 36.dp),
                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                        ) { kinds.forEach { Card(style, it) } }
                    }
                }
            }
        }
        shot(name)
    }

    @Test fun s26_bigDate() = styleShot(HomeStyle.TEXT, "26-widget-big-date", text, CardKind.BIG_DATE)
    @Test fun s27_bigDateGlass() = gallery(HomeStyle.GLASS, "27-widgets-glass", listOf(CardKind.BIG_DATE, CardKind.ANALOG, CardKind.COUNTDOWN))
    @Test fun s28_hudWidgets() = gallery(HomeStyle.HUD, "28-widgets-hud", listOf(CardKind.SYSTEM, CardKind.WORLD, CardKind.YEAR, CardKind.TOGGLES))
    @Test fun s29_month() = gallery(HomeStyle.TEXT, "29-widgets-month", listOf(CardKind.MONTH, CardKind.ANALOG, CardKind.YEAR), Accent.VIOLET.color)
    @Test fun s30_terminalDate() = gallery(HomeStyle.TERMINAL, "30-widgets-terminal", listOf(CardKind.BIG_DATE, CardKind.WORLD, CardKind.TOGGLES))
    @Test fun s31_controlCenter() {
        rule.setContent {
            AuraAppTheme {
                Box(Modifier.fillMaxSize()) {
                    LiveBackground(HomeStyle.GLASS, frozenSeconds = 40f)
                    ControlCenter(HomeStyle.GLASS, now, stats, true, "Send GorkhaTV invoice\nBuy milk on the way home", {}, {}, {})
                }
            }
        }
        shot("31-control-center")
    }

    @Test fun s18_terminal() = styleShot(HomeStyle.TERMINAL, "18-style-terminal", text)
    @Test fun s19_glassWeather() = styleShot(HomeStyle.GLASS, "19-card-weather", card = CardKind.WEATHER)
    @Test fun s20_hudAgenda() = styleShot(HomeStyle.HUD, "20-card-agenda", text, CardKind.AGENDA)
    @Test fun s21_textNoteAmber() = styleShot(HomeStyle.TEXT, "21-card-note-amber", text, CardKind.NOTE, Accent.AMBER.color)
    @Test fun s22_terminalScreenTime() = styleShot(HomeStyle.TERMINAL, "22-card-screen-time", text, CardKind.SCREEN_TIME)
    @Test fun s23_hudRed() = styleShot(HomeStyle.HUD, "23-accent-red", text, accent = Accent.RED.color)

    @Test fun s10_text() = styleShot(HomeStyle.TEXT, "10-style-text", text)
    @Test fun s11_hud() = styleShot(HomeStyle.HUD, "11-style-hud", text)
    @Test fun s12_orbit() = styleShot(HomeStyle.ORBIT, "12-style-orbit")
    @Test fun s13_glass() = styleShot(HomeStyle.GLASS, "13-style-glass")

    private fun drawer(style: HomeStyle, name: String, query: String = "", suggested: List<AppEntry> = emptyList()) {
        rule.setContent {
            AuraAppTheme {
                val icons = IconProvider(LocalContext.current)
                Box(Modifier.fillMaxSize()) {
                    LiveBackground(style, frozenSeconds = 40f)
                    CommandDrawer(
                        style = style, apps = sample, icons = icons, actions = noop, autoFocus = false,
                        contactsAllowed = true,
                        lookupContacts = { q -> if (q.startsWith("wa", true)) listOf(Command.Contact("Wangchuk Lepcha", "content://x")) else emptyList() },
                        onCommand = {}, onClose = {}, initialQuery = query, suggested = suggested,
                    )
                }
            }
        }
        shot(name)
    }

    @Test fun s02_drawer() = drawer(HomeStyle.TEXT, "02-all-apps", suggested = text.take(4))
    @Test fun s24_timer() = drawer(HomeStyle.TERMINAL, "24-search-timer", "timer 10 min")
    @Test fun s25_units() = drawer(HomeStyle.GLASS, "25-search-units", "5 km in mi")
    @Test fun s02b_drawerIcons() = drawer(HomeStyle.GLASS, "02b-all-apps-icons", suggested = dock.take(4))
    @Test fun s14_search() = drawer(HomeStyle.TEXT, "14-search", "wa")
    @Test fun s15_maths() = drawer(HomeStyle.HUD, "15-search-maths", "18% of 2450")

    @Test fun s03_homeMenu() {
        rule.setContent {
            AuraAppTheme {
                Box(Modifier.fillMaxSize()) {
                    Styled(HomeStyle.TEXT, text)
                    HomeMenu(
                        HomeStyle.TEXT, animated = true, showStats = true, showClock = true, hasWidgets = true, hiddenCount = 2,
                        accent = Accent.AUTO, onAccent = {}, onBackup = {}, onRestore = {},
                        onStyle = {}, onToggleAnimated = {}, onToggleStats = {}, onToggleClock = {}, onDismiss = {},
                        onAddWidget = {}, onEditWidgets = {}, onGestures = {}, onHidden = {}, onOpenStudio = {},
                    )
                }
            }
        }
        shot("03-long-press-menu")
    }

    /** A "W" for WhatsApp and a circle for Camera. */
    private val sampleW = listOf(Pt(0f, 0f), Pt(25f, 100f), Pt(50f, 30f), Pt(75f, 100f), Pt(100f, 0f))
    private val sampleO = (0..32).map { val a = it / 32.0 * 2 * Math.PI; Pt((50 + 50 * Math.cos(a)).toFloat(), (50 + 50 * Math.sin(a)).toFloat()) }

    @Test fun s16_gestures() {
        rule.setContent {
            AuraAppTheme {
                GestureSettings(
                    actions = listOf(
                        GestureSlot.SWIPE_LEFT to "Flashlight on/off", GestureSlot.SWIPE_RIGHT to "Opens WhatsApp",
                        GestureSlot.SWIPE_UP to "All apps", GestureSlot.SWIPE_DOWN to "Notifications", GestureSlot.DOUBLE_TAP to "Lock screen",
                    ),
                    lockServiceOn = false,
                    gestures = listOf("WhatsApp" to SavedGesture("w", sampleW), "Camera" to SavedGesture("c", sampleO)),
                    onPick = {}, onOpenAccessibility = {}, onAddGesture = {}, onDeleteGesture = {}, onClose = {},
                )
            }
        }
        shot("16-gestures")
    }

    @Test fun s17_drawToOpen() {
        rule.setContent {
            AuraAppTheme {
                Box(Modifier.fillMaxSize()) {
                    Styled(HomeStyle.TEXT, text)
                    val d = androidx.compose.ui.platform.LocalDensity.current.density
                    GestureTrail(sampleW.map { androidx.compose.ui.geometry.Offset((90 + it.x * 2.3f) * d, (330 + it.y * 1.6f) * d) }, HomeStyle.TEXT.accent)
                }
            }
        }
        shot("17-draw-to-open")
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
