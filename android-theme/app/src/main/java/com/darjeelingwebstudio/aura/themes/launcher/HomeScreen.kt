package com.darjeelingwebstudio.aura.themes.launcher

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.darjeelingwebstudio.aura.themes.MainActivity
import com.darjeelingwebstudio.aura.themes.ui.Aura
import com.darjeelingwebstudio.aura.themes.widget.EclipseWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(homePresses: Int, widgets: WidgetController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { AppsRepository(context) }
    val icons = remember { IconProvider(context) }
    val prefs = remember { LauncherPrefs(context) }

    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var dockKeys by remember { mutableStateOf(prefs.dock ?: emptyList()) }
    var drawerOpen by remember { mutableStateOf(false) }
    var homeMenu by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var showClock by remember { mutableStateOf(prefs.showClock) }

    fun reload() = scope.launch {
        val list = withContext(Dispatchers.IO) { repo.load() }
        icons.clear()
        apps = list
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
    LaunchedEffect(homePresses) { drawerOpen = false; homeMenu = false; picker = false; editing = false }

    val byKey = apps.associateBy { it.key }
    val dock = dockKeys.mapNotNull { byKey[it] }
    fun setDock(keys: List<String>) { dockKeys = keys; prefs.dock = keys }
    val actions = AppActions(
        launch = { repo.launch(it) },
        info = { repo.openAppInfo(it) },
        uninstall = { repo.uninstall(it) },
        inDock = { it.key in dockKeys },
        toggleDock = { a -> setDock(if (a.key in dockKeys) DockCodec.remove(dockKeys, a.key) else DockCodec.add(dockKeys, a.key)) },
    )

    val swipe = with(LocalDensity.current) { 60.dp.toPx() }
    val swipeArea = Modifier.pointerInput(Unit) {
        var total = 0f
        detectVerticalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                if (total < -swipe) drawerOpen = true
                else if (total > swipe) expandNotifications(context)
            },
        ) { _, dy -> total += dy }
    }
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onLongPress = { homeMenu = true }) },
    ) {
        val pages = buildList {
            if (showClock) add(StackPage.Clock)
            widgets.placed.forEach { add(StackPage.Hosted(it)) }
        }
        HomeBody(
            stack = {
                WidgetStack(pages) { page, slide ->
                    when (page) {
                        is StackPage.Clock -> HomeWidget(Modifier.padding(horizontal = 28.dp))
                        is StackPage.Hosted -> HostedWidget(widgets, page.widget, editing, slide)
                        is StackPage.Sample -> Unit
                    }
                }
            },
            dock = dock,
            appsLoaded = apps.isNotEmpty(),
            icons = icons,
            actions = actions,
            swipeArea = swipeArea,
            onOpenDrawer = { drawerOpen = true },
        )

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
            AppDrawer(apps, icons, actions, onClose = { drawerOpen = false })
        }

        if (picker) {
            BackHandler { picker = false }
            WidgetPicker(widgets, onPick = { info -> picker = false; widgets.add(info) }, onClose = { picker = false })
        }

        if (homeMenu) {
            BackHandler { homeMenu = false }
            HomeMenu(
                showClock = showClock,
                hasWidgets = widgets.placed.isNotEmpty(),
                onDismiss = { homeMenu = false },
                onAddWidget = { homeMenu = false; picker = true },
                onEditWidgets = { homeMenu = false; editing = true },
                onToggleClock = { showClock = !showClock; prefs.showClock = showClock; homeMenu = false },
                onOpenStudio = {
                    homeMenu = false
                    context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                },
            )
        }
    }
}

/** The home screen's visible layout. Also used by the screenshot tests. */
@Composable
internal fun HomeBody(
    stack: @Composable () -> Unit,
    dock: List<AppEntry>,
    appsLoaded: Boolean,
    icons: IconProvider,
    actions: AppActions,
    swipeArea: Modifier,
    onOpenDrawer: () -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        // Open wallpaper area: swipe up for apps, down for notifications.
        Spacer(Modifier.weight(1f).fillMaxWidth().then(swipeArea))
        Column(swipeArea.fillMaxWidth()) {
            stack()
            Spacer(Modifier.height(24.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                dock.forEach { AppIcon(it, icons, actions, showLabel = false, size = 52.dp) }
                if (dock.isEmpty() && appsLoaded) {
                    Text("Swipe up for apps · long-press one to add it here", color = Aura.Dim, fontSize = 12.sp)
                }
            }
            Text(
                "︿", color = Aura.Faint, fontSize = 14.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 4.dp)
                    .clickable(onClick = onOpenDrawer).padding(horizontal = 24.dp, vertical = 2.dp),
            )
        }
    }
}

