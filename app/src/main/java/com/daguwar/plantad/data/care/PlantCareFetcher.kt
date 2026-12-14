package com.daguwar.plantad.data.care

import com.daguwar.plantad.data.local.CareInfoDao
import com.daguwar.plantad.data.model.CareInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class PlantCareFetcher(
    private val apiKey: String,
    private val careInfoDao: CareInfoDao
) {
    suspend fun fetchCare(species: String): CareInfo? {
        val key = species.trim().lowercase()
        if (key.isEmpty()) return null
        careInfoDao.getBySpecies(key)?.let { return it }
        if (apiKey.isBlank()) return null
        return withContext(Dispatchers.IO) {
            try {
                val plantId = searchPlantId(species.trim()) ?: return@withContext null
                val details = getJson("https://perenual.com/api/v2/species/details/$plantId?key=$apiKey")
                val sunlightJson = details.optJSONArray("sunlight")
                val sunlight = if (sunlightJson != null) {
                    (0 until sunlightJson.length()).joinToString(", ") { sunlightJson.getString(it) }
                } else {
                    details.optString("sunlight", "")
                }
                val careInfo = CareInfo(
                    species = key,
                    watering = details.optString("watering", ""),
                    sunlight = sunlight,
                    fetchedAt = System.currentTimeMillis()
                )
                careInfoDao.upsert(careInfo)
                careInfo
            } catch (e: Exception) {
                null
            }
        }
    }

    private fun searchPlantId(query: String): Int? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val json = getJson("https://perenual.com/api/v2/species-list?key=$apiKey&q=$encoded")
        val data = json.optJSONArray("data") ?: return null
        if (data.length() == 0) return null
        return data.getJSONObject(0).optInt("id", -1).takeIf { it > 0 }
    }

    private fun getJson(urlString: String): JSONObject {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
        }
        connection.inputStream.use { input ->
            return JSONObject(input.bufferedReader().readText())
        }
    }
}
