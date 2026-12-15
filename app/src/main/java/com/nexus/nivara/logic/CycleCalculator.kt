package com.nexus.nivara.logic

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class CycleForecast(
    val nextPeriodStart: LocalDate,
    val ovulationDate: LocalDate,
    val fertileWindowStart: LocalDate,
    val fertileWindowEnd: LocalDate,
    val medianCycleLength: Int
)

object CycleCalculator {
    fun cycleIntervals(periodStarts: List<LocalDate>): List<Int> =
        periodStarts.distinct().sorted().zipWithNext { first, second ->
            ChronoUnit.DAYS.between(first, second).toInt()
        }.filter { it in 15..60 }

    fun medianCycleLength(periodStarts: List<LocalDate>): Int? =
        medianOf(cycleIntervals(periodStarts).takeLast(6))

    fun medianOf(values: List<Int>): Int? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle]
        else (sorted[middle - 1] + sorted[middle]) / 2
    }

    fun forecast(periodStarts: List<LocalDate>, usualCycleLength: Int? = null): CycleForecast? {
        val sortedStarts = periodStarts.distinct().sorted()
        val median = medianCycleLength(sortedStarts)
            ?: usualCycleLength?.takeIf { it in 15..60 }
            ?: return null
        if (sortedStarts.isEmpty()) return null
        val nextStart = sortedStarts.last().plusDays(median.toLong())
        val ovulation = nextStart.minusDays(14)
        return CycleForecast(
            nextPeriodStart = nextStart,
            ovulationDate = ovulation,
            fertileWindowStart = ovulation.minusDays(5),
            fertileWindowEnd = ovulation.plusDays(1),
            medianCycleLength = median
        )
    }
}
