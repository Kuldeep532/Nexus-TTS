package com.nexus.nivara.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CycleCalculatorTest {
    @Test
    fun medianOfHandlesOddAndEvenLists() {
        assertEquals(28, CycleCalculator.medianOf(listOf(31, 28, 25)))
        assertEquals(29, CycleCalculator.medianOf(listOf(30, 28)))
        assertNull(CycleCalculator.medianOf(emptyList()))
    }

    @Test
    fun cycleIntervalsIgnoreUnusualGaps() {
        val starts = listOf(
            LocalDate.parse("2026-01-01"),
            LocalDate.parse("2026-01-11"),
            LocalDate.parse("2026-02-08"),
            LocalDate.parse("2026-04-19")
        )
        assertEquals(listOf(28), CycleCalculator.cycleIntervals(starts))
    }

    @Test
    fun forecastUsesRecentMedianAndReturnsCalendarEstimates() {
        val starts = listOf(
            LocalDate.parse("2026-01-01"),
            LocalDate.parse("2026-01-29"),
            LocalDate.parse("2026-02-26")
        )

        val forecast = requireNotNull(CycleCalculator.forecast(starts))
        assertEquals(LocalDate.parse("2026-03-26"), forecast.nextPeriodStart)
        assertEquals(LocalDate.parse("2026-03-12"), forecast.ovulationDate)
        assertEquals(LocalDate.parse("2026-03-07"), forecast.fertileWindowStart)
        assertEquals(LocalDate.parse("2026-03-13"), forecast.fertileWindowEnd)
        assertEquals(28, forecast.medianCycleLength)
    }

    @Test
    fun firstCycleCanUseProfileLengthWhenOnlyOneStartDateExists() {
        val start = LocalDate.parse("2026-12-01")
        val forecast = requireNotNull(CycleCalculator.forecast(listOf(start), 30))
        assertEquals(LocalDate.parse("2026-12-31"), forecast.nextPeriodStart)
        assertEquals(30, forecast.medianCycleLength)
    }

    @Test
    fun invalidProfileCycleLengthDoesNotCreateForecast() {
        val start = LocalDate.parse("2026-12-01")
        assertNull(CycleCalculator.forecast(listOf(start), 14))
    }

    @Test
    fun forecastNeedsAtLeastTwoUsablePeriodStarts() {
        assertNull(CycleCalculator.forecast(listOf(LocalDate.parse("2026-01-01"))))
        assertNull(CycleCalculator.forecast(listOf(
            LocalDate.parse("2026-01-01"),
            LocalDate.parse("2026-01-10")
        )))
    }
}
