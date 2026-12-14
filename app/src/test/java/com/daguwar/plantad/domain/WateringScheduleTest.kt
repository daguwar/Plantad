package com.daguwar.plantad.domain

import com.daguwar.plantad.data.model.Plant
import com.daguwar.plantad.data.model.Season
import com.daguwar.plantad.data.model.WindowDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WateringScheduleTest {

    private fun plant(
        intervalDays: Int = 7,
        direction: WindowDirection = WindowDirection.N,
        lastWatered: LocalDate = LocalDate.of(2025, 1, 1),
        repotMonths: Int = 12,
        lastRepotted: LocalDate = LocalDate.of(2025, 1, 1)
    ): Plant {
        val zone = java.time.ZoneId.systemDefault()
        return Plant(
            id = 1,
            name = "Test",
            species = "",
            room = "",
            windowDirection = direction,
            wateringIntervalDays = intervalDays,
            lastWatered = lastWatered.atStartOfDay(zone).toInstant().toEpochMilli(),
            repotIntervalMonths = repotMonths,
            lastRepotted = lastRepotted.atStartOfDay(zone).toInstant().toEpochMilli()
        )
    }

    @Test
    fun `season boundaries are correct`() {
        assertEquals(Season.WINTER, WateringSchedule.seasonOf(LocalDate.of(2025, 1, 15)))
        assertEquals(Season.WINTER, WateringSchedule.seasonOf(LocalDate.of(2025, 2, 28)))
        assertEquals(Season.SPRING, WateringSchedule.seasonOf(LocalDate.of(2025, 3, 1)))
        assertEquals(Season.SUMMER, WateringSchedule.seasonOf(LocalDate.of(2025, 6, 21)))
        assertEquals(Season.AUTUMN, WateringSchedule.seasonOf(LocalDate.of(2025, 9, 22)))
        assertEquals(Season.WINTER, WateringSchedule.seasonOf(LocalDate.of(2025, 12, 31)))
    }

    @Test
    fun `south facing summer waters more often than north facing winter`() {
        val summer = LocalDate.of(2025, 7, 15)
        val winter = LocalDate.of(2025, 1, 15)
        val southSummer = WateringSchedule.effectiveIntervalDays(7, WindowDirection.S, summer)
        val northWinter = WateringSchedule.effectiveIntervalDays(7, WindowDirection.N, winter)
        assertTrue(southSummer < northWinter)
        assertEquals(6, southSummer)
        assertEquals(8, northWinter)
    }

    @Test
    fun `effective interval never drops below one day`() {
        val summer = LocalDate.of(2025, 7, 15)
        assertEquals(1, WateringSchedule.effectiveIntervalDays(1, WindowDirection.S, summer))
    }

    @Test
    fun `watering due date accounts for season and direction`() {
        val p = plant(intervalDays = 10, direction = WindowDirection.S, lastWatered = LocalDate.of(2025, 7, 1))
        val summerDue = WateringSchedule.nextWateringDue(p, LocalDate.of(2025, 7, 1))
        assertEquals(LocalDate.of(2025, 7, 1).plusDays(9), summerDue)
        assertTrue(WateringSchedule.isWateringDue(p, LocalDate.of(2025, 7, 10)))
        assertFalse(WateringSchedule.isWateringDue(p, LocalDate.of(2025, 7, 9)))
    }

    @Test
    fun `repot due after configured months`() {
        val p = plant(repotMonths = 12, lastRepotted = LocalDate.of(2024, 6, 1))
        assertFalse(WateringSchedule.isRepotDue(p, LocalDate.of(2025, 5, 31)))
        assertTrue(WateringSchedule.isRepotDue(p, LocalDate.of(2025, 6, 1)))
    }

    @Test
    fun `repot disabled when interval is zero`() {
        val p = plant(repotMonths = 0, lastRepotted = LocalDate.of(2020, 1, 1))
        assertFalse(WateringSchedule.isRepotDue(p, LocalDate.of(2025, 6, 1)))
    }
}
