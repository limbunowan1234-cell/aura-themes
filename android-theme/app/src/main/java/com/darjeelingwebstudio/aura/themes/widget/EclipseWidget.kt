package com.darjeelingwebstudio.aura.themes.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.widget.RemoteViews
import com.darjeelingwebstudio.aura.themes.MainActivity
import com.darjeelingwebstudio.aura.themes.R
import java.util.Calendar

/**
 * Home-screen widget: time and date tick live (TextClock); battery and greeting
 * refresh with the widget's 30-minute update and whenever the app is opened.
 */
class EclipseWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = build(context)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    companion object {
        fun greeting(hour: Int) = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Have a good evening"
            else -> "Good night"
        }

        private fun build(context: Context): RemoteViews {
            val battery = (context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager)
                .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                .takeIf { it in 0..100 }
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return RemoteViews(context.packageName, R.layout.widget_eclipse).apply {
                setTextViewText(R.id.widget_battery, battery?.let { "Battery $it%" } ?: "")
                setProgressBar(R.id.widget_bar, 100, battery ?: 0, false)
                setTextViewText(R.id.widget_greeting, greeting(hour))
                setOnClickPendingIntent(R.id.widget_root, open)
            }
        }

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, EclipseWidget::class.java))
            if (ids.isNotEmpty()) {
                val views = build(context)
                ids.forEach { manager.updateAppWidget(it, views) }
            }
        }

        /** Asks the current launcher to add the widget. Returns false if the launcher can't. */
        fun requestPin(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            return manager.requestPinAppWidget(ComponentName(context, EclipseWidget::class.java), null, null)
        }
    }
}
