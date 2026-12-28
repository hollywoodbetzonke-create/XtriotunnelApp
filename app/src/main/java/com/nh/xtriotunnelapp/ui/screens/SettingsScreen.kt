package com.nh.xtriotunnelapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nh.xtriotunnelapp.BuildConfig
import com.nh.xtriotunnelapp.data.TunnelJsonCodec
import com.nh.xtriotunnelapp.model.AppSettings
import com.nh.xtriotunnelapp.model.DnsPreset
import com.nh.xtriotunnelapp.model.ProbeMode
import com.nh.xtriotunnelapp.model.RoutingRuleMode
import com.nh.xtriotunnelapp.ui.components.JsonExportDialog
import com.nh.xtriotunnelapp.ui.components.JsonImportDialog
import com.nh.xtriotunnelapp.ui.components.PillTag
import com.nh.xtriotunnelapp.ui.components.SurfaceCard
import com.nh.xtriotunnelapp.viewmodel.TunnelUiState

@Composable
fun SettingsScreen(
    state: TunnelUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onToggleSplitApp: (String) -> Unit,
    onAddSplitApp: (String, String) -> Boolean,
    onRemoveSplitApp: (String) -> Unit,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String) -> Result<String>,
    onClearHistory: () -> Unit,
    onResetAllSampleData: () -> Unit,
    onNotify: (String) -> Unit,
    isAdminUnlocked: Boolean = false,
    adminProductCount: Int = 0,
    adminPendingOrderCount: Int = 0,
    onOpenAdminEntry: () -> Unit = {},
    onLockAdmin: () -> Unit = {}
) {
    val settings = state.settings
    var primaryDnsText by remember(settings.primaryDns) { mutableStateOf(settings.primaryDns) }
    var secondaryDnsText by remember(settings.secondaryDns) { mutableStateOf(settings.secondaryDns) }
    var dnsError by remember { mutableStateOf<String?>(null) }

    var showAddAppDialog by remember { mutableStateOf(false) }
    var newAppLabel by remember { mutableStateOf("") }
    var newAppPackage by remember { mutableStateOf("") }

    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Offline preferences, DNS, routing, and backup",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Appearance
        item {
            SurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionTitle(Icons.Rounded.DarkMode, "Appearance")
                    SettingsSwitchRow(
                        title = "Dark Mode",
                        subtitle = "Switch between Warm Light and Dark Obsidian themes",
                        checked = settings.darkMode,
                        onToggle = { onUpdateSettings { it.copy(darkMode = !it.darkMode) } }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "Compact Console Logs",
                        subtitle = "Fit more log rows on screen at once",
                        checked = settings.compactLogs,
                        onToggle = { onUpdateSettings { it.copy(compactLogs = !it.compactLogs) } }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "Show Server Load Bars",
                        subtitle = "Display utilization bars inside Server cards",
                        checked = settings.showLatencyBars,
                        onToggle = { onUpdateSettings { it.copy(showLatencyBars = !it.showLatencyBars) } }
                    )
                }
            }
        }

        // Tunnel Engine
        item {
            SurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionTitle(Icons.Rounded.Tune, "Tunnel Engine")
                    Text(
                        text = "Engine Mode",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProbeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.probeMode == mode,
                                onClick = { onUpdateSettings { it.copy(probeMode = mode) } },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Text(
                        text = settings.probeMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsSwitchRow(
                        title = "Auto-Reconnect",
                        subtitle = "Keep reconnect policy enabled on active profile",
                        checked = settings.autoReconnect,
                        onToggle = { onUpdateSettings { it.copy(autoReconnect = !it.autoReconnect) } }
                    )
                    SettingsSwitchRow(
                        title = "UDP Forwarding",
                        subtitle = "Include UDP relay flag for voice and gaming profiles",
                        checked = settings.udpForwarding,
                        onToggle = { onUpdateSettings { it.copy(udpForwarding = !it.udpForwarding) } }
                    )
                    SettingsSwitchRow(
                        title = "IPv6 Routing",
                        subtitle = "Enable dual-stack address preference",
                        checked = settings.ipv6Enabled,
                        onToggle = { onUpdateSettings { it.copy(ipv6Enabled = !it.ipv6Enabled) } }
                    )
                    SettingsSwitchRow(
                        title = "Bypass LAN Addresses",
                        subtitle = "Keep local 192.168.x.x / 10.x.x.x traffic direct",
                        checked = settings.bypassLan,
                        onToggle = { onUpdateSettings { it.copy(bypassLan = !it.bypassLan) } }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Keep-Alive Interval: ${settings.keepAliveSeconds}s",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = settings.keepAliveSeconds.toFloat(),
                        onValueChange = { value ->
                            onUpdateSettings { it.copy(keepAliveSeconds = value.toInt()) }
                        },
                        valueRange = 15f..120f
                    )

                    Text(
                        text = "Connection Timeout: ${settings.timeoutSeconds}s",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = settings.timeoutSeconds.toFloat(),
                        onValueChange = { value ->
                            onUpdateSettings { it.copy(timeoutSeconds = value.toInt()) }
                        },
                        valueRange = 5f..60f
                    )

                    Text(
                        text = "MTU Size: ${settings.mtuSize} bytes",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1280, 1360, 1400, 1420, 1500).forEach { mtu ->
                            FilterChip(
                                selected = settings.mtuSize == mtu,
                                onClick = { onUpdateSettings { it.copy(mtuSize = mtu) } },
                                label = { Text("$mtu") }
                            )
                        }
                    }
                }
            }
        }

        // DNS Resolver
        item {
            SurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionTitle(Icons.Rounded.Dns, "DNS Resolvers")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DnsPreset.entries.filter { it != DnsPreset.CUSTOM }.forEach { preset ->
                            val selected = settings.primaryDns == preset.primary &&
                                settings.secondaryDns == preset.secondary
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    primaryDnsText = preset.primary
                                    secondaryDnsText = preset.secondary
                                    dnsError = null
                                    onUpdateSettings {
                                        it.copy(
                                            primaryDns = preset.primary,
                                            secondaryDns = preset.secondary
                                        )
                                    }
                                    onNotify("DNS set to ${preset.label}")
                                },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = primaryDnsText,
                            onValueChange = { primaryDnsText = it; dnsError = null },
                            label = { Text("Primary IPv4") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = secondaryDnsText,
                            onValueChange = { secondaryDnsText = it; dnsError = null },
                            label = { Text("Secondary IPv4") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (dnsError != null) {
                        Text(
                            text = dnsError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = {
                            if (!TunnelJsonCodec.isValidIpv4(primaryDnsText) ||
                                !TunnelJsonCodec.isValidIpv4(secondaryDnsText)
                            ) {
                                dnsError = "Enter valid IPv4 addresses (e.g. 1.1.1.1)."
                            } else {
                                onUpdateSettings {
                                    it.copy(
                                        primaryDns = primaryDnsText.trim(),
                                        secondaryDns = secondaryDnsText.trim()
                                    )
                                }
                                onNotify("Custom DNS saved")
                            }
                        }
                    ) {
                        Text("Apply DNS")
                    }
                }
            }
        }

        // Split Tunneling Rules
        item {
            SurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SettingsSectionTitle(Icons.Rounded.Apps, "Split Tunneling")
                        TextButton(onClick = { showAddAppDialog = true }) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add App")
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RoutingRuleMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.routingRuleMode == mode,
                                onClick = { onUpdateSettings { it.copy(routingRuleMode = mode) } },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    state.splitApps.forEachIndexed { idx, app ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = app.enabled,
                                onCheckedChange = { onToggleSplitApp(app.packageName) }
                            )
                            IconButton(onClick = { onRemoveSplitApp(app.packageName) }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Remove rule",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (idx < state.splitApps.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }

        // Backup & Data
        item {
            SurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsSectionTitle(Icons.Rounded.Backup, "Backup & Data")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = { showExportDialog = true }
                        ) {
                            Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = { showImportDialog = true }
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = onClearHistory
                        ) {
                            Text("Clear History")
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = { showResetConfirm = true }
                        ) {
                            Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset Data", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Admin Panel Entry (Single APK: User + Admin via Secret PIN)
        item {
            SurfaceCard(
                borderColor = if (isAdminUnlocked) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsSectionTitle(Icons.Rounded.AdminPanelSettings, "Admin Panel")
                    Text(
                        text = if (isAdminUnlocked) {
                            "Unlocked · Manage items, orders, live banners, maintenance mode & force updates."
                        } else {
                            "Protected by secret PIN. Unlock to manage Firebase RTDB store items, banners & remote config."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillTag(
                            text = if (isAdminUnlocked) "UNLOCKED" else "LOCKED",
                            containerColor = if (isAdminUnlocked) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (isAdminUnlocked) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        PillTag(text = "$adminProductCount Items")
                        PillTag(text = "$adminPendingOrderCount Pending")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            modifier = Modifier.weight(1f),
                            onClick = onOpenAdminEntry
                        ) {
                            Icon(
                                imageVector = if (isAdminUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAdminUnlocked) "Open Admin" else "Unlock Admin")
                        }
                        if (isAdminUnlocked) {
                            OutlinedButton(onClick = onLockAdmin) {
                                Text("Lock")
                            }
                        }
                    }
                }
            }
        }

        // About
        item {
            SurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSectionTitle(Icons.Rounded.Info, "About Xtriotunnel App")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Version", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Package ID", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(BuildConfig.APPLICATION_ID, style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillTag(text = "${state.servers.size} Servers")
                        PillTag(text = "${state.tweaks.size} Tweaks")
                        PillTag(text = "${state.sessions.size} Sessions")
                    }
                }
            }
        }
    }

    if (showAddAppDialog) {
        AlertDialog(
            onDismissRequest = { showAddAppDialog = false },
            title = { Text("Add Split-Tunnel App") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newAppLabel,
                        onValueChange = { newAppLabel = it },
                        label = { Text("App Label") },
                        placeholder = { Text("My Browser") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newAppPackage,
                        onValueChange = { newAppPackage = it },
                        label = { Text("Package Name") },
                        placeholder = { Text("com.example.browser") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAppDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onAddSplitApp(newAppLabel, newAppPackage)) {
                            newAppLabel = ""
                            newAppPackage = ""
                            showAddAppDialog = false
                        }
                    }
                ) {
                    Text("Add Rule")
                }
            }
        )
    }

    if (showExportDialog) {
        JsonExportDialog(
            title = "Export Full Backup",
            jsonContent = onExportBackupJson(),
            onDismiss = { showExportDialog = false },
            onCopied = { onNotify("Backup JSON copied to clipboard") }
        )
    }

    if (showImportDialog) {
        JsonImportDialog(
            title = "Restore Full Backup",
            hint = "Paste a backup JSON exported from Xtriotunnel App.",
            onDismiss = { showImportDialog = false },
            onImport = onImportBackupJson
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Data?") },
            text = { Text("This restores default sample servers, tweaks, split-app rules, and settings.") },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetAllSampleData()
                        showResetConfirm = false
                    }
                ) {
                    Text("Reset", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionTitle(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}
