package com.darjeelingwebstudio.aura.themes

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Xml
import org.xmlpull.v1.XmlPullParser

data class LaunchableApp(val label: String, val component: String, val drawable: String?)

data class Coverage(val themed: List<LaunchableApp>, val missing: List<LaunchableApp>) {
    val total get() = themed.size + missing.size
}

data class HomeApp(val packageName: String, val label: String) {
    val supportsIconPacks get() = packageName in ICON_PACK_LAUNCHERS
    val isSamsung get() = packageName == "com.sec.android.app.launcher"
}

/** Launchers known to read ADW/Nova-format icon packs. */
val ICON_PACK_LAUNCHERS = setOf(
    "com.teslacoilsw.launcher",      // Nova
    "app.lawnchair",                 // Lawnchair (GitHub)
    "app.lawnchair.play",            // Lawnchair (Play Store)
    "bitpit.launcher",               // Niagara
    "com.actionlauncher.playstore",  // Action
    "ginlemon.flowerfree",           // Smart Launcher
    "ginlemon.flowerpro",
    "com.microsoft.launcher",        // Microsoft Launcher
    "projekt.launcher",              // Hyperion
)

const val NOVA = "com.teslacoilsw.launcher"

object IconPack {
    /** component ("pkg/cls") -> drawable name, read from the same appfilter.xml launchers read. */
    fun appfilter(context: Context): Map<String, String> {
        val out = HashMap<String, String>()
        context.assets.open("appfilter.xml").use { stream ->
            val p = Xml.newPullParser()
            p.setInput(stream, "UTF-8")
            while (p.next() != XmlPullParser.END_DOCUMENT) {
                if (p.eventType == XmlPullParser.START_TAG && p.name == "item") {
                    val comp = p.getAttributeValue(null, "component") ?: continue
                    val drawable = p.getAttributeValue(null, "drawable") ?: continue
                    out[comp.removePrefix("ComponentInfo{").removeSuffix("}")] = drawable
                }
            }
        }
        return out
    }

    fun coverage(context: Context): Coverage {
        val filter = appfilter(context)
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = @Suppress("DEPRECATION") pm.queryIntentActivities(intent, 0)
            .map { ri ->
                val comp = "${ri.activityInfo.packageName}/${ri.activityInfo.name}"
                LaunchableApp(ri.loadLabel(pm).toString(), comp, filter[comp])
            }
            .filter { !it.component.startsWith(context.packageName + "/") }
            .distinctBy { it.component }
            .sortedBy { it.label.lowercase() }
        return Coverage(apps.filter { it.drawable != null }, apps.filter { it.drawable == null })
    }

    /** Text Adhar can send back so missing apps get added to tools/gen/android_apps.json. */
    fun missingReport(coverage: Coverage): String = buildString {
        appendLine("Aura icon pack — apps without an icon (${coverage.missing.size} of ${coverage.total})")
        appendLine("Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE}")
        appendLine()
        coverage.missing.forEach { appendLine("[\"${it.component}\", \"\"],  // ${it.label}") }
    }

    fun currentHome(context: Context): HomeApp? {
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val ri = pm.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DEFAULT_ONLY,
        ) ?: return null
        val pkg = ri.activityInfo.packageName
        if (pkg == "android") return null // no default chosen yet: the system chooser resolved
        return HomeApp(pkg, ri.loadLabel(pm).toString())
    }

    fun isInstalled(context: Context, pkg: String): Boolean = try {
        @Suppress("DEPRECATION") context.packageManager.getPackageInfo(pkg, 0); true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    /**
     * Asks Nova to switch to this icon pack. Nova shows its own confirmation; we only
     * report that the request was sent, never that icons changed.
     */
    fun requestNovaApply(context: Context): Boolean = try {
        context.startActivity(
            Intent("com.teslacoilsw.launcher.APPLY_ICON_THEME")
                .setPackage(NOVA)
                .putExtra("com.teslacoilsw.launcher.extra.ICON_THEME_TYPE", "GO")
                .putExtra("com.teslacoilsw.launcher.extra.ICON_THEME_PACKAGE", context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    } catch (e: Exception) {
        false
    }

    fun drawableId(context: Context, name: String): Int =
        context.resources.getIdentifier(name, "drawable", context.packageName)
}
