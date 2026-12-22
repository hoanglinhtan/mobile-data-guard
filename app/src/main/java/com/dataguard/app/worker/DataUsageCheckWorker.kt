package com.dataguard.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dataguard.app.data.AndroidNetworkUsageRepository
import com.dataguard.app.data.PermissionHelper
import com.dataguard.app.data.UsagePreferencesRepository
import com.dataguard.app.domain.AlertDecision
import com.dataguard.app.domain.AlertEvaluator
import com.dataguard.app.notification.UsageNotificationHelper
import java.time.LocalDate

class DataUsageCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!PermissionHelper.hasUsageAccess(applicationContext)) {
            return Result.success()
        }

        val prefsRepo = UsagePreferencesRepository(applicationContext)
        val settings = prefsRepo.getSettings()
        if (!settings.alertsEnabled) {
            return Result.success()
        }

        val networkRepo = AndroidNetworkUsageRepository(applicationContext)
        val todayUsage = networkRepo.loadTodayMobileUsage(settings.selectedSubscriptionId)
        val record = prefsRepo.getAlertRecord()
        val today = LocalDate.now()

        val decision = AlertEvaluator.evaluate(
            todayMobileBytes = todayUsage.totalBytes,
            settings = settings,
            record = record,
            today = today
        )

        val percent = AlertEvaluator.usagePercent(todayUsage.totalBytes, settings.dailyLimitMb)

        when (decision) {
            AlertDecision.LIMIT_EXCEEDED -> {
                val posted = UsageNotificationHelper.showLimitExceededNotification(
                    context = applicationContext,
                    usedBytes = todayUsage.totalBytes,
                    dailyLimitMb = settings.dailyLimitMb,
                    percentUsed = percent
                )
                if (posted) {
                    prefsRepo.markLimitExceededSent(today)
                }
            }
            AlertDecision.WARNING -> {
                val posted = UsageNotificationHelper.showWarningNotification(
                    context = applicationContext,
                    usedBytes = todayUsage.totalBytes,
                    dailyLimitMb = settings.dailyLimitMb,
                    percentUsed = percent
                )
                if (posted) {
                    prefsRepo.markWarningSent(today)
                }
            }
            AlertDecision.NONE -> Unit
        }

        return Result.success()
    }
}
