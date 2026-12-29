package com.darjeelingwebstudio.aura.themes.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import com.darjeelingwebstudio.aura.themes.IconPack
import com.darjeelingwebstudio.aura.themes.R

/**
 * Turns every app icon into the Eclipse style, in this order:
 *  1. our own line icon, when the app is in appfilter.xml
 *  2. the app's monochrome (themed) icon drawn in white, Android 13+
 *  3. the app's normal icon in black and white, inside the Eclipse ring
 */
class IconProvider(private val context: Context) {
    private val filter = IconPack.appfilter(context)
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
    private val ink = 0xFFF2EFE9.toInt()

    fun icon(app: AppEntry, size: Int): Bitmap {
        val key = "${app.key}@$size"
        cache.get(key)?.let { return it }
        val bmp = mapped(app, size) ?: monochrome(app, size) ?: ringed(app, size)
        cache.put(key, bmp)
        return bmp
    }

    fun clear() = cache.evictAll()

    private fun mapped(app: AppEntry, size: Int): Bitmap? {
        val name = filter[app.component.flattenToString()] ?: return null
        val id = IconPack.drawableId(context, name)
        if (id == 0) return null
        val src = BitmapFactory.decodeResource(context.resources, id) ?: return null
        return Bitmap.createScaledBitmap(src, size, size, true)
    }

    private fun monochrome(app: AppEntry, size: Int): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val d = app.info?.getIcon(0) as? AdaptiveIconDrawable ?: return null
        val mono = d.monochrome?.mutate() ?: return null
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        // Adaptive layers are 108dp with a 72dp visible area: draw 1.5x so the glyph fills the cell.
        val pad = (size * 0.25f).toInt()
        mono.setBounds(-pad, -pad, size + pad, size + pad)
        mono.colorFilter = PorterDuffColorFilter(ink, PorterDuff.Mode.SRC_IN)
        mono.draw(Canvas(out))
        return out
    }

    private fun ringed(app: AppEntry, size: Int): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val back = BitmapFactory.decodeResource(context.resources, R.drawable.iconback)
        c.drawBitmap(Bitmap.createScaledBitmap(back, size, size, true), 0f, 0f, null)
        val icon: Drawable = app.info?.getIcon(0)?.mutate() ?: return out
        val inset = (size * 0.24f).toInt()
        icon.setBounds(inset, inset, size - inset, size - inset)
        icon.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
        icon.draw(c)
        return out
    }
}
