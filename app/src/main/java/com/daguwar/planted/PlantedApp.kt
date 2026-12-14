package com.daguwar.planted

import android.app.Application
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.daguwar.planted.data.care.PlantCareFetcher
import com.daguwar.planted.data.local.AppDatabase
import com.daguwar.planted.data.photo.PhotoStore
import com.daguwar.planted.data.repository.BackupRepository
import com.daguwar.planted.data.repository.PlantRepository
import com.daguwar.planted.data.repository.SafBackupRepository
import com.daguwar.planted.data.repository.PlantRepository
import com.daguwar.planted.worker.WateringReminderWorker
import java.util.concurrent.TimeUnit

class PlantedApp : Application() {

    val database: AppDatabase by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "planted.db")
            .addMigrations(MIGRATION_1_2)
            .build()
    }

    val plantRepository: PlantRepository by lazy {
        PlantRepository(
            database.plantDao(),
            PlantCareFetcher(BuildConfig.PERENUAL_API_KEY, database.careInfoDao())
        )
    }

    val backupRepository: BackupRepository by lazy {
        BackupRepository(this, database.plantDao(), database.careInfoDao())
    }

    val photoStore: PhotoStore by lazy {
        PhotoStore(this)
    }

    val safBackupRepository: SafBackupRepository by lazy {
        SafBackupRepository(this, backupRepository, plantRepository, photoStore)
    }

    companion object {
        val MIGRATION_1_2 = Migration(1, 2) { database ->
            database.execSQL("ALTER TABLE plants ADD COLUMN photoFileName TEXT")
        }
    }

    override fun onCreate() {
        super.onCreate()
        val request = PeriodicWorkRequestBuilder<WateringReminderWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            WateringReminderWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
