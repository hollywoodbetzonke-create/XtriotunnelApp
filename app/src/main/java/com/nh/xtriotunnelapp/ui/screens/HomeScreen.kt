package com.nh.xtriotunnelapp.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nh.xtriotunnelapp.data.backend.HomeBanner
import com.nh.xtriotunnelapp.data.backend.RemoteAppConfig
import com.nh.xtriotunnelapp.model.ConnectionState
import com.nh.xtriotunnelapp.model.DiagnosticStatus
import com.nh.xtriotunnelapp.ui.components.HomeLiveBannerStrip
import com.nh.xtriotunnelapp.ui.components.LatencyPill
import com.nh.xtriotunnelapp.ui.components.PillTag
import com.nh.xtriotunnelapp.ui.components.RegionBadge
import com.nh.xtriotunnelapp.ui.components.SectionHeader
import com.nh.xtriotunnelapp.ui.components.SurfaceCard
import com.nh.xtriotunnelapp.ui.components.TrafficSparklineChart
import com.nh.xtriotunnelapp.ui.components.formatBytes
import com.nh.xtriotunnelapp.ui.components.formatDuration
import com.nh.xtriotunnelapp.ui.theme.SignalUpload
import com.nh.xtriotunnelapp.viewmodel.TunnelUiState
import java.util.Locale

