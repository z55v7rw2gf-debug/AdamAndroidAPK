package com.adam.android

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object MosqueStore {

    private const val PREFS = "adam"
    const val KEY_PREFIX = "custom_mosques_"

    private fun key(cityId: String) = KEY_PREFIX + cityId

    fun custom(context: Context, cityId: String): List<CentralMosque> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key(cityId), null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                CentralMosque(
                    name = item.optString("name"),
                    address = item.optString("address")
                )
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun add(context: Context, cityId: String, name: String, address: String) {
        val current = custom(context, cityId).toMutableList()
        current.add(CentralMosque(name = name, address = address))
        save(context, cityId, current)
    }

    fun remove(context: Context, cityId: String, mosque: CentralMosque) {
        val current = custom(context, cityId).toMutableList()
        current.remove(mosque)
        save(context, cityId, current)
    }

    private fun save(context: Context, cityId: String, mosques: List<CentralMosque>) {
        val array = JSONArray()
        mosques.forEach { mosque ->
            array.put(JSONObject().apply {
                put("name", mosque.name)
                put("address", mosque.address)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(key(cityId), array.toString())
            .apply()
    }
}
