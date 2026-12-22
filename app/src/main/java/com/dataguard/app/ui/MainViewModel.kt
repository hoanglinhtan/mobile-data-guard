package com.dataguard.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dataguard.app.data.AndroidNetworkUsageRepository
import com.dataguard.app.data.NetworkUsageRepository
import com.dataguard.app.data.PermissionHelper
import com.dataguard.app.data.PermissionStatus
import com.dataguard.app.data.UsagePreferencesRepository
import com.dataguard.app.domain.AlertSettings
import com.dataguard.app.domain.UsageSnapshot
import com.dataguard.app.notification.UsageNotificationHelper
import com.dataguard.app.worker.MonitoringScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    DASHBOARD("Tổng quan"),
    HISTORY("7 ngày"),
    SETTINGS("Cài đặt")
}

enum class HistoryFilter(val label: String) {
    MOBILE("4G/5G"),
    WIFI("Wi-Fi"),
    BOTH("So sánh")
}

data class MainUiState(
    val isLoading: Boolean = true,
    val permissions: PermissionStatus = PermissionStatus(
        hasUsageAccess = false,
        hasNotificationPermission = false,
        hasPhoneStatePermission = false
    ),
    val settings: AlertSettings = AlertSettings(),
    val snapshot: UsageSnapshot = UsageSnapshot(),
    val selectedTab: AppTab = AppTab.DASHBOARD,
    val historyFilter: HistoryFilter = HistoryFilter.MOBILE,
    val selectedHistoryIndex: Int = 6,
    val snackbarMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = UsagePreferencesRepository(application)
    private val networkRepo: NetworkUsageRepository = AndroidNetworkUsageRepository(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        observeSettings()
        refreshAll()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            prefsRepo.settingsFlow.collectLatest { settings ->
                val previousSubId = _uiState.value.settings.selectedSubscriptionId
                _uiState.update { it.copy(settings = settings) }
                if (previousSubId != settings.selectedSubscriptionId) {
                    refreshUsageOnly(settings.selectedSubscriptionId)
                }
            }
        }
    }

    fun refreshAll() {
        val context = getApplication<Application>()
        val permissionStatus = PermissionHelper.getStatus(context)
        _uiState.update { it.copy(permissions = permissionStatus) }
        refreshUsageOnly(_uiState.value.settings.selectedSubscriptionId)
    }

    private fun refreshUsageOnly(selectedSubscriptionId: Int?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val snapshot = networkRepo.loadUsageSnapshot(selectedSubscriptionId)
            val lastIndex = (snapshot.weeklyHistory.size - 1).coerceAtLeast(0)
            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    snapshot = snapshot,
                    selectedHistoryIndex = current.selectedHistoryIndex.coerceIn(0, lastIndex)
                )
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectHistoryFilter(filter: HistoryFilter) {
        _uiState.update { it.copy(historyFilter = filter) }
    }

    fun selectHistoryDay(index: Int) {
        val maxIdx = (_uiState.value.snapshot.weeklyHistory.size - 1).coerceAtLeast(0)
        _uiState.update { it.copy(selectedHistoryIndex = index.coerceIn(0, maxIdx)) }
    }

    fun selectSim(subscriptionId: Int?) {
        viewModelScope.launch {
            prefsRepo.updateSelectedSubscriptionId(subscriptionId)
            refreshUsageOnly(subscriptionId)
        }
    }

    fun updateDailyLimitMb(limitMb: Long) {
        viewModelScope.launch {
            prefsRepo.updateDailyLimitMb(limitMb)
            if (_uiState.value.settings.alertsEnabled) {
                MonitoringScheduler.triggerImmediateCheck(getApplication())
            }
            _uiState.update { it.copy(snackbarMessage = "Đã cập nhật giới hạn hàng ngày") }
        }
    }

    fun updateWarningThreshold(percent: Int) {
        viewModelScope.launch {
            prefsRepo.updateWarningThreshold(percent)
            if (_uiState.value.settings.alertsEnabled) {
                MonitoringScheduler.triggerImmediateCheck(getApplication())
            }
        }
    }

    fun toggleAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateAlertsEnabled(enabled)
            val context = getApplication<Application>()
            if (enabled) {
                MonitoringScheduler.schedulePeriodicMonitoring(context)
                MonitoringScheduler.triggerImmediateCheck(context)
                _uiState.update { it.copy(snackbarMessage = "Đã bật cảnh báo dung lượng nền (15 phút/lần)") }
            } else {
                MonitoringScheduler.cancelPeriodicMonitoring(context)
                _uiState.update { it.copy(snackbarMessage = "Đã tạm tắt cảnh báo tự động") }
            }
        }
    }

    fun toggleShowWifiCard(show: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateShowWifiCard(show)
        }
    }

    fun triggerCheckNow() {
        val context = getApplication<Application>()
        MonitoringScheduler.triggerImmediateCheck(context)
        refreshAll()
        _uiState.update { it.copy(snackbarMessage = "Đã kiểm tra dung lượng hiện tại") }
    }

    fun sendTestNotification() {
        val context = getApplication<Application>()
        val state = _uiState.value
        val posted = UsageNotificationHelper.showTestNotification(
            context = context,
            usedBytes = state.snapshot.todayMobile.totalBytes,
            dailyLimitMb = state.settings.dailyLimitMb
        )
        _uiState.update {
            it.copy(
                snackbarMessage = if (posted) {
                    "Đã gửi thông báo thử nghiệm"
                } else {
                    "Vui lòng cấp quyền Thông báo trước khi thử"
                }
            )
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
