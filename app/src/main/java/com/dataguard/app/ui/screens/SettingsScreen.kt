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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dataguard.app.domain.AlertSettings
import com.dataguard.app.domain.ByteFormatter
import com.dataguard.app.ui.MainUiState
import kotlin.math.roundToInt

private val DAILY_LIMIT_PRESETS_MB = listOf(512L, 1024L, 2048L, 4096L, 5120L)

@Composable
fun SettingsScreen(
    state: MainUiState,
    onUpdateDailyLimitMb: (Long) -> Unit,
    onUpdateWarningThreshold: (Int) -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onToggleShowWifi: (Boolean) -> Unit,
    onTriggerCheckNow: () -> Unit,
    onSendTestNotification: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestPhoneStatePermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    var customLimitInput by remember { mutableStateOf(state.settings.dailyLimitMb.toString()) }
    var sliderValue by remember { mutableFloatStateOf(state.settings.warningThresholdPercent.toFloat()) }

    LaunchedEffect(state.settings.dailyLimitMb) {
        customLimitInput = state.settings.dailyLimitMb.toString()
    }
    LaunchedEffect(state.settings.warningThresholdPercent) {
        sliderValue = state.settings.warningThresholdPercent.toFloat()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Daily limit card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Giới hạn dữ liệu di động mỗi ngày",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Hiện tại: ${ByteFormatter.formatMegabytes(state.settings.dailyLimitMb)} / ngày",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DAILY_LIMIT_PRESETS_MB.forEach { presetMb ->
                        FilterChip(
                            selected = state.settings.dailyLimitMb == presetMb,
                            onClick = { onUpdateDailyLimitMb(presetMb) },
                            label = { Text(ByteFormatter.formatMegabytes(presetMb)) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = customLimitInput,
                        onValueChange = { input ->
                            customLimitInput = input.filter { it.isDigit() }.take(6)
                        },
                        label = { Text("Tùy chỉnh (MB)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val parsed = customLimitInput.toLongOrNull()
                            if (parsed != null && parsed >= 50L) {
                                onUpdateDailyLimitMb(parsed)
                            }
                        }
                    ) {
                        Text("Lưu")
                    }
                }
            }
        }

        // Alert threshold & toggles card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Cấu hình cảnh báo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bật cảnh báo tự động",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Kiểm tra nền định kỳ mỗi 15 phút bằng WorkManager",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.settings.alertsEnabled,
                        onCheckedChange = onToggleAlerts
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ngưỡng cảnh báo sớm",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${sliderValue.roundToInt()}%",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = sliderValue,
                        onValueChange = { sliderValue = it },
                        onValueChangeFinished = {
                            val snapped = (sliderValue / 5f).roundToInt() * 5
                            onUpdateWarningThreshold(snapped)
                        },
                        valueRange = AlertSettings.MIN_WARNING_THRESHOLD_PERCENT.toFloat()..
                            AlertSettings.MAX_WARNING_THRESHOLD_PERCENT.toFloat(),
                        steps = 8
                    )
                    Text(
                        text = "Thông báo 1 lần khi chạm ${sliderValue.roundToInt()}% và thông báo khẩn khi đạt 100%.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hiển thị thẻ Wi-Fi ở Tổng quan",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "So sánh nhanh lưu lượng Wi-Fi và di động trong ngày",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.settings.showWifiCard,
                        onCheckedChange = onToggleShowWifi
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onTriggerCheckNow,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Kiểm tra ngay")
                    }
                    Button(
                        onClick = onSendTestNotification,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Thử thông báo")
                    }
                }
            }
        }

        // Permissions card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Quyền hệ thống",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                PermissionRow(
                    title = "Truy cập dữ liệu sử dụng (Usage Access)",
                    granted = state.permissions.hasUsageAccess,
                    onOpen = onRequestUsageAccess
                )
                PermissionRow(
                    title = "Thông báo (Notifications)",
                    granted = state.permissions.hasNotificationPermission,
                    onOpen = onRequestNotificationPermission
                )
                PermissionRow(
                    title = "Trạng thái SIM (Dual-SIM)",
                    granted = state.permissions.hasPhoneStatePermission,
                    onOpen = onRequestPhoneStatePermission
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    onOpen: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = if (granted) "Đã cấp quyền" else "Chưa cấp quyền",
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                }
            )
        }
        if (!granted) {
            OutlinedButton(onClick = onOpen) {
                Text("Cấp quyền")
            }
        }
    }
}
