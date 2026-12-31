package com.darjeelingwebstudio.aura.themes.launcher

/** One row in the command search. */
sealed interface Command {
    data class Answer(val expression: String, val value: String) : Command
    data class App(val app: AppEntry) : Command
    data class Contact(val name: String, val uri: String) : Command
    data class Setting(val label: String, val action: String) : Command
    data class Web(val query: String) : Command
    /** Contacts need permission; this row asks for it. */
    data object AllowContacts : Command
    data class Event(val title: String, val whenText: String, val uri: String) : Command
    data object Torch : Command
    data class Timer(val seconds: Int, val label: String) : Command
    data class Alarm(val hour: Int, val minute: Int) : Command
    data class Note(val text: String) : Command
}

data class SettingShortcut(val label: String, val action: String, val words: List<String>)

/** System settings pages reachable with public intents. */
val SETTINGS: List<SettingShortcut> = listOf(
    SettingShortcut("Wi-Fi", "android.settings.WIFI_SETTINGS", listOf("wifi", "wlan", "internet")),
    SettingShortcut("Bluetooth", "android.settings.BLUETOOTH_SETTINGS", listOf("bt", "earbuds", "pair")),
    SettingShortcut("Connections", "android.settings.WIRELESS_SETTINGS", listOf("network", "mobile data", "hotspot", "sim")),
    SettingShortcut("Airplane mode", "android.settings.AIRPLANE_MODE_SETTINGS", listOf("flight")),
    SettingShortcut("Display", "android.settings.DISPLAY_SETTINGS", listOf("brightness", "dark mode", "screen", "refresh rate")),
    SettingShortcut("Sound", "android.settings.SOUND_SETTINGS", listOf("volume", "ringtone", "vibrate", "silent")),
    SettingShortcut("Battery", "android.intent.action.POWER_USAGE_SUMMARY", listOf("power", "charging")),
    SettingShortcut("Storage", "android.settings.INTERNAL_STORAGE_SETTINGS", listOf("space", "memory")),
    SettingShortcut("Apps", "android.settings.APPLICATION_SETTINGS", listOf("applications", "permissions")),
    SettingShortcut("Location", "android.settings.LOCATION_SOURCE_SETTINGS", listOf("gps")),
    SettingShortcut("Security", "android.settings.SECURITY_SETTINGS", listOf("lock screen", "fingerprint", "privacy", "password")),
    SettingShortcut("Date & time", "android.settings.DATE_SETTINGS", listOf("clock", "timezone")),
    SettingShortcut("Language", "android.settings.LOCALE_SETTINGS", listOf("keyboard", "input")),
    SettingShortcut("Accessibility", "android.settings.ACCESSIBILITY_SETTINGS", listOf("lock service", "double tap")),
    SettingShortcut("NFC", "android.settings.NFC_SETTINGS", listOf("tap to pay", "contactless")),
    SettingShortcut("Home app", "android.settings.HOME_SETTINGS", listOf("launcher", "default")),
    SettingShortcut("Developer options", "android.settings.APPLICATION_DEVELOPMENT_SETTINGS", listOf("usb debugging", "adb")),
    SettingShortcut("Wallpaper", "android.intent.action.SET_WALLPAPER", listOf("background")),
)

/** Typed shortcuts: "torch", "timer 5 min", "alarm 6:30", "note buy milk". */
object QuickActions {
    private val timerRe = Regex("""^(?:timer\s+)?(\d+)\s*(s|sec|secs|second|seconds|m|min|mins|minute|minutes|h|hr|hrs|hour|hours)?(?:\s+timer)?$""")
    private val alarmRe = Regex("""^(?:alarm|wake(?: me)?(?: up)?(?: at)?)\s+(?:at\s+)?(\d{1,2})(?::|\.)?(\d{2})?\s*(am|pm)?$""")

