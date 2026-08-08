package com.meshaid.app.ui.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.meshaid.app.ui.screens.home.HomeViewModel
import com.meshaid.app.ui.screens.peers.PeersViewModel
import com.meshaid.app.ui.theme.Orange60
import com.meshaid.app.ui.theme.SafeGreen
import com.meshaid.app.ui.theme.SosRed
import com.meshaid.app.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AvailableDevice(
    val fingerprint: String,
    val name: String,
    val rssi: Int?,
    val isOnline: Boolean
)

@Composable
fun ChatListScreen(
    navController: NavController,
    searchQuery: String,
    isSearchActive: Boolean,
    viewModel: ChatViewModel = hiltViewModel(),
    peersViewModel: PeersViewModel = hiltViewModel(),
    homeViewModel: HomeViewModel = hiltViewModel()
) {
    val conversations by viewModel.conversations.collectAsState()
    val knownPeers by viewModel.knownPeers.collectAsState()
    val nearbyPeers by peersViewModel.nearbyPeers.collectAsState()
    val telemetry by homeViewModel.telemetry.collectAsState()

    // Map all discovered nearby peers to AvailableDevice entries.
    // DB lookup is used for optional enrichment (fingerprint / stored display name)
    // but is NOT a gate — a peer that has never exchanged messages is still shown
    // using its BLE device name or MAC address suffix as a fallback label.
    val availableDevices = remember(nearbyPeers, knownPeers) {
        nearbyPeers.map { transportPeer ->
            // Capture name in a local val BEFORE any lambdas.
            // Kotlin cannot smart-cast a public property declared in a different module
            // inside a nested lambda, but it can smart-cast a local val.
            val bleName: String? = transportPeer.name
            // Try to enrich with stored fingerprint using the captured local val.
            val peerEntity = knownPeers.firstOrNull { entity ->
                entity.connectionType == transportPeer.transportType.name &&
                    bleName != null &&
                    entity.displayName.contains(bleName, ignoreCase = true)
            }
            AvailableDevice(
                fingerprint = peerEntity?.fingerprint ?: transportPeer.address,
                name = peerEntity?.displayName
                    ?: bleName?.takeIf { it.isNotBlank() }
                    ?: "Device \u2026${transportPeer.address.takeLast(5)}",
                rssi = transportPeer.rssi,
                isOnline = true
            )
        }.distinctBy { it.fingerprint }
    }

    // Filter calculations
    val filteredAvailable = remember(availableDevices, searchQuery) {
        availableDevices.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    val filteredChats = remember(conversations, searchQuery) {
        conversations.filter {
            it.peerName.contains(searchQuery, ignoreCase = true) ||
                    it.lastMessage.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. NETWORK TELEMETRY STATUS BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (telemetry.isBluetoothEnabled) SafeGreen else SosRed)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Bluetooth: ${if (telemetry.isBluetoothEnabled) "Active" else "Inactive"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (telemetry.isWifiOnline) SafeGreen else WarningAmber)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Internet: ${if (telemetry.isWifiOnline) "Online" else "Offline"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 2. RESULTS AND SECTIONS PANELS
        if (isSearchActive && filteredAvailable.isEmpty() && filteredChats.isEmpty()) {
            // Search Empty State
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No results found",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No people or conversations found matching \"$searchQuery\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // A. AVAILABLE DEVICES SECTION (Always visible header in normal mode, or if filtering has results)
                if (!isSearchActive || filteredAvailable.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "AVAILABLE DEVICES",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            val listToRender = if (isSearchActive) filteredAvailable else availableDevices

                            if (listToRender.isEmpty()) {
                                // Compact Empty State
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Bluetooth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "No nearby devices",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Turn on Bluetooth to discover nearby MeshAid users.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    items(listToRender) { device ->
                                        AvailableDeviceItem(device) {
                                            viewModel.selectPeer(device.fingerprint)
                                            navController.navigate("chat/${device.fingerprint}")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Divider line between sections
                item {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                // B. RECENT CHATS SECTION (Always visible header in normal mode, or if filtering has results)
                if (!isSearchActive || filteredChats.isNotEmpty()) {
                    item {
                        Text(
                            text = "RECENT CHATS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    val chatList = if (isSearchActive) filteredChats else conversations

                    if (chatList.isEmpty()) {
                        item {
                            // Compact Empty State
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Chat,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "No recent chats",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Start a conversation with someone nearby.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(chatList) { conversation ->
                            ConversationCard(conversation) {
                                viewModel.selectPeer(conversation.peerFingerprint)
                                navController.navigate("chat/${conversation.peerFingerprint}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AvailableDeviceItem(device: AvailableDevice, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(72.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(56.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            // Avatar Circle
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = device.name.take(2).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            // Online indicator dot
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(SafeGreen)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Username
        Text(
            text = device.name,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // RSSI Signal Strength - Real RSSI representation only (no fabricated distances)
        val signal = remember(device.rssi) {
            if (device.rssi != null) "${device.rssi} dBm" else "Available"
        }

        Text(
            text = signal,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ConversationCard(
    conversation: ChatConversation,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = conversation.peerName.replace("Device ", "").take(2).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = conversation.peerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = formatTimestamp(conversation.lastMessageTime),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = conversation.lastMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    // Delivery ACK checkmark where available
                    if (conversation.lastMessage.contains("[acknowledged]") || conversation.lastMessage.contains("[delivered]")) {
                        Text(
                            text = "✓✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = SafeGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun formatTimestamp(timestamp: Long): String {
    if (timestamp == 0L) return ""
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    return when {
        diff < 60_000 -> "now"
        diff < 3600_000 -> "${diff / 60_000}m"
        diff < 86400_000 -> "${diff / 3600_000}h"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}
