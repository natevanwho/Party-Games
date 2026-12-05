package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.DEFAULT_GUEST_PWA_BASE_URL
import com.example.data.local.DEFAULT_ROOM_RELAY_URL

@Composable
fun PlayStyleSelectorCard(
    ownDeviceMode: Boolean,
    onSelectOwnDeviceMode: (Boolean) -> Unit,
    onOpenRelaySettings: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    PastelCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Play Style",
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(
                    onClick = onOpenRelaySettings,
                    modifier = Modifier.testTag("${testTagPrefix}_relay_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Relay")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayStyleOptionTile(
                    title = "Pass & Play",
                    subtitle = "1 shared phone around the circle",
                    icon = Icons.Rounded.Smartphone,
                    selected = !ownDeviceMode,
                    onClick = { onSelectOwnDeviceMode(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_style_pass_play")
                )
                PlayStyleOptionTile(
                    title = "QR Room",
                    subtitle = "Everyone on their own phone via browser",
                    icon = Icons.Rounded.QrCode2,
                    selected = ownDeviceMode,
                    onClick = { onSelectOwnDeviceMode(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_style_qr_room")
                )
            }
        }
    }
}

@Composable
private fun PlayStyleOptionTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnDeviceHostSetupCard(
    hostName: String,
    onHostNameChange: (String) -> Unit,
    recentPlayers: List<String>,
    relayUrl: String,
    roomError: String?,
    onOpenRelaySettings: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    PastelCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your Name (Host in Circle)",
                    style = MaterialTheme.typography.titleMedium
                )
                PastelPill(
                    text = if (relayUrl.isNotBlank()) "Relay Ready" else "Setup Needed",
                    containerColor = if (relayUrl.isNotBlank()) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    contentColor = if (relayUrl.isNotBlank()) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                )
            }
            Text(
                text = "You host the room, display the QR code, and also play as seat #1. Guests scan to join from any mobile browser.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = hostName,
                onValueChange = onHostNameChange,
                label = { Text("Host player name") },
                placeholder = { Text("e.g., Alex") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_qr_host_name_input")
            )
            if (recentPlayers.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    recentPlayers.take(6).forEach { name ->
                        FilterChip(
                            selected = hostName.equals(name, ignoreCase = true),
                            onClick = { onHostNameChange(name) },
                            label = { Text(name) }
                        )
                    }
                }
            }
            if (relayUrl.isBlank()) {
                OutlinedButton(
                    onClick = onOpenRelaySettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_configure_relay_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Enter Cloudflare Worker URL")
                }
            } else {
                Text(
                    text = "Relay: $relayUrl",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!roomError.isNullOrBlank()) {
                Text(
                    text = roomError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun RoomRelaySettingsDialog(
    initialRelayUrl: String,
    initialGuestBaseUrl: String,
    onSave: (relayUrl: String, guestBaseUrl: String) -> Unit,
    onDismiss: () -> Unit
) {
    var relayDraft by remember(initialRelayUrl) {
        mutableStateOf(initialRelayUrl.ifBlank { DEFAULT_ROOM_RELAY_URL })
    }
    var guestDraft by remember(initialGuestBaseUrl) {
        mutableStateOf(initialGuestBaseUrl.ifBlank { DEFAULT_GUEST_PWA_BASE_URL })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Own-Device QR Relay Settings",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Built-in Cloudflare relay is pre-configured out of the box—no extra setup required. Edit below only if using a custom server.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = relayDraft,
                    onValueChange = { relayDraft = it },
                    label = { Text("Cloudflare Worker URL") },
                    placeholder = { Text(DEFAULT_ROOM_RELAY_URL) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("room_relay_url_input")
                )
                OutlinedTextField(
                    value = guestDraft,
                    onValueChange = { guestDraft = it },
                    label = { Text("Guest Web PWA Base URL") },
                    placeholder = { Text(DEFAULT_GUEST_PWA_BASE_URL) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("room_guest_url_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            relayDraft = DEFAULT_ROOM_RELAY_URL
                            guestDraft = DEFAULT_GUEST_PWA_BASE_URL
                        },
                        modifier = Modifier.testTag("room_reset_guest_url_button")
                    ) {
                        Text("Reset Defaults")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(relayDraft, guestDraft)
                    onDismiss()
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("room_relay_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("room_relay_cancel_button")
            ) {
                Text("Cancel")
            }
        }
    )
}
