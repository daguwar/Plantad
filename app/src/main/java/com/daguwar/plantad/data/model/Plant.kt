package com.daguwar.plantad.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "plants")
data class Plant(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val species: String,
    val room: String,
    val windowDirection: WindowDirection,
    val wateringIntervalDays: Int,
    val lastWatered: Long,
    val repotIntervalMonths: Int,
    val lastRepotted: Long,
    val careNote: String = "",
    val photoFileName: String? = null
)
