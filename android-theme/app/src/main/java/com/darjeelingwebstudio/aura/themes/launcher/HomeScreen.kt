package com.darjeelingwebstudio.aura.themes.launcher

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.darjeelingwebstudio.aura.themes.ui.Sora
import com.darjeelingwebstudio.aura.themes.widget.EclipseWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    onSearch: (() -> Unit)? = null,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        // Open wallpaper area: swipe up for apps, down for notifications.
        Spacer(Modifier.weight(1f).fillMaxWidth().then(swipeArea))
        Column(swipeArea.fillMaxWidth()) {
            stack()
            if (onSearch != null) {
                Spacer(Modifier.height(18.dp))
                SearchPill(HomeStyle.ECLIPSE, onSearch, Modifier.padding(horizontal = 24.dp))
            }
            Spacer(Modifier.height(18.dp))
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

    /** A built-in Launcher AD card. */
    data class Card(val kind: CardKind) : StackPage {
        override val key get() = "card-${kind.id}"
        override val heightDp get() = kind.heightDp
    }

    /** Stand-in page for screenshot tests. */
    data class Sample(override val key: String, override val heightDp: Int) : StackPage
}

/** Swipe left/right between the clock and every added widget; dots show where you are. */
@Composable
internal fun WidgetStack(
    pages: List<StackPage>,
    initialPage: Int = 0,
    autoRotate: Boolean = false,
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
    // Smart Stack-style: optionally slide to the next page every few seconds.
    LaunchedEffect(autoRotate, pages.size) {
        if (!autoRotate || pages.size < 2) return@LaunchedEffect
        while (true) {
            delay(7000)
            if (!state.isScrollInProgress) state.animateScrollToPage((state.currentPage + 1) % pages.size)
        }
    }
    // Height follows the page you're on (and the one you're sliding to).
    val target = maxOf(
        pages[state.currentPage.coerceIn(0, pages.size - 1)].heightDp,
        pages[state.targetPage.coerceIn(0, pages.size - 1)].heightDp,
    )
    val height by androidx.compose.animation.core.animateDpAsState(target.dp, label = "stackHeight")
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
    val drawGesture: ((AppEntry) -> Unit)? = null,
    val hide: ((AppEntry) -> Unit)? = null,
)

/** Long-press menu for an app, shared by every style. */
@Composable
fun AppMenu(expanded: Boolean, app: AppEntry, actions: AppActions, onDismiss: () -> Unit) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = Aura.Raised) {
        DropdownMenuItem(
            text = { Text(if (actions.inDock(app)) "Remove from favourites" else "Add to favourites") },
            onClick = { onDismiss(); actions.toggleDock(app) },
        )
        actions.drawGesture?.let { f -> DropdownMenuItem(text = { Text("Draw a gesture…") }, onClick = { onDismiss(); f(app) }) }
        actions.hide?.let { f -> DropdownMenuItem(text = { Text("Hide app") }, onClick = { onDismiss(); f(app) }) }
        DropdownMenuItem(text = { Text("App info") }, onClick = { onDismiss(); actions.info(app) })
        DropdownMenuItem(text = { Text("Uninstall") }, onClick = { onDismiss(); actions.uninstall(app) })
    }
}

/** Pulls down the notification shade (normal permission EXPAND_STATUS_BAR). Silently does nothing if blocked. */
internal fun expandNotifications(context: Context) {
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
            Text(time, color = Aura.Ink, fontSize = 64.sp, fontWeight = FontWeight.Light, lineHeight = 64.sp, fontFamily = Sora)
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
        AppMenu(menu, app, actions) { menu = false }
    }
}

