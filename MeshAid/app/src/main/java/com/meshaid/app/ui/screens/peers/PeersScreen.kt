package com.meshaid.app.ui.screens.peers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.meshaid.app.ui.theme.DarkSurfaceVariant
import com.meshaid.app.ui.theme.Orange60
import com.meshaid.app.ui.theme.PeerConnected
import com.meshaid.app.ui.theme.PeerDiscovered
import com.meshaid.app.ui.theme.TextSecondary
import com.meshaid.transport.api.TransportType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PeersScreen(
    viewModel: PeersViewModel = hiltViewModel()
) {
    val nearbyPeers by viewModel.nearbyPeers.collectAsState()
    val knownPeers by viewModel.knownPeers.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text(
            text = "Nearby Devices",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Devices within range that can relay your messages",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (nearbyPeers.isEmpty() && knownPeers.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.People,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Scanning for nearby devices…",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Make sure Bluetooth is enabled. Devices need " +
                            "to be within tens to a couple hundred meters.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Currently visible nearby peers
                if (nearbyPeers.isNotEmpty()) {
                    item {
                        SectionHeader("Now Nearby", nearbyPeers.size)
                    }
                    items(nearbyPeers) { peer ->
                        NearbyPeerCard(peer)
                    }
                }

                // Previously seen peers
                if (knownPeers.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader("Previously Seen", knownPeers.size)
                    }
                    items(knownPeers) { peer ->
                        KnownPeerCard(peer)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = Orange60
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Orange60.copy(alpha = 0.15f))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                color = Orange60
            )
        }
    }
}

@Composable
private fun NearbyPeerCard(peer: com.meshaid.transport.api.TransportPeer) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status indicator
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(PeerConnected)
            )
            Spacer(modifier = Modifier.width(12.dp))

            // Connection type icon
            Icon(
                imageVector = when (peer.transportType) {
                    TransportType.BLE -> Icons.Default.Bluetooth
                    TransportType.WIFI_DIRECT -> Icons.Default.Wifi
                    else -> Icons.Default.SignalCellularAlt
                },
                contentDescription = peer.transportType.name,
                modifier = Modifier.size(20.dp),
                tint = when (peer.transportType) {
                    TransportType.BLE -> MaterialTheme.colorScheme.primary
                    TransportType.WIFI_DIRECT -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.tertiary
                }
            )
            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = peer.name ?: "Unknown Device",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${peer.transportType.name} • ${peer.address.takeLast(8)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            // Signal strength
            peer.rssi?.let { rssi ->
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${rssi}dBm",
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            rssi > -60 -> PeerConnected
                            rssi > -80 -> PeerDiscovered
                            else -> TextSecondary
                        }
                    )
                    Text(
                        text = when {
                            rssi > -60 -> "Strong"
                            rssi > -80 -> "Medium"
                            else -> "Weak"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun KnownPeerCard(peer: com.meshaid.core.database.entity.PeerEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = peer.displayName.take(2).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = peer.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Last seen: ${formatLastSeen(peer.lastSeenAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

private fun formatLastSeen(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    return when {
        diff < 60_000 -> "just now"
        diff < 3600_000 -> "${diff / 60_000} min ago"
        diff < 86400_000 -> "${diff / 3600_000} hr ago"
        else -> SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(timestamp))
    }
}
