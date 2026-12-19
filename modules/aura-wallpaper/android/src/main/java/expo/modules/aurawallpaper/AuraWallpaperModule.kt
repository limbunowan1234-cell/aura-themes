package expo.modules.aurawallpaper

import android.app.WallpaperManager
import android.net.Uri
import expo.modules.kotlin.exception.CodedException
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import java.io.File
import java.io.FileInputStream
import java.io.InputStream

/** Sets the device wallpaper directly from Aura (home screen, lock screen or both). */
class AuraWallpaperModule : Module() {
  override fun definition() = ModuleDefinition {
    Name("AuraWallpaper")

    Function("isSupported") {
      val context = appContext.reactContext ?: return@Function false
      val wm = WallpaperManager.getInstance(context)
      wm.isWallpaperSupported && wm.isSetWallpaperAllowed
    }

    AsyncFunction("setWallpaperAsync") { uri: String, target: String ->
      val context = appContext.reactContext
        ?: throw CodedException("ERR_NO_CONTEXT", "Android context is not ready", null)
      val wm = WallpaperManager.getInstance(context)
      if (!wm.isWallpaperSupported || !wm.isSetWallpaperAllowed) {
        throw CodedException("ERR_NOT_ALLOWED", "This device does not let apps change the wallpaper", null)
      }
      val flags = when (target) {
        "home" -> WallpaperManager.FLAG_SYSTEM
        "lock" -> WallpaperManager.FLAG_LOCK
        else -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
      }
      val parsed = Uri.parse(uri)
      val stream: InputStream? = when (parsed.scheme) {
        "content" -> context.contentResolver.openInputStream(parsed)
        "file" -> FileInputStream(File(parsed.path!!))
        null -> FileInputStream(File(uri))
        else -> throw CodedException("ERR_URI", "Unsupported image location: ${parsed.scheme}", null)
      }
      stream?.use { wm.setStream(it, null, true, flags) }
        ?: throw CodedException("ERR_READ", "Could not read the image", null)
      true
    }
  }
}