/** One page of the slideable widget stack. */
internal sealed interface StackPage {
    val key: String
    val heightDp: Int

    data object Clock : StackPage {
        override val key = "clock"
        override val heightDp = 150
    }

    data class Hosted(val widget: PlacedWidget) : StackPage {
        override val key get() = "w${widget.id}"
        override val heightDp get() = widget.heightDp
    }

    /** Stand-in page for screenshot tests. */
    data class Sample(override val key: String, override val heightDp: Int) : StackPage
}

/** Swipe left/right between the clock and every added widget; dots show where you are. */
@Composable
internal fun WidgetStack(
    pages: List<StackPage>,
    initialPage: Int = 0,
    content: @Composable (StackPage, slide: (Int) -> Unit) -> Unit,
) {
    if (pages.isEmpty()) return
    val state = rememberPagerState(initialPage) { pages.size }
    val scope = rememberCoroutineScope()
    val slide: (Int) -> Unit = { dir ->
        scope.launch { state.animateScrollToPage((state.currentPage + dir).coerceIn(0, pages.size - 1)) }
    }
    // Jump to a widget right after it is added.
    var lastCount by remember { mutableIntStateOf(pages.size) }
    LaunchedEffect(pages.size) {
        if (pages.size > lastCount) state.animateScrollToPage(pages.size - 1)
        lastCount = pages.size
    }
    val height = pages.maxOf { it.heightDp }.dp
    HorizontalPager(
        state = state,
        key = { pages[it].key },
        pageSpacing = 12.dp,
        modifier = Modifier.fillMaxWidth().height(height),
    ) { i ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { content(pages[i], slide) }
    }
    if (pages.size > 1) {
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(pages.size) { i ->
                val on = i == state.currentPage
                Box(
                    Modifier.padding(horizontal = 3.dp).size(width = if (on) 16.dp else 6.dp, height = 6.dp)
                        .clip(RoundedCornerShape(3.dp)).background(if (on) Aura.Ink else Aura.Faint),
                )
            }
        }
    }
}

class AppActions(
    val launch: (AppEntry) -> Unit,
    val info: (AppEntry) -> Unit,
    val uninstall: (AppEntry) -> Unit,
    val inDock: (AppEntry) -> Boolean,
    val toggleDock: (AppEntry) -> Unit,
)

/** Pulls down the notification shade (normal permission EXPAND_STATUS_BAR). Silently does nothing if blocked. */
private fun expandNotifications(context: Context) {
    try {
        @Suppress("WrongConstant")
        val sbm = context.getSystemService("statusbar") ?: return
        sbm.javaClass.getMethod("expandNotificationsPanel").invoke(sbm)
    } catch (_: Throwable) {
    }
}

