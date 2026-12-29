package com.darjeelingwebstudio.aura.themes.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private class Step(val title: String, val body: String, val actions: List<Pair<String, (Context) -> Unit>> = emptyList())

private fun open(context: Context, intent: Intent, fallback: Intent? = null) {
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        fallback?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}

@Composable
fun SetupScreen(isDefaultHome: Boolean, onMakeDefault: () -> Unit, onGoToThemes: () -> Unit) {
    val context = LocalContext.current
    val steps = listOf(
        Step(
            "Wallpapers and icons",
            "The Eclipse wallpapers are set automatically the first time Launcher AD becomes your home. Every app icon is turned into the Eclipse line style automatically.",
            listOf("Change theme" to { _ -> onGoToThemes() }),
        ),
        Step(
            "Widgets",
            "Long-press an empty spot on the home screen → Add widget. Any app's widget works (weather, calendar, music, search…). " +
                "Long-press → Edit widgets to resize or remove them.",
        ),
        Step(
            "Using Launcher AD",
            "Swipe up for all apps and search · swipe down for notifications · long-press an app to add it to the dock, see app info or uninstall.",
        ),
        Step(
            "Lock screen (optional)",
            "Samsung's lock screen clock is set in Settings → Lock screen and AOD → Edit lock screen. Pick a thin white clock to match.",
            listOf("Open Settings" to { c -> open(c, Intent(Settings.ACTION_SECURITY_SETTINGS), Intent(Settings.ACTION_SETTINGS)) }),
        ),
        Step(
            "Switch back any time",
            "Settings → Apps → Choose default apps → Home app → One UI Home.",
            listOf("Home app settings" to { c -> open(c, Intent(Settings.ACTION_HOME_SETTINGS), Intent(Settings.ACTION_SETTINGS)) }),
        ),
    )

    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenTitle("Launcher AD", "Your own home screen. No other launcher needed.") }
        item {
            AuraCard {
                if (isDefaultHome) {
                    Text("Launcher AD is your home screen ✓", color = Aura.Good, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = {
                        context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }) { Text("Go to home screen") }
                } else {
                    Text("Make Launcher AD your home screen", color = Aura.Ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "Android shows one confirmation. Tap Launcher AD, then Set as default. Everything else is set up automatically.",
                        color = Aura.Dim, fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onMakeDefault,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Aura.Ink, contentColor = Aura.Black),
                    ) { Text("Set as home screen") }
                }
            }
        }
        itemsIndexed(steps) { i, step ->
            AuraCard {
                Row(verticalAlignment = Alignment.Top) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(Aura.Raised), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", color = Aura.Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                "Launcher AD · Darjeeling Web Studio\nAll wallpapers and icons are original artwork. Icons use Ionicons glyphs (MIT).",
                color = Aura.Faint, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )
        }
    }
}
