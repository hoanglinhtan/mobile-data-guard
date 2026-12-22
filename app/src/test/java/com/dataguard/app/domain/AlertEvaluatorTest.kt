package com.dataguard.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class AlertEvaluatorTest {

    private val today = LocalDate.of(2026, 12, 22)
    private val defaultSettings = AlertSettings(
        dailyLimitMb = 1000L,
        warningThresholdPercent = 80,
        alertsEnabled = true
    )

    @Test
    fun belowWarningThresholdReturnsNone() {
        val usedBytes = 799L * AlertSettings.BYTES_PER_MB
        val decision = AlertEvaluator.evaluate(
            todayMobileBytes = usedBytes,
            settings = defaultSettings,
            record = AlertRecord(),
            today = today
        )
        assertEquals(AlertDecision.NONE, decision)
    }

    @Test
    fun atWarningThresholdReturnsWarningOncePerDay() {
        val usedBytes = 800L * AlertSettings.BYTES_PER_MB
        val first = AlertEvaluator.evaluate(
            todayMobileBytes = usedBytes,
            settings = defaultSettings,
            record = AlertRecord(),
            today = today
        )
        assertEquals(AlertDecision.WARNING, first)

        val secondSameDay = AlertEvaluator.evaluate(
            todayMobileBytes = 850L * AlertSettings.BYTES_PER_MB,
            settings = defaultSettings,
            record = AlertRecord(lastWarningDateIso = today.toString()),
            today = today
        )
        assertEquals(AlertDecision.NONE, secondSameDay)
    }

    @Test
    fun crossingLimitAfterWarningTriggersLimitExceededOnce() {
        val usedBytes = 1000L * AlertSettings.BYTES_PER_MB
        val decision = AlertEvaluator.evaluate(
            todayMobileBytes = usedBytes,
            settings = defaultSettings,
            record = AlertRecord(lastWarningDateIso = today.toString()),
            today = today
        )
        assertEquals(AlertDecision.LIMIT_EXCEEDED, decision)

        val duplicateCritical = AlertEvaluator.evaluate(
            todayMobileBytes = 1200L * AlertSettings.BYTES_PER_MB,
            settings = defaultSettings,
            record = AlertRecord(
                lastWarningDateIso = today.toString(),
                lastLimitExceededDateIso = today.toString()
            ),
            today = today
        )
        assertEquals(AlertDecision.NONE, duplicateCritical)
    }

    @Test
    fun alertsResetOnNextDay() {
        val yesterday = today.minusDays(1).toString()
        val decision = AlertEvaluator.evaluate(
            todayMobileBytes = 820L * AlertSettings.BYTES_PER_MB,
            settings = defaultSettings,
            record = AlertRecord(
                lastWarningDateIso = yesterday,
                lastLimitExceededDateIso = yesterday
            ),
            today = today
        )
        assertEquals(AlertDecision.WARNING, decision)
    }

    @Test
    fun disabledAlertsAlwaysReturnNone() {
        val decision = AlertEvaluator.evaluate(
            todayMobileBytes = 2000L * AlertSettings.BYTES_PER_MB,
            settings = defaultSettings.copy(alertsEnabled = false),
            record = AlertRecord(),
            today = today
        )
        assertEquals(AlertDecision.NONE, decision)
    }

    @Test
    fun percentageAndRemainingCalculateAccurately() {
        val used = 250L * AlertSettings.BYTES_PER_MB
        assertEquals(25, AlertEvaluator.usagePercent(used, 1000L))
        assertEquals(750L * AlertSettings.BYTES_PER_MB, AlertEvaluator.remainingBytes(used, 1000L))
        assertEquals(0L, AlertEvaluator.remainingBytes(1500L * AlertSettings.BYTES_PER_MB, 1000L))
    }
}
