package com.darjeelingwebstudio.aura.themes.launcher

import android.app.ActivityManager
import android.content.Context
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Live phone stats for the home screen. Network speeds are bytes per second. */
data class Stats(
    val battery: Int = -1,
    val charging: Boolean = false,
    val ramPct: Int = -1,
    val storageFree: Long = -1,
    val storageTotal: Long = -1,
    val down: Long = 0,
    val up: Long = 0,
) {
    val storagePct: Int get() = if (storageTotal > 0) ((storageTotal - storageFree) * 100 / storageTotal).toInt() else -1
}

object StatsFormat {
    fun speed(bps: Long): String = when {
        bps < 1024 -> "0 KB/s"
        bps < 1024 * 1024 -> "${bps / 1024} KB/s"
        else -> "%.1f MB/s".format(java.util.Locale.US, bps / (1024.0 * 1024.0))
    }

    fun size(bytes: Long): String = when {
        bytes < 0 -> "–"
        bytes >= 1L shl 30 -> "${bytes / (1L shl 30)} GB"
        else -> "${bytes / (1L shl 20)} MB"
    }
}

private class StatsReader(context: Context) {
    private val battery = context.getSystemService(BatteryManager::class.java)
    private val am = context.getSystemService(ActivityManager::class.java)
    private var lastRx = TrafficStats.getTotalRxBytes()
    private var lastTx = TrafficStats.getTotalTxBytes()
    private var lastAt = SystemClock.elapsedRealtime()

    fun read(): Stats {
        val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val fs = StatFs(Environment.getDataDirectory().path)
        val now = SystemClock.elapsedRealtime()
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        val secs = ((now - lastAt).coerceAtLeast(1)) / 1000.0
        val ok = rx != TrafficStats.UNSUPPORTED.toLong() && lastRx != TrafficStats.UNSUPPORTED.toLong()
        val down = if (ok) ((rx - lastRx).coerceAtLeast(0) / secs).toLong() else 0
        val up = if (ok) ((tx - lastTx).coerceAtLeast(0) / secs).toLong() else 0
        lastRx = rx; lastTx = tx; lastAt = now
        return Stats(
            battery = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY),
            charging = battery.isCharging,
            ramPct = if (mem.totalMem > 0) ((mem.totalMem - mem.availMem) * 100 / mem.totalMem).toInt() else -1,
            storageFree = fs.availableBytes,
            storageTotal = fs.totalBytes,
            down = down,
            up = up,
        )
    }
}

/** Updates every second, only while the home screen is in front. */
@Composable
fun rememberStats(): Stats {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var stats by remember { mutableStateOf(Stats()) }
    LaunchedEffect(Unit) {
        val reader = StatsReader(context.applicationContext)
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                stats = withContext(Dispatchers.IO) { runCatching { reader.read() }.getOrDefault(stats) }
                delay(1000)
            }
        }
    }
    return stats
}

/** Ticks every second while in front (clock with seconds in the HUD style). */
@Composable
fun rememberNow(): Long {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                now = System.currentTimeMillis()
                delay(1000 - now % 1000)
            }
        }
    }
    return now
}
