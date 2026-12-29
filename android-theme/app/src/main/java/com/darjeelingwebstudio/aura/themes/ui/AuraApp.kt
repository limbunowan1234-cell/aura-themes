package com.darjeelingwebstudio.aura.themes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.darjeelingwebstudio.aura.themes.AuraTheme
import com.darjeelingwebstudio.aura.themes.Catalog
import com.darjeelingwebstudio.aura.themes.R
import com.darjeelingwebstudio.aura.themes.WallTarget
import com.darjeelingwebstudio.aura.themes.Wallpaper
import com.darjeelingwebstudio.aura.themes.WallpaperSetter
import kotlinx.coroutines.launch

private enum class Tab(val label: String, val icon: Int) {
    THEMES("Themes", R.drawable.nav_themes),
    WALLPAPERS("Wallpapers", R.drawable.nav_wallpapers),
    ICONS("Icons", R.drawable.nav_icons),
    SETUP("Setup", R.drawable.nav_setup),
}

@Composable
fun AuraApp(isDefaultHome: Boolean, onMakeDefault: () -> Unit) {
    val context = LocalContext.current
    val catalog = remember { Catalog.get(context) }
    var tab by rememberSaveable { mutableStateOf(if (isDefaultHome) Tab.THEMES else Tab.SETUP) }
    var openWallpaper by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }

    openWallpaper?.let { id ->
        catalog.wallpaper(id)?.let { wp ->
            BackHandler { openWallpaper = null }
            WallpaperDetail(wp, onClose = { openWallpaper = null })
            return
        }
    }

    Scaffold(
        containerColor = Aura.Black,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = Aura.Surface) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { AuraGlyph(t.icon, tint = if (tab == t) Aura.Black else Aura.Dim) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = Aura.Ink,
                            selectedTextColor = Aura.Ink,
                            unselectedTextColor = Aura.Dim,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).statusBarsPadding()) {
            when (tab) {
                Tab.THEMES -> ThemesScreen(catalog, snackbar, onOpenWallpaper = { openWallpaper = it })
                Tab.WALLPAPERS -> WallpapersScreen(catalog, onOpen = { openWallpaper = it })
                Tab.ICONS -> IconsScreen(catalog)
                Tab.SETUP -> SetupScreen(isDefaultHome, onMakeDefault, onGoToThemes = { tab = Tab.THEMES })
            }
        }
    }
}

@Composable
fun AssetImage(path: String, targetWidth: Int, modifier: Modifier = Modifier) {
    val image = com.darjeelingwebstudio.aura.themes.rememberAssetImage(path, targetWidth)
    Box(modifier.background(Aura.Raised)) {
        if (image != null) {
            Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

// ------------------------------------------------------------------ Themes
@Composable
private fun ThemesScreen(catalog: Catalog, snackbar: SnackbarHostState, onOpenWallpaper: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenTitle("Themes", "Wallpapers for home and lock, matched to an icon style") }
        items(catalog.themes, key = { it.id }) { theme ->
            ThemeCard(theme, snackbar, onOpenWallpaper, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun ThemeCard(
    theme: AuraTheme,
    snackbar: SnackbarHostState,
    onOpenWallpaper: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    AuraCard(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(theme.homeWallpaper to "Home", theme.lockWallpaper to "Lock").forEach { (id, label) ->
                Column(Modifier.weight(1f)) {
                    AssetImage(
                        "wallpapers/thumb/$id.jpg", 360,
                        Modifier.fillMaxWidth().aspectRatio(390f / 845f).clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenWallpaper(id) },
                    )
                    Text(label, color = Aura.Faint, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(theme.accent)))
            Spacer(Modifier.width(8.dp))
            Text(theme.name, color = Aura.Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            if (theme.androidOnly) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "NEW", color = Aura.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Aura.Ink)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        Text(theme.tagline, color = Aura.Dim, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                busy = true
                scope.launch {
                    val r = WallpaperSetter.applyTheme(context, theme)
                    busy = false
                    snackbar.showSnackbar(
                        if (r.isSuccess) "${theme.name} wallpapers set on home and lock screen"
                        else "Couldn't set wallpaper: ${r.exceptionOrNull()?.message}",
                    )
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Aura.Ink, contentColor = Aura.Black),
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = Aura.Black, strokeWidth = 2.dp)
            else Text("Apply both wallpapers")
        }
    }
}

// ------------------------------------------------------------------ Wallpapers
@Composable
private fun WallpapersScreen(catalog: Catalog, onOpen: (String) -> Unit) {
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    val list = catalog.wallpapers.filter { category == null || it.category == category }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                ScreenTitle("Wallpapers", "${catalog.wallpapers.size} originals · tap to preview and apply")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                    item { CategoryChip("All", category == null) { category = null } }
                    items(catalog.categories) { c ->
                        CategoryChip(c.replaceFirstChar { it.uppercase() }, category == c) { category = c }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        items(list, key = { it.id }) { wp ->
            Column(Modifier.clickable { onOpen(wp.id) }) {
                AssetImage(wp.thumbPath, 240, Modifier.fillMaxWidth().aspectRatio(390f / 845f).clip(RoundedCornerShape(12.dp)))
                Text(wp.title, color = Aura.Dim, fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(top = 3.dp, start = 2.dp))
            }
        }
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Aura.Ink,
            selectedLabelColor = Aura.Black,
            labelColor = Aura.Dim,
        ),
    )
}

// ------------------------------------------------------------------ Detail
@Composable
private fun WallpaperDetail(wp: Wallpaper, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf<WallTarget?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val width = context.resources.displayMetrics.widthPixels

    Box(Modifier.fillMaxSize().background(Aura.Black)) {
        AssetImage(wp.fullPath, width, Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxWidth().height(320.dp).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6050506)))),
        )
        Row(
            Modifier.statusBarsPadding().padding(12.dp).clip(RoundedCornerShape(20.dp))
                .background(Color(0x66000000)).clickable(onClick = onClose).padding(10.dp),
        ) { AuraGlyph(R.drawable.ui_back) }

        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(20.dp)) {
            Text(wp.title, color = Aura.Ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
            Text(wp.tags.joinToString(" · "), color = Aura.Dim, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            message?.let {
                Text(it, color = Aura.Ink, fontSize = 13.sp, modifier = Modifier.padding(bottom = 10.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WallTarget.entries.forEach { target ->
                    val primary = target == WallTarget.BOTH
                    val onClick = {
                        busy = target
                        message = null
                        scope.launch {
                            val r = WallpaperSetter.apply(context, wp.id, target)
                            busy = null
                            message = if (r.isSuccess) "Set on ${target.label.lowercase()} ✓"
                            else "Couldn't set wallpaper: ${r.exceptionOrNull()?.message}"
                        }
                        Unit
                    }
                    val content: @Composable () -> Unit = {
                        if (busy == target) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = if (primary) Aura.Black else Aura.Ink)
                        else Text(target.label, fontSize = 13.sp, maxLines = 1)
                    }
                    if (primary) {
                        Button(onClick, Modifier.weight(1.2f), enabled = busy == null,
                            colors = ButtonDefaults.buttonColors(containerColor = Aura.Ink, contentColor = Aura.Black),
                            contentPadding = PaddingValues(horizontal = 8.dp)) { content() }
                    } else {
                        OutlinedButton(onClick, Modifier.weight(1f), enabled = busy == null,
                            contentPadding = PaddingValues(horizontal = 8.dp)) { content() }
                    }
                }
            }
        }
    }
}
