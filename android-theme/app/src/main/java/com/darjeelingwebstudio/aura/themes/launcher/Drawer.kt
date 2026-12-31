package com.darjeelingwebstudio.aura.themes.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.darjeelingwebstudio.aura.themes.ui.Aura
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface DrawerRow {
    val key: String
    data class Header(val letter: String) : DrawerRow { override val key get() = "h$letter" }
    data class Apps(val apps: List<AppEntry>) : DrawerRow { override val key get() = "a" + apps.first().key }
}

private fun letterOf(label: String): String {
    val c = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
    return if (c in 'A'..'Z') c.toString() else "#"
}

/**
 * All apps + command search. Empty search: A–Z list with a letter bar (Niagara-style) and
 * automatic categories (Smart Launcher-style). Typing: apps, maths, contacts, settings, web.
 */
@Composable
fun CommandDrawer(
    style: HomeStyle,
    apps: List<AppEntry>,
    icons: IconProvider,
    actions: AppActions,
    autoFocus: Boolean,
    contactsAllowed: Boolean,
    lookupContacts: suspend (String) -> List<Command.Contact>,
    onCommand: (Command) -> Unit,
    onClose: () -> Unit,
    initialQuery: String = "",
) {
    var query by remember { mutableStateOf(initialQuery) }
    var category by remember { mutableStateOf<String?>(null) }
    var contacts by remember { mutableStateOf<List<Command.Contact>>(emptyList()) }
    val focus = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    val closeDrag = with(LocalDensity.current) { 60.dp.toPx() }
    val accent = style.accent
    val mono = if (style == HomeStyle.HUD) FontFamily.Monospace else null

    LaunchedEffect(query, contactsAllowed) {
        contacts = emptyList()
        if (contactsAllowed && query.trim().length >= 2) {
            delay(150)
            contacts = runCatching { lookupContacts(query.trim()) }.getOrDefault(emptyList())
        }
    }
    LaunchedEffect(autoFocus) { if (autoFocus) runCatching { requester.requestFocus() } }

    val results = remember(query, apps, contacts, contactsAllowed) { Commands.search(query, apps, contacts, contactsAllowed) }
    val bg = when (style) {
        HomeStyle.HUD -> Color(0xF201060A)
        HomeStyle.GLASS -> Color(0xE60B0918)
        else -> Color(0xF2050506)
    }

    Column(Modifier.fillMaxSize().background(bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        // Header: drag down to close.
        Column(
            Modifier.fillMaxWidth().pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(onDragStart = { total = 0f }, onDragEnd = { if (total > closeDrag) onClose() }) { _, dy -> total += dy }
            }.padding(start = 20.dp, end = 20.dp, top = 10.dp),
        ) {
            Text("﹀", color = accent.copy(alpha = 0.4f), fontSize = 14.sp, modifier = Modifier.align(Alignment.CenterHorizontally).clickable(onClick = onClose))
            Spacer(Modifier.height(8.dp))
            val shape = if (style == HomeStyle.HUD) RoundedCornerShape(2.dp) else RoundedCornerShape(26.dp)
            Row(
                Modifier.fillMaxWidth().height(52.dp).clip(shape).background(accent.copy(alpha = 0.06f))
                    .border(1.dp, if (style == HomeStyle.GLASS) Neon.Purple.copy(alpha = 0.6f) else accent.copy(alpha = 0.3f), shape)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (style == HomeStyle.HUD) ">" else "⌕", color = accent.copy(alpha = 0.8f), fontSize = 18.sp, fontFamily = mono)
                Spacer(Modifier.width(12.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Search ${apps.size} apps, contacts, maths, web", color = accent.copy(alpha = 0.4f), fontSize = 15.sp, fontFamily = mono, maxLines = 1)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = accent, fontSize = 16.sp, fontFamily = mono),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = {
                            results.firstOrNull()?.let(onCommand)
                            focus.clearFocus()
                        }),
                        modifier = Modifier.fillMaxWidth().focusRequester(requester),
                    )
                }
                if (query.isNotEmpty()) Text("✕", color = accent.copy(alpha = 0.6f), modifier = Modifier.clickable { query = "" }.padding(6.dp))
            }
        }

        if (query.isBlank()) {
            AllApps(style, apps, icons, actions, category, onCategory = { category = it })
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), modifier = Modifier.weight(1f)) {
                items(results, key = { it.hashCode().toString() + it.javaClass.simpleName }) { cmd ->
                    CommandRow(style, cmd, icons, actions) { onCommand(cmd) }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.AllApps(
    style: HomeStyle,
    apps: List<AppEntry>,
    icons: IconProvider,
    actions: AppActions,
    category: String?,
    onCategory: (String?) -> Unit,
) {
    val accent = style.accent
    val present = remember(apps) { AppCategory.ORDER.filter { c -> apps.any { it.category == c } } }
    val shown = if (category == null) apps else apps.filter { it.category == category }
    val perRow = if (style.iconic) 4 else 1
    val rows = remember(shown, perRow) {
        buildList {
            shown.groupBy { letterOf(it.label) }.toSortedMap(compareBy { if (it == "#") "~" else it }).forEach { (letter, list) ->
                add(DrawerRow.Header(letter))
                list.chunked(perRow).forEach { add(DrawerRow.Apps(it)) }
            }
        }
    }
    val letters = rows.filterIsInstance<DrawerRow.Header>().map { it.letter }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var bubble by remember { mutableStateOf<String?>(null) }

    // Category chips.
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (listOf<String?>(null) + present).forEach { c ->
            val on = c == category
            Text(
                c ?: "All", color = if (on) Color.Black else accent.copy(alpha = 0.8f), fontSize = 13.sp,
                fontFamily = if (style == HomeStyle.HUD) FontFamily.Monospace else null,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) accent else accent.copy(alpha = 0.08f))
                    .clickable { onCategory(c) }.padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }

    Box(Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(state = listState, contentPadding = PaddingValues(start = 20.dp, end = 44.dp, bottom = 24.dp), modifier = Modifier.fillMaxSize()) {
            items(rows, key = { it.key }) { row ->
                when (row) {
                    is DrawerRow.Header -> Text(
                        row.letter, color = accent.copy(alpha = 0.35f), fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        fontFamily = if (style == HomeStyle.HUD) FontFamily.Monospace else null,
                        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
                    )
                    is DrawerRow.Apps -> if (style.iconic) {
                        Row(Modifier.fillMaxWidth()) {
                            row.apps.forEach { Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { AppIcon(it, icons, actions, showLabel = true, size = 48.dp) } }
                            repeat(perRow - row.apps.size) { Spacer(Modifier.weight(1f)) }
                        }
                    } else {
                        AppText(
                            row.apps.first(), actions, size = if (style == HomeStyle.HUD) 17.sp else 22.sp, color = accent,
                            weight = FontWeight.Light, family = if (style == HomeStyle.HUD) FontFamily.Monospace else null,
                        )
                    }
                }
            }
        }
        // A–Z letter bar: tap or slide to jump.
        if (letters.size > 1) {
            Column(
                Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(36.dp).padding(vertical = 8.dp)
                    .pointerInput(letters) {
                        fun jump(y: Float) {
                            val i = ((y / size.height) * letters.size).toInt().coerceIn(0, letters.size - 1)
                            val l = letters[i]
                            bubble = l
                            val idx = rows.indexOfFirst { it is DrawerRow.Header && it.letter == l }
                            if (idx >= 0) scope.launch { listState.scrollToItem(idx) }
                        }
                        detectVerticalDragGestures(
                            onDragStart = { jump(it.y) },
                            onDragEnd = { bubble = null },
                            onDragCancel = { bubble = null },
                        ) { change, _ -> change.consume(); jump(change.position.y) }
                    }
                    .pointerInput(letters) {
                        detectTapGestures(onPress = {
                            val i = ((it.y / size.height) * letters.size).toInt().coerceIn(0, letters.size - 1)
                            val idx = rows.indexOfFirst { r -> r is DrawerRow.Header && r.letter == letters[i] }
                            if (idx >= 0) scope.launch { listState.scrollToItem(idx) }
                        })
                    },
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                letters.forEach { Text(it, color = if (it == bubble) accent else accent.copy(alpha = 0.45f), fontSize = 10.sp, fontWeight = FontWeight.Medium) }
            }
        }
        bubble?.let {
            Box(
                Modifier.align(Alignment.CenterEnd).padding(end = 60.dp).size(72.dp).clip(RoundedCornerShape(36.dp))
                    .background(accent.copy(alpha = 0.15f)).border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(36.dp)),
                contentAlignment = Alignment.Center,
            ) { Text(it, color = accent, fontSize = 34.sp, fontWeight = FontWeight.Light) }
        }
    }
}

