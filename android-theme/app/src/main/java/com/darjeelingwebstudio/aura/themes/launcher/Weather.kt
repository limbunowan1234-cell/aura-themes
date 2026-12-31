package com.darjeelingwebstudio.aura.themes.launcher

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.LocationManager
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** Current weather from Open-Meteo (free, no account, no key). */
data class WeatherNow(
    val tempC: Double,
    val code: Int,
    val highC: Double?,
    val lowC: Double?,
    val place: String?,
    val fetchedAt: Long,
) {
    val description: String get() = WeatherCodes.describe(code)
    val glyph: String get() = WeatherCodes.glyph(code)
}

object WeatherCodes {
    /** WMO weather interpretation codes, as used by Open-Meteo. */
    fun describe(code: Int): String = when (code) {
        0 -> "Clear"
        1 -> "Mostly clear"
        2 -> "Partly cloudy"
        3 -> "Cloudy"
        45, 48 -> "Fog"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67, 80, 81, 82 -> "Rain"
        71, 73, 75, 77, 85, 86 -> "Snow"
        95, 96, 99 -> "Thunderstorm"
        else -> "—"
    }

    fun glyph(code: Int): String = when (code) {
        0, 1 -> "☀"
        2, 3 -> "☁"
        45, 48 -> "≋"
        in 51..67, 80, 81, 82 -> "☂"
        in 71..77, 85, 86 -> "❄"
        95, 96, 99 -> "⚡"
        else -> "·"
    }

    fun parse(json: String, place: String?, now: Long): WeatherNow? = try {
        val o = JSONObject(json)
        val cur = o.getJSONObject("current")
        val daily = o.optJSONObject("daily")
        WeatherNow(
            tempC = cur.getDouble("temperature_2m"),
            code = cur.getInt("weather_code"),
            highC = daily?.optJSONArray("temperature_2m_max")?.optDouble(0)?.takeIf { !it.isNaN() },
            lowC = daily?.optJSONArray("temperature_2m_min")?.optDouble(0)?.takeIf { !it.isNaN() },
            place = place,
            fetchedAt = now,
        )
    } catch (_: Exception) { null }

    fun encode(w: WeatherNow): String = JSONObject()
        .put("t", w.tempC).put("c", w.code).put("h", w.highC ?: Double.NaN).put("l", w.lowC ?: Double.NaN)
        .put("p", w.place ?: "").put("at", w.fetchedAt).toString()

    fun decode(raw: String?): WeatherNow? = try {
        raw?.let {
            val o = JSONObject(it)
            WeatherNow(
                o.getDouble("t"), o.getInt("c"),
                o.optDouble("h").takeIf { d -> !d.isNaN() }, o.optDouble("l").takeIf { d -> !d.isNaN() },
                o.optString("p").ifEmpty { null }, o.getLong("at"),
            )
        }
    } catch (_: Exception) { null }
}

object WeatherSource {
    const val MAX_AGE_MS = 30 * 60 * 1000L

    /** Needs ACCESS_COARSE_LOCATION granted. Network call: run off the main thread. */
    @SuppressLint("MissingPermission")
    fun fetch(context: Context): WeatherNow? {
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        val loc = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .maxByOrNull { it.time } ?: return null
        val lat = "%.3f".format(Locale.US, loc.latitude)
        val lon = "%.3f".format(Locale.US, loc.longitude)
        val url = URL(
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1",
        )
        val conn = (url.openConnection() as HttpURLConnection).apply { connectTimeout = 8000; readTimeout = 8000 }
        val body = try {
            if (conn.responseCode != 200) return null
            conn.inputStream.bufferedReader().readText()
        } finally { conn.disconnect() }
        @Suppress("DEPRECATION")
        val place = runCatching {
            Geocoder(context, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)
                ?.firstOrNull()?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
        }.getOrNull()
        return WeatherCodes.parse(body, place, System.currentTimeMillis())
    }
}
