package com.daguwar.planted.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.daguwar.planted.data.model.CareInfo

@Dao
interface CareInfoDao {
    @Query("SELECT * FROM care_info WHERE species = :speciesKey")
    suspend fun getBySpecies(speciesKey: String): CareInfo?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(careInfo: CareInfo)
}
