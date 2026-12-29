package com.darjeelingwebstudio.aura.themes

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Wallpaper(
    val id: String,
    val title: String,
    val category: String,
    val tags: List<String>,
    val tone: String,
) {
    val thumbPath get() = "wallpapers/thumb/$id.jpg"
    val fullPath get() = "wallpapers/full/$id.jpg"
}

data class AuraTheme(
    val id: String,
    val name: String,
    val tagline: String,
    val homeWallpaper: String,
    val lockWallpaper: String,
    val accent: Long,
    val androidOnly: Boolean,
)

data class IconSlot(val id: String, val label: String, val group: String)
data class IconGroup(val id: String, val label: String)

class Catalog(
    val themes: List<AuraTheme>,
    val wallpapers: List<Wallpaper>,
    val iconSlots: List<IconSlot>,
    val iconGroups: List<IconGroup>,
) {
    private val byId = wallpapers.associateBy { it.id }
    fun wallpaper(id: String) = byId[id]
    val categories: List<String> = wallpapers.map { it.category }.distinct()

    companion object {
        @Volatile private var cached: Catalog? = null

        fun get(context: Context): Catalog = cached ?: synchronized(this) {
            cached ?: load(context).also { cached = it }
        }

        private fun load(context: Context): Catalog {
            val json = context.assets.open("catalog.json").bufferedReader().use { it.readText() }
            return parse(JSONObject(json))
        }

        fun parse(root: JSONObject): Catalog {
            fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
            fun JSONArray.strings() = (0 until length()).map { getString(it) }
            val themes = root.getJSONArray("themes").objects().map {
                AuraTheme(
                    id = it.getString("id"),
                    name = it.getString("name"),
                    tagline = it.getString("tagline"),
                    homeWallpaper = it.getString("homeWallpaper"),
                    lockWallpaper = it.getString("lockWallpaper"),
                    accent = 0xFF000000 or it.getString("accent").removePrefix("#").toLong(16),
                    androidOnly = it.optBoolean("androidOnly", false),
                )
            }
            val walls = root.getJSONArray("wallpapers").objects().map {
                Wallpaper(
                    id = it.getString("id"),
                    title = it.getString("title"),
                    category = it.getString("category"),
                    tags = it.getJSONArray("tags").strings(),
                    tone = it.optString("tone", "dark"),
                )
            }
            val slots = root.getJSONArray("iconSlots").objects().map {
                IconSlot(it.getString("id"), it.getString("label"), it.getString("group"))
            }
            val groups = root.getJSONArray("iconGroups").objects().map {
                IconGroup(it.getString("id"), it.getString("label"))
            }
            return Catalog(themes, walls, slots, groups)
        }
    }
}
