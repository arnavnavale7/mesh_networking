package com.meshaid.app.ui.screens.sos

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.meshaid.app.ui.screens.peers.PeersViewModel
import com.meshaid.app.ui.theme.SosRed
import com.meshaid.app.ui.theme.SosRedDark
import com.meshaid.app.ui.theme.SafeGreen
import com.meshaid.app.ui.theme.WarningAmber

@Composable
fun SosScreen(
    viewModel: SosViewModel = hiltViewModel(),
    peersViewModel: PeersViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val nearbyPeers by peersViewModel.nearbyPeers.collectAsState()
    val peerCount = nearbyPeers.size

    // Wizard phase selection state
    var selectedCategory by remember { mutableStateOf("") }
    val categories = listOf("Medical", "Fire", "Flood", "Entrapped", "Injury")

    // Pulsing animation for active SOS
    val infiniteTransition = rememberInfiniteTransition(label = "sos_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val buttonColor by animateColorAsState(
        targetValue = if (state.isActive) SosRedDark else SosRed,
        animationSpec = tween(300),
        label = "button_color"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 1. HEADER
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (state.isActive) "SOS SIGNAL ACTIVE" else "EMERGENCY BEACON DISPATCH",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = if (state.isActive) SosRed else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (state.isActive) "Broadcasting distress packet periodically..."
                else "Provide details below and tap the button to dispatch a signed distress packet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        // 2. MAIN WIZARD BODY
        if (!state.isActive) {
            // PREPARATION STAGE
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Category Selector
                Text(
                    text = "Select Emergency Category:",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(110.dp)
                ) {
                    items(categories) { category ->
                        val selected = selectedCategory == category
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .clickable { selectedCategory = category },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) SosRed.copy(alpha = 0.15f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            border = if (selected) borderStroke(2.dp, SosRed) else null
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) SosRed else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Description details text field
                OutlinedTextField(
                    value = state.statusMessage,
                    onValueChange = {
                        val fullMessage = if (selectedCategory.isNotBlank()) "[$selectedCategory] $it" else it
                        viewModel.updateStatusMessage(it)
                    },
                    label = { Text("Describe details (optional)") },
                    placeholder = { Text("e.g., Water level rising, trapped on roof") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp)
                )

                // Location info bar
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        if (state.latitude != null && state.longitude != null) {
                            Text(
                                text = "📍 GPS Secured: ${String.format("%.4f", state.latitude)}, ${String.format("%.4f", state.longitude)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = SafeGreen
                            )
                        } else {
                            Text(
                                text = "📍 Acquiring GPS coordinates...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            // ACTIVE BROADCASTING & TRACKER STAGE
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(bottom = 24.dp)
                ) {
                    // Outer glow animation
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .border(3.dp, SosRed.copy(alpha = 0.3f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(230.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .border(2.dp, SosRed.copy(alpha = 0.15f), CircleShape)
                    )

                    Button(
                        onClick = { viewModel.deactivateSos() },
                        modifier = Modifier
                            .size(170.dp)
                            .scale(pulseScale),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = buttonColor)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "ACTIVE",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = "TAP TO CANCEL",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                // Delivery Status Tracker
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Beacon Dispatch Log",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "📡 Beacons generated: ${state.broadcastCount}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (peerCount > 0) SafeGreen else WarningAmber)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (peerCount > 0) "Status: Sent / Relaying via $peerCount peers"
                                else "Status: Pending (searching for nearby devices...)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (peerCount > 0) SafeGreen else WarningAmber
                            )
                        }

                        Text(
                            text = "SOS signals flood all available BLE radios. Relaying peers will propagate this signal automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. ACTION DISPATCH BUTTON (FOR PREPARATION)
        if (!state.isActive) {
            Button(
                onClick = {
                    val fullMsg = if (selectedCategory.isNotBlank()) "[$selectedCategory] ${state.statusMessage}" else state.statusMessage
                    viewModel.updateStatusMessage(fullMsg)
                    viewModel.activateSos()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SosRed)
            ) {
                Text(
                    text = "ACTIVATE SOS BEACON",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun borderStroke(width: androidx.compose.ui.unit.Dp, color: Color) =
    androidx.compose.foundation.BorderStroke(width, color)
