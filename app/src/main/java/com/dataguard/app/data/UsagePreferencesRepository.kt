package com.dataguard.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dataguard.app.domain.AlertRecord
import com.dataguard.app.domain.AlertSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.usageDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mobile_data_guard_prefs"
)

class UsagePreferencesRepository(private val context: Context) {

    private object Keys {
        val DAILY_LIMIT_MB = longPreferencesKey("daily_limit_mb")
        val WARNING_THRESHOLD_PERCENT = intPreferencesKey("warning_threshold_percent")
        val ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
        val SELECTED_SUBSCRIPTION_ID = intPreferencesKey("selected_subscription_id")
        val SHOW_WIFI_CARD = booleanPreferencesKey("show_wifi_card")
        val LAST_WARNING_DATE = stringPreferencesKey("last_warning_date")
        val LAST_LIMIT_EXCEEDED_DATE = stringPreferencesKey("last_limit_exceeded_date")
    }

    val settingsFlow: Flow<AlertSettings> = context.usageDataStore.data.map { prefs ->
        AlertSettings(
            dailyLimitMb = prefs[Keys.DAILY_LIMIT_MB] ?: AlertSettings.DEFAULT_DAILY_LIMIT_MB,
            warningThresholdPercent = prefs[Keys.WARNING_THRESHOLD_PERCENT]
                ?: AlertSettings.DEFAULT_WARNING_THRESHOLD_PERCENT,
            alertsEnabled = prefs[Keys.ALERTS_ENABLED] ?: true,
            selectedSubscriptionId = prefs[Keys.SELECTED_SUBSCRIPTION_ID]?.takeIf { it >= 0 },
            showWifiCard = prefs[Keys.SHOW_WIFI_CARD] ?: true
        )
    }

    val alertRecordFlow: Flow<AlertRecord> = context.usageDataStore.data.map { prefs ->
        AlertRecord(
            lastWarningDateIso = prefs[Keys.LAST_WARNING_DATE],
            lastLimitExceededDateIso = prefs[Keys.LAST_LIMIT_EXCEEDED_DATE]
        )
    }

    suspend fun getSettings(): AlertSettings = settingsFlow.first()

    suspend fun getAlertRecord(): AlertRecord = alertRecordFlow.first()

    suspend fun updateDailyLimitMb(limitMb: Long) {
        val sanitized = limitMb.coerceIn(50L, 1024L * 100L) // 50 MB to 100 GB
        context.usageDataStore.edit { prefs ->
            prefs[Keys.DAILY_LIMIT_MB] = sanitized
            // Reset today's alert markers so a newly adjusted limit can trigger accurately.
            prefs.remove(Keys.LAST_WARNING_DATE)
            prefs.remove(Keys.LAST_LIMIT_EXCEEDED_DATE)
        }
    }

    suspend fun updateWarningThreshold(percent: Int) {
        val sanitized = percent.coerceIn(
            AlertSettings.MIN_WARNING_THRESHOLD_PERCENT,
            AlertSettings.MAX_WARNING_THRESHOLD_PERCENT
        )
        context.usageDataStore.edit { prefs ->
            prefs[Keys.WARNING_THRESHOLD_PERCENT] = sanitized
            prefs.remove(Keys.LAST_WARNING_DATE)
        }
    }

    suspend fun updateAlertsEnabled(enabled: Boolean) {
        context.usageDataStore.edit { prefs ->
            prefs[Keys.ALERTS_ENABLED] = enabled
        }
    }

    suspend fun updateSelectedSubscriptionId(subscriptionId: Int?) {
        context.usageDataStore.edit { prefs ->
            if (subscriptionId == null) {
                prefs.remove(Keys.SELECTED_SUBSCRIPTION_ID)
            } else {
                prefs[Keys.SELECTED_SUBSCRIPTION_ID] = subscriptionId
            }
        }
    }

    suspend fun updateShowWifiCard(show: Boolean) {
        context.usageDataStore.edit { prefs ->
            prefs[Keys.SHOW_WIFI_CARD] = show
        }
    }

    suspend fun markWarningSent(date: LocalDate) {
        context.usageDataStore.edit { prefs ->
            prefs[Keys.LAST_WARNING_DATE] = date.toString()
        }
    }

    suspend fun markLimitExceededSent(date: LocalDate) {
        context.usageDataStore.edit { prefs ->
            prefs[Keys.LAST_LIMIT_EXCEEDED_DATE] = date.toString()
            prefs[Keys.LAST_WARNING_DATE] = date.toString()
        }
    }
}
