package com.adam.android

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import org.json.JSONArray
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class AdamWidgetProvider : AppWidgetProvider() {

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
            val name = ComponentName(context, AdamWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(name)
            ids.forEach { id -> updateWidget(context, manager, id) }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_adam)

            val prefs = context.getSharedPreferences("adam", Context.MODE_PRIVATE)
            val city = prefs.getString("city_name", "")
            if (city.isNullOrBlank()) {
                views.setTextViewText(R.id.widget_city, "")
            } else {
                views.setTextViewText(R.id.widget_city, city)
            }

            val next = nextPrayer(prefs)
            if (next != null) {
                views.setTextViewText(R.id.widget_prayer_name, next.first)
                views.setTextViewText(R.id.widget_prayer_time, next.second)
            } else {
                views.setTextViewText(R.id.widget_prayer_name, "Откройте приложение")
                views.setTextViewText(R.id.widget_prayer_time, "чтобы обновить время намаза")
            }

            val hadiths = loadHadiths(context)
            if (hadiths.isNotEmpty()) {
                val index = (LocalDate.now().dayOfYear - 1).mod(hadiths.size)
                views.setTextViewText(R.id.widget_hadith, hadiths[index])
            } else {
                views.setTextViewText(R.id.widget_hadith, "Хадисы пока не загружены")
            }

            val launch = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, launch)
            manager.updateAppWidget(widgetId, views)
        }

        private fun nextPrayer(prefs: android.content.SharedPreferences): Pair<String, String>? {
            val raw = prefs.getString("prayer_schedule_json", null) ?: return null
            return runCatching {
                val array = JSONArray(raw)
                val now = System.currentTimeMillis()
                val formatter = DateTimeFormatter.ofPattern("HH:mm")
                var best: Pair<Long, Pair<String, String>>? = null
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val time = item.optLong("time")
                    val name = item.optString("name")
                    if (time <= now || name.isBlank()) continue
                    if (best == null || time < best!!.first) {
                        val text = Instant.ofEpochMilli(time)
                            .atZone(ZoneId.systemDefault())
                            .format(formatter)
                        best = time to (name to text)
                    }
                }
                best?.second
            }.getOrNull()
        }

        private fun loadHadiths(context: Context): List<String> {
            return runCatching {
                val text = context.assets.open("bukhari_hadiths.json")
                    .bufferedReader()
                    .use { it.readText() }
                val array = JSONArray(text)
                List(array.length()) { array.getString(it) }
            }.getOrDefault(emptyList())
        }
    }
}
