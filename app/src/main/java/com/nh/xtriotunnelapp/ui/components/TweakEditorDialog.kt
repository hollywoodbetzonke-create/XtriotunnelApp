package com.nh.xtriotunnelapp.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.nh.xtriotunnelapp.data.TunnelJsonCodec
import com.nh.xtriotunnelapp.model.PayloadTweak
import com.nh.xtriotunnelapp.model.SplitMode
import com.nh.xtriotunnelapp.model.TunnelProtocol
import java.util.UUID

@Composable
fun TweakEditorDialog(
    initial: PayloadTweak?,
    onDismiss: () -> Unit,
    onSave: (PayloadTweak) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var networkTag by remember { mutableStateOf(initial?.networkTag ?: "Universal") }
    var protocol by remember { mutableStateOf(initial?.protocol ?: TunnelProtocol.WEBSOCKET) }
    var splitMode by remember { mutableStateOf(initial?.splitMode ?: SplitMode.NONE) }
    var sniHost by remember { mutableStateOf(initial?.sniHost.orEmpty()) }
    var payload by remember {
        mutableStateOf(
            initial?.payloadTemplate
                ?: "GET / HTTP/1.1[crlf]Host: [host][crlf]Connection: Keep-Alive[crlf][crlf]"
        )
    }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var keepAlive by remember { mutableStateOf(initial?.keepAlive ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "New Payload Tweak" else "Edit Payload Tweak",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Tweak Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = networkTag,
                    onValueChange = { networkTag = it },
                    label = { Text("Network Tag (e.g. LTE, Wi-Fi, Universal)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Protocol",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TunnelProtocol.entries.forEach { entry ->
                        FilterChip(
                            selected = protocol == entry,
                            onClick = { protocol = entry },
                            label = { Text(entry.shortCode) }
                        )
                    }
                }
                Text(
                    text = "Split Mode",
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
                            selected = splitMode == mode,
                            onClick = { splitMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = sniHost,
                    onValueChange = { sniHost = it },
                    label = { Text("SNI / Bug Host (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = payload,
                    onValueChange = { payload = it; errorText = null },
                    label = { Text("Payload Template") },
                    minLines = 3,
                    maxLines = 6,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Keep-Alive Header",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(checked = keepAlive, onCheckedChange = { keepAlive = it })
                }
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val validation = TunnelJsonCodec.validatePayload(payload)
                    when {
                        cleanName.isEmpty() -> errorText = "Tweak name is required."
                        !validation.isValid -> errorText = validation.errors.first()
                        else -> onSave(
                            PayloadTweak(
                                id = initial?.id ?: "twk-${UUID.randomUUID().toString().take(8)}",
                                name = cleanName,
                                protocol = protocol,
                                networkTag = networkTag.trim().ifEmpty { "Custom" },
                                payloadTemplate = payload.trim(),
                                sniHost = sniHost.trim(),
                                splitMode = splitMode,
                                keepAlive = keepAlive,
                                isFavorite = initial?.isFavorite ?: false,
                                description = description.trim(),
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        )
                    }
                }
            ) {
                Text("Save")
            }
        }
    )
}
