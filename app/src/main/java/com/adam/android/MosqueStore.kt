package com.adam.android

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object MosqueStore {

    private const val PREFS = "adam"
    const val KEY_PREFIX = "custom_mosques_"
    private const val KEY_SHARED = "mosques_shared_json"
    private val API_URLS = listOf(
        "https://adamstats.freemilk.app/api/mosques",
        "https://adamstats-brrk--preview.freemilk.app/api/mosques"
    )

    private fun key(cityId: String) = KEY_PREFIX + cityId

    fun refresh(context: Context): Boolean {
        for (base in API_URLS) {
            val ok = runCatching {
                val connection = URL(base).openConnection() as HttpURLConnection
                connection.connectTimeout = 8000
                connection.readTimeout = 8000
                val text = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()
                val array = JSONObject(text).optJSONArray("mosques") ?: return@runCatching false
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(KEY_SHARED, array.toString())
                    .apply()
                true
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    fun submit(context: Context, city: String, name: String, address: String) {
        for (base in API_URLS) {
            val ok = runCatching {
                val connection = URL(base).openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.connectTimeout = 8000
                connection.readTimeout = 8000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                val body = JSONObject().apply {
                    put("city", city)
                    put("name", name)
                    put("address", address)
                }.toString()
                OutputStreamWriter(connection.outputStream, "UTF-8").use { it.write(body) }
                val code = connection.responseCode
                connection.disconnect()
                code in 200..299
            }.getOrDefault(false)
            if (ok) return
        }
    }

    private fun shared(context: Context): List<CentralMosque> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SHARED, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                CentralMosque(
                    name = item.optString("name"),
                    address = item.optString("address"),
                    city = item.optString("city")
                )
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun builtIn(context: Context, cityId: String): List<CentralMosque> =
        QiblaInfo.mosques(cityId)

    fun custom(context: Context, cityId: String): List<CentralMosque> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key(cityId), null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                CentralMosque(
                    name = item.optString("name"),
                    address = item.optString("address"),
                    city = item.optString("city")
                )
            }.filter { it.name.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun add(context: Context, cityId: String, city: String, name: String, address: String) {
        val current = custom(context, cityId).toMutableList()
        current.add(CentralMosque(name = name, address = address, city = city))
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
                put("city", mosque.city)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(key(cityId), array.toString())
            .apply()
    }

    fun all(context: Context, cityId: String): List<CentralMosque> {
        val result = QiblaInfo.mosques(cityId).toMutableList()
        (shared(context) + custom(context, cityId)).forEach { item ->
            if (result.none { it.name == item.name && it.address == item.address }) {
                result.add(item)
            }
        }
        return result
    }

    fun sortedForPicker(mosques: List<CentralMosque>, cityName: String): List<CentralMosque> =
        mosques.sortedWith(
            compareBy<CentralMosque>(
                { it.city.ifBlank { cityName }.lowercase() },
                { it.name.lowercase() }
            )
        )
}
