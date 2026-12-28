package com.nh.xtriotunnelapp.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nh.xtriotunnelapp.data.TunnelJsonCodec
import com.nh.xtriotunnelapp.model.ServerProfile
import com.nh.xtriotunnelapp.model.TunnelProtocol
import java.util.UUID

@Composable
fun ServerEditorDialog(
    initial: ServerProfile?,
    onDismiss: () -> Unit,
    onSave: (ServerProfile) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var country by remember { mutableStateOf(initial?.country ?: "Singapore") }
    var regionCode by remember { mutableStateOf(initial?.regionCode ?: "SG") }
    var host by remember { mutableStateOf(initial?.host.orEmpty()) }
    var portText by remember { mutableStateOf((initial?.port ?: 443).toString()) }
    var protocol by remember { mutableStateOf(initial?.protocol ?: TunnelProtocol.WEBSOCKET) }
    var username by remember { mutableStateOf(initial?.username.orEmpty()) }
    var sniHost by remember { mutableStateOf(initial?.sniHost.orEmpty()) }
    var wsPath by remember { mutableStateOf(initial?.wsPath ?: "/") }
    var tlsVersion by remember { mutableStateOf(initial?.tlsVersion ?: "TLS 1.3") }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add Server Profile" else "Edit Server Profile",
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
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = regionCode,
                        onValueChange = { regionCode = it.uppercase().take(3) },
                        label = { Text("Code") },
                        singleLine = true,
                        modifier = Modifier.weight(0.32f)
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("Country / Region") },
                        singleLine = true,
                        modifier = Modifier.weight(0.68f)
                    )
                }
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
                            onClick = {
                                protocol = entry
                                if (initial == null) {
                                    portText = entry.defaultPort.toString()
                                }
                            },
                            label = { Text(entry.shortCode) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it; errorText = null },
                        label = { Text("Host / IP") },
                        singleLine = true,
                        modifier = Modifier.weight(0.70f)
                    )
                    OutlinedTextField(
                        value = portText,
                        onValueChange = { portText = it.filter { ch -> ch.isDigit() }.take(5); errorText = null },
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.30f)
                    )
                }
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username / UUID / Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sniHost,
                    onValueChange = { sniHost = it },
                    label = { Text("SNI / Bug Host (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = wsPath,
                        onValueChange = { wsPath = it },
                        label = { Text("WS Path") },
                        singleLine = true,
                        modifier = Modifier.weight(0.55f)
                    )
                    OutlinedTextField(
                        value = tlsVersion,
                        onValueChange = { tlsVersion = it },
                        label = { Text("TLS / Version") },
                        singleLine = true,
                        modifier = Modifier.weight(0.45f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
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
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val cleanHost = host.trim()
                    val port = portText.toIntOrNull() ?: -1
                    when {
                        cleanName.isEmpty() -> errorText = "Profile name is required."
                        !TunnelJsonCodec.isValidHost(cleanHost) -> errorText = "Enter a valid hostname or IPv4 address."
                        port !in 1..65535 -> errorText = "Port must be between 1 and 65535."
                        else -> {
                            onSave(
                                ServerProfile(
                                    id = initial?.id ?: "srv-${UUID.randomUUID().toString().take(8)}",
                                    name = cleanName,
                                    regionCode = regionCode.trim().uppercase().ifEmpty { "XX" },
                                    country = country.trim().ifEmpty { "Global" },
                                    host = cleanHost,
                                    port = port,
                                    protocol = protocol,
                                    username = username.trim(),
                                    sniHost = sniHost.trim(),
                                    wsPath = wsPath.trim().ifEmpty { "/" },
                                    tlsVersion = tlsVersion.trim().ifEmpty { "TLS 1.3" },
                                    pingMs = initial?.pingMs ?: 62,
                                    loadPercent = initial?.loadPercent ?: 32,
                                    isFavorite = initial?.isFavorite ?: false,
                                    notes = notes.trim(),
                                    updatedAtMillis = System.currentTimeMillis()
                                )
                            )
                        }
                    }
                }
            ) {
                Text("Save")
            }
        }
    )
}
