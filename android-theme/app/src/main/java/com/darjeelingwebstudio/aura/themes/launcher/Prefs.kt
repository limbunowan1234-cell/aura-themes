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
    TERMINAL("Terminal", "Command line, falling code"),
    ECLIPSE("Eclipse", "Icons, dock and widgets"),
}

/** Where each gesture is stored, and its default action. */
enum class GestureSlot(val key: String, val label: String, val default: String) {
    SWIPE_LEFT("swipe_left", "Swipe left", "camera"),
    SWIPE_RIGHT("swipe_right", "Swipe right", "phone"),
    SWIPE_UP("swipe_up", "Swipe up", "drawer"),
    SWIPE_DOWN("swipe_down", "Swipe down", "control"),
    DOUBLE_TAP("double_tap_action", "Double-tap", "lock"),
}

object GestureActions {
    val LABELS = linkedMapOf(
        "none" to "Do nothing",
        "drawer" to "All apps",
        "search" to "Search (keyboard open)",
        "control" to "Control Center (Launcher AD)",
        "notifications" to "Android notifications",
        "lock" to "Lock screen",
        "torch" to "Flashlight on/off",
        "camera" to "Camera",
        "phone" to "Phone",
        "menu" to "Launcher menu",
    )
    val NAMES get() = LABELS.keys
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

    var accent: Accent
        get() = Accent.entries.firstOrNull { it.name == sp.getString("accent", null) } ?: Accent.AUTO
        set(value) = sp.edit().putString("accent", value.name).apply()

    /** Built-in cards in the widget stack, in order (see [CardKind]). */
    var cards: List<String>
        get() = if (sp.contains("cards")) DockCodec.decode(sp.getString("cards", null)) else listOf("bigdate")
        set(value) = sp.edit().putString("cards", DockCodec.encode(value)).apply()

    var usage: MutableMap<String, IntArray>
        get() = Usage.decode(sp.getString("usage", null))
        set(value) = sp.edit().putString("usage", Usage.encode(value)).apply()

    var note: String
        get() = sp.getString("note", "") ?: ""
        set(value) = sp.edit().putString("note", value).apply()

    var worldCities: List<String>
        get() = if (sp.contains("world")) DockCodec.decode(sp.getString("world", null)) else DEFAULT_WORLD
        set(value) = sp.edit().putString("world", DockCodec.encode(value)).apply()

    var countdown: String?
        get() = sp.getString("countdown", null)
        set(value) = sp.edit().putString("countdown", value).apply()

    var autoRotate: Boolean
        get() = sp.getBoolean("auto_rotate", false)
        set(value) = sp.edit().putBoolean("auto_rotate", value).apply()

    var weatherCache: String?
        get() = sp.getString("weather_cache", null)
        set(value) = sp.edit().putString("weather_cache", value).apply()

    /** What a gesture does: an action name from [GestureActions] or "app:<key>". */
    fun action(slot: GestureSlot): String {
        val raw = sp.getString(slot.key, null)
        return when {
            raw == null && slot == GestureSlot.DOUBLE_TAP && !doubleTapLock -> "none"
            raw == null -> slot.default
            raw in GestureActions.NAMES || raw.startsWith("app:") -> raw
            else -> "app:$raw" // older versions stored a bare app key
        }
    }

    fun setAction(slot: GestureSlot, value: String) = sp.edit().putString(slot.key, value).apply()

    /** Backup: every setting as JSON (widgets excluded: their ids belong to this phone). */
    fun exportJson(): String {
        val o = org.json.JSONObject()
        sp.all.forEach { (k, v) ->
            when (v) {
                is Set<*> -> o.put(k, org.json.JSONArray(v.toList()))
                null -> Unit
                else -> o.put(k, v)
            }
        }
        return org.json.JSONObject().put("app", "Launcher AD").put("version", 1).put("prefs", o).toString(2)
    }

    /** Restore from [exportJson]; returns false if the file isn't a Launcher AD backup. */
    fun importJson(json: String): Boolean {
        val root = runCatching { org.json.JSONObject(json) }.getOrNull() ?: return false
        if (root.optString("app") != "Launcher AD") return false
        val prefs = root.optJSONObject("prefs") ?: return false
        val e = sp.edit()
        prefs.keys().forEach { k ->
            if (k == "first_run_done") return@forEach
            when (val v = prefs.get(k)) {
                is Boolean -> e.putBoolean(k, v)
                is Int -> e.putInt(k, v)
                is Long -> e.putLong(k, v)
                is Double -> e.putFloat(k, v.toFloat())
                is String -> e.putString(k, v)
            }
        }
        e.apply()
        return true
    }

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
