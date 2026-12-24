package com.adam.android

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object MosqueStore {

    private const val PREFS = "adam"
    const val KEY_PREFIX = "custom_mosques_"
    private const val KEY_REMOTE = "mosques_remote_json"
    private const val REMOTE_URL =
        "https://raw.githubusercontent.com/z55v7rw2gf-debug/AdamAndroidAPK/main/mosques.json"

    private fun key(cityId: String) = KEY_PREFIX + cityId

    fun refresh(context: Context): Boolean {
        return runCatching {
            val connection = URL(REMOTE_URL).openConnection() as HttpURLConnection
            connection.connectTimeout = 8000
            connection.readTimeout = 8000
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()
            JSONObject(text)
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_REMOTE, text)
                .apply()
            true
        }.getOrDefault(false)
    }

    private fun remote(context: Context, cityId: String): List<CentralMosque> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_REMOTE, null) ?: return emptyList()
        return runCatching {
            val array = JSONObject(raw).optJSONArray(cityId) ?: return emptyList()
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                CentralMosque(
                    name = item.optString("name"),
                    address = item.optString("address")
                )
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun builtIn(context: Context, cityId: String): List<CentralMosque> {
        val result = QiblaInfo.mosques(cityId).toMutableList()
        remote(context, cityId).forEach { item ->
            if (result.none { it.name == item.name && it.address == item.address }) {
                result.add(item)
            }
        }
        return result
    }

    fun all(context: Context, cityId: String): List<CentralMosque> =
        builtIn(context, cityId) + custom(context, cityId)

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
