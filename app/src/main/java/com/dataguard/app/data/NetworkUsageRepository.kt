package com.dataguard.app.data

import android.annotation.SuppressLint
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.RemoteException
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import com.dataguard.app.domain.ActiveNetworkType
import com.dataguard.app.domain.DailyUsageEntry
import com.dataguard.app.domain.DataTransfer
import com.dataguard.app.domain.DateWindowCalculator
import com.dataguard.app.domain.SimSlotInfo
import com.dataguard.app.domain.UsageSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface NetworkUsageRepository {
    suspend fun loadUsageSnapshot(selectedSubscriptionId: Int?): UsageSnapshot
    suspend fun loadTodayMobileUsage(selectedSubscriptionId: Int?): DataTransfer
    fun getActiveNetworkType(): ActiveNetworkType
    fun getActiveSims(): List<SimSlotInfo>
}

class AndroidNetworkUsageRepository(
    private val context: Context
) : NetworkUsageRepository {

    private val networkStatsManager: NetworkStatsManager?
        get() = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager

    private val connectivityManager: ConnectivityManager?
        get() = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    override suspend fun loadUsageSnapshot(selectedSubscriptionId: Int?): UsageSnapshot =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val activeSims = getActiveSims()
            val selectedSim = activeSims.firstOrNull { it.subscriptionId == selectedSubscriptionId }
            val perSimSupported = activeSims.any { !it.subscriberId.isNullOrBlank() }
            val effectiveSubscriberId = selectedSim?.subscriberId

            val windows = DateWindowCalculator.lastNDaysWindows(days = 7, nowMillis = now)
            val history = windows.map { window ->
                val mobile = queryDeviceUsage(
                    networkType = NetworkCapabilities.TRANSPORT_CELLULAR,
                    subscriberId = effectiveSubscriberId,
                    startMillis = window.startMillis,
                    endMillis = window.endMillis
                )
                val wifi = queryDeviceUsage(
                    networkType = NetworkCapabilities.TRANSPORT_WIFI,
                    subscriberId = null,
                    startMillis = window.startMillis,
                    endMillis = window.endMillis
                )
                DailyUsageEntry(
                    date = window.date,
                    mobile = mobile,
                    wifi = wifi
                )
            }

            val todayEntry = history.lastOrNull()
            UsageSnapshot(
                todayMobile = todayEntry?.mobile ?: DataTransfer(),
                todayWifi = todayEntry?.wifi ?: DataTransfer(),
                weeklyHistory = history,
                activeSims = activeSims,
                selectedSubscriptionId = selectedSim?.subscriptionId,
                perSimStatsSupported = perSimSupported,
                activeNetworkType = getActiveNetworkType(),
                lastUpdatedMillis = now
            )
        }

    override suspend fun loadTodayMobileUsage(selectedSubscriptionId: Int?): DataTransfer =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val todayWindow = DateWindowCalculator.todayWindow(nowMillis = now)
            val subscriberId = if (selectedSubscriptionId != null) {
                getActiveSims().firstOrNull { it.subscriptionId == selectedSubscriptionId }?.subscriberId
            } else {
                null
            }
            queryDeviceUsage(
                networkType = NetworkCapabilities.TRANSPORT_CELLULAR,
                subscriberId = subscriberId,
                startMillis = todayWindow.startMillis,
                endMillis = todayWindow.endMillis
            )
        }

    override fun getActiveNetworkType(): ActiveNetworkType {
        val cm = connectivityManager ?: return ActiveNetworkType.NONE
        val network = cm.activeNetwork ?: return ActiveNetworkType.NONE
        val capabilities = cm.getNetworkCapabilities(network) ?: return ActiveNetworkType.NONE
        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ActiveNetworkType.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ActiveNetworkType.MOBILE
            else -> ActiveNetworkType.NONE
        }
    }

    @SuppressLint("MissingPermission", "HardwareIds")
    override fun getActiveSims(): List<SimSlotInfo> {
        if (!PermissionHelper.hasPhoneStatePermission(context)) {
            return emptyList()
        }
        val subManager =
            context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
                ?: return emptyList()
        val telephonyManager =
            context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val defaultDataSubId = SubscriptionManager.getDefaultDataSubscriptionId()

        val activeList = try {
            subManager.activeSubscriptionInfoList.orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        }

        return activeList.sortedBy { it.simSlotIndex }.map { info ->
            val subscriberId = try {
                telephonyManager
                    ?.createForSubscriptionId(info.subscriptionId)
                    ?.subscriberId
            } catch (_: SecurityException) {
                // Android 10+ restricts IMSI / subscriberId to privileged apps;
                // fall back gracefully to aggregate cellular usage (subscriberId = null).
                null
            }
            SimSlotInfo(
                subscriptionId = info.subscriptionId,
                slotIndex = info.simSlotIndex,
                displayName = info.displayName?.toString().orEmpty(),
                carrierName = info.carrierName?.toString().orEmpty(),
                isDefaultData = info.subscriptionId == defaultDataSubId,
                subscriberId = subscriberId
            )
        }
    }

    private fun queryDeviceUsage(
        networkType: Int,
        subscriberId: String?,
        startMillis: Long,
        endMillis: Long
    ): DataTransfer {
        if (!PermissionHelper.hasUsageAccess(context)) {
            return DataTransfer()
        }
        val statsManager = networkStatsManager ?: return DataTransfer()
        return try {
            val bucket = statsManager.querySummaryForDevice(
                networkType,
                subscriberId,
                startMillis,
                endMillis
            )
            DataTransfer(
                rxBytes = bucket.rxBytes.coerceAtLeast(0L),
                txBytes = bucket.txBytes.coerceAtLeast(0L)
            )
        } catch (_: SecurityException) {
            // Retry with null subscriberId if a per-SIM subscriberId was rejected on Android 10+
            if (subscriberId != null && networkType == NetworkCapabilities.TRANSPORT_CELLULAR) {
                try {
                    val fallback = statsManager.querySummaryForDevice(
                        networkType,
                        null,
                        startMillis,
                        endMillis
                    )
                    DataTransfer(
                        rxBytes = fallback.rxBytes.coerceAtLeast(0L),
                        txBytes = fallback.txBytes.coerceAtLeast(0L)
                    )
                } catch (_: Exception) {
                    DataTransfer()
                }
            } else {
                DataTransfer()
            }
        } catch (_: RemoteException) {
            DataTransfer()
        } catch (_: IllegalArgumentException) {
            DataTransfer()
        }
    }
}
