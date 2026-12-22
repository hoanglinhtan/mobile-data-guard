package com.dataguard.app.domain

import java.time.LocalDate

object AlertEvaluator {
    fun usageFraction(usedBytes: Long, dailyLimitMb: Long): Float {
        val limitBytes = dailyLimitMb.coerceAtLeast(1L) * AlertSettings.BYTES_PER_MB
        return (usedBytes.coerceAtLeast(0L).toDouble() / limitBytes.toDouble()).toFloat()
    }

    fun usagePercent(usedBytes: Long, dailyLimitMb: Long): Int {
        return (usageFraction(usedBytes, dailyLimitMb) * 100f).toInt()
    }

    fun remainingBytes(usedBytes: Long, dailyLimitMb: Long): Long {
        val limitBytes = dailyLimitMb.coerceAtLeast(1L) * AlertSettings.BYTES_PER_MB
        return (limitBytes - usedBytes.coerceAtLeast(0L)).coerceAtLeast(0L)
    }

    fun evaluate(
        todayMobileBytes: Long,
        settings: AlertSettings,
        record: AlertRecord,
        today: LocalDate
    ): AlertDecision {
        if (!settings.alertsEnabled) return AlertDecision.NONE
        val limitBytes = settings.dailyLimitBytes
        if (limitBytes <= 0L) return AlertDecision.NONE

        val todayIso = today.toString()
        val safeUsed = todayMobileBytes.coerceAtLeast(0L)
        val warningBytes = (limitBytes.toDouble() *
            settings.warningThresholdPercent.coerceIn(
                AlertSettings.MIN_WARNING_THRESHOLD_PERCENT,
                AlertSettings.MAX_WARNING_THRESHOLD_PERCENT
            ) / 100.0).toLong()

        return when {
            safeUsed >= limitBytes -> {
                if (record.lastLimitExceededDateIso == todayIso) {
                    AlertDecision.NONE
                } else {
                    AlertDecision.LIMIT_EXCEEDED
                }
            }
            safeUsed >= warningBytes -> {
                if (record.lastWarningDateIso == todayIso ||
                    record.lastLimitExceededDateIso == todayIso
                ) {
                    AlertDecision.NONE
                } else {
                    AlertDecision.WARNING
                }
            }
            else -> AlertDecision.NONE
        }
    }
}
