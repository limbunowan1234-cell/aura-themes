package com.darjeelingwebstudio.aura.themes

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import com.darjeelingwebstudio.aura.themes.launcher.HomeRole
import com.darjeelingwebstudio.aura.themes.launcher.LauncherPrefs
import com.darjeelingwebstudio.aura.themes.ui.AuraApp
import com.darjeelingwebstudio.aura.themes.ui.AuraAppTheme
import com.darjeelingwebstudio.aura.themes.ui.IconPickerScreen
import com.darjeelingwebstudio.aura.themes.widget.EclipseWidget
import kotlinx.coroutines.launch

const val ACTION_PICK_ICON = "org.adw.launcher.icons.ACTION_PICK_ICON"

/** "Launcher AD" in the app list: first-run setup, wallpapers, themes and icons. */
class MainActivity : ComponentActivity() {
    private val isDefaultHome = mutableStateOf(false)
    private lateinit var prefs: LauncherPrefs

    private var requestedAt = 0L

    private val roleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefaultHome.value = HomeRole.isDefault(this)
        when {
            isDefaultHome.value -> onBecameDefault()
            // Came straight back: this phone didn't show the dialog. Open the Home app setting instead.
            System.currentTimeMillis() - requestedAt < 700 -> openHomeSettings()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefs = LauncherPrefs(this)
        val picking = intent?.action == ACTION_PICK_ICON
        isDefaultHome.value = HomeRole.isDefault(this)
        setContent {
            AuraAppTheme {
                if (picking) {
                    IconPickerScreen(onPick = ::returnIcon, onCancel = ::finish)
                } else {
                    AuraApp(isDefaultHome = isDefaultHome.value, onMakeDefault = ::requestDefaultHome)
                }
            }
        }
        // Automatic: whenever Launcher AD is opened and isn't the home app yet, ask right away.
        if (!picking && savedInstanceState == null && !isDefaultHome.value) requestDefaultHome()
    }

    override fun onResume() {
        super.onResume()
        val was = isDefaultHome.value
        isDefaultHome.value = HomeRole.isDefault(this)
        // Picked in the system Home setting instead of the dialog.
        if (!was && isDefaultHome.value && !prefs.firstRunDone) onBecameDefault()
        EclipseWidget.refreshAll(this)
    }

    fun requestDefaultHome() {
        val intent = HomeRole.requestIntent(this)
        if (intent != null) {
            requestedAt = System.currentTimeMillis()
            roleRequest.launch(intent)
        } else if (!HomeRole.isDefault(this)) {
            openHomeSettings()
        }
    }

    private fun openHomeSettings() {
        try {
            startActivity(Intent(android.provider.Settings.ACTION_HOME_SETTINGS))
        } catch (e: Exception) {
            startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
        }
    }

    /** First time only: dress the phone in Eclipse, then show the new home screen. */
    private fun onBecameDefault() {
        lifecycleScope.launch {
            if (!prefs.firstRunDone) {
                prefs.firstRunDone = true
                val theme = Catalog.get(this@MainActivity).themes.first()
                val r = WallpaperSetter.applyTheme(this@MainActivity, theme)
                Toast.makeText(
                    this@MainActivity,
                    if (r.isSuccess) "Launcher AD is ready · ${theme.name} wallpapers set" else "Launcher AD is ready",
                    Toast.LENGTH_LONG,
                ).show()
            }
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finish()
        }
    }

    /** A launcher asked us for one icon (e.g. Nova's "edit icon"): hand back the bitmap. */
    private fun returnIcon(drawable: String) {
        val id = IconPack.drawableId(this, drawable)
        val bitmap = if (id != 0) BitmapFactory.decodeResource(resources, id) else null
        if (bitmap == null) setResult(RESULT_CANCELED) else setResult(RESULT_OK, Intent().putExtra("icon", bitmap))
        finish()
    }
}
