package com.darjeelingwebstudio.aura.themes

import android.app.WallpaperManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class WallTarget(val label: String, val flags: Int) {
    HOME("Home screen", WallpaperManager.FLAG_SYSTEM),
    LOCK("Lock screen", WallpaperManager.FLAG_LOCK),
    BOTH("Home and lock", WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK),
}

/**
 * Sets wallpapers through Android's WallpaperManager. A result is only reported as
 * success when the system accepted the image (setStream returns a non-zero id).
 */
object WallpaperSetter {
    suspend fun apply(context: Context, wallpaperId: String, target: WallTarget): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val wm = WallpaperManager.getInstance(context)
                check(wm.isWallpaperSupported) { "This device does not support wallpapers" }
                check(wm.isSetWallpaperAllowed) { "Setting wallpapers is blocked on this device" }
                val id = context.assets.open("wallpapers/full/$wallpaperId.jpg").use {
                    wm.setStream(it, null, true, target.flags)
                }
                check(id != 0) { "The system did not accept the wallpaper" }
            }
        }

    /** Applies a theme: its home wallpaper to the home screen and its lock wallpaper to the lock screen. */
    suspend fun applyTheme(context: Context, theme: AuraTheme): Result<Unit> {
        if (theme.homeWallpaper == theme.lockWallpaper) return apply(context, theme.homeWallpaper, WallTarget.BOTH)
        return apply(context, theme.homeWallpaper, WallTarget.HOME)
            .mapCatching { apply(context, theme.lockWallpaper, WallTarget.LOCK).getOrThrow() }
    }
}
