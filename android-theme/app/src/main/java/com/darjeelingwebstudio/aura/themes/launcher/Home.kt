package com.darjeelingwebstudio.aura.themes.launcher

import android.Manifest
import android.app.Activity
import android.app.SearchManager
import android.app.WallpaperManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.darjeelingwebstudio.aura.themes.MainActivity
import com.darjeelingwebstudio.aura.themes.ui.Aura
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

private sealed interface Choose {
    data class Gesture(val slot: GestureSlot) : Choose
    data object DrawnGesture : Choose
}

@Composable
fun HomeScreen(homePresses: Int, widgets: WidgetController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { AppsRepository(context) }
    val icons = remember { IconProvider(context) }
    val prefs = remember { LauncherPrefs(context) }
    val density = LocalDensity.current
    val minSwipe = with(density) { 60.dp.toPx() }
    val minShape = with(density) { 120.dp.toPx() }

    var allApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var dockKeys by remember { mutableStateOf(prefs.dock ?: emptyList()) }
    var hidden by remember { mutableStateOf(prefs.hidden) }
    var style by remember { mutableStateOf(prefs.style) }
    var accent by remember { mutableStateOf(prefs.accent) }
    var animated by remember { mutableStateOf(prefs.animatedBg) }
    var showStats by remember { mutableStateOf(prefs.showStats) }
    var showClock by remember { mutableStateOf(prefs.showClock) }
    var gestures by remember { mutableStateOf(prefs.gestures) }
    var actionsBySlot by remember { mutableStateOf(GestureSlot.entries.associateWith { prefs.action(it) }) }
    var cards by remember { mutableStateOf(prefs.cards.mapNotNull { CardKind.of(it) }) }
    var note by remember { mutableStateOf(prefs.note) }
    var worldCities by remember { mutableStateOf(prefs.worldCities) }
    var countdown by remember { mutableStateOf(CountdownEvent.decode(prefs.countdown) ?: CountdownEvent.default(java.time.LocalDate.now())) }
    var autoRotate by remember { mutableStateOf(prefs.autoRotate) }
    var controlCenter by remember { mutableStateOf(false) }
    var cityChooser by remember { mutableStateOf(false) }
    var countdownEditor by remember { mutableStateOf(false) }
    val usage = remember { prefs.usage }
    var usageTick by remember { mutableIntStateOf(0) }

    var drawerOpen by remember { mutableStateOf(false) }
    var drawerKeyboard by remember { mutableStateOf(false) }
    var homeMenu by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var gestureSettings by remember { mutableStateOf(false) }
    var hiddenPanel by remember { mutableStateOf(false) }
    var noteEditor by remember { mutableStateOf(false) }
    var choose by remember { mutableStateOf<Choose?>(null) }
    var drawFor by remember { mutableStateOf<AppEntry?>(null) }
    var trail by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var contactsAllowed by remember { mutableStateOf(CardData.has(context, Manifest.permission.READ_CONTACTS)) }
    var calendarAllowed by remember { mutableStateOf(CardData.has(context, Manifest.permission.READ_CALENDAR)) }
    var locationAllowed by remember { mutableStateOf(CardData.has(context, Manifest.permission.ACCESS_COARSE_LOCATION)) }
    var usageAllowed by remember { mutableStateOf(CardData.hasUsageAccess(context)) }
    var lockOn by remember { mutableStateOf(LockService.isEnabled(context)) }
    var weather by remember { mutableStateOf(WeatherCodes.decode(prefs.weatherCache)) }
    var agenda by remember { mutableStateOf<List<AgendaItem>?>(null) }
    var screenTime by remember { mutableStateOf<ScreenTime?>(null) }
    var resumes by remember { mutableIntStateOf(0) }
    var torchOn by remember { mutableStateOf(false) }

    fun reload() = scope.launch {
        val list = withContext(Dispatchers.IO) { repo.load() }
        icons.clear()
        allApps = list
        if (prefs.dock == null) {
            dockKeys = repo.defaultDock(list).map { it.key }
            prefs.dock = dockKeys
        }
    }
    DisposableEffect(Unit) {
        reload()
        val cb = repo.register { reload() }
        onDispose { repo.unregister(cb) }
    }
    // Torch state, so "torch" toggles correctly even if another app changed it.
    DisposableEffect(Unit) {
        val cm = context.getSystemService(CameraManager::class.java)
        val cb = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) { torchOn = enabled }
        }
        runCatching { cm.registerTorchCallback(cb, null) }
        onDispose { runCatching { cm.unregisterTorchCallback(cb) } }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        lockOn = LockService.isEnabled(context)
        contactsAllowed = CardData.has(context, Manifest.permission.READ_CONTACTS)
        calendarAllowed = CardData.has(context, Manifest.permission.READ_CALENDAR)
        locationAllowed = CardData.has(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        usageAllowed = CardData.hasUsageAccess(context)
        resumes++
    }
    LaunchedEffect(homePresses) {
        drawerOpen = false; homeMenu = false; picker = false; editing = false; noteEditor = false
        controlCenter = false; cityChooser = false; countdownEditor = false
        gestureSettings = false; hiddenPanel = false; choose = null; drawFor = null
    }

    // Card data: refreshed when home comes back into view, only for cards that are shown.
    val labelsByPkg = remember(allApps) { allApps.associate { it.component.packageName to it.label } }
    LaunchedEffect(resumes, cards, calendarAllowed) {
        if (CardKind.AGENDA in cards && calendarAllowed) agenda = withContext(Dispatchers.IO) { CardData.events(context) }
    }
    LaunchedEffect(resumes, cards, usageAllowed, labelsByPkg) {
        if (CardKind.SCREEN_TIME in cards && usageAllowed) screenTime = withContext(Dispatchers.IO) { CardData.screenTime(context) { labelsByPkg[it] } }
    }
    LaunchedEffect(resumes, cards, locationAllowed) {
        val stale = weather?.let { System.currentTimeMillis() - it.fetchedAt > WeatherSource.MAX_AGE_MS } ?: true
        if (CardKind.WEATHER in cards && locationAllowed && stale) {
            withContext(Dispatchers.IO) { runCatching { WeatherSource.fetch(context) }.getOrNull() }?.let {
                weather = it
                prefs.weatherCache = WeatherCodes.encode(it)
            }
        }
    }

    val contactsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { contactsAllowed = it }
    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { calendarAllowed = it }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { locationAllowed = it }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(prefs.exportJson().toByteArray()) } }.isSuccess
            Toast.makeText(context, if (ok) "Settings backed up" else "Backup failed", Toast.LENGTH_SHORT).show()
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching { context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() } }.getOrNull()
            if (text != null && prefs.importJson(text)) {
                Toast.makeText(context, "Settings restored", Toast.LENGTH_SHORT).show()
                (context as? Activity)?.recreate()
            } else {
                Toast.makeText(context, "That isn't a Launcher AD backup", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val apps = allApps.filter { it.key !in hidden }
    val byKey = allApps.associateBy { it.key }
    val favourites = dockKeys.mapNotNull { byKey[it] }.filter { it.key !in hidden }
    val templates = remember(gestures) { gestures.map { it.appKey to Unistroke.normalize(it.points) } }
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val suggested = remember(apps, usageTick, hour, drawerOpen) {
        Usage.suggest(usage, apps.map { it.key }, hour).mapNotNull { byKey[it] }
    }
    fun setDock(keys: List<String>) { dockKeys = keys; prefs.dock = keys }
    fun setCards(list: List<CardKind>) { cards = list; prefs.cards = list.map { it.id } }
    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    fun start(intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (_: Exception) { false }
    fun launch(app: AppEntry) {
        drawerOpen = false
        repo.launch(app)
        Usage.record(usage, app.key, Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        prefs.usage = usage
        usageTick++
    }
    fun toggleTorch() {
        val cm = context.getSystemService(CameraManager::class.java)
        val id = runCatching {
            cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        }.getOrNull()
        if (id == null) { toast("No flashlight on this phone"); return }
        runCatching { cm.setTorchMode(id, !torchOn) }.onFailure { toast("Flashlight is busy") }
    }

    val actions = AppActions(
        launch = ::launch,
        info = { repo.openAppInfo(it) },
        uninstall = { repo.uninstall(it) },
        inDock = { it.key in dockKeys },
        toggleDock = { a -> setDock(if (a.key in dockKeys) DockCodec.remove(dockKeys, a.key) else DockCodec.add(dockKeys, a.key)) },
        drawGesture = { drawFor = it },
        hide = { a -> hidden = hidden + a.key; prefs.hidden = hidden; toast("${a.label} hidden · long-press home → Hidden apps to show it") },
    )

    fun runCommand(cmd: Command) {
        when (cmd) {
            is Command.Answer -> {
                context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("answer", cmd.value))
                toast("Copied ${cmd.value}")
            }
            is Command.App -> launch(cmd.app)
            is Command.Contact -> { start(Intent(Intent.ACTION_VIEW, Uri.parse(cmd.uri))); drawerOpen = false }
            is Command.Event -> { start(Intent(Intent.ACTION_VIEW, Uri.parse(cmd.uri))); drawerOpen = false }
            Command.AllowContacts -> contactsPermission.launch(Manifest.permission.READ_CONTACTS)
            is Command.Setting -> { if (!start(Intent(cmd.action))) start(Intent(Settings.ACTION_SETTINGS)); drawerOpen = false }
            is Command.Web -> {
                val ok = start(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, cmd.query)) ||
                    start(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(cmd.query))))
                if (ok) drawerOpen = false
            }
            Command.Torch -> { toggleTorch(); drawerOpen = false }
            is Command.Timer -> {
                val ok = start(Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, cmd.seconds).putExtra(AlarmClock.EXTRA_SKIP_UI, true))
                toast(if (ok) "${cmd.label} timer started" else "No clock app for timers")
                drawerOpen = false
            }
            is Command.Alarm -> {
                val ok = start(
                    Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, cmd.hour)
                        .putExtra(AlarmClock.EXTRA_MINUTES, cmd.minute).putExtra(AlarmClock.EXTRA_SKIP_UI, true),
                )
                toast(if (ok) "Alarm set for %02d:%02d".format(cmd.hour, cmd.minute) else "No clock app for alarms")
                drawerOpen = false
            }
            is Command.Note -> {
                note = if (note.isBlank()) cmd.text else note + "\n" + cmd.text
                prefs.note = note
                if (CardKind.NOTE !in cards) setCards(cards + CardKind.NOTE)
                toast("Added to your note")
                drawerOpen = false
            }
        }
    }

    fun runAction(action: String) {
        when {
            action.startsWith("app:") -> byKey[action.removePrefix("app:")]?.let(::launch) ?: toast("That app isn't installed any more")
            action == "drawer" -> { drawerKeyboard = false; drawerOpen = true }
            action == "search" -> { drawerKeyboard = true; drawerOpen = true }
            action == "notifications" -> { controlCenter = false; expandNotifications(context) }
            action == "control" -> controlCenter = true
            action == "wifi" -> if (!start(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))) start(Intent(Settings.ACTION_WIFI_SETTINGS))
            action == "bluetooth" -> start(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            action == "alarms" -> if (!start(Intent(AlarmClock.ACTION_SHOW_ALARMS))) toast("No clock app")
            action == "display" -> start(Intent(Settings.ACTION_DISPLAY_SETTINGS))
            action == "settings" -> start(Intent(Settings.ACTION_SETTINGS))
            action == "lock" -> if (!LockService.lock()) toast("Lock: long-press home → Gestures to switch it on")
            action == "torch" -> toggleTorch()
            action == "camera" -> if (!start(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))) toast("No camera app")
            action == "phone" -> start(Intent(Intent.ACTION_DIAL))
            action == "menu" -> homeMenu = true
        }
    }

    fun onStroke(points: List<Offset>) {
        when (Unistroke.classify(points.toPts(), minSwipe, minShape)) {
            StrokeKind.UP -> runAction(actionsBySlot.getValue(GestureSlot.SWIPE_UP))
            StrokeKind.DOWN -> runAction(actionsBySlot.getValue(GestureSlot.SWIPE_DOWN))
            StrokeKind.LEFT -> runAction(actionsBySlot.getValue(GestureSlot.SWIPE_LEFT))
            StrokeKind.RIGHT -> runAction(actionsBySlot.getValue(GestureSlot.SWIPE_RIGHT))
            StrokeKind.SHAPE -> {
                val match = Unistroke.recognize(points.toPts(), templates)
                val app = match?.takeIf { it.second >= Unistroke.MATCH }?.first?.let { byKey[it] }
                when {
                    app != null -> launch(app)
                    gestures.isEmpty() -> toast("Draw-to-open: long-press an app → Draw a gesture")
                    else -> toast("No gesture matched")
                }
            }
            StrokeKind.NONE -> Unit
        }
        scope.launch { delay(250); trail = emptyList() }
    }

    fun actionLabel(action: String) =
        if (action.startsWith("app:")) "Opens " + (byKey[action.removePrefix("app:")]?.label ?: "a removed app")
        else GestureActions.LABELS[action] ?: action

    val wallpaperAccent = remember(accent, resumes) {
        if (accent != Accent.WALLPAPER) null else runCatching {
            WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)?.primaryColor?.toArgb()
        }.getOrNull()?.let { brighten(it) }
    }
    val accentColor = accent.color ?: wallpaperAccent

    val stats = rememberStats()
    val now = rememberNow()
    val pages = buildList {
        if (style == HomeStyle.ECLIPSE && showClock) add(StackPage.Clock)
        cards.forEach { add(StackPage.Card(it)) }
        widgets.placed.forEach { add(StackPage.Hosted(it)) }
    }
    val stack: (@Composable () -> Unit)? = if (pages.isEmpty()) null else {
        {
            WidgetStack(pages, autoRotate = autoRotate && !editing) { page, slide ->
                when (page) {
                    is StackPage.Clock -> HomeWidget(Modifier.padding(horizontal = 28.dp))
                    is StackPage.Hosted -> HostedWidget(widgets, page.widget, editing, slide)
                    is StackPage.Card -> CardEditFrame(
                        editing,
                        onMove = { d ->
                            val i = cards.indexOf(page.kind); val j = i + d
                            if (j in cards.indices) { setCards(cards.toMutableList().also { it.add(j, it.removeAt(i)) }); slide(d) }
                        },
                        onRemove = { setCards(cards - page.kind) },
                    ) {
                        when (page.kind) {
                            CardKind.BIG_DATE -> BigDateCard(style, now)
                            CardKind.ANALOG -> AnalogClockCard(style, now)
                            CardKind.WORLD -> WorldClockCard(style, now, worldCities) { cityChooser = true }
                            CardKind.MONTH -> MonthCard(style, now)
                            CardKind.COUNTDOWN -> CountdownCard(style, now, countdown) { countdownEditor = true }
                            CardKind.YEAR -> YearProgressCard(style, now)
                            CardKind.SYSTEM -> SystemCard(style, stats)
                            CardKind.TOGGLES -> TogglesCard(style, standardToggles(torchOn, ::runAction))
                            CardKind.WEATHER -> WeatherCard(style, weather, locationAllowed) { locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
                            CardKind.AGENDA -> AgendaCard(style, agenda, calendarAllowed,
                                onAllow = { calendarPermission.launch(Manifest.permission.READ_CALENDAR) },
                                onOpen = { start(Intent(Intent.ACTION_VIEW, Uri.parse(it.uri))) })
                            CardKind.NOTE -> NoteCard(style, note) { noteEditor = true }
                            CardKind.SCREEN_TIME -> ScreenTimeCard(style, screenTime, usageAllowed) {
                                if (!start(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))) start(Intent(Settings.ACTION_SETTINGS))
                            }
                        }
                    }
                    is StackPage.Sample -> Unit
                }
            }
        }
    }
    CompositionLocalProvider(LocalAccent provides accentColor) {
        Box(
            Modifier.fillMaxSize().homeGestures(
                onTrail = { trail = it },
                onStroke = ::onStroke,
                onDoubleTap = { runAction(actionsBySlot.getValue(GestureSlot.DOUBLE_TAP)) },
                onLongPress = { homeMenu = true },
            ),
        ) {
            if (animated) {
                LiveBackground(style, compact = stack != null)
            } else if (style != HomeStyle.ECLIPSE) {
                // Keep text readable on any wallpaper.
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x80000000), Color(0x33000000), Color(0x99000000)))))
            }

            StyledHome(
                HomeUi(
                    style = style, now = now, stats = if (showStats) stats else null, favourites = favourites,
                    appsLoaded = allApps.isNotEmpty(), icons = icons, actions = actions, animated = animated, widgets = stack,
                    onSearch = { drawerKeyboard = true; drawerOpen = true },
                    onOpenDrawer = { drawerKeyboard = false; drawerOpen = true },
                ),
            )
            GestureTrail(trail, style.accent)

            if (editing) {
                Box(Modifier.fillMaxSize().statusBarsPadding().padding(12.dp), contentAlignment = Alignment.TopEnd) {
                    Button(
                        onClick = { editing = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Aura.Ink, contentColor = Aura.Black),
                    ) { Text("Done") }
                }
                BackHandler { editing = false }
            }

            AnimatedVisibility(
                visible = drawerOpen,
                enter = slideInVertically { it / 3 } + fadeIn(),
                exit = slideOutVertically { it / 3 } + fadeOut(),
            ) {
                BackHandler { drawerOpen = false }
                CommandDrawer(
                    style = style, apps = apps, icons = icons, actions = actions, autoFocus = drawerKeyboard,
                    contactsAllowed = contactsAllowed, lookupContacts = { q -> queryContacts(context, q) },
                    onCommand = ::runCommand, onClose = { drawerOpen = false },
                    lookupEvents = { q ->
                        withContext(Dispatchers.IO) {
                            CardData.events(context, days = 30, query = q, limit = 3).map { Command.Event(it.title, CardData.whenText(it), it.uri) }
                        }
                    },
                    suggested = suggested,
                    usage = { Usage.score(usage[it.key], hour) },
                )
            }

            if (picker) {
                BackHandler { picker = false }
                WidgetPicker(
                    widgets, onPick = { info -> picker = false; widgets.add(info) }, onClose = { picker = false },
                    builtIns = CardKind.entries.filter { it !in cards },
                    onPickBuiltIn = { k -> picker = false; setCards(cards + k) },
                )
            }

            if (homeMenu) {
                BackHandler { homeMenu = false }
                HomeMenu(
                    style = style, animated = animated, showStats = showStats, showClock = showClock,
                    hasWidgets = pages.any { it !is StackPage.Clock }, hiddenCount = hidden.size,
                    accent = accent,
                    onAccent = { accent = it; prefs.accent = it },
                    onBackup = { homeMenu = false; backupLauncher.launch("launcher-ad-backup.json") },
                    onRestore = { homeMenu = false; restoreLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                    onStyle = { style = it; prefs.style = it },
                    onToggleAnimated = { animated = !animated; prefs.animatedBg = animated },
                    onToggleStats = { showStats = !showStats; prefs.showStats = showStats },
                    onToggleClock = { showClock = !showClock; prefs.showClock = showClock },
                    onDismiss = { homeMenu = false },
                    onAddWidget = { homeMenu = false; picker = true },
                    onEditWidgets = { homeMenu = false; editing = true },
                    onGestures = { homeMenu = false; gestureSettings = true },
                    onHidden = { homeMenu = false; hiddenPanel = true },
                    autoRotate = autoRotate,
                    onToggleAutoRotate = { autoRotate = !autoRotate; prefs.autoRotate = autoRotate },
                    onOpenStudio = {
                        homeMenu = false
                        context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    },
                )
            }

            if (gestureSettings) {
                BackHandler { gestureSettings = false }
                GestureSettings(
                    actions = GestureSlot.entries.map { it to actionLabel(actionsBySlot.getValue(it)) },
                    lockServiceOn = lockOn,
                    gestures = gestures.map { (byKey[it.appKey]?.label ?: "Removed app") to it },
                    onPick = { choose = Choose.Gesture(it) },
                    onOpenAccessibility = { start(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    onAddGesture = { choose = Choose.DrawnGesture },
                    onDeleteGesture = { g -> gestures = gestures - g; prefs.gestures = gestures },
                    onClose = { gestureSettings = false },
                )
            }

            if (hiddenPanel) {
                BackHandler { hiddenPanel = false }
                AppChooser(
                    if (hidden.isEmpty()) "No hidden apps" else "Hidden · tap to show",
                    allApps.filter { it.key in hidden },
                    onPick = { a -> hidden = hidden - a.key; prefs.hidden = hidden },
                    onClose = { hiddenPanel = false },
                )
            }

            when (val mode = choose) {
                is Choose.Gesture -> {
                    BackHandler { choose = null }
                    ActionChooser("${mode.slot.label} does…", apps, onPick = { a ->
                        prefs.setAction(mode.slot, a)
                        actionsBySlot = actionsBySlot + (mode.slot to a)
                        choose = null
                    }, onClose = { choose = null })
                }
                Choose.DrawnGesture -> {
                    BackHandler { choose = null }
                    AppChooser("Gesture opens…", apps, onPick = { a -> choose = null; drawFor = a }, onClose = { choose = null })
                }
                null -> Unit
            }

            drawFor?.let { app ->
                BackHandler { drawFor = null }
                DrawPad(
                    appLabel = app.label,
                    similarTo = { pts ->
                        val others = templates.filter { it.first != app.key }
                        Unistroke.recognize(pts, others)?.takeIf { it.second >= 0.85f }?.let { byKey[it.first]?.label ?: "another app" }
                    },
                    onSave = { pts ->
                        gestures = gestures.filter { it.appKey != app.key } + SavedGesture(app.key, pts)
                        prefs.gestures = gestures
                        drawFor = null
                        toast("Draw it on the home screen to open ${app.label}")
                    },
                    onCancel = { drawFor = null },
                )
            }

            AnimatedVisibility(
                visible = controlCenter,
                enter = slideInVertically { -it / 3 } + fadeIn(),
                exit = slideOutVertically { -it / 3 } + fadeOut(),
            ) {
                BackHandler { controlCenter = false }
                ControlCenter(
                    style, now, stats, torchOn, note,
                    onAction = { a -> if (a != "torch") controlCenter = false; runAction(a) },
                    onNote = { controlCenter = false; noteEditor = true },
                    onClose = { controlCenter = false },
                )
            }

            if (cityChooser) {
                BackHandler { cityChooser = false }
                WorldCityChooser(worldCities, onSave = { worldCities = it; prefs.worldCities = it; cityChooser = false }, onClose = { cityChooser = false })
            }

            if (countdownEditor) {
                BackHandler { countdownEditor = false }
                CountdownEditor(countdown, onSave = { countdown = it; prefs.countdown = it.encode(); countdownEditor = false }, onCancel = { countdownEditor = false })
            }

            if (noteEditor) {
                BackHandler { noteEditor = false }
                NoteEditor(note, onSave = { note = it; prefs.note = it; noteEditor = false }, onCancel = { noteEditor = false })
            }
        }
    }
}

