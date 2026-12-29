package com.darjeelingwebstudio.aura.themes.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.MediaStore
import android.provider.Settings

/** One launchable activity, for one user profile (personal or work). */
data class AppEntry(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val userSerial: Long,
    /** null only for sample apps in screenshot tests. */
    val info: LauncherActivityInfo?,
) {
    /** Stable id used for the dock and the icon cache. */
    val key: String get() = "${component.flattenToShortString()}|$userSerial"
    val isWork: Boolean get() = user != Process.myUserHandle()
}

/** Reads installed apps through LauncherApps, the official API launchers use. */
class AppsRepository(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val users = context.getSystemService(UserManager::class.java)

    fun load(): List<AppEntry> {
        return launcherApps.profiles.flatMap { user ->
            val serial = users.getSerialNumberForUser(user)
            launcherApps.getActivityList(null, user).map { info ->
                AppEntry(info.label.toString(), info.componentName, user, serial, info)
            }
        }
            .sortedWith(compareBy({ it.label.lowercase() }, { it.userSerial }))
    }

    fun launch(app: AppEntry, bounds: Rect? = null) {
        launcherApps.startMainActivity(app.component, app.user, bounds, null)
    }

    fun openAppInfo(app: AppEntry) {
        launcherApps.startAppDetailsActivity(app.component, app.user, null, null)
    }

    fun uninstall(app: AppEntry) {
        context.startActivity(
            Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.component.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun register(onChange: () -> Unit): LauncherApps.Callback {
        val cb = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String?, user: UserHandle?) = onChange()
            override fun onPackageAdded(packageName: String?, user: UserHandle?) = onChange()
            override fun onPackageChanged(packageName: String?, user: UserHandle?) = onChange()
            override fun onPackagesAvailable(p: Array<out String>?, user: UserHandle?, replacing: Boolean) = onChange()
            override fun onPackagesUnavailable(p: Array<out String>?, user: UserHandle?, replacing: Boolean) = onChange()
        }
        launcherApps.registerCallback(cb)
        return cb
    }

    fun unregister(cb: LauncherApps.Callback) = launcherApps.unregisterCallback(cb)

    /** First-run dock: the phone's own default phone, messages, camera, browser and settings apps. */
    fun defaultDock(apps: List<AppEntry>): List<AppEntry> {
        val pm = context.packageManager
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
            Intent(Settings.ACTION_SETTINGS),
        )
        val mine = apps.filter { !it.isWork }
        return intents.mapNotNull { intent ->
            @Suppress("DEPRECATION")
            val pkg = pm.resolveActivity(intent, 0)?.activityInfo?.packageName ?: return@mapNotNull null
            mine.firstOrNull { it.component.packageName == pkg }
        }.distinctBy { it.key }
    }
}
