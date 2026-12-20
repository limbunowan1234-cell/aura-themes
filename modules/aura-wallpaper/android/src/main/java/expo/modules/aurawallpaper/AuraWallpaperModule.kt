package expo.modules.aurawallpaper

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import expo.modules.kotlin.exception.CodedException
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import java.io.File
import java.io.FileInputStream
import java.io.InputStream

/** Opens an image Aura bundled or cached: content://, file://, a plain path or a resource name. */
private fun openImage(context: Context, uri: String): InputStream {
  val parsed = Uri.parse(uri)
  when (parsed.scheme) {
    "content", "android.resource" -> context.contentResolver.openInputStream(parsed)?.let { return it }
    "file" -> File(parsed.path!!).takeIf { it.exists() }?.let { return FileInputStream(it) }
    null -> File(uri).takeIf { it.exists() }?.let { return FileInputStream(it) }
  }
  // Release builds may hand us a bundled image as a bare resource name.
  val name = uri.substringAfterLast('/').substringBeforeLast('.')
  for (type in listOf("drawable", "raw")) {
    val id = context.resources.getIdentifier(name, type, context.packageName)
    if (id != 0) return context.resources.openRawResource(id)
  }
  throw CodedException("ERR_READ", "Could not read the image", null)
}

/** Sets the device wallpaper directly and saves images to the Gallery (Pictures/Aura). */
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
      openImage(context, uri).use { wm.setStream(it, null, true, flags) }
      true
    }

    /**
     * Saves an image into the Gallery as a real photo (MediaStore Images, Pictures/Aura).
     * The type comes from the bytes, not the file name, so Android always files it as an image.
     */
    AsyncFunction("saveToGalleryAsync") { uri: String, fileName: String ->
      val context = appContext.reactContext
        ?: throw CodedException("ERR_NO_CONTEXT", "Android context is not ready", null)
      val bytes = openImage(context, uri).use { it.readBytes() }
      val isPng = bytes.size > 4 && bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte()
      val isWebp = bytes.size > 12 && String(bytes, 8, 4, Charsets.US_ASCII) == "WEBP"
      val (mime, ext) = when {
        isPng -> "image/png" to "png"
        isWebp -> "image/webp" to "webp"
        else -> "image/jpeg" to "jpg"
      }
      val base = fileName.substringBeforeLast('.').ifBlank { "Aura" }
      val name = "$base.$ext"

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
          put(MediaStore.Images.Media.DISPLAY_NAME, name)
          put(MediaStore.Images.Media.MIME_TYPE, mime)
          put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Aura")
          put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val item = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
          ?: throw CodedException("ERR_SAVE", "The Gallery refused the image", null)
        try {
          resolver.openOutputStream(item)?.use { it.write(bytes) }
            ?: throw CodedException("ERR_SAVE", "Could not write the image", null)
          values.clear()
          values.put(MediaStore.Images.Media.IS_PENDING, 0)
          resolver.update(item, values, null, null)
        } catch (e: Exception) {
          resolver.delete(item, null, null)
          throw e
        }
        item.toString()
      } else {
        @Suppress("DEPRECATION")
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Aura")
        dir.mkdirs()
        val out = File(dir, name)
        out.writeBytes(bytes)
        MediaScannerConnection.scanFile(context, arrayOf(out.absolutePath), arrayOf(mime), null)
        Uri.fromFile(out).toString()
      }
    }
  }
}
