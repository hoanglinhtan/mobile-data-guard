package com.dataguard.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dataguard.app.domain.AlertSettings
import com.dataguard.app.domain.ByteFormatter
import com.dataguard.app.domain.DailyUsageEntry
import com.dataguard.app.ui.HistoryFilter
import com.dataguard.app.ui.theme.CriticalRed
import com.dataguard.app.ui.theme.WarningAmber
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun WeeklyUsageChartCard(
    entries: List<DailyUsageEntry>,
    filter: HistoryFilter,
    settings: AlertSettings,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val limitBytes = settings.dailyLimitBytes
    val warningBytes = (limitBytes * settings.warningThresholdPercent) / 100L

    val maxDataBytes = entries.maxOfOrNull { entry ->
        when (filter) {
            HistoryFilter.MOBILE -> entry.mobile.totalBytes
            HistoryFilter.WIFI -> entry.wifi.totalBytes
            HistoryFilter.BOTH -> maxOf(entry.mobile.totalBytes, entry.wifi.totalBytes)
        }
    } ?: 0L

    val chartMaxBytes = when (filter) {
        HistoryFilter.MOBILE -> maxOf(maxDataBytes, limitBytes, AlertSettings.BYTES_PER_MB)
        HistoryFilter.WIFI -> maxOf(maxDataBytes, AlertSettings.BYTES_PER_MB)
        HistoryFilter.BOTH -> maxOf(maxDataBytes, limitBytes, AlertSettings.BYTES_PER_MB)
    }

    val mobilePrimary = MaterialTheme.colorScheme.primary
    val wifiColor = MaterialTheme.colorScheme.secondary

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Biểu đồ 7 ngày gần nhất",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (filter != HistoryFilter.WIFI) {
                    Text(
                        text = "Giới hạn: ${ByteFormatter.formatMegabytes(settings.dailyLimitMb)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CriticalRed
                    )
                }
            }

            if (filter == HistoryFilter.BOTH) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ChartLegendDot(color = mobilePrimary, label = "Di động 4G/5G")
                    ChartLegendDot(color = wifiColor, label = "Wi-Fi")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                // Dashed daily limit guide line for Mobile / Both modes
                if (filter != HistoryFilter.WIFI && chartMaxBytes > 0L) {
                    val limitRatio = (limitBytes.toFloat() / chartMaxBytes.toFloat()).coerceIn(0f, 1f)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                    ) {
                        val y = size.height * (1f - limitRatio)
                        drawLine(
                            color = CriticalRed.copy(alpha = 0.65f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    entries.forEachIndexed { index, entry ->
                        val isSelected = index == selectedIndex
                        val mobileHeightFrac =
                            (entry.mobile.totalBytes.toFloat() / chartMaxBytes.toFloat()).coerceIn(0.03f, 1f)
                        val wifiHeightFrac =
                            (entry.wifi.totalBytes.toFloat() / chartMaxBytes.toFloat()).coerceIn(0.03f, 1f)

                        val mobileBarColor = when {
                            entry.mobile.totalBytes >= limitBytes -> CriticalRed
                            entry.mobile.totalBytes >= warningBytes -> WarningAmber
                            else -> mobilePrimary
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .clickable { onSelectDay(index) }
                                .padding(horizontal = 2.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            val topBytes = when (filter) {
                                HistoryFilter.MOBILE -> entry.mobile.totalBytes
                                HistoryFilter.WIFI -> entry.wifi.totalBytes
                                HistoryFilter.BOTH -> entry.mobile.totalBytes + entry.wifi.totalBytes
                            }
                            Text(
                                text = ByteFormatter.formatShortBytes(topBytes),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                when (filter) {
                                    HistoryFilter.MOBILE -> {
                                        Box(
                                            modifier = Modifier
                                                .width(20.dp)
                                                .fillMaxHeight(mobileHeightFrac)
                                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                                .background(mobileBarColor)
                                        )
                                    }
                                    HistoryFilter.WIFI -> {
                                        Box(
                                            modifier = Modifier
                                                .width(20.dp)
                                                .fillMaxHeight(wifiHeightFrac)
                                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                                .background(wifiColor)
                                        )
                                    }
                                    HistoryFilter.BOTH -> {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.Bottom,
                                            modifier = Modifier.fillMaxHeight()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(10.dp)
                                                    .fillMaxHeight(mobileHeightFrac)
                                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                    .background(mobileBarColor)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(10.dp)
                                                    .fillMaxHeight(wifiHeightFrac)
                                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                    .background(wifiColor)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // X-axis weekday labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                entries.forEachIndexed { index, entry ->
                    val isSelected = index == selectedIndex
                    val isToday = entry.date == LocalDate.now()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectDay(index) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isToday) "Nay" else shortVietnameseWeekday(entry.date.dayOfWeek),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = entry.date.format(DateTimeFormatter.ofPattern("dd/MM")),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun shortVietnameseWeekday(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "T2"
    DayOfWeek.TUESDAY -> "T3"
    DayOfWeek.WEDNESDAY -> "T4"
    DayOfWeek.THURSDAY -> "T5"
    DayOfWeek.FRIDAY -> "T6"
    DayOfWeek.SATURDAY -> "T7"
    DayOfWeek.SUNDAY -> "CN"
}
