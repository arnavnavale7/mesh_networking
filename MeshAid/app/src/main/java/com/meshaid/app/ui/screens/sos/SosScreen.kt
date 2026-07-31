package com.meshaid.app.ui.screens.sos

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.meshaid.app.ui.theme.DarkSurfaceVariant
import com.meshaid.app.ui.theme.SosRed
import com.meshaid.app.ui.theme.SosRedDark
import com.meshaid.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SosScreen(
    viewModel: SosViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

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
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Emergency SOS",
                style = MaterialTheme.typography.headlineLarge,
                color = if (state.isActive) SosRed else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (state.isActive)
                    "Broadcasting SOS beacon to nearby devices"
                else
                    "Press the button below to broadcast an emergency signal " +
                    "to all nearby MeshAid devices",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }

        // SOS Button
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 32.dp)
        ) {
            // Outer glow ring when active
            if (state.isActive) {
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .border(3.dp, SosRed.copy(alpha = 0.3f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(250.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .border(2.dp, SosRed.copy(alpha = 0.15f), CircleShape)
                )
            }

            Button(
                onClick = {
                    if (state.isActive) viewModel.deactivateSos()
                    else viewModel.activateSos()
                },
                modifier = Modifier
                    .size(200.dp)
                    .then(if (state.isActive) Modifier.scale(pulseScale) else Modifier),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = buttonColor)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "SOS",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    if (state.isActive) {
                        Text(
                            text = "TAP TO STOP",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // Status section
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Optional status message
            if (!state.isActive) {
                OutlinedTextField(
                    value = state.statusMessage,
                    onValueChange = { viewModel.updateStatusMessage(it) },
                    label = { Text("Status message (optional)") },
                    placeholder = { Text("e.g., Trapped on 3rd floor") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Info card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (state.latitude != null && state.longitude != null) {
                        Text(
                            text = "📍 GPS: ${String.format("%.6f", state.latitude)}, " +
                                String.format("%.6f", state.longitude),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    } else {
                        Text(
                            text = "📍 Acquiring GPS location…",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    if (state.isActive) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "📡 Broadcasts sent: ${state.broadcastCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SosRed
                        )
                        Text(
                            text = "Your SOS is being signed and broadcast every 30 seconds. " +
                                "Nearby devices will relay it further.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Your GPS coordinates will be attached to the SOS signal. " +
                                "The signal is signed with your identity so rescuers " +
                                "can verify it's genuine.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