@Composable
private fun CommandRow(style: HomeStyle, cmd: Command, icons: IconProvider, actions: AppActions, onClick: () -> Unit) {
    val accent = style.accent
    val mono = if (style == HomeStyle.HUD) FontFamily.Monospace else null
    @Composable
    fun Line(main: String, tag: String, big: Boolean = false, dim: Boolean = false) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                main, color = if (dim) accent.copy(alpha = 0.55f) else accent, fontSize = if (big) 34.sp else 19.sp,
                fontWeight = FontWeight.Light, fontFamily = mono, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            Text(tag, color = accent.copy(alpha = 0.35f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
    }
    when (cmd) {
        is Command.Answer -> Line("= ${cmd.value}", "tap to copy", big = true)
        is Command.App -> if (style.iconic) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(cmd.app, icons, actions, showLabel = false, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) { AppText(cmd.app, actions, size = 19.sp, color = accent) }
                Text("app", color = accent.copy(alpha = 0.35f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { AppText(cmd.app, actions, size = 21.sp, color = accent, family = mono) }
                Text("app", color = accent.copy(alpha = 0.35f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }
        is Command.Contact -> Line(cmd.name, "contact")
        Command.AllowContacts -> Line("Allow contacts to search people", "permission", dim = true)
        is Command.Setting -> Line("⚙  ${cmd.label}", "settings")
        is Command.Web -> Line("Search the web for “${cmd.query}”", "web", dim = true)
    }
}
