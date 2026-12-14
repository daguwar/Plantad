package com.daguwar.planted.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.daguwar.planted.data.model.CareInfo
import com.daguwar.planted.data.model.Plant

@Database(entities = [Plant::class, CareInfo::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun plantDao(): PlantDao
    abstract fun careInfoDao(): CareInfoDao
}