@Composable
fun HomeScreen(
    state: TunnelUiState,
    onToggleConnection: () -> Unit,
    onReconnect: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onOpenServers: () -> Unit,
    onOpenTweaks: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onToggleAutoReconnect: () -> Unit,
    onTogglePayloadInjection: () -> Unit,
    onToggleSniOverride: () -> Unit,
    onToggleDnsGuard: () -> Unit,
    liveBanners: List<HomeBanner> = emptyList(),
    remoteAppConfig: RemoteAppConfig = RemoteAppConfig(),
    isAdminUnlocked: Boolean = false,
    onOpenAdminEntry: () -> Unit = {}
) {
    val activeServer = state.activeServer
    val activeTweak = state.activeTweak
    val isConnected = state.connectionState == ConnectionState.CONNECTED
    val isBusy = state.connectionState == ConnectionState.CONNECTING ||
        state.connectionState == ConnectionState.HANDSHAKING ||
        state.connectionState == ConnectionState.RECONNECTING

    val passCount = state.diagnostics.count { it.status == DiagnosticStatus.PASS }
    val warnCount = state.diagnostics.count { it.status == DiagnosticStatus.WARN }
    val failCount = state.diagnostics.count { it.status == DiagnosticStatus.FAIL }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Xtriotunnel",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = state.settings.probeMode.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenAdminEntry) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = if (isAdminUnlocked) "Open Admin Panel" else "Admin Unlock",
                            tint = if (isAdminUnlocked) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(onClick = onToggleDarkMode) {
                        Icon(
                            imageVector = if (state.settings.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle Theme",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Live Home Banners & Announcement Notice (from /banners & /app_config)
        if ((remoteAppConfig.announcementEnabled && remoteAppConfig.announcementText.isNotBlank()) || liveBanners.isNotEmpty()) {
            item {
                HomeLiveBannerStrip(
                    config = remoteAppConfig,
                    banners = liveBanners,
                    onBannerClick = onOpenAdminEntry
                )
            }
        }

        // Hero Connection Card
        item {
            ConnectionHeroCard(
                connectionState = state.connectionState,
                durationSeconds = state.sessionDurationSeconds,
                protocolLabel = activeServer?.protocol?.displayName ?: "No Protocol",
                serverName = activeServer?.name ?: "Select Server",
                onToggle = onToggleConnection,
                onReconnect = onReconnect
            )
        }

        // Active Profile & Tweak Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SurfaceCard(
                    modifier = Modifier.clickable(onClick = onOpenServers),
                    borderColor = if (isConnected) {
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RegionBadge(
                            regionCode = activeServer?.regionCode ?: "--",
                            highlighted = isConnected
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeServer?.name ?: "No server selected",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = activeServer?.let { "${it.country} · ${it.protocol.shortCode}" }
                                        ?: "Tap to pick a profile",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (activeServer != null) {
                            LatencyPill(pingMs = activeServer.pingMs)
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }

                SurfaceCard(modifier = Modifier.clickable(onClick = onOpenTweaks)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeTweak?.name ?: "No active tweak",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeTweak?.let {
                                    "${it.networkTag} · ${it.splitMode.label}"
                                } ?: "Tap to choose or build payload",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        PillTag(
                            text = if (state.settings.payloadInjectionEnabled) "INJECT ON" else "DIRECT",
                            containerColor = if (state.settings.payloadInjectionEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (state.settings.payloadInjectionEnabled) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }
        }

        // Live Telemetry Card
        item {
            SurfaceCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "Live Throughput",
                        subtitle = if (isConnected) {
                            "Local engine telemetry · peak ${String.format(Locale.US, "%.1f", state.peakDownMbps)} Mbps"
                        } else if (isBusy) {
                            "Preparing handshake stream..."
                        } else {
                            "Connect to start session monitor"
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelemetryStatTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.ArrowDownward,
                            accent = MaterialTheme.colorScheme.tertiary,
                            label = "Download",
                            speedMbps = state.currentDownMbps,
                            totalBytes = state.sessionBytesDown
                        )
                        TelemetryStatTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.ArrowUpward,
                            accent = SignalUpload,
                            label = "Upload",
                            speedMbps = state.currentUpMbps,
                            totalBytes = state.sessionBytesUp
                        )
                    }
                    TrafficSparklineChart(
                        samples = state.trafficSamples,
                        isConnected = isConnected
                    )
                }
            }
        }

        // Quick Engine Switches
        item {
            SectionHeader(
                title = "Quick Controls",
                subtitle = "Instant profile flags saved offline"
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickToggleCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Autorenew,
                        title = "Auto-Reconnect",
                        checked = state.settings.autoReconnect,
                        onToggle = onToggleAutoReconnect
                    )
                    QuickToggleCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Tune,
                        title = "Payload Inject",
                        checked = state.settings.payloadInjectionEnabled,
                        onToggle = onTogglePayloadInjection
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickToggleCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Security,
                        title = "SNI Override",
                        checked = state.settings.sniOverrideEnabled,
                        onToggle = onToggleSniOverride
                    )
                    QuickToggleCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Dns,
                        title = "DNS Guard",
                        checked = state.settings.dnsGuardEnabled,
                        onToggle = onToggleDnsGuard
                    )
                }
            }
        }

        // Diagnostics & Cumulative Summary
        item {
            SurfaceCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                imageVector = Icons.Rounded.HealthAndSafety,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Profile Health",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        TextButton(onClick = onOpenDiagnostics) {
                            Text("Open Tools")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PillTag(
                            text = "$passCount PASS",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        if (warnCount > 0) {
                            PillTag(
                                text = "$warnCount WARN",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        if (failCount > 0) {
                            PillTag(
                                text = "$failCount FAIL",
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${state.sessions.size} sessions",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total Recorded Traffic",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "↓ ${formatBytes(state.totalRecordedBytesDown)}  ·  ↑ ${formatBytes(state.totalRecordedBytesUp)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionHeroCard(
    connectionState: ConnectionState,
    durationSeconds: Long,
    protocolLabel: String,
    serverName: String,
    onToggle: () -> Unit,
    onReconnect: () -> Unit
) {
    val isConnected = connectionState == ConnectionState.CONNECTED
    val isTransitioning = connectionState == ConnectionState.CONNECTING ||
        connectionState == ConnectionState.HANDSHAKING ||
        connectionState == ConnectionState.RECONNECTING

    val accentColor by animateColorAsState(
        targetValue = when (connectionState) {
            ConnectionState.CONNECTED -> MaterialTheme.colorScheme.tertiary
            ConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.primary
            ConnectionState.CONNECTING,
            ConnectionState.HANDSHAKING,
            ConnectionState.RECONNECTING -> MaterialTheme.colorScheme.secondary
        },
        animationSpec = tween(350),
        label = "accentColor"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweepAngle"
    )

    SurfaceCard(
        borderColor = if (isConnected) {
            accentColor.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Status Pill
            Surface(
                color = accentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isConnected) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = connectionState.label.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Radial Power Control
            Box(
                modifier = Modifier.size(156.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isConnected || isTransitioning) {
                    Box(
                        modifier = Modifier
                            .size(134.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.12f))
                    )
                }
                if (isTransitioning) {
                    Canvas(modifier = Modifier.size(142.dp)) {
                        drawArc(
                            color = accentColor,
                            startAngle = sweepAngle,
                            sweepAngle = 110f,
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                } else {
                    Canvas(modifier = Modifier.size(142.dp)) {
                        drawArc(
                            color = accentColor.copy(alpha = if (isConnected) 0.5f else 0.18f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggle),
                    shape = CircleShape,
                    color = accentColor,
                    shadowElevation = if (isConnected) 8.dp else 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = if (connectionState.isActive) "Disconnect" else "Connect",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = when {
                                    isConnected -> "STOP"
                                    isTransitioning -> "WAIT"
                                    else -> "START"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = formatDuration(durationSeconds),
                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$protocolLabel · $serverName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            androidx.compose.animation.AnimatedVisibility(visible = isConnected) {
                Row(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onReconnect,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Reconnect")
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    accent: Color,
    label: String,
    speedMbps: Float,
    totalBytes: Long
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = String.format(Locale.US, "%.1f", speedMbps),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = " Mbps",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            Text(
                text = "Total ${formatBytes(totalBytes)}",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickToggleCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    SurfaceCard(
        modifier = modifier.clickable(onClick = onToggle),
        borderColor = if (checked) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (checked) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (checked) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Switch(
                    checked = checked,
                    onCheckedChange = { onToggle() }
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
