package com.dataguard.app

import android.app.Application
import com.dataguard.app.data.UsagePreferencesRepository
import com.dataguard.app.notification.UsageNotificationHelper
import com.dataguard.app.worker.MonitoringScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MobileDataGuardApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        UsageNotificationHelper.createChannels(this)
        appScope.launch {
            val settings = UsagePreferencesRepository(this@MobileDataGuardApp).getSettings()
            if (settings.alertsEnabled) {
                MonitoringScheduler.schedulePeriodicMonitoring(this@MobileDataGuardApp)
            }
        }
    }
}
