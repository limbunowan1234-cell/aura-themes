package com.darjeelingwebstudio.aura.themes

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.darjeelingwebstudio.aura.themes.ui.AuraApp
import com.darjeelingwebstudio.aura.themes.ui.AuraAppTheme
import com.darjeelingwebstudio.aura.themes.ui.IconPickerScreen
import com.darjeelingwebstudio.aura.themes.widget.EclipseWidget

const val ACTION_PICK_ICON = "org.adw.launcher.icons.ACTION_PICK_ICON"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val picking = intent?.action == ACTION_PICK_ICON
        setContent {
            AuraAppTheme {
                if (picking) IconPickerScreen(onPick = ::returnIcon, onCancel = ::finish) else AuraApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        EclipseWidget.refreshAll(this)
    }

    /** A launcher asked us for one icon (e.g. Nova's "edit icon"): hand back the bitmap. */
    private fun returnIcon(drawable: String) {
        val id = IconPack.drawableId(this, drawable)
        val bitmap = if (id != 0) BitmapFactory.decodeResource(resources, id) else null
        if (bitmap == null) {
            setResult(RESULT_CANCELED)
        } else {
            setResult(RESULT_OK, Intent().putExtra("icon", bitmap))
        }
        finish()
    }
}
