package com.dataguard.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dataguard.app.data.PermissionHelper
import com.dataguard.app.ui.AppTab
import com.dataguard.app.ui.MainViewModel
import com.dataguard.app.ui.screens.DashboardScreen
import com.dataguard.app.ui.screens.HistoryScreen
import com.dataguard.app.ui.screens.SettingsScreen
import com.dataguard.app.ui.theme.MobileDataGuardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MobileDataGuardTheme {
                MobileDataGuardRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MobileDataGuardRoot(
    viewModel: MainViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshAll()
    }

    val phoneStatePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshAll()
    }

    // Automatically refresh permissions & data stats whenever user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshAll()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val message = state.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    val requestUsageAccess = {
        context.startActivity(PermissionHelper.usageAccessSettingsIntent(context))
    }

    val requestNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            context.startActivity(PermissionHelper.appNotificationSettingsIntent(context))
        }
    }

    val requestPhoneStatePermission = {
        phoneStatePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Mobile Data Guard",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = { viewModel.refreshAll() }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Làm mới"
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = state.selectedTab == AppTab.DASHBOARD,
                    onClick = { viewModel.selectTab(AppTab.DASHBOARD) },
                    icon = { Icon(Icons.Rounded.Dashboard, contentDescription = null) },
                    label = { Text(AppTab.DASHBOARD.label) }
                )
                NavigationBarItem(
                    selected = state.selectedTab == AppTab.HISTORY,
                    onClick = { viewModel.selectTab(AppTab.HISTORY) },
                    icon = { Icon(Icons.Rounded.BarChart, contentDescription = null) },
                    label = { Text(AppTab.HISTORY.label) }
                )
                NavigationBarItem(
                    selected = state.selectedTab == AppTab.SETTINGS,
                    onClick = { viewModel.selectTab(AppTab.SETTINGS) },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                    label = { Text(AppTab.SETTINGS.label) }
                )
            }
        }
    ) { innerPadding ->
        when (state.selectedTab) {
            AppTab.DASHBOARD -> DashboardScreen(
                state = state,
                onRequestUsageAccess = requestUsageAccess,
                onRequestNotificationPermission = requestNotificationPermission,
                onRequestPhoneStatePermission = requestPhoneStatePermission,
                onSelectSim = viewModel::selectSim,
                onOpenSettingsTab = { viewModel.selectTab(AppTab.SETTINGS) },
                modifier = Modifier.padding(innerPadding)
            )
            AppTab.HISTORY -> HistoryScreen(
                state = state,
                onSelectFilter = viewModel::selectHistoryFilter,
                onSelectDay = viewModel::selectHistoryDay,
                modifier = Modifier.padding(innerPadding)
            )
            AppTab.SETTINGS -> SettingsScreen(
                state = state,
                onUpdateDailyLimitMb = viewModel::updateDailyLimitMb,
                onUpdateWarningThreshold = viewModel::updateWarningThreshold,
                onToggleAlerts = viewModel::toggleAlertsEnabled,
                onToggleShowWifi = viewModel::toggleShowWifiCard,
                onTriggerCheckNow = viewModel::triggerCheckNow,
                onSendTestNotification = viewModel::sendTestNotification,
                onRequestUsageAccess = requestUsageAccess,
                onRequestNotificationPermission = requestNotificationPermission,
                onRequestPhoneStatePermission = requestPhoneStatePermission,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
