package com.dataguard.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class DateWindowCalculatorTest {

    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")

    @Test
    fun todayWindowStartsAtLocalMidnight() {
        val now = ZonedDateTime.of(2026, 12, 22, 14, 30, 0, 0, zone)
        val window = DateWindowCalculator.todayWindow(
            nowMillis = now.toInstant().toEpochMilli(),
            zoneId = zone
        )

        val expectedStart = LocalDate.of(2026, 12, 22).atStartOfDay(zone).toInstant().toEpochMilli()
        assertEquals(LocalDate.of(2026, 12, 22), window.date)
        assertEquals(expectedStart, window.startMillis)
        assertEquals(now.toInstant().toEpochMilli(), window.endMillis)
    }

    @Test
    fun lastSevenDaysAreContiguousAndEndToday() {
        val now = ZonedDateTime.of(2026, 12, 22, 18, 0, 0, 0, zone)
        val windows = DateWindowCalculator.lastNDaysWindows(
            days = 7,
            nowMillis = now.toInstant().toEpochMilli(),
            zoneId = zone
        )

        assertEquals(7, windows.size)
        assertEquals(LocalDate.of(2026, 12, 16), windows.first().date)
        assertEquals(LocalDate.of(2026, 12, 22), windows.last().date)
        assertEquals(now.toInstant().toEpochMilli(), windows.last().endMillis)

        for (i in 0 until windows.size - 1) {
            assertEquals(windows[i].endMillis, windows[i + 1].startMillis)
            assertTrue(windows[i].endMillis > windows[i].startMillis)
        }
    }
}
