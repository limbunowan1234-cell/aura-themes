package com.darjeelingwebstudio.aura.themes.launcher

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateListOf

const val WIDGET_HOST_ID = 0xAD01

/** Heights the user can cycle through in Edit widgets. */
val WIDGET_HEIGHTS_DP = listOf(110, 180, 260, 360)

data class PlacedWidget(val id: Int, val heightDp: Int)

object WidgetCodec {
    fun encode(list: List<PlacedWidget>) = list.joinToString(",") { "${it.id}:${it.heightDp}" }
    fun decode(raw: String?): List<PlacedWidget> = raw.orEmpty().split(",").mapNotNull { part ->
        val bits = part.split(":")
        val id = bits.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
        PlacedWidget(id, bits.getOrNull(1)?.toIntOrNull() ?: WIDGET_HEIGHTS_DP[1])
    }.distinctBy { it.id }

    fun nextHeight(current: Int) = WIDGET_HEIGHTS_DP.firstOrNull { it > current } ?: WIDGET_HEIGHTS_DP.first()

    /** Starting height for a new widget, from what the widget asks for. */
    fun defaultHeight(minHeightDp: Int) = WIDGET_HEIGHTS_DP.firstOrNull { it >= minHeightDp } ?: WIDGET_HEIGHTS_DP.last()
}

/**
 * Hosts any app's home-screen widget, the same way pro launchers do (AppWidgetHost).
 * Adding one may show Android's "Allow Launcher AD to create widgets?" dialog once,
 * then the widget's own setup screen if it has one.
 */
class WidgetController(private val activity: ComponentActivity) {
    val host: AppWidgetHost = SwipeHost(activity.applicationContext, WIDGET_HOST_ID)
    val manager: AppWidgetManager = AppWidgetManager.getInstance(activity)
    private val sp = activity.getSharedPreferences("launcher_ad", Context.MODE_PRIVATE)
    val placed = mutableStateListOf<PlacedWidget>().apply {
        addAll(WidgetCodec.decode(sp.getString("widgets", null)).filter { manager.getAppWidgetInfo(it.id) != null })
    }

    private var pendingId = 0
    private var pendingInfo: AppWidgetProviderInfo? = null

    private val bindRequest = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val info = pendingInfo
        if (r.resultCode == Activity.RESULT_OK && info != null) configureOrFinish(pendingId, info) else cancelPending()
    }

    fun providers(): List<AppWidgetProviderInfo> {
        val la = activity.getSystemService(LauncherApps::class.java)
        return la.profiles.flatMap { manager.getInstalledProvidersForProfile(it) }
            .filter { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 }
    }

    fun add(info: AppWidgetProviderInfo) {
        val id = host.allocateAppWidgetId()
        pendingId = id
        pendingInfo = info
        if (manager.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null)) {
            configureOrFinish(id, info)
        } else {
            bindRequest.launch(
                Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile),
            )
        }
    }

    private fun configureOrFinish(id: Int, info: AppWidgetProviderInfo) {
        val optional = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0
        if (info.configure != null && !optional) {
            try {
                host.startAppWidgetConfigureActivityForResult(activity, id, 0, REQUEST_CONFIGURE, null)
                return
            } catch (e: Exception) {
                // Some widgets' setup screens can't be opened by launchers; place it anyway.
            }
        }
        finishAdd(id)
    }

    /** Called from the activity's onActivityResult for the widget's own setup screen. */
    fun onConfigureResult(resultCode: Int) {
        if (resultCode == Activity.RESULT_OK) finishAdd(pendingId) else cancelPending()
    }

    private fun finishAdd(id: Int) {
        val info = manager.getAppWidgetInfo(id) ?: return cancelPending()
        val minH = (info.minHeight / activity.resources.displayMetrics.density).toInt()
        placed.add(PlacedWidget(id, WidgetCodec.defaultHeight(minH)))
        save()
        pendingInfo = null
    }

    private fun cancelPending() {
        if (pendingId != 0) host.deleteAppWidgetId(pendingId)
        pendingId = 0
        pendingInfo = null
    }

    fun remove(id: Int) {
        host.deleteAppWidgetId(id)
        placed.removeAll { it.id == id }
        save()
    }

    fun resize(id: Int) {
        val i = placed.indexOfFirst { it.id == id }
        if (i >= 0) placed[i] = placed[i].copy(heightDp = WidgetCodec.nextHeight(placed[i].heightDp))
        save()
    }

    /** Move a widget left (-1) or right (+1) in the stack. */
    fun move(id: Int, delta: Int) {
        val i = placed.indexOfFirst { it.id == id }
        val j = i + delta
        if (i >= 0 && j in placed.indices) { val w = placed.removeAt(i); placed.add(j, w); save() }
    }

    fun createView(context: Context, id: Int): AppWidgetHostView? {
        val info = manager.getAppWidgetInfo(id) ?: return null
        return host.createView(context, id, info)
    }

    /** Tell the widget how big it is, so it picks the right layout. */
    private val reported = mutableMapOf<Int, Pair<Int, Int>>()

    /** Tells the widget its size; only when it actually changed. */
    fun reportSize(view: AppWidgetHostView, widthDp: Float, heightDp: Float) {
        val size = widthDp.toInt() to heightDp.toInt()
        if (reported[view.appWidgetId] == size) return
        reported[view.appWidgetId] = size
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            view.updateAppWidgetSize(Bundle(), listOf(SizeF(widthDp, heightDp)))
        } else {
            @Suppress("DEPRECATION")
            view.updateAppWidgetSize(null, widthDp.toInt(), heightDp.toInt(), widthDp.toInt(), heightDp.toInt())
        }
    }

    private fun save() = sp.edit().putString("widgets", WidgetCodec.encode(placed)).apply()

    companion object {
        const val REQUEST_CONFIGURE = 0xAD02
    }
}

/** Creates [SwipeHostView]s so a sideways swipe over any widget slides the widget stack. */
private class SwipeHost(context: Context, id: Int) : AppWidgetHost(context, id) {
    override fun onCreateView(context: Context, appWidgetId: Int, appWidget: AppWidgetProviderInfo?): AppWidgetHostView =
        SwipeHostView(context)
}

/**
 * Widgets are full of clickable views that would swallow the swipe. Like Launcher3, this
 * view intercepts a clearly horizontal drag and reports it; taps still reach the widget.
 */
class SwipeHostView(context: Context) : AppWidgetHostView(context) {
    var onSwipe: ((Int) -> Unit)? = null
    private val slop = android.view.ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var swiping = false

    override fun onInterceptTouchEvent(ev: android.view.MotionEvent): Boolean {
        when (ev.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> { downX = ev.x; downY = ev.y; swiping = false }
            android.view.MotionEvent.ACTION_MOVE -> {
                val dx = ev.x - downX
                val dy = ev.y - downY
                if (kotlin.math.abs(dx) > slop * 2 && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.5f) {
                    swiping = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
            }
        }
        return false
    }

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(ev: android.view.MotionEvent): Boolean {
        if (!swiping) return super.onTouchEvent(ev)
        if (ev.actionMasked == android.view.MotionEvent.ACTION_UP) {
            val dx = ev.x - downX
            if (kotlin.math.abs(dx) > slop * 4) onSwipe?.invoke(if (dx < 0) 1 else -1)
            swiping = false
        } else if (ev.actionMasked == android.view.MotionEvent.ACTION_CANCEL) {
            swiping = false
        }
        return true
    }
}
