package com.darjeelingwebstudio.aura.themes.launcher

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import com.darjeelingwebstudio.aura.themes.IconPack

const val DOCK_SIZE = 5

/** Dock order is stored as "component|userSerial" keys joined by newlines. */
object DockCodec {
    fun encode(keys: List<String>): String = keys.joinToString("\n")
    fun decode(raw: String?): List<String> = raw?.split("\n")?.filter { it.isNotBlank() }?.distinct() ?: emptyList()

    fun add(keys: List<String>, key: String): List<String> =
        if (key in keys) keys else (keys + key).takeLast(DOCK_SIZE)

    fun remove(keys: List<String>, key: String): List<String> = keys - key
}

/** The five home-screen looks. */
enum class HomeStyle(val label: String, val blurb: String) {
    TEXT("Text", "Words only, ultra clean"),
    HUD("HUD", "Sci-fi gauges and live data"),
    ORBIT("Orbit", "Apps circle the eclipse"),
    GLASS("Glass", "Frosted cards, neon glow"),
    ECLIPSE("Eclipse", "Icons, dock and widgets"),
}

class LauncherPrefs(context: Context) {
    private val sp = context.getSharedPreferences("launcher_ad", Context.MODE_PRIVATE)

    /** null means "never set": the launcher fills it with the phone's default apps. */
    var dock: List<String>?
        get() = if (sp.contains("dock")) DockCodec.decode(sp.getString("dock", null)) else null
        set(value) = sp.edit().putString("dock", DockCodec.encode(value ?: emptyList())).apply()

    var showClock: Boolean
        get() = sp.getBoolean("show_clock", true)
        set(value) = sp.edit().putBoolean("show_clock", value).apply()

    var style: HomeStyle
        get() = HomeStyle.entries.firstOrNull { it.name == sp.getString("style", null) } ?: HomeStyle.TEXT
        set(value) = sp.edit().putString("style", value.name).apply()

    var animatedBg: Boolean
        get() = sp.getBoolean("animated_bg", true)
        set(value) = sp.edit().putBoolean("animated_bg", value).apply()

    var showStats: Boolean
        get() = sp.getBoolean("show_stats", true)
        set(value) = sp.edit().putBoolean("show_stats", value).apply()

    var doubleTapLock: Boolean
        get() = sp.getBoolean("double_tap_lock", true)
        set(value) = sp.edit().putBoolean("double_tap_lock", value).apply()

    /** App keys for swipe left / right; null = the phone's camera / dialer. */
    var swipeLeft: String?
        get() = sp.getString("swipe_left", null)
        set(value) = sp.edit().putString("swipe_left", value).apply()

    var swipeRight: String?
        get() = sp.getString("swipe_right", null)
        set(value) = sp.edit().putString("swipe_right", value).apply()

    var gestures: List<SavedGesture>
        get() = GestureCodec.decode(sp.getString("gestures", null))
        set(value) = sp.edit().putString("gestures", GestureCodec.encode(value)).apply()

    var hidden: Set<String>
        get() = DockCodec.decode(sp.getString("hidden", null)).toSet()
        set(value) = sp.edit().putString("hidden", DockCodec.encode(value.toList())).apply()

    var firstRunDone: Boolean
        get() = sp.getBoolean("first_run_done", false)
        set(value) = sp.edit().putBoolean("first_run_done", value).apply()
}

/** Default-home handling. Android always asks the user; no app can switch it silently. */
object HomeRole {
    fun isDefault(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) return rm.isRoleHeld(RoleManager.ROLE_HOME)
        }
        return IconPack.currentHome(context)?.packageName == context.packageName
    }

    /** System dialog "Set Launcher AD as your default home app?" */
    fun requestIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val rm = context.getSystemService(RoleManager::class.java) ?: return null
        if (!rm.isRoleAvailable(RoleManager.ROLE_HOME) || rm.isRoleHeld(RoleManager.ROLE_HOME)) return null
        return rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
    }
}
