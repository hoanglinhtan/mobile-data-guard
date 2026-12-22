package com.dataguard.app.domain

import java.time.LocalDate

data class DataTransfer(
    val rxBytes: Long = 0L,
    val txBytes: Long = 0L
) {
    val totalBytes: Long
        get() = (rxBytes.coerceAtLeast(0L) + txBytes.coerceAtLeast(0L))
}

data class SimSlotInfo(
    val subscriptionId: Int,
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String,
    val isDefaultData: Boolean,
    val subscriberId: String? = null
) {
    val label: String
        get() = "SIM ${slotIndex + 1} · ${displayName.ifBlank { carrierName.ifBlank { "Di động" } }}"
}

enum class ActiveNetworkType {
    MOBILE,
    WIFI,
    NONE
}

data class DailyUsageEntry(
    val date: LocalDate,
    val mobile: DataTransfer,
    val wifi: DataTransfer
)

data class UsageSnapshot(
    val todayMobile: DataTransfer = DataTransfer(),
    val todayWifi: DataTransfer = DataTransfer(),
    val weeklyHistory: List<DailyUsageEntry> = emptyList(),
    val activeSims: List<SimSlotInfo> = emptyList(),
    val selectedSubscriptionId: Int? = null,
    val perSimStatsSupported: Boolean = false,
    val activeNetworkType: ActiveNetworkType = ActiveNetworkType.NONE,
    val lastUpdatedMillis: Long = 0L
)

data class AlertSettings(
    val dailyLimitMb: Long = DEFAULT_DAILY_LIMIT_MB,
    val warningThresholdPercent: Int = DEFAULT_WARNING_THRESHOLD_PERCENT,
    val alertsEnabled: Boolean = true,
    val selectedSubscriptionId: Int? = null,
    val showWifiCard: Boolean = true
) {
    val dailyLimitBytes: Long
        get() = dailyLimitMb.coerceAtLeast(1L) * BYTES_PER_MB

    companion object {
        const val BYTES_PER_MB = 1024L * 1024L
        const val DEFAULT_DAILY_LIMIT_MB = 1024L // 1 GB
        const val DEFAULT_WARNING_THRESHOLD_PERCENT = 80
        const val MIN_WARNING_THRESHOLD_PERCENT = 50
        const val MAX_WARNING_THRESHOLD_PERCENT = 95
    }
}

data class AlertRecord(
    val lastWarningDateIso: String? = null,
    val lastLimitExceededDateIso: String? = null
)

enum class AlertDecision {
    NONE,
    WARNING,
    LIMIT_EXCEEDED
}
