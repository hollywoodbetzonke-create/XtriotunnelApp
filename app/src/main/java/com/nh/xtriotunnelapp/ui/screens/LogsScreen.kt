package com.nh.xtriotunnelapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.xtriotunnelapp.data.TunnelJsonCodec
import com.nh.xtriotunnelapp.model.DiagnosticStatus
import com.nh.xtriotunnelapp.model.LogLevel
import com.nh.xtriotunnelapp.model.TunnelProtocol
import com.nh.xtriotunnelapp.ui.components.EmptyStatePanel
import com.nh.xtriotunnelapp.ui.components.PillTag
import com.nh.xtriotunnelapp.ui.components.RegionBadge
import com.nh.xtriotunnelapp.ui.components.SectionHeader
import com.nh.xtriotunnelapp.ui.components.SurfaceCard
import com.nh.xtriotunnelapp.ui.components.formatBytes
import com.nh.xtriotunnelapp.ui.components.formatClockTime
import com.nh.xtriotunnelapp.ui.components.formatDateShort
import com.nh.xtriotunnelapp.ui.components.formatDuration
import com.nh.xtriotunnelapp.viewmodel.TunnelUiState
import java.util.Locale

@Composable
fun LogsScreen(
    state: TunnelUiState,
    initialTab: Int = 0,
    onClearLogs: () -> Unit,
    onExportLogsText: () -> String,
    onRunDiagnostics: () -> Unit,
    onClearHistory: () -> Unit,
    onNotify: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }
    var levelFilter by remember { mutableStateOf<LogLevel?>(null) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }

    // MTU & Bandwidth calculator state
    var dataCapGb by remember { mutableFloatStateOf(10f) }
    var targetSpeedMbps by remember { mutableFloatStateOf(20f) }
    var overheadPct by remember { mutableFloatStateOf(12f) }
    var calcProtocol by remember { mutableStateOf(state.activeServer?.protocol ?: TunnelProtocol.WEBSOCKET) }

    val estimate = remember(dataCapGb, targetSpeedMbps, overheadPct, calcProtocol) {
        TunnelJsonCodec.calculateMtuEstimate(
            dataCapGb = dataCapGb.toDouble(),
            targetSpeedMbps = targetSpeedMbps.toDouble(),
            overheadPercent = overheadPct.toDouble(),
            protocol = calcProtocol
        )
    }

    val filteredLogs = remember(state.logs, searchQuery, levelFilter) {
        val q = searchQuery.trim().lowercase()
        state.logs.filter { entry ->
            val matchLevel = levelFilter == null || entry.level == levelFilter
            val matchQuery = q.isEmpty() ||
                entry.message.lowercase().contains(q) ||
                entry.source.lowercase().contains(q) ||
                entry.level.tag.lowercase().contains(q)
            matchLevel && matchQuery
        }.reversed()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Logs & Diagnostics", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${state.logs.size} events · ${state.sessions.size} recorded sessions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selectedTab == 0) {
                    Row {
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(onExportLogsText()))
                                onNotify("Logs copied to clipboard")
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Logs")
                        }
                        IconButton(onClick = onClearLogs) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear Logs")
                        }
                    }
                }
            }
        }

        // Tab switcher
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("Live Console", "Tools & History").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.surface
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { selectedTab = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (selectedTab == 0) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter log messages or module") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = levelFilter == null,
                        onClick = { levelFilter = null },
                        label = { Text("All") }
                    )
                    LogLevel.entries.forEach { level ->
                        FilterChip(
                            selected = levelFilter == level,
                            onClick = { levelFilter = if (levelFilter == level) null else level },
                            label = { Text(level.tag) }
                        )
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Terminal,
                        title = "No matching logs",
                        description = "Try clearing the filter or connect a profile to stream events."
                    )
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF121A1A),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(if (state.settings.compactLogs) 4.dp else 8.dp)
                        ) {
                            filteredLogs.forEach { entry ->
                                val tagColor = when (entry.level) {
                                    LogLevel.CORE -> Color(0xFF2DD4BF)
                                    LogLevel.INFO -> Color(0xFF60A5FA)
                                    LogLevel.DEBUG -> Color(0xFFA0ACA9)
                                    LogLevel.WARN -> Color(0xFFFBBF24)
                                    LogLevel.ERROR -> Color(0xFFF87171)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = formatClockTime(entry.timestampMillis),
                                            color = Color(0xFF7D8E8C),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = if (state.settings.compactLogs) 10.sp else 11.sp
                                        )
                                        Text(
                                            text = entry.level.tag,
                                            color = tagColor,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (state.settings.compactLogs) 10.sp else 11.sp
                                        )
                                        Text(
                                            text = "[${entry.source}]",
                                            color = Color(0xFFCBD5D3),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = if (state.settings.compactLogs) 10.sp else 11.sp
                                        )
                                    }
                                    Text(
                                        text = entry.message,
                                        color = Color(0xFFF1EFEA),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = if (state.settings.compactLogs) 11.sp else 12.sp,
                                        lineHeight = if (state.settings.compactLogs) 15.sp else 17.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Diagnostics Suite
            item {
                SurfaceCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.HealthAndSafety,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text("Config Diagnostics", style = MaterialTheme.typography.titleMedium)
                            }
                            Button(
                                onClick = onRunDiagnostics,
                                enabled = !state.isRunningDiagnostics
                            ) {
                                if (state.isRunningDiagnostics) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("Run Suite")
                            }
                        }

                        state.diagnostics.forEachIndexed { idx, result ->
                            val icon = when (result.status) {
                                DiagnosticStatus.PASS -> Icons.Rounded.CheckCircle
                                DiagnosticStatus.WARN -> Icons.Rounded.Warning
                                DiagnosticStatus.FAIL -> Icons.Rounded.Error
                            }
                            val tint = when (result.status) {
                                DiagnosticStatus.PASS -> MaterialTheme.colorScheme.tertiary
                                DiagnosticStatus.WARN -> MaterialTheme.colorScheme.secondary
                                DiagnosticStatus.FAIL -> MaterialTheme.colorScheme.error
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(result.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = result.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                PillTag(
                                    text = result.status.label,
                                    containerColor = tint.copy(alpha = 0.14f),
                                    contentColor = tint
                                )
                            }
                            if (idx < state.diagnostics.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            // MTU & Bandwidth Estimator
            item {
                SurfaceCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Calculate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text("MTU & Bandwidth Estimator", style = MaterialTheme.typography.titleMedium)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TunnelProtocol.entries.forEach { proto ->
                                FilterChip(
                                    selected = calcProtocol == proto,
                                    onClick = { calcProtocol = proto },
                                    label = { Text(proto.shortCode) }
                                )
                            }
                        }

                        Text(
                            text = "Data Allowance: ${String.format(Locale.US, "%.0f", dataCapGb)} GB",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = dataCapGb,
                            onValueChange = { dataCapGb = it },
                            valueRange = 1f..100f
                        )

                        Text(
                            text = "Target Speed: ${String.format(Locale.US, "%.0f", targetSpeedMbps)} Mbps",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = targetSpeedMbps,
                            onValueChange = { targetSpeedMbps = it },
                            valueRange = 1f..100f
                        )

                        Text(
                            text = "Tunnel Overhead: ${String.format(Locale.US, "%.0f", overheadPct)}%",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = overheadPct,
                            onValueChange = { overheadPct = it },
                            valueRange = 4f..35f
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EstimatorResultBox(
                                modifier = Modifier.weight(1f),
                                label = "Best MTU",
                                value = "${estimate.recommendedMtu}"
                            )
                            EstimatorResultBox(
                                modifier = Modifier.weight(1f),
                                label = "Efficiency",
                                value = "${String.format(Locale.US, "%.1f", estimate.payloadEfficiencyPercent)}%"
                            )
                            EstimatorResultBox(
                                modifier = Modifier.weight(1f),
                                label = "Duration",
                                value = "${String.format(Locale.US, "%.1f", estimate.estimatedHours)} h"
                            )
                        }
                        Text(
                            text = "Estimated effective throughput: ${String.format(Locale.US, "%.1f", estimate.effectiveThroughputMbps)} Mbps after header overhead.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Session History
            item {
                SectionHeader(
                    title = "Session History",
                    subtitle = "Down ${formatBytes(state.totalRecordedBytesDown)} · Up ${formatBytes(state.totalRecordedBytesUp)}",
                    trailing = {
                        if (state.sessions.isNotEmpty()) {
                            TextButton(onClick = { showClearHistoryConfirm = true }) {
                                Text("Clear", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                )
            }

            if (state.sessions.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.History,
                        title = "No sessions recorded",
                        description = "Connect on the Home tab for a few seconds to record your first session."
                    )
                }
            } else {
                items(state.sessions, key = { it.id }) { session ->
                    SurfaceCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RegionBadge(regionCode = session.regionCode)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.serverName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${session.protocol.shortCode} · ${formatDateShort(session.startedAtMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "↓ ${formatBytes(session.bytesDown)}  ·  ↑ ${formatBytes(session.bytesUp)}  ·  Peak ${String.format(Locale.US, "%.1f", session.peakDownMbps)} Mbps",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            PillTag(text = formatDuration(session.durationSeconds))
                        }
                    }
                }
            }
        }
    }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = { Text("Clear Session History?") },
            text = { Text("This deletes all saved traffic session records from local storage.") },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearHistoryConfirm = false
                    }
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }
}

@Composable
private fun EstimatorResultBox(
    modifier: Modifier = Modifier,
    label: String,
    value: String
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
        }
    }
}
