package com.dataguard.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DayTimeWindow(
    val date: LocalDate,
    val startMillis: Long,
    val endMillis: Long
)

object DateWindowCalculator {
    fun todayWindow(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DayTimeWindow {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val startMillis = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        return DayTimeWindow(
            date = today,
            startMillis = startMillis,
            endMillis = nowMillis.coerceAtLeast(startMillis)
        )
    }

    fun lastNDaysWindows(
        days: Int = 7,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DayTimeWindow> {
        require(days >= 1) { "days must be >= 1" }
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        return (days - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val start = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val end = if (offset == 0) {
                nowMillis.coerceAtLeast(start)
            } else {
                date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            }
            DayTimeWindow(date = date, startMillis = start, endMillis = end)
        }
    }
}
