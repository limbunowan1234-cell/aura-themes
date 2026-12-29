package com.darjeelingwebstudio.aura.themes.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import com.darjeelingwebstudio.aura.themes.ui.AuraAppTheme

/** Launcher AD's home screen (category HOME). The system wallpaper shows through. */
class LauncherActivity : ComponentActivity() {
    /** Bumped when Home is pressed while we're already in front: closes the drawer and menus. */
    private val homePresses = mutableIntStateOf(0)
    private lateinit var widgets: WidgetController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        widgets = WidgetController(this)
        // Home screen: Back stays here. The drawer, menus and editors register their own handlers on top.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {}
        })
        setContent { AuraAppTheme { HomeScreen(homePresses = homePresses.intValue, widgets = widgets) } }
    }

    override fun onStart() {
        super.onStart()
        widgets.host.startListening()
    }

    override fun onStop() {
        super.onStop()
        try { widgets.host.stopListening() } catch (_: Exception) { }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homePresses.intValue++
    }

    @Deprecated("Widget setup screens report back through the legacy result API.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == WidgetController.REQUEST_CONFIGURE) widgets.onConfigureResult(resultCode)
    }
}
