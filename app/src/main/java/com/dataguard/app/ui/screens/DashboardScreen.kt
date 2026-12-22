package com.dataguard.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dataguard.app.domain.ActiveNetworkType
import com.dataguard.app.domain.ByteFormatter
import com.dataguard.app.ui.MainUiState
import com.dataguard.app.ui.components.UsageGaugeCard
import com.dataguard.app.ui.theme.WarningAmber

@Composable
fun DashboardScreen(
    state: MainUiState,
    onRequestUsageAccess: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestPhoneStatePermission: () -> Unit,
    onSelectSim: (Int?) -> Unit,
    onOpenSettingsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active network badge
        ActiveNetworkHeader(activeNetwork = state.snapshot.activeNetworkType)

        // Required permission banner: Usage Access
        if (!state.permissions.hasUsageAccess) {
            PermissionBannerCard(
                icon = Icons.Rounded.WarningAmber,
                title = "Cần quyền Truy cập dữ liệu sử dụng",
                description = "Android yêu cầu quyền Usage Access để đọc dung lượng 4G/5G và Wi-Fi theo ngày.",
                actionLabel = "Cấp quyền ngay",
                onAction = onRequestUsageAccess
            )
        }

        // Notification permission banner (Android 13+)
        if (!state.permissions.hasNotificationPermission) {
            PermissionBannerCard(
                icon = Icons.Rounded.NotificationsOff,
                title = "Chưa bật quyền Thông báo",
                description = "Cấp quyền thông báo để nhận cảnh báo khi sắp chạm hoặc vượt giới hạn dung lượng ngày.",
                actionLabel = "Bật thông báo",
                onAction = onRequestNotificationPermission
            )
        }

        // Dual-SIM selector section
        SimSelectorSection(
            state = state,
            onRequestPhoneStatePermission = onRequestPhoneStatePermission,
            onSelectSim = onSelectSim
        )

        // Today Mobile Data Gauge
        UsageGaugeCard(
            todayMobile = state.snapshot.todayMobile,
            settings = state.settings
        )

        // Today Wi-Fi comparison card
        if (state.settings.showWifiCard) {
            WifiUsageCard(
                rxBytes = state.snapshot.todayWifi.rxBytes,
                txBytes = state.snapshot.todayWifi.txBytes,
                totalBytes = state.snapshot.todayWifi.totalBytes
            )
        }

        // Monitoring status summary card
        AlertStatusSummaryCard(
            alertsEnabled = state.settings.alertsEnabled,
            dailyLimitMb = state.settings.dailyLimitMb,
            warningPercent = state.settings.warningThresholdPercent,
            onConfigureClick = onOpenSettingsTab
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ActiveNetworkHeader(activeNetwork: ActiveNetworkType) {
    val (icon, label, tint) = when (activeNetwork) {
        ActiveNetworkType.MOBILE -> Triple(
            Icons.Rounded.CellTower,
            "Đang kết nối dữ liệu di động (4G/5G)",
            MaterialTheme.colorScheme.primary
        )
        ActiveNetworkType.WIFI -> Triple(
            Icons.Rounded.Wifi,
            "Đang kết nối Wi-Fi",
            MaterialTheme.colorScheme.secondary
        )
        ActiveNetworkType.NONE -> Triple(
            Icons.Rounded.WifiOff,
            "Không có kết nối mạng",
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.12f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = tint,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun SimSelectorSection(
    state: MainUiState,
    onRequestPhoneStatePermission: () -> Unit,
    onSelectSim: (Int?) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.SimCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Quản lý SIM (Dual-SIM)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (!state.permissions.hasPhoneStatePermission) {
                    OutlinedButton(onClick = onRequestPhoneStatePermission) {
                        Text("Nhận diện SIM")
                    }
                }
            }

            if (state.snapshot.activeSims.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.settings.selectedSubscriptionId == null,
                        onClick = { onSelectSim(null) },
                        label = { Text("Tất cả SIM") }
                    )
                    state.snapshot.activeSims.forEach { sim ->
                        val suffix = if (sim.isDefaultData) " (Data)" else ""
                        FilterChip(
                            selected = state.settings.selectedSubscriptionId == sim.subscriptionId,
                            onClick = { onSelectSim(sim.subscriptionId) },
                            label = { Text("${sim.label}$suffix") }
                        )
                    }
                }
                if (!state.snapshot.perSimStatsSupported) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Lưu ý: Android 10+ hạn chế tách số liệu theo từng IMSI cho ứng dụng bên thứ ba, nên số liệu hiển thị là tổng lưu lượng di động của thiết bị.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (state.permissions.hasPhoneStatePermission) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Không tìm thấy SIM hoạt động hoặc thiết bị đang chạy trên trình giả lập.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Cấp quyền Điện thoại (tùy chọn) để hiển thị nhà mạng từng khe SIM và SIM data mặc định.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WifiUsageCard(
    rxBytes: Long,
    txBytes: Long,
    totalBytes: Long
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Wi-Fi hôm nay",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "↓ ${ByteFormatter.formatBytes(rxBytes)} · ↑ ${ByteFormatter.formatBytes(txBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = ByteFormatter.formatBytes(totalBytes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun AlertStatusSummaryCard(
    alertsEnabled: Boolean,
    dailyLimitMb: Long,
    warningPercent: Int,
    onConfigureClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (alertsEnabled) {
                        Icons.Rounded.NotificationsActive
                    } else {
                        Icons.Rounded.Shield
                    },
                    contentDescription = null,
                    tint = if (alertsEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (alertsEnabled) "Đang giám sát nền mỗi 15 phút" else "Cảnh báo nền đang tắt",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Cảnh báo ở $warningPercent% · Giới hạn ${ByteFormatter.formatMegabytes(dailyLimitMb)}/ngày",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(onClick = onConfigureClick) {
                Text("Chỉnh")
            }
        }
    }
}

@Composable
private fun PermissionBannerCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = WarningAmber.copy(alpha = 0.13f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = WarningAmber
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