// ------------------------------------------------------------------ home menu
@Composable
internal fun HomeMenu(
    style: HomeStyle,
    animated: Boolean,
    showStats: Boolean,
    showClock: Boolean,
    hasWidgets: Boolean,
    hiddenCount: Int,
    accent: Accent,
    onAccent: (Accent) -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onStyle: (HomeStyle) -> Unit,
    onToggleAnimated: () -> Unit,
    onToggleStats: () -> Unit,
    onToggleClock: () -> Unit,
    onDismiss: () -> Unit,
    onAddWidget: () -> Unit,
    onEditWidgets: () -> Unit,
    onGestures: () -> Unit,
    onHidden: () -> Unit,
    onOpenStudio: () -> Unit,
    autoRotate: Boolean = false,
    onToggleAutoRotate: () -> Unit = {},
) {
    Box(
        Modifier.fillMaxSize().background(Color(0x99000000)).pointerInput(Unit) { detectTapGestures { onDismiss() } },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.navigationBarsPadding().padding(12.dp).fillMaxWidth()
                .clip(RoundedCornerShape(26.dp)).background(Aura.Surface)
                .border(1.dp, Aura.Line, RoundedCornerShape(26.dp))
                .pointerInput(Unit) { detectTapGestures { } }
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("HOME STYLE", color = Aura.Faint, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeStyle.entries.forEach { s ->
                    val on = s == style
                    Column(
                        Modifier.width(104.dp).clip(RoundedCornerShape(16.dp))
                            .background(if (on) Aura.Ink else Aura.Raised)
                            .clickable { onStyle(s) }.padding(12.dp),
                    ) {
                        Text(s.label, color = if (on) Aura.Black else Aura.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(s.blurb, color = if (on) Aura.Black.copy(alpha = 0.7f) else Aura.Dim, fontSize = 11.sp, lineHeight = 14.sp)
                    }
                }
            }
            Text("ACCENT", color = Aura.Faint, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Accent.entries.forEach { a ->
                    val on = a == accent
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onAccent(a) }) {
                        Box(
                            Modifier.size(34.dp).clip(RoundedCornerShape(17.dp))
                                .background(
                                    when (a) {
                                        Accent.AUTO -> androidx.compose.ui.graphics.Brush.sweepGradient(listOf(Aura.Ink, Neon.Cyan, Neon.Green, Aura.Ink))
                                        Accent.WALLPAPER -> androidx.compose.ui.graphics.Brush.sweepGradient(listOf(Neon.Purple, Neon.Pink, Neon.Cyan, Neon.Purple))
                                        else -> androidx.compose.ui.graphics.SolidColor(a.color!!)
                                    },
                                )
                                .border(if (on) 3.dp else 1.dp, if (on) Aura.Ink else Aura.Line, RoundedCornerShape(17.dp)),
                        )
                        Text(a.label, color = if (on) Aura.Ink else Aura.Dim, fontSize = 10.sp)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            MenuToggle("Animated background", "Moving space scene that reacts to tilt", animated, onToggleAnimated)
            MenuToggle("Live stats", "Battery, RAM, storage, network speed", showStats, onToggleStats)
            if (style == HomeStyle.ECLIPSE) MenuToggle("Eclipse clock", null, showClock, onToggleClock)
            MenuToggle("Auto-rotate widgets", "Slide to the next card every 7 seconds", autoRotate, onToggleAutoRotate)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAddWidget, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Aura.Ink, contentColor = Aura.Black),
                ) { Text("Add widget") }
                if (hasWidgets) OutlinedButton(onClick = onEditWidgets, modifier = Modifier.weight(1f)) { Text("Edit widgets") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onGestures, modifier = Modifier.weight(1f)) { Text("Gestures") }
                OutlinedButton(onClick = onHidden, modifier = Modifier.weight(1f)) { Text(if (hiddenCount > 0) "Hidden ($hiddenCount)" else "Hidden apps") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onBackup, modifier = Modifier.weight(1f)) { Text("Back up") }
                OutlinedButton(onClick = onRestore, modifier = Modifier.weight(1f)) { Text("Restore") }
            }
            OutlinedButton(onClick = onOpenStudio, modifier = Modifier.fillMaxWidth()) { Text("Wallpapers, themes & icons") }
        }
    }
}

@Composable
private fun MenuToggle(title: String, sub: String?, on: Boolean, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onToggle).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Aura.Ink, fontSize = 15.sp)
            if (sub != null) Text(sub, color = Aura.Dim, fontSize = 11.sp)
        }
        androidx.compose.material3.Switch(
            checked = on, onCheckedChange = { onToggle() },
            colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = Aura.Ink, checkedThumbColor = Aura.Black),
        )
    }
}

// ------------------------------------------------------------------ hosted widgets
@Composable
internal fun HostedWidget(widgets: WidgetController, w: PlacedWidget, editing: Boolean, slide: (Int) -> Unit) {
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
internal fun WidgetPicker(
    widgets: WidgetController,
    onPick: (AppWidgetProviderInfo) -> Unit,
    onClose: () -> Unit,
    builtIns: List<CardKind> = emptyList(),
    onPickBuiltIn: (CardKind) -> Unit = {},
) {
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
    WidgetPickerList(rows, onPick = { r -> r.info?.let(onPick) }, onClose = onClose, builtIns = builtIns, onPickBuiltIn = onPickBuiltIn)
}

@Composable
internal fun WidgetPickerList(
    rows: List<ProviderRow>?,
    onPick: (ProviderRow) -> Unit,
    onClose: () -> Unit,
    builtIns: List<CardKind> = emptyList(),
    onPickBuiltIn: (CardKind) -> Unit = {},
) {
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
                if (builtIns.isNotEmpty()) {
                    item { Text("LAUNCHER AD CARDS", color = Aura.Faint, fontSize = 11.sp, letterSpacing = 1.5.sp) }
                    listItems(builtIns, key = { "b" + it.id }) { kind ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Aura.Surface)
                                .border(1.dp, Aura.Line, RoundedCornerShape(18.dp)).clickable { onPickBuiltIn(kind) }.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(kind.title, color = Aura.Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Text(kind.blurb, color = Aura.Dim, fontSize = 12.sp)
                            }
                            Text("Add", color = Aura.Ink, fontSize = 13.sp)
                        }
                    }
                    item { Text("APP WIDGETS", color = Aura.Faint, fontSize = 11.sp, letterSpacing = 1.5.sp, modifier = Modifier.padding(top = 8.dp)) }
                }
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
