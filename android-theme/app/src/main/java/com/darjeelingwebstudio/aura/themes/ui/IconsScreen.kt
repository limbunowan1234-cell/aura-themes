package com.darjeelingwebstudio.aura.themes.ui

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.darjeelingwebstudio.aura.themes.Catalog
import com.darjeelingwebstudio.aura.themes.Coverage
import com.darjeelingwebstudio.aura.themes.IconPack
import com.darjeelingwebstudio.aura.themes.IconSlot
import com.darjeelingwebstudio.aura.themes.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun IconsScreen(catalog: Catalog) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var coverage by remember { mutableStateOf<Coverage?>(null) }
    var showMissing by remember { mutableStateOf(false) }

    // Re-check whenever the user comes back (e.g. after switching launcher).
    LifecycleResumeEffect(Unit) {
        scope.launch { coverage = withContext(Dispatchers.IO) { IconPack.coverage(context) } }
        onPauseOrDispose { }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        full { ScreenTitle("Eclipse icons", "${catalog.iconSlots.size} white line icons, applied automatically by Launcher AD") }

        full {
            AuraCard {
                SectionTitle("Coverage on this phone")
                Spacer(Modifier.height(6.dp))
                val c = coverage
                if (c == null) {
                    Text("Checking your apps…", color = Aura.Dim)
                } else {
                    Text("${c.themed.size} of ${c.total} apps have a hand-drawn Eclipse icon", color = Aura.Ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "The rest are drawn automatically: in white from the app's own themed icon when it has one, otherwise in black and white inside the Eclipse ring. Share the list to get more apps hand-drawn.",
                        color = Aura.Dim, fontSize = 13.sp,
                    )
                    if (c.missing.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showMissing = !showMissing }) {
                                Text(if (showMissing) "Hide missing" else "Show ${c.missing.size} missing")
                            }
                            OutlinedButton(onClick = {
                                val send = Intent(Intent.ACTION_SEND)
                                    .setType("text/plain")
                                    .putExtra(Intent.EXTRA_SUBJECT, "Aura icon pack: missing apps")
                                    .putExtra(Intent.EXTRA_TEXT, IconPack.missingReport(c))
                                context.startActivity(Intent.createChooser(send, "Share missing apps"))
                            }) {
                                AuraGlyph(R.drawable.ui_share, 16.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("Share list")
                            }
                        }
                        if (showMissing) {
                            Spacer(Modifier.height(8.dp))
                            c.missing.forEach {
                                Text("• ${it.label}", color = Aura.Dim, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        iconGrid(catalog, onPick = null)
    }
}

private fun LazyGridScope.full(content: @Composable () -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
}

private fun LazyGridScope.iconGrid(catalog: Catalog, onPick: ((IconSlot) -> Unit)?) {
    catalog.iconGroups.forEach { group ->
        full { SectionTitle(group.label, Modifier.padding(top = 14.dp)) }
        items(catalog.iconSlots.filter { it.group == group.id }, key = { it.id }) { slot ->
            IconCell(slot, onPick)
        }
    }
}

@Composable
private fun IconCell(slot: IconSlot, onPick: ((IconSlot) -> Unit)?) {
    val context = LocalContext.current
    val id = remember(slot.id) { IconPack.drawableId(context, slot.id) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = if (onPick != null) Modifier.clickable { onPick(slot) } else Modifier,
    ) {
        if (id != 0) {
            Image(painterResource(id), contentDescription = slot.label, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
        }
        Text(slot.label, color = Aura.Faint, fontSize = 10.sp, maxLines = 1)
    }
}

/** Shown when a launcher opens Aura to pick a single icon. */
@Composable
fun IconPickerScreen(onPick: (String) -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val catalog = remember { Catalog.get(context) }
    Column(Modifier.fillMaxSize().background(Aura.Black).statusBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 8.dp)) {
            Column(Modifier.weight(1f)) { ScreenTitle("Pick an icon", "Eclipse line icons") }
            TextButton(onClick = onCancel) { Text("Cancel", color = Aura.Dim) }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            iconGrid(catalog) { onPick(it.id) }
        }
    }
}