    fun parse(query: String): Command? {
        val q = query.trim().lowercase()
        if (q in setOf("torch", "flashlight", "flash", "light", "torch on", "torch off")) return Command.Torch
        if (q.startsWith("note ") && q.length > 5) return Command.Note(query.trim().substring(5).trim())
        alarmRe.find(q)?.let { m ->
            var h = m.groupValues[1].toInt()
            val min = m.groupValues[2].ifEmpty { "0" }.toInt()
            val ampm = m.groupValues[3]
            if (ampm == "pm" && h < 12) h += 12
            if (ampm == "am" && h == 12) h = 0
            if (h in 0..23 && min in 0..59) return Command.Alarm(h, min)
        }
        if (q.startsWith("timer") || q.endsWith("timer") || Regex("""^\d+\s*(min|mins|minutes|sec|secs|seconds|hr|hrs|hours)$""").matches(q)) {
            timerRe.find(q)?.let { m ->
                val n = m.groupValues[1].toInt()
                val unit = m.groupValues[2].ifEmpty { "min" }
                val secs = when (unit.first()) { 's' -> n; 'h' -> n * 3600; else -> n * 60 }
                if (secs in 1..86_400) {
                    val label = when (unit.first()) { 's' -> "$n sec"; 'h' -> "$n hr"; else -> "$n min" }
                    return Command.Timer(secs, label)
                }
            }
        }
        return null
    }
}

object Commands {
    /** How well [label] matches [q]: 0 = no match. */
    fun score(label: String, q: String): Int {
        val l = label.lowercase()
        val query = q.lowercase().trim()
        if (query.isEmpty()) return 0
        if (l == query) return 100
        if (l.startsWith(query)) return 80
        // Words, also split at capitals: "WhatsApp" → whats, app ("wa"); "YouTube" → "yt".
        val words = label.replace(Regex("(?<=[a-z])(?=[A-Z])"), " ").lowercase().split(' ', '-', '_', '.').filter { it.isNotEmpty() }
        if (words.any { it.startsWith(query) }) return 60
        if (query.length >= 2 && words.size >= 2 && words.joinToString("") { it.take(1) }.startsWith(query)) return 50
        if (l.contains(query)) return 40
        // Letters in order, e.g. "wtsp" or "wa" → WhatsApp (2 letters only when the first one matches).
        if (query.length >= 3 || (query.length == 2 && l.firstOrNull() == query[0])) {
            var i = 0
            for (ch in l) if (i < query.length && ch == query[i]) i++
            if (i == query.length) return 20
        }
        return 0
    }

    fun search(
        query: String,
        apps: List<AppEntry>,
        contacts: List<Command.Contact>,
        contactsAllowed: Boolean,
        maxApps: Int = 8,
        events: List<Command.Event> = emptyList(),
        usage: (AppEntry) -> Int = { 0 },
    ): List<Command> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val out = mutableListOf<Command>()
        QuickActions.parse(q)?.let { out.add(it) }
        (Calc.answer(q) ?: Units.convert(q))?.let { out.add(Command.Answer(q, it)) }
        apps.map { it to score(it.label, q) }.filter { it.second > 0 }
            .sortedWith(
                compareByDescending<Pair<AppEntry, Int>> { it.second }
                    .thenByDescending { usage(it.first) }
                    .thenBy { it.first.label.lowercase() },
            )
            .take(maxApps).forEach { out.add(Command.App(it.first)) }
        out.addAll(contacts.take(4))
        out.addAll(events.take(3))
        if (!contactsAllowed && q.length >= 2 && q.any { it.isLetter() }) out.add(Command.AllowContacts)
        SETTINGS.map { s -> s to maxOf(score(s.label, q), s.words.maxOf { score(it, q) } - 10) }
            .filter { it.second >= 40 }.sortedByDescending { it.second }.take(3)
            .forEach { out.add(Command.Setting(it.first.label, it.first.action)) }
        out.add(Command.Web(q))
        return out
    }
}
