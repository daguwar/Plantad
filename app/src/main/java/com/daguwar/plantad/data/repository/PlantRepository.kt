package com.daguwar.plantad.data.repository

import com.daguwar.plantad.data.care.PlantCareFetcher
import com.daguwar.plantad.data.local.PlantDao
import com.daguwar.plantad.data.model.CareInfo
import com.daguwar.plantad.data.model.Plant
import com.daguwar.plantad.domain.WateringSchedule
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class PlantRepository(
    private val plantDao: PlantDao,
    private val careFetcher: PlantCareFetcher
) {
    fun observePlants(): Flow<List<Plant>> = plantDao.observeAll()

    fun observePlant(id: Long): Flow<Plant?> = plantDao.observeById(id)

    suspend fun getPlant(id: Long): Plant? = plantDao.getById(id)

    suspend fun getAllPlants(): List<Plant> = plantDao.getAll()

    suspend fun setPhotoFileName(id: Long, fileName: String) {
        plantDao.getById(id)?.let { plantDao.update(it.copy(photoFileName = fileName)) }
    }

    suspend fun addPlant(plant: Plant): Long = plantDao.insert(plant)

    suspend fun updatePlant(plant: Plant) = plantDao.update(plant)

    suspend fun deletePlant(plant: Plant) = plantDao.delete(plant)

    suspend fun waterNow(plant: Plant, whenMillis: Long = System.currentTimeMillis()) {
        plantDao.update(plant.copy(lastWatered = whenMillis))
    }

    suspend fun repotNow(plant: Plant, whenMillis: Long = System.currentTimeMillis()) {
        plantDao.update(plant.copy(lastRepotted = whenMillis))
    }

    suspend fun fetchCareInfo(species: String): CareInfo? = careFetcher.fetchCare(species)

    suspend fun plantsDueForWatering(date: LocalDate = LocalDate.now()): List<Plant> =
        plantDao.getAll().filter { WateringSchedule.isWateringDue(it, date) }
}