// ------------------------------------------------------------------ widget
@Composable
internal fun HomeWidget(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000 - now % 60_000)
        }
    }
    var battery by remember { mutableIntStateOf(-1) }
    var charging by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (level >= 0 && scale > 0) battery = level * 100 / scale
                val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    val date = Date(now)
    val is24 = android.text.format.DateFormat.is24HourFormat(context)
    val time = SimpleDateFormat(if (is24) "HH:mm" else "h:mm", Locale.getDefault()).format(date)
    val day = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(date)
    val hour = SimpleDateFormat("H", Locale.US).format(date).toInt()

    Column(modifier.fillMaxWidth()) {
        Text("Launcher AD", color = Aura.Ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Text(day, color = Aura.Dim, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(time, color = Aura.Ink, fontSize = 64.sp, fontWeight = FontWeight.Light, lineHeight = 64.sp)
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 10.dp)) {
                if (battery >= 0) {
                    Text(
                        "Battery $battery%" + if (charging) " · charging" else "",
                        color = Aura.Dim, fontSize = 11.sp,
                    )
                }
                Text(
                    EclipseWidget.greeting(hour).uppercase(),
                    color = Aura.Ink, fontSize = 10.sp, letterSpacing = 1.8.sp,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { (battery.coerceAtLeast(0)) / 100f },
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = Aura.Ink,
            trackColor = Color(0x33F2EFE9),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}

// ------------------------------------------------------------------ icons
@Composable
private fun rememberIcon(app: AppEntry, icons: IconProvider, size: Dp): ImageBitmap? {
    val px = with(LocalDensity.current) { size.roundToPx() }
    val state by produceState<ImageBitmap?>(null, app.key, px) {
        value = withContext(Dispatchers.Default) { icons.icon(app, px).asImageBitmap() }
    }
    return state
}

@Composable
internal fun AppIcon(app: AppEntry, icons: IconProvider, actions: AppActions, showLabel: Boolean, size: Dp) {
    var menu by remember { mutableStateOf(false) }
    val img = rememberIcon(app, icons, size)
    Box {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(onClick = { actions.launch(app) }, onLongClick = { menu = true })
                .padding(4.dp),
        ) {
            Box(Modifier.size(size)) {
                if (img != null) Image(img, contentDescription = app.label, modifier = Modifier.fillMaxSize())
                if (app.isWork) {
                    Box(Modifier.size(12.dp).align(Alignment.BottomEnd).clip(RoundedCornerShape(6.dp)).background(Aura.Warn))
                }
            }
            if (showLabel) {
                Text(
                    app.label, color = Aura.Ink, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp).width(size + 18.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = Aura.Raised) {
            DropdownMenuItem(
                text = { Text(if (actions.inDock(app)) "Remove from dock" else "Add to dock") },
                onClick = { menu = false; actions.toggleDock(app) },
            )
            DropdownMenuItem(text = { Text("App info") }, onClick = { menu = false; actions.info(app) })
            DropdownMenuItem(text = { Text("Uninstall") }, onClick = { menu = false; actions.uninstall(app) })
        }
    }
}

// ------------------------------------------------------------------ drawer
@Composable
internal fun AppDrawer(apps: List<AppEntry>, icons: IconProvider, actions: AppActions, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val shown = if (query.isBlank()) apps else apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    val closeDrag = with(LocalDensity.current) { 60.dp.toPx() }

    Column(
        Modifier.fillMaxSize().background(Color(0xF0050506)).statusBarsPadding().navigationBarsPadding().imePadding(),
    ) {
        Column(
            Modifier.fillMaxWidth().pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(onDragStart = { total = 0f }, onDragEnd = { if (total > closeDrag) onClose() }) { _, dy -> total += dy }
            }.padding(start = 20.dp, end = 20.dp, top = 12.dp),
        ) {
            Text("﹀", color = Aura.Faint, fontSize = 14.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            Text("All apps", color = Aura.Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search ${apps.size} apps", color = Aura.Faint) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = {
                    shown.firstOrNull()?.let { actions.launch(it); onClose() }
                    focus.clearFocus()
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Aura.Dim, unfocusedBorderColor = Aura.Line,
                    focusedTextColor = Aura.Ink, unfocusedTextColor = Aura.Ink, cursorColor = Aura.Ink,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(shown, key = { it.key }) { app ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AppIcon(app, icons, actions, showLabel = true, size = 50.dp)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ home menu
@Composable
internal fun HomeMenu(
    showClock: Boolean,
    hasWidgets: Boolean,
    onDismiss: () -> Unit,
    onAddWidget: () -> Unit,
    onEditWidgets: () -> Unit,
    onToggleClock: () -> Unit,
    onOpenStudio: () -> Unit,
) {
    Box(
        Modifier.fillMaxSize().background(Color(0x99000000)).pointerInput(Unit) { detectTapGestures { onDismiss() } },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.navigationBarsPadding().padding(16.dp).fillMaxWidth()
                .clip(RoundedCornerShape(24.dp)).background(Aura.Surface)
                .border(1.dp, Aura.Line, RoundedCornerShape(24.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Launcher AD", color = Aura.Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Button(
                onClick = onAddWidget, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Aura.Ink, contentColor = Aura.Black),
            ) { Text("Add widget") }
            if (hasWidgets) OutlinedButton(onClick = onEditWidgets, modifier = Modifier.fillMaxWidth()) { Text("Edit widgets") }
            OutlinedButton(onClick = onToggleClock, modifier = Modifier.fillMaxWidth()) {
                Text(if (showClock) "Hide Eclipse clock" else "Show Eclipse clock")
            }
            OutlinedButton(onClick = onOpenStudio, modifier = Modifier.fillMaxWidth()) { Text("Wallpapers, themes & settings") }
            Text(
                "Swipe up for all apps · swipe down for notifications · long-press an app to add it to the dock",
                color = Aura.Dim, fontSize = 12.sp,
            )
        }
    }
}

// ------------------------------------------------------------------ hosted widgets
@Composable
private fun HostedWidget(widgets: WidgetController, w: PlacedWidget, editing: Boolean, slide: (Int) -> Unit) {
    val density = LocalDensity.current
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(w.heightDp.dp)) {
        AndroidView(
            factory = { ctx -> widgets.createView(ctx, w.id) ?: android.view.View(ctx) },
            update = { v ->
                (v as? SwipeHostView)?.onSwipe = slide
                if (v is android.appwidget.AppWidgetHostView) {
                    v.post {
                        if (v.width > 0) widgets.reportSize(v, v.width / density.density, v.height / density.density)
                    }
                }
            },
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)),
        )
        if (editing) {
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(Color(0xB3050506))
                    .border(1.dp, Aura.Dim, RoundedCornerShape(20.dp)).pointerInput(Unit) { detectTapGestures { } },
                contentAlignment = Alignment.Center,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { widgets.move(w.id, -1); slide(-1) }) { Text("◀") }
                    OutlinedButton(onClick = { widgets.move(w.id, 1); slide(1) }) { Text("▶") }
                    OutlinedButton(onClick = { widgets.resize(w.id) }) { Text("Size ${WIDGET_HEIGHTS_DP.indexOf(w.heightDp) + 1}") }
                    OutlinedButton(onClick = { widgets.remove(w.id) }) { Text("Remove") }
                }
            }
        }
    }
}

internal class ProviderRow(val key: String, val info: AppWidgetProviderInfo?, val label: String, val app: String, val preview: ImageBitmap?)

@Composable
private fun WidgetPicker(widgets: WidgetController, onPick: (AppWidgetProviderInfo) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val rows by produceState<List<ProviderRow>?>(null) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val dpi = context.resources.displayMetrics.densityDpi
            widgets.providers().map { info ->
                val app = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(info.provider.packageName, 0)).toString()
                } catch (e: Exception) { info.provider.packageName }
                val drawable = info.loadPreviewImage(context, dpi) ?: info.loadIcon(context, dpi)
                val bmp = drawable?.let {
                    val w = it.intrinsicWidth.coerceIn(1, 600)
                    val h = it.intrinsicHeight.coerceIn(1, 600)
                    android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888).also { b ->
                        it.setBounds(0, 0, w, h); it.draw(android.graphics.Canvas(b))
                    }.asImageBitmap()
                }
                ProviderRow(info.provider.flattenToString() + "#" + info.profile.hashCode(), info, info.loadLabel(pm), app, bmp)
            }.sortedWith(compareBy({ it.app.lowercase() }, { it.label.lowercase() }))
        }
    }
    WidgetPickerList(rows, onPick = { r -> r.info?.let(onPick) }, onClose = onClose)
}

@Composable
internal fun WidgetPickerList(rows: List<ProviderRow>?, onPick: (ProviderRow) -> Unit, onClose: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Color(0xF7050506)).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Add widget", color = Aura.Ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) { Text("Close", color = Aura.Dim) }
        }
        val list = rows
        if (list == null) {
            Text("Loading widgets…", color = Aura.Dim, modifier = Modifier.padding(20.dp))
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listItems(list, key = { it.key }) { row ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Aura.Surface)
                            .clickable { onPick(row) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)).background(Aura.Raised), contentAlignment = Alignment.Center) {
                            row.preview?.let { Image(it, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(4.dp)) }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(row.label, color = Aura.Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text(row.app, color = Aura.Dim, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
