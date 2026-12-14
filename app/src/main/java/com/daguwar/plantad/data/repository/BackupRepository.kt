package com.daguwar.plantad.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.daguwar.plantad.data.local.CareInfoDao
import com.daguwar.plantad.data.local.PlantDao
import com.daguwar.plantad.data.model.Plant
import com.daguwar.plantad.data.model.WindowDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupRepository(
    private val context: Context,
    private val plantDao: PlantDao,
    private val careInfoDao: CareInfoDao
) {
    suspend fun exportJson(): File = withContext(Dispatchers.IO) {
        val plants = plantDao.getAll()
        val plantsArray = JSONArray()
        plants.forEach { plant ->
            plantsArray.put(
                JSONObject()
                    .put("name", plant.name)
                    .put("species", plant.species)
                    .put("room", plant.room)
                    .put("windowDirection", plant.windowDirection.name)
                    .put("wateringIntervalDays", plant.wateringIntervalDays)
                    .put("lastWatered", plant.lastWatered)
                    .put("repotIntervalMonths", plant.repotIntervalMonths)
                    .put("lastRepotted", plant.lastRepotted)
                    .put("careNote", plant.careNote)
                    .put("photoFileName", plant.photoFileName ?: JSONObject.NULL)
            )
        }
        val root = JSONObject()
            .put("app", "Plantad")
            .put("formatVersion", 1)
            .put("exportedAt", System.currentTimeMillis())
            .put("plants", plantsArray)
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val file = File(context.cacheDir, "plantad-backup-$stamp.json")
        file.writeText(root.toString(2))
        file
    }

    fun shareIntent(file: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "com.daguwar.plantad.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    suspend fun importJson(uri: Uri): List<Pair<String, Long>> = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
            ?: return@withContext emptyList()
        val root = JSONObject(text)
        val plantsArray = root.optJSONArray("plants") ?: return@withContext emptyList()
        val imported = mutableListOf<Pair<String, Long>>()
        for (i in 0 until plantsArray.length()) {
            val obj = plantsArray.getJSONObject(i)
            val plant = Plant(
                name = obj.getString("name"),
                species = obj.optString("species", ""),
                room = obj.optString("room", ""),
                windowDirection = WindowDirection.fromName(obj.optString("windowDirection", "S")),
                wateringIntervalDays = obj.optInt("wateringIntervalDays", 7),
                lastWatered = obj.optLong("lastWatered", System.currentTimeMillis()),
                repotIntervalMonths = obj.optInt("repotIntervalMonths", 12),
                lastRepotted = obj.optLong("lastRepotted", System.currentTimeMillis()),
                careNote = obj.optString("careNote", "")
            )
            val newId = plantDao.insert(plant)
            imported += plant.name to newId
        }
        imported
    }
}
