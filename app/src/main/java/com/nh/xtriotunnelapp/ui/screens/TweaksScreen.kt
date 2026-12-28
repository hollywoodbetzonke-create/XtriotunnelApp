package com.nh.xtriotunnelapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nh.xtriotunnelapp.data.TunnelJsonCodec
import com.nh.xtriotunnelapp.model.PayloadBuilderState
import com.nh.xtriotunnelapp.model.PayloadTweak
import com.nh.xtriotunnelapp.model.SplitMode
import com.nh.xtriotunnelapp.model.TunnelProtocol
import com.nh.xtriotunnelapp.ui.components.EmptyStatePanel
import com.nh.xtriotunnelapp.ui.components.PillTag
import com.nh.xtriotunnelapp.ui.components.SurfaceCard
import com.nh.xtriotunnelapp.ui.components.TweakEditorDialog
import com.nh.xtriotunnelapp.viewmodel.TunnelUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TweaksScreen(
    state: TunnelUiState,
    onSelectTweak: (String) -> Unit,
    onSaveTweak: (PayloadTweak) -> Unit,
    onDuplicateTweak: (PayloadTweak) -> Unit,
    onDeleteTweak: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onUpdateBuilder: ((PayloadBuilderState) -> PayloadBuilderState) -> Unit,
    onSaveBuilderAsTweak: (String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Saved, 1 = Builder
    var searchQuery by remember { mutableStateOf("") }
    var selectedProtocol by remember { mutableStateOf<TunnelProtocol?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editingTweak by remember { mutableStateOf<PayloadTweak?>(null) }
    var deleteCandidate by remember { mutableStateOf<PayloadTweak?>(null) }
    var showSaveBuilderDialog by remember { mutableStateOf(false) }
    var builderSaveName by remember { mutableStateOf("") }
    var builderSaveTag by remember { mutableStateOf("Custom") }

    val filteredTweaks = remember(state.tweaks, searchQuery, selectedProtocol) {
        val q = searchQuery.trim().lowercase()
        state.tweaks.filter { twk ->
            val protoMatch = selectedProtocol == null || twk.protocol == selectedProtocol
            val queryMatch = q.isEmpty() ||
                twk.name.lowercase().contains(q) ||
                twk.networkTag.lowercase().contains(q) ||
                twk.description.lowercase().contains(q) ||
                twk.payloadTemplate.lowercase().contains(q)
            protoMatch && queryMatch
        }.sortedWith(compareByDescending<PayloadTweak> { it.isFavorite }.thenByDescending { it.updatedAtMillis })
    }

    val generatedPayload = remember(state.builderState) {
        TunnelJsonCodec.buildPayloadTemplate(state.builderState)
    }
    val builderValidation = remember(generatedPayload) {
        TunnelJsonCodec.validatePayload(generatedPayload)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = {
                        editingTweak = null
                        showEditor = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "New Tweak")
                }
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Tweaks & Payloads", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${state.tweaks.size} saved templates",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selectedTab == 0) {
                        IconButton(onClick = onResetDefaults) {
                            Icon(Icons.Rounded.Restore, contentDescription = "Reset Defaults")
                        }
                    }
                }
            }

            // Pill Tab Switcher
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf("Saved Tweaks", "Payload Builder").forEachIndexed { idx, label ->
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
                        placeholder = { Text("Search tweaks, tags, or payload headers") },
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

                if (filteredTweaks.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Code,
                            title = "No matching tweaks",
                            description = "Adjust filters or generate a fresh payload in the Builder tab."
                        )
                    }
                } else {
                    items(filteredTweaks, key = { it.id }) { tweak ->
                        TweakCard(
                            tweak = tweak,
                            isActive = tweak.id == state.activeTweak?.id,
                            onApply = { onSelectTweak(tweak.id) },
                            onToggleFavorite = { onToggleFavorite(tweak.id) },
                            onCopy = {
                                clipboard.setText(AnnotatedString(tweak.payloadTemplate))
                                onNotify("Copied payload for ${tweak.name}")
                            },
                            onEdit = {
                                editingTweak = tweak
                                showEditor = true
                            },
                            onDuplicate = { onDuplicateTweak(tweak) },
                            onDelete = { deleteCandidate = tweak }
                        )
                    }
                }
            } else {
                // Interactive Payload Builder
                item {
                    SurfaceCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Request Configuration", style = MaterialTheme.typography.titleMedium)

                            Text(
                                text = "HTTP Method",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("GET", "POST", "CONNECT", "HEAD", "PUT", "OPTIONS").forEach { method ->
                                    FilterChip(
                                        selected = state.builderState.method == method,
                                        onClick = { onUpdateBuilder { it.copy(method = method) } },
                                        label = { Text(method) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = state.builderState.bugHost,
                                onValueChange = { v -> onUpdateBuilder { it.copy(bugHost = v) } },
                                label = { Text("Bug Host / SNI Domain") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = state.builderState.path,
                                onValueChange = { v -> onUpdateBuilder { it.copy(path = v) } },
                                label = { Text("Request Path") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Split Strategy",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SplitMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = state.builderState.splitMode == mode,
                                        onClick = { onUpdateBuilder { it.copy(splitMode = mode) } },
                                        label = { Text(mode.label) }
                                    )
                                }
                            }

                            Text(
                                text = "Header Flags",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            BuilderToggleRow("Keep-Alive", state.builderState.keepAlive) {
                                onUpdateBuilder { s -> s.copy(keepAlive = !s.keepAlive) }
                            }
                            BuilderToggleRow("WebSocket Upgrade", state.builderState.webSocketUpgrade) {
                                onUpdateBuilder { s -> s.copy(webSocketUpgrade = !s.webSocketUpgrade) }
                            }
                            BuilderToggleRow("X-Online-Host", state.builderState.onlineHost) {
                                onUpdateBuilder { s -> s.copy(onlineHost = !s.onlineHost) }
                            }
                            BuilderToggleRow("X-Forward-Host", state.builderState.forwardHost) {
                                onUpdateBuilder { s -> s.copy(forwardHost = !s.forwardHost) }
                            }
                            BuilderToggleRow("Reverse Proxy (X-Forwarded-For)", state.builderState.reverseProxy) {
                                onUpdateBuilder { s -> s.copy(reverseProxy = !s.reverseProxy) }
                            }
                            BuilderToggleRow("Dual CONNECT Prefix", state.builderState.dualConnect) {
                                onUpdateBuilder { s -> s.copy(dualConnect = !s.dualConnect) }
                            }
                            BuilderToggleRow("User-Agent Header", state.builderState.userAgent) {
                                onUpdateBuilder { s -> s.copy(userAgent = !s.userAgent) }
                            }

                            OutlinedTextField(
                                value = state.builderState.customHeaders,
                                onValueChange = { v -> onUpdateBuilder { it.copy(customHeaders = v) } },
                                label = { Text("Extra Headers (one per line)") },
                                placeholder = { Text("X-Custom-Tag: xtrio") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "Insert Token",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("[host]", "[host_port]", "[protocol]", "[ua]", "[crlf]").forEach { token ->
                                    AssistChip(
                                        onClick = {
                                            onUpdateBuilder { s ->
                                                val prefix = if (s.customHeaders.isBlank()) "" else "${s.customHeaders}\n"
                                                s.copy(customHeaders = "${prefix}X-Token: $token")
                                            }
                                        },
                                        label = { Text(token) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Preview & Validation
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
                                Text("Generated Payload", style = MaterialTheme.typography.titleMedium)
                                PillTag(
                                    text = if (builderValidation.isValid && builderValidation.warnings.isEmpty()) {
                                        "SYNTAX OK"
                                    } else if (builderValidation.isValid) {
                                        "${builderValidation.warnings.size} WARN"
                                    } else {
                                        "${builderValidation.errors.size} ERROR"
                                    },
                                    containerColor = when {
                                        !builderValidation.isValid -> MaterialTheme.colorScheme.errorContainer
                                        builderValidation.warnings.isNotEmpty() -> MaterialTheme.colorScheme.secondaryContainer
                                        else -> MaterialTheme.colorScheme.tertiaryContainer
                                    },
                                    contentColor = when {
                                        !builderValidation.isValid -> MaterialTheme.colorScheme.onErrorContainer
                                        builderValidation.warnings.isNotEmpty() -> MaterialTheme.colorScheme.onSecondaryContainer
                                        else -> MaterialTheme.colorScheme.onTertiaryContainer
                                    }
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = generatedPayload,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            builderValidation.errors.forEach { msg ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                            builderValidation.warnings.forEach { msg ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        clipboard.setText(AnnotatedString(generatedPayload))
                                        onNotify("Generated payload copied")
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy")
                                }
                                Button(
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        builderSaveName = "${state.builderState.method} ${state.builderState.bugHost.substringBefore('.')}"
                                        showSaveBuilderDialog = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Tweak")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        TweakEditorDialog(
            initial = editingTweak,
            onDismiss = { showEditor = false },
            onSave = { tweak ->
                onSaveTweak(tweak)
                showEditor = false
            }
        )
    }

    if (showSaveBuilderDialog) {
        AlertDialog(
            onDismissRequest = { showSaveBuilderDialog = false },
            title = { Text("Save Generated Tweak") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = builderSaveName,
                        onValueChange = { builderSaveName = it },
                        label = { Text("Tweak Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = builderSaveTag,
                        onValueChange = { builderSaveTag = it },
                        label = { Text("Network Tag") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveBuilderDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveBuilderAsTweak(builderSaveName, builderSaveTag)
                        showSaveBuilderDialog = false
                        selectedTab = 0
                    }
                ) {
                    Text("Save & Apply")
                }
            }
        )
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Tweak?") },
            text = { Text("Remove '${target.name}' from saved tweaks?") },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTweak(target.id)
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
private fun BuilderToggleRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}

@Composable
private fun TweakCard(
    tweak: PayloadTweak,
    isActive: Boolean,
    onApply: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    SurfaceCard(
        modifier = Modifier.clickable(onClick = onApply),
        borderColor = if (isActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tweak.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isActive) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (tweak.description.isNotBlank()) {
                        Text(
                            text = tweak.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (tweak.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (tweak.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Copy Payload") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                            onClick = { menuExpanded = false; onCopy() }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                            onClick = { menuExpanded = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate") },
                            leadingIcon = { Icon(Icons.Rounded.Add, null) },
                            onClick = { menuExpanded = false; onDuplicate() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tweak.payloadTemplate,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillTag(
                    text = tweak.protocol.shortCode,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                PillTag(text = tweak.networkTag)
                PillTag(text = tweak.splitMode.label)
                Spacer(Modifier.weight(1f))
                if (tweak.sniHost.isNotBlank()) {
                    Text(
                        text = tweak.sniHost,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