/** Edit mode overlay for built-in cards: move left/right, remove. */
@Composable
private fun CardEditFrame(editing: Boolean, onMove: (Int) -> Unit, onRemove: () -> Unit, content: @Composable () -> Unit) {
    Box {
        content()
        if (editing) {
            Box(
                Modifier.matchParentSize().padding(horizontal = 12.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xB3050506))
                    .pointerInput(Unit) { detectTapGestures { } },
                contentAlignment = Alignment.Center,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onMove(-1) }) { Text("◀") }
                    OutlinedButton(onClick = { onMove(1) }) { Text("▶") }
                    OutlinedButton(onClick = onRemove) { Text("Remove") }
                }
            }
        }
    }
}

/** Wallpaper colours are often dark; lift them so text stays readable on black. */
private fun brighten(argb: Int): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(argb, hsv)
    hsv[1] = hsv[1].coerceAtMost(0.65f)
    hsv[2] = hsv[2].coerceAtLeast(0.92f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private suspend fun queryContacts(context: Context, q: String): List<Command.Contact> = withContext(Dispatchers.IO) {
    if (!CardData.has(context, Manifest.permission.READ_CONTACTS)) return@withContext emptyList()
    val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_FILTER_URI, Uri.encode(q))
    val out = mutableListOf<Command.Contact>()
    context.contentResolver.query(
        uri,
        arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.LOOKUP_KEY, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
        null, null, null,
    )?.use { c ->
        while (c.moveToNext() && out.size < 4) {
            val id = c.getLong(0)
            val name = c.getString(2) ?: continue
            out.add(Command.Contact(name, ContactsContract.Contacts.getLookupUri(id, c.getString(1)).toString()))
        }
    }
    out
}
