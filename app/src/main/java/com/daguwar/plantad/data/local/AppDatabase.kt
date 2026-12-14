package com.daguwar.plantad.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.daguwar.plantad.data.model.CareInfo
import com.daguwar.plantad.data.model.Plant

@Database(entities = [Plant::class, CareInfo::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun plantDao(): PlantDao
    abstract fun careInfoDao(): CareInfoDao
}
