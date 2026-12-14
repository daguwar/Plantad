package com.daguwar.plantad.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "care_info")
data class CareInfo(
    @PrimaryKey val species: String,
    val watering: String,
    val sunlight: String,
    val fetchedAt: Long
)
