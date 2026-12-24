package com.adam.android

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import org.json.JSONArray
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class AdamWidgetSmallProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id -> updateWidget(context, appWidgetManager, id) }
    }

    companion object {

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, AdamWidgetSmallProvider::class.java))
            ids.forEach { id -> updateWidget(context, manager, id) }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_adam_small)
            val next = nextPrayer(context.getSharedPreferences("adam", Context.MODE_PRIVATE))
            if (next != null) {
                views.setTextViewText(R.id.widget_small_prayer, next.name)
                views.setTextViewText(R.id.widget_small_time, next.timeText)
                views.setViewVisibility(R.id.widget_small_countdown, View.VISIBLE)
                views.setChronometer(R.id.widget_small_countdown, next.millis, null, true)
                views.setChronometerCountDown(R.id.widget_small_countdown, true)
            } else {
                views.setTextViewText(R.id.widget_small_prayer, "Время намаза")
                views.setTextViewText(R.id.widget_small_time, "Откройте приложение")
                views.setViewVisibility(R.id.widget_small_countdown, View.GONE)
            }

            val launch = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_small_root, launch)
            manager.updateAppWidget(widgetId, views)
        }

        private data class NextPrayer(val name: String, val timeText: String, val millis: Long)

        private fun nextPrayer(prefs: android.content.SharedPreferences): NextPrayer? {
            val raw = prefs.getString("prayer_schedule_json", null) ?: return null
            return runCatching {
                val array = JSONArray(raw)
                val now = System.currentTimeMillis()
                val formatter = DateTimeFormatter.ofPattern("HH:mm")
                var best: NextPrayer? = null
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val time = item.optLong("time")
                    val name = item.optString("name")
                    if (time <= now || name.isBlank()) continue
                    if (best == null || time < best.millis) {
                        val text = Instant.ofEpochMilli(time)
                            .atZone(ZoneId.systemDefault())
                            .format(formatter)
                        best = NextPrayer(name, text, time)
                    }
                }
                best
            }.getOrNull()
        }
    }
}
