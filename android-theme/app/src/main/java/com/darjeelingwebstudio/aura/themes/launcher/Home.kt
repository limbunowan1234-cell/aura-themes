package com.darjeelingwebstudio.aura.themes.launcher

import android.Manifest
import android.app.SearchManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.darjeelingwebstudio.aura.themes.MainActivity
import com.darjeelingwebstudio.aura.themes.ui.Aura
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Choose { SWIPE_LEFT, SWIPE_RIGHT, GESTURE }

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
    var animated by remember { mutableStateOf(prefs.animatedBg) }
    var showStats by remember { mutableStateOf(prefs.showStats) }
    var showClock by remember { mutableStateOf(prefs.showClock) }
    var doubleTapLock by remember { mutableStateOf(prefs.doubleTapLock) }
    var gestures by remember { mutableStateOf(prefs.gestures) }
    var swipeLeft by remember { mutableStateOf(prefs.swipeLeft) }
    var swipeRight by remember { mutableStateOf(prefs.swipeRight) }

    var drawerOpen by remember { mutableStateOf(false) }
    var drawerKeyboard by remember { mutableStateOf(false) }
    var homeMenu by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var gestureSettings by remember { mutableStateOf(false) }
    var hiddenPanel by remember { mutableStateOf(false) }
    var choose by remember { mutableStateOf<Choose?>(null) }
    var drawFor by remember { mutableStateOf<AppEntry?>(null) }
    var trail by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var contactsAllowed by remember { mutableStateOf(hasContacts(context)) }
    var lockOn by remember { mutableStateOf(LockService.isEnabled(context)) }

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
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        lockOn = LockService.isEnabled(context)
        contactsAllowed = hasContacts(context)
    }
    LaunchedEffect(homePresses) {
        drawerOpen = false; homeMenu = false; picker = false; editing = false
        gestureSettings = false; hiddenPanel = false; choose = null; drawFor = null
    }
    val contactsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { contactsAllowed = it }

    val apps = allApps.filter { it.key !in hidden }
    val byKey = allApps.associateBy { it.key }
    val favourites = dockKeys.mapNotNull { byKey[it] }.filter { it.key !in hidden }
    val templates = remember(gestures) { gestures.map { it.appKey to Unistroke.normalize(it.points) } }
    fun setDock(keys: List<String>) { dockKeys = keys; prefs.dock = keys }
    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    fun start(intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (_: Exception) { false }

    val actions = AppActions(
        launch = { drawerOpen = false; repo.launch(it) },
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
            is Command.App -> actions.launch(cmd.app)
            is Command.Contact -> { start(Intent(Intent.ACTION_VIEW, Uri.parse(cmd.uri))); drawerOpen = false }
            Command.AllowContacts -> contactsPermission.launch(Manifest.permission.READ_CONTACTS)
            is Command.Setting -> { if (!start(Intent(cmd.action))) start(Intent(Settings.ACTION_SETTINGS)); drawerOpen = false }
            is Command.Web -> {
                val ok = start(Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, cmd.query)) ||
                    start(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(cmd.query))))
                if (ok) drawerOpen = false
            }
        }
    }

    fun openSwipe(key: String?, fallback: Intent) {
        val app = key?.let { byKey[it] }
        if (app != null) repo.launch(app) else if (!start(fallback)) toast("Set an app for this swipe in Gestures")
    }

    fun onStroke(points: List<Offset>) {
        when (Unistroke.classify(points.toPts(), minSwipe, minShape)) {
            StrokeKind.UP -> { drawerKeyboard = false; drawerOpen = true }
            StrokeKind.DOWN -> expandNotifications(context)
            StrokeKind.LEFT -> openSwipe(swipeLeft, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            StrokeKind.RIGHT -> openSwipe(swipeRight, Intent(Intent.ACTION_DIAL))
            StrokeKind.SHAPE -> {
                val match = Unistroke.recognize(points.toPts(), templates)
                val app = match?.takeIf { it.second >= Unistroke.MATCH }?.first?.let { byKey[it] }
                when {
                    app != null -> repo.launch(app)
                    gestures.isEmpty() -> toast("Draw-to-open: long-press an app → Draw a gesture")
                    else -> toast("No gesture matched")
                }
            }
            StrokeKind.NONE -> Unit
        }
        scope.launch { delay(250); trail = emptyList() }
    }

    val pages = buildList {
        if (style == HomeStyle.ECLIPSE && showClock) add(StackPage.Clock)
        widgets.placed.forEach { add(StackPage.Hosted(it)) }
    }
    val stack: (@Composable () -> Unit)? = if (pages.isEmpty()) null else {
        {
            WidgetStack(pages) { page, slide ->
                when (page) {
                    is StackPage.Clock -> HomeWidget(Modifier.padding(horizontal = 28.dp))
                    is StackPage.Hosted -> HostedWidget(widgets, page.widget, editing, slide)
                    is StackPage.Sample -> Unit
                }
            }
        }
    }
    val stats = rememberStats()
    val now = rememberNow()

    Box(
        Modifier.fillMaxSize().homeGestures(
            onTrail = { trail = it },
            onStroke = ::onStroke,
            onDoubleTap = {
                if (doubleTapLock && !LockService.lock()) toast("Double-tap to lock: long-press home → Gestures to switch it on")
            },
            onLongPress = { homeMenu = true },
        ),
    ) {
        if (animated) {
            LiveBackground(style)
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
            )
        }

        if (picker) {
            BackHandler { picker = false }
            WidgetPicker(widgets, onPick = { info -> picker = false; widgets.add(info) }, onClose = { picker = false })
        }

        if (homeMenu) {
            BackHandler { homeMenu = false }
            HomeMenu(
                style = style, animated = animated, showStats = showStats, showClock = showClock,
                hasWidgets = widgets.placed.isNotEmpty(), hiddenCount = hidden.size,
                onStyle = { style = it; prefs.style = it },
                onToggleAnimated = { animated = !animated; prefs.animatedBg = animated },
                onToggleStats = { showStats = !showStats; prefs.showStats = showStats },
                onToggleClock = { showClock = !showClock; prefs.showClock = showClock },
                onDismiss = { homeMenu = false },
                onAddWidget = { homeMenu = false; picker = true },
                onEditWidgets = { homeMenu = false; editing = true },
                onGestures = { homeMenu = false; gestureSettings = true },
                onHidden = { homeMenu = false; hiddenPanel = true },
                onOpenStudio = {
                    homeMenu = false
                    context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                },
            )
        }

        if (gestureSettings) {
            BackHandler { gestureSettings = false }
            GestureSettings(
                doubleTapLock = doubleTapLock, lockServiceOn = lockOn,
                swipeLeftLabel = swipeLeft?.let { byKey[it]?.label } ?: "Camera",
                swipeRightLabel = swipeRight?.let { byKey[it]?.label } ?: "Phone",
                gestures = gestures.map { (byKey[it.appKey]?.label ?: "Removed app") to it },
                onDoubleTapLock = { doubleTapLock = it; prefs.doubleTapLock = it },
                onOpenAccessibility = { start(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                onPickSwipe = { left -> choose = if (left) Choose.SWIPE_LEFT else Choose.SWIPE_RIGHT },
                onAddGesture = { choose = Choose.GESTURE },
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

        choose?.let { mode ->
            BackHandler { choose = null }
            AppChooser(
                when (mode) {
                    Choose.SWIPE_LEFT -> "Swipe left opens…"
                    Choose.SWIPE_RIGHT -> "Swipe right opens…"
                    Choose.GESTURE -> "Gesture opens…"
                },
                apps,
                onPick = { a ->
                    choose = null
                    when (mode) {
                        Choose.SWIPE_LEFT -> { swipeLeft = a.key; prefs.swipeLeft = a.key }
                        Choose.SWIPE_RIGHT -> { swipeRight = a.key; prefs.swipeRight = a.key }
                        Choose.GESTURE -> drawFor = a
                    }
                },
                onClose = { choose = null },
            )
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
    }
}

private fun hasContacts(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

private suspend fun queryContacts(context: Context, q: String): List<Command.Contact> = withContext(Dispatchers.IO) {
    if (!hasContacts(context)) return@withContext emptyList()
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
