package com.adam.android

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class AdamTasbihWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id -> updateWidget(context, appWidgetManager, id) }
    }

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ACTION_INCREMENT) {
            increment(context)
            updateAll(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {

        const val ACTION_INCREMENT = "com.adam.android.TASBIH_WIDGET_INCREMENT"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, AdamTasbihWidgetProvider::class.java))
            ids.forEach { id -> updateWidget(context, manager, id) }
        }

        private fun increment(context: Context) {
            val prefs = context.getSharedPreferences("adam", Context.MODE_PRIVATE)
            val goal = prefs.getInt("tasbih_goal", 33)
            val count = prefs.getInt("tasbih_count", 0)
            val next = if (goal == 100) {
                if (count + 1 >= 100) 0 else count + 1
            } else {
                count + 1
            }
            prefs.edit().putInt("tasbih_count", next).apply()
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val prefs = context.getSharedPreferences("adam", Context.MODE_PRIVATE)
            val goal = prefs.getInt("tasbih_goal", 33)
            val count = prefs.getInt("tasbih_count", 0)
            val views = RemoteViews(context.packageName, R.layout.widget_adam_tasbih)

            val phrases = listOf("Субхана-Ллах", "Альхамдулиллях", "Аллаху Акбар")
            val chain = goal == 100
            val chainIndex = when {
                count < 33 -> 0
                count < 66 -> 1
                else -> 2
            }
            val phrase = if (chain) {
                listOf("Субхана-Ллах", "Альхамдулиллях", "Аллаху Акбар")[chainIndex]
            } else {
                phrases[(count / 33) % phrases.size]
            }
            val shown = if (chain) {
                count - when (chainIndex) {
                    0 -> 0
                    1 -> 33
                    else -> 66
                }
            } else {
                count
            }
            views.setTextViewText(R.id.widget_tasbih_phrase, phrase)
            views.setTextViewText(R.id.widget_tasbih_count, shown.toString())

            val increment = PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, AdamTasbihWidgetProvider::class.java).apply {
                    action = ACTION_INCREMENT
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_tasbih_root, increment)
            manager.updateAppWidget(widgetId, views)
        }
    }
}
