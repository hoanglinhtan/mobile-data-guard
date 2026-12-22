package com.dataguard.app.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dataguard.app.domain.ByteFormatter
import com.dataguard.app.domain.DailyUsageEntry
import com.dataguard.app.ui.HistoryFilter
import com.dataguard.app.ui.MainUiState
import com.dataguard.app.ui.components.WeeklyUsageChartCard
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(
    state: MainUiState,
    onSelectFilter: (HistoryFilter) -> Unit,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val history = state.snapshot.weeklyHistory
    val totalBytes = history.sumOf { entryBytes(it, state.historyFilter) }
    val avgBytes = if (history.isNotEmpty()) totalBytes / history.size else 0L
    val peakEntry = history.maxByOrNull { entryBytes(it, state.historyFilter) }
    val selectedEntry = history.getOrNull(state.selectedHistoryIndex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Filter chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HistoryFilter.entries.forEach { filter ->
                FilterChip(
                    selected = state.historyFilter == filter,
                    onClick = { onSelectFilter(filter) },
                    label = { Text(filter.label) }
                )
            }
        }

        // 7-day summary stats
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryStatCard(
                label = "Tổng 7 ngày",
                value = ByteFormatter.formatBytes(totalBytes),
                modifier = Modifier.weight(1f)
            )
            SummaryStatCard(
                label = "TB / ngày",
                value = ByteFormatter.formatBytes(avgBytes),
                modifier = Modifier.weight(1f)
            )
            SummaryStatCard(
                label = "Cao nhất",
                value = peakEntry?.let {
                    ByteFormatter.formatBytes(entryBytes(it, state.historyFilter))
                } ?: "0 B",
                modifier = Modifier.weight(1f)
            )
        }

        // 7-day bar chart
        WeeklyUsageChartCard(
            entries = history,
            filter = state.historyFilter,
            settings = state.settings,
            selectedIndex = state.selectedHistoryIndex,
            onSelectDay = onSelectDay
        )

        // Selected day details card
        if (selectedEntry != null) {
            SelectedDayDetailCard(entry = selectedEntry)
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

private fun entryBytes(entry: DailyUsageEntry, filter: HistoryFilter): Long {
    return when (filter) {
        HistoryFilter.MOBILE -> entry.mobile.totalBytes
        HistoryFilter.WIFI -> entry.wifi.totalBytes
        HistoryFilter.BOTH -> entry.mobile.totalBytes + entry.wifi.totalBytes
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SelectedDayDetailCard(entry: DailyUsageEntry) {
    val dateLabel = entry.date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Chi tiết ngày $dateLabel",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            DetailRow(
                title = "Dữ liệu di động (4G/5G)",
                total = ByteFormatter.formatBytes(entry.mobile.totalBytes),
                breakdown = "Tải xuống ${ByteFormatter.formatBytes(entry.mobile.rxBytes)} · Tải lên ${ByteFormatter.formatBytes(entry.mobile.txBytes)}",
                accentColor = MaterialTheme.colorScheme.primary
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            DetailRow(
                title = "Wi-Fi",
                total = ByteFormatter.formatBytes(entry.wifi.totalBytes),
                breakdown = "Tải xuống ${ByteFormatter.formatBytes(entry.wifi.rxBytes)} · Tải lên ${ByteFormatter.formatBytes(entry.wifi.txBytes)}",
                accentColor = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun DetailRow(
    title: String,
    total: String,
    breakdown: String,
    accentColor: androidx.compose.ui.graphics.Color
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
                text = breakdown,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = total,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
    }
}
