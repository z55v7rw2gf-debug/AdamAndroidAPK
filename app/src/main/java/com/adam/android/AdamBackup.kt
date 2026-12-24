package com.adam.android

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object AdamBackup {

    private const val PREFS = "adam"
    private const val APP_MARK = "yahya"

    private val boolKeys = listOf(
        "prayer_notifications",
        "adhan_enabled",
        "dua_after_adhan",
        "friday_kahf",
        "holiday_notifications",
        "fasting_reminders"
    )

    private val intKeys = listOf("tasbih_goal", "tasbih_count")

    fun exportJson(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val root = JSONObject()
        root.put("app", APP_MARK)
        root.put("version", 1)
        root.put("exported_at", System.currentTimeMillis())

        prefs.getString("city", null)?.let { root.put("city", it) }
        root.put("qibla_offset", prefs.getFloat("qibla_offset", 0f).toDouble())

        boolKeys.forEach { key ->
            if (prefs.contains(key)) root.put(key, prefs.getBoolean(key, false))
        }
        intKeys.forEach { key ->
            if (prefs.contains(key)) root.put(key, prefs.getInt(key, 0))
        }

        root.put("favorite_hadiths", JSONArray(prefs.getStringSet("favorite_hadiths", emptySet())?.toList().orEmpty()))
        root.put("favorite_duas", JSONArray(prefs.getStringSet("favorite_duas", emptySet())?.toList().orEmpty()))

        val mosques = JSONObject()
        val customMosques = JSONObject()
        prefs.all.forEach { (key, value) ->
            if (key.startsWith("mosque_") && value is Int) mosques.put(key, value)
            if (key.startsWith(MosqueStore.KEY_PREFIX) && value is String) {
                customMosques.put(key.removePrefix(MosqueStore.KEY_PREFIX), value)
            }
        }
        root.put("mosques", mosques)
        root.put("custom_mosques", customMosques)

        return root.toString(2)
    }

    fun importJson(context: Context, text: String): Boolean {
        return runCatching {
            val root = JSONObject(text)
            if (root.optString("app") != APP_MARK) return false
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val editor = prefs.edit()

            root.optString("city").takeIf { it.isNotBlank() }?.let { editor.putString("city", it) }
            if (root.has("qibla_offset")) {
                editor.putFloat("qibla_offset", root.optDouble("qibla_offset", 0.0).toFloat())
            }
            boolKeys.forEach { key ->
                if (root.has(key)) editor.putBoolean(key, root.optBoolean(key, false))
            }
            intKeys.forEach { key ->
                if (root.has(key)) editor.putInt(key, root.optInt(key, 0))
            }
            root.optJSONArray("favorite_hadiths")?.let { array ->
                editor.putStringSet("favorite_hadiths", readStringSet(array))
            }
            root.optJSONArray("favorite_duas")?.let { array ->
                editor.putStringSet("favorite_duas", readStringSet(array))
            }
            root.optJSONObject("mosques")?.let { obj ->
                obj.keys().forEach { key ->
                    if (key.startsWith("mosque_")) editor.putInt(key, obj.optInt(key, 0))
                }
            }
            root.optJSONObject("custom_mosques")?.let { obj ->
                obj.keys().forEach { cityKey ->
                    val raw = obj.optString(cityKey)
                    if (raw.isNotBlank()) {
                        editor.putString(MosqueStore.KEY_PREFIX + cityKey, raw)
                    }
                }
            }
            editor.apply()

            runCatching { PrayerNotifications.reschedule(context) }
            runCatching { AdamWidgetProvider.updateAll(context) }
            runCatching { AdamWidgetSmallProvider.updateAll(context) }
            runCatching { AdamTasbihWidgetProvider.updateAll(context) }
            true
        }.getOrDefault(false)
    }

    private fun readStringSet(array: JSONArray): Set<String> {
        val result = mutableSetOf<String>()
        for (i in 0 until array.length()) {
            val value = array.optString(i)
            if (value.isNotBlank()) result.add(value)
        }
        return result
    }
}
