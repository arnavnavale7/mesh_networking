package com.meshaid.app.ui.screens.onboarding

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.meshaid.app.ui.theme.DarkSurfaceVariant
import com.meshaid.app.ui.theme.Orange60
import com.meshaid.app.ui.theme.TextSecondary

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        results.forEach { (permission, granted) ->
            viewModel.updatePermissionStatus(permission, granted)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        // Title
        Text(
            text = "MeshAid",
            style = MaterialTheme.typography.displayMedium,
            color = Orange60
        )
        Text(
            text = "Stay Connected When It Matters Most",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Step indicator
        StepIndicator(currentStep = state.currentStep, totalSteps = state.totalSteps)

        Spacer(modifier = Modifier.height(32.dp))

        // Step content
        AnimatedContent(
            targetState = state.currentStep,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "onboarding_step"
        ) { step ->
            when (step) {
                0 -> WelcomeStep()
                1 -> PermissionsStep(viewModel) {
                    val permissions = viewModel.getRequiredPermissions()
                        .map { it.permission }.toTypedArray()
                    permissionLauncher.launch(permissions)
                }
                2 -> BatteryStep(viewModel) {
                    val intent = viewModel.requestBatteryOptimizationExemption()
                    (context as? Activity)?.startActivity(intent)
                }
                3 -> IdentityStep(viewModel)
            }
        }

        // Navigation buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (state.currentStep > 0) {
                OutlinedButton(onClick = { viewModel.prevStep() }) {
                    Text("Back")
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            Button(
                onClick = {
                    if (state.currentStep == state.totalSteps - 1) {
                        if (state.displayName.isNotBlank() && !state.identityGenerated) {
                            viewModel.generateIdentity(state.displayName)
                        }
                        onComplete()
                    } else {
                        viewModel.nextStep()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Orange60)
            ) {
                Text(
                    if (state.currentStep == state.totalSteps - 1) "Get Started" else "Next"
                )
            }
        }
    }
}

@Composable
private fun StepIndicator(currentStep: Int, totalSteps: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(totalSteps) { index ->
            Box(
                modifier = Modifier
                    .size(if (index == currentStep) 12.dp else 8.dp)
                    .clip(CircleShape)
                    .background(
                        if (index <= currentStep) Orange60
                        else DarkSurfaceVariant
                    )
            )
        }
    }
}

@Composable
private fun WelcomeStep() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        InfoCard(
            icon = Icons.Default.Wifi,
            title = "No Internet? No Problem.",
            description = "MeshAid creates a mesh network between nearby phones " +
                "using Bluetooth and Wi-Fi — no cell towers or internet needed."
        )
        Spacer(modifier = Modifier.height(16.dp))
        InfoCard(
            icon = Icons.Default.Bluetooth,
            title = "How It Works",
            description = "Your messages hop from phone to phone until they reach " +
                "their destination. The more phones running MeshAid, the further " +
                "messages can travel. Range is tens to hundreds of meters per hop."
        )
    }
}

@Composable
private fun PermissionsStep(
    viewModel: OnboardingViewModel,
    onRequestPermissions: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Permissions",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "MeshAid needs a few permissions to form the mesh network. " +
                "Here's exactly why each one is needed:",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))

        viewModel.getRequiredPermissions().forEach { perm ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = perm.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Orange60
                    )
                    Text(
                        text = perm.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onRequestPermissions,
            colors = ButtonDefaults.buttonColors(containerColor = Orange60),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Grant Permissions")
        }
    }
}

@Composable
private fun BatteryStep(
    viewModel: OnboardingViewModel,
    onRequestExemption: () -> Unit
) {
    LaunchedEffect(Unit) {
        viewModel.checkBatteryOptimization()
    }
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        InfoCard(
            icon = Icons.Default.BatteryChargingFull,
            title = "Keep Mesh Relay Alive",
            description = "Android may kill the mesh relay to save battery. " +
                "To stay connected during a disaster, please disable battery " +
                "optimization for MeshAid. This is critical — without it, " +
                "you may miss incoming SOS signals."
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (state.batteryOptimizationExempt) {
            Text(
                text = "✅ Battery optimization disabled — mesh relay will stay active",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        } else {
            Button(
                onClick = onRequestExemption,
                colors = ButtonDefaults.buttonColors(containerColor = Orange60),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Disable Battery Optimization")
            }
        }
    }
}

@Composable
private fun IdentityStep(viewModel: OnboardingViewModel) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        InfoCard(
            icon = Icons.Default.Fingerprint,
            title = "Create Your Identity",
            description = "Choose a display name. A unique cryptographic identity will " +
                "be generated on your device — no account or server needed. " +
                "This identity is used to sign your messages so others can " +
                "verify they really came from you."
        )
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = state.displayName,
            onValueChange = { viewModel.setDisplayName(it) },
            label = { Text("Display Name") },
            placeholder = { Text("e.g., Arnav") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.identityGenerated) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Your ID: ${state.fingerprint}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun InfoCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Orange60,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
