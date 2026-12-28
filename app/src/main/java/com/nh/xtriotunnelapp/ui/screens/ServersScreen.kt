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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nh.xtriotunnelapp.data.TunnelJsonCodec
import com.nh.xtriotunnelapp.model.ServerProfile
import com.nh.xtriotunnelapp.model.ServerSortOption
import com.nh.xtriotunnelapp.model.TunnelProtocol
import com.nh.xtriotunnelapp.ui.components.EmptyStatePanel
import com.nh.xtriotunnelapp.ui.components.JsonExportDialog
import com.nh.xtriotunnelapp.ui.components.JsonImportDialog
import com.nh.xtriotunnelapp.ui.components.LatencyPill
import com.nh.xtriotunnelapp.ui.components.PillTag
import com.nh.xtriotunnelapp.ui.components.RegionBadge
import com.nh.xtriotunnelapp.ui.components.ServerEditorDialog
import com.nh.xtriotunnelapp.ui.components.SurfaceCard
import com.nh.xtriotunnelapp.ui.theme.SignalFair
import com.nh.xtriotunnelapp.ui.theme.SignalGood
import com.nh.xtriotunnelapp.ui.theme.SignalPoor
import com.nh.xtriotunnelapp.viewmodel.TunnelUiState

@Composable
fun ServersScreen(
    state: TunnelUiState,
    onSelectServer: (String) -> Unit,
    onSaveServer: (ServerProfile) -> Unit,
    onDuplicateServer: (ServerProfile) -> Unit,
    onDeleteServer: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRunPingChecks: () -> Unit,
    onImportServersJson: (String) -> Result<Int>,
    onExportServersJson: () -> String,
    onNotify: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedProtocol by remember { mutableStateOf<TunnelProtocol?>(null) }
    var sortOption by remember { mutableStateOf(ServerSortOption.PING) }
    var editingServer by remember { mutableStateOf<ServerProfile?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<ServerProfile?>(null) }

    val filteredServers = remember(state.servers, searchQuery, selectedProtocol, sortOption) {
        val q = searchQuery.trim().lowercase()
        val matching = state.servers.filter { srv ->
            val matchesProto = selectedProtocol == null || srv.protocol == selectedProtocol
            val matchesQuery = q.isEmpty() ||
                srv.name.lowercase().contains(q) ||
                srv.country.lowercase().contains(q) ||
                srv.regionCode.lowercase().contains(q) ||
                srv.host.lowercase().contains(q) ||
                srv.protocol.displayName.lowercase().contains(q)
            matchesProto && matchesQuery
        }
        when (sortOption) {
            ServerSortOption.PING -> matching.sortedBy { it.pingMs }
            ServerSortOption.NAME -> matching.sortedBy { it.name.lowercase() }
            ServerSortOption.LOAD -> matching.sortedBy { it.loadPercent }
            ServerSortOption.FAVORITES -> matching.sortedWith(
                compareByDescending<ServerProfile> { it.isFavorite }.thenBy { it.pingMs }
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingServer = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add Server")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Servers",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${state.servers.size} profiles · ${state.servers.count { it.isFavorite }} favorites",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showImportDialog = true }) {
                            Icon(Icons.Rounded.Download, contentDescription = "Import JSON")
                        }
                        IconButton(onClick = { showExportDialog = true }) {
                            Icon(Icons.Rounded.Upload, contentDescription = "Export JSON")
                        }
                        IconButton(onClick = onRunPingChecks, enabled = !state.isPinging) {
                            if (state.isPinging) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Rounded.NetworkCheck, contentDescription = "Ping All")
                            }
                        }
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search name, country, host, or protocol") },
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

            // Protocol filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedProtocol == null,
                        onClick = { selectedProtocol = null },
                        label = { Text("All") }
                    )
                    TunnelProtocol.entries.forEach { proto ->
                        FilterChip(
                            selected = selectedProtocol == proto,
                            onClick = {
                                selectedProtocol = if (selectedProtocol == proto) null else proto
                            },
                            label = { Text(proto.shortCode) }
                        )
                    }
                }
            }

            // Sort chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sort:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ServerSortOption.entries.forEach { option ->
                        FilterChip(
                            selected = sortOption == option,
                            onClick = { sortOption = option },
                            label = { Text(option.label) }
                        )
                    }
                }
            }

            if (filteredServers.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Storage,
                        title = "No matching servers",
                        description = "Clear your search or add a new Xtriotunnel server profile."
                    )
                }
            } else {
                items(filteredServers, key = { it.id }) { server ->
                    ServerProfileCard(
                        server = server,
                        isSelected = server.id == state.activeServer?.id,
                        showLoadBar = state.settings.showLatencyBars,
                        onSelect = { onSelectServer(server.id) },
                        onToggleFavorite = { onToggleFavorite(server.id) },
                        onEdit = {
                            editingServer = server
                            showEditor = true
                        },
                        onCopyUri = {
                            clipboard.setText(AnnotatedString(TunnelJsonCodec.buildConfigUri(server)))
                            onNotify("Copied URI for ${server.name}")
                        },
                        onDuplicate = { onDuplicateServer(server) },
                        onDelete = { deleteCandidate = server }
                    )
                }
            }
        }
    }

    if (showEditor) {
        ServerEditorDialog(
            initial = editingServer,
            onDismiss = { showEditor = false },
            onSave = { profile ->
                onSaveServer(profile)
                showEditor = false
            }
        )
    }

    if (showExportDialog) {
        JsonExportDialog(
            title = "Export Server Profiles",
            jsonContent = onExportServersJson(),
            onDismiss = { showExportDialog = false },
            onCopied = { onNotify("Server JSON copied to clipboard") }
        )
    }

    if (showImportDialog) {
        JsonImportDialog(
            title = "Import Server JSON",
            hint = "Paste a JSON array of servers, a single server object, or a full backup.",
            onDismiss = { showImportDialog = false },
            onImport = { raw ->
                onImportServersJson(raw).map { count -> "Imported $count server(s)" }
            }
        )
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Server?") },
            text = { Text("Remove '${target.name}' from your saved profiles?") },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteServer(target.id)
                        deleteCandidate = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }
}

@Composable
private fun ServerProfileCard(
    server: ServerProfile,
    isSelected: Boolean,
    showLoadBar: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onCopyUri: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val loadFraction = (server.loadPercent / 100f).coerceIn(0f, 1f)
    val loadColor = when {
        server.loadPercent < 50 -> SignalGood
        server.loadPercent < 78 -> SignalFair
        else -> SignalPoor
    }

    SurfaceCard(
        modifier = Modifier.clickable(onClick = onSelect),
        borderColor = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RegionBadge(regionCode = server.regionCode, highlighted = isSelected)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = server.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "${server.host}:${server.port}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (server.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (server.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                            onClick = { menuExpanded = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy Config URI") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                            onClick = { menuExpanded = false; onCopyUri() }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate") },
                            leadingIcon = { Icon(Icons.Rounded.Add, null) },
                            onClick = { menuExpanded = false; onDuplicate() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error)
                            },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PillTag(
                    text = server.protocol.shortCode,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                PillTag(text = server.tlsVersion)
                Text(
                    text = server.country,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                LatencyPill(pingMs = server.pingMs)
            }

            if (showLoadBar) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Load ${server.loadPercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { loadFraction },
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = loadColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}
