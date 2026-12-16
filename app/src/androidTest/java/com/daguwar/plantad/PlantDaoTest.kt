package com.daguwar.plantad

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.daguwar.plantad.data.local.AppDatabase
import com.daguwar.plantad.data.model.Plant
import com.daguwar.plantad.data.model.WindowDirection
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlantDaoTest {

    private lateinit var db: AppDatabase

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    private fun samplePlant(name: String = "Monstera") = Plant(
        name = name,
        species = "Monstera deliciosa",
        room = "Living room",
        windowDirection = WindowDirection.S,
        wateringIntervalDays = 7,
        lastWatered = 0L,
        repotIntervalMonths = 12,
        lastRepotted = 0L
    )

    @Test
    fun insertAndGetById() = runTest {
        val id = db.plantDao().insert(samplePlant())
        val loaded = db.plantDao().getById(id)
        assertEquals("Monstera", loaded?.name)
        assertEquals("Monstera deliciosa", loaded?.species)
        assertEquals(WindowDirection.S, loaded?.windowDirection)
    }

    @Test
    fun getAllReturnsPlantsOrderedByName() = runTest {
        db.plantDao().insert(samplePlant("Zea"))
        db.plantDao().insert(samplePlant("Aloe"))
        val names = db.plantDao().getAll().map { it.name }
        assertEquals(listOf("Aloe", "Zea"), names)
    }

    @Test
    fun updateChangesFields() = runTest {
        val id = db.plantDao().insert(samplePlant())
        val plant = db.plantDao().getById(id)!!
        db.plantDao().update(plant.copy(wateringIntervalDays = 3, photoFileName = "1.jpg"))
        val updated = db.plantDao().getById(id)
        assertEquals(3, updated?.wateringIntervalDays)
        assertEquals("1.jpg", updated?.photoFileName)
    }

    @Test
    fun deleteRemovesPlant() = runTest {
        val id = db.plantDao().insert(samplePlant())
        val plant = db.plantDao().getById(id)!!
        db.plantDao().delete(plant)
        assertNull(db.plantDao().getById(id))
    }
}
