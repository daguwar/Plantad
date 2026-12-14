package com.daguwar.planted.domain

import com.daguwar.planted.data.model.Plant
import com.daguwar.planted.data.model.Season
import com.daguwar.planted.data.model.WindowDirection
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.roundToInt

object WateringSchedule {

    fun seasonOf(date: LocalDate): Season = when (date.monthValue) {
        in 3..5 -> Season.SPRING
        in 6..8 -> Season.SUMMER
        in 9..11 -> Season.AUTUMN
        else -> Season.WINTER
    }

    fun seasonFactor(season: Season): Double = when (season) {
        Season.SUMMER -> 0.7
        Season.SPRING -> 0.85
        Season.AUTUMN -> 1.0
        Season.WINTER -> 1.35
    }

    fun effectiveIntervalDays(
        baseIntervalDays: Int,
        direction: WindowDirection,
        date: LocalDate
    ): Int {
        val factor = seasonFactor(seasonOf(date)) * direction.sunExposure
        return max(1, (baseIntervalDays * factor).roundToInt())
    }

    fun toLocalDate(epochMillis: Long): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()

    fun nextWateringDue(plant: Plant, date: LocalDate = LocalDate.now()): LocalDate =
        toLocalDate(plant.lastWatered).plusDays(
            effectiveIntervalDays(plant.wateringIntervalDays, plant.windowDirection, date).toLong()
        )

    fun isWateringDue(plant: Plant, date: LocalDate = LocalDate.now()): Boolean =
        !date.isBefore(nextWateringDue(plant, date))

    fun daysUntilWateringDue(plant: Plant, date: LocalDate = LocalDate.now()): Long =
        java.time.temporal.ChronoUnit.DAYS.between(date, nextWateringDue(plant, date))

    fun nextRepotDue(plant: Plant): LocalDate =
        toLocalDate(plant.lastRepotted).plusMonths(plant.repotIntervalMonths.toLong())

    fun isRepotDue(plant: Plant, date: LocalDate = LocalDate.now()): Boolean =
        plant.repotIntervalMonths > 0 && !date.isBefore(nextRepotDue(plant))
}
