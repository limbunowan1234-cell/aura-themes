package com.darjeelingwebstudio.aura.themes.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.darjeelingwebstudio.aura.themes.widget.EclipseWidget
import kotlinx.coroutines.launch

private class Step(val title: String, val body: String, val actions: List<Pair<String, (Context) -> Unit>> = emptyList())

private fun open(context: Context, intent: Intent, fallback: Intent? = null) {
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        fallback?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

private fun store(query: String, pkg: String? = null): Pair<Intent, Intent> {
    val market = if (pkg != null) "market://details?id=$pkg" else "market://search?q=${Uri.encode(query)}"
    val web = if (pkg != null) "https://play.google.com/store/apps/details?id=$pkg"
    else "https://play.google.com/store/search?q=${Uri.encode(query)}&c=apps"
    return Intent(Intent.ACTION_VIEW, Uri.parse(market)) to Intent(Intent.ACTION_VIEW, Uri.parse(web))
}

@Composable
fun SetupScreen(snackbar: SnackbarHostState, onGoToIcons: () -> Unit, onGoToThemes: () -> Unit) {
    val scope = rememberCoroutineScope()
    val steps = listOf(
        Step(
            "Install a launcher that supports icon packs",
            "Samsung's One UI Home can't use third-party icon packs. Nova Launcher and Lawnchair both can, and both are free.",
            listOf(
                "Get Nova" to { c -> store("Nova Launcher", "com.teslacoilsw.launcher").let { (a, b) -> open(c, a, b) } },
                "Get Lawnchair" to { c -> store("Lawnchair launcher").let { (a, b) -> open(c, a, b) } },
            ),
        ),
        Step(
            "Make it your home app",
            "Settings → Apps → Choose default apps → Home app → pick your new launcher. Gestures keep working; you can switch back to One UI Home any time.",
            listOf("Open home app settings" to { c -> open(c, Intent(Settings.ACTION_HOME_SETTINGS), Intent(Settings.ACTION_SETTINGS)) }),
        ),
        Step(
            "Apply the Eclipse icons",
            "From the Icons tab, or in your launcher's settings under Icon pack → Aura Themes.",
            listOf("Go to Icons" to { _ -> onGoToIcons() }),
        ),
        Step(
            "Apply the wallpapers",
            "Themes → Eclipse → Apply both wallpapers sets home and lock screen in one tap.",
            listOf("Go to Themes" to { _ -> onGoToThemes() }),
        ),
        Step(
            "Add the Aura Eclipse widget",
            "Long-press an empty spot on your home screen → Widgets → Aura Themes → Aura Eclipse. Make it 4×2 and place it under the eclipse.",
            listOf("Add widget" to { c ->
                val asked = EclipseWidget.requestPin(c)
                scope.launch {
                    snackbar.showSnackbar(
                        if (asked) "Your launcher will ask where to place it"
                        else "Your launcher can't add widgets from apps — long-press the home screen → Widgets instead",
                    )
                }
                Unit
            }),
        ),
        Step(
            "Polish (optional)",
            "Nova: Settings → Home screen → hide the dock background and the search bar; set icon size ~90%. " +
                "Lock screen: Settings → Lock screen and AOD → Edit lock screen → pick a thin clock style in white.",
            listOf("Lock screen settings" to { c -> open(c, Intent(Settings.ACTION_SECURITY_SETTINGS), Intent(Settings.ACTION_SETTINGS)) }),
        ),
    )

    val context = LocalContext.current
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Box(Modifier.padding(start = 0.dp)) { ScreenTitle("Setup", "Get the Eclipse look on your Galaxy in about five minutes") } }
        itemsIndexed(steps) { i, step ->
            AuraCard {
                Row(verticalAlignment = Alignment.Top) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(Aura.Ink), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", color = Aura.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(step.title, color = Aura.Ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        Text(step.body, color = Aura.Dim, fontSize = 13.sp)
                        if (step.actions.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                step.actions.forEach { (label, run) ->
                                    OutlinedButton(onClick = { run(context) }) { Text(label, fontSize = 13.sp) }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Text(
                "Aura Themes · Darjeeling Web Studio\nAll wallpapers and icons are original artwork. Icons use Ionicons glyphs (MIT).",
                color = Aura.Faint, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )
        }
    }
}
