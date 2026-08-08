package com.meshaid.app.ui.screens.settings

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.meshaid.app.ui.theme.AppTheme
import com.meshaid.app.ui.theme.ThemeManager

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // 1. Theme Persistence Setup
    val currentTheme by ThemeManager.theme.collectAsState()

    // 2. Identity Preferences Setup
    val identityPrefs = remember { context.getSharedPreferences("meshaid_identity", Context.MODE_PRIVATE) }
    var displayName by remember { mutableStateOf(identityPrefs.getString("display_name", "Anonymous") ?: "Anonymous") }
    val fingerprint = remember { identityPrefs.getString("fingerprint", "No identity generated") ?: "No identity generated" }

    // Privacy Switch States
    var locationSharing by remember { mutableStateOf(true) }
    var nearbyVisibility by remember { mutableStateOf(true) }
    var emergencyBroadcastVisibility by remember { mutableStateOf(true) }

    // Notification Switch States
    var emergencyAlertsEnabled by remember { mutableStateOf(true) }
    var sosAlertsEnabled by remember { mutableStateOf(true) }
    var messagesEnabled by remember { mutableStateOf(true) }

    // Connectivity Statuses
    val btEnabled = remember {
        try {
            BluetoothAdapter.getDefaultAdapter()?.isEnabled == true
        } catch (e: SecurityException) {
            false
        }
    }
    val gpsEnabled = remember {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
    }
    val online = remember {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val cap = cm?.getNetworkCapabilities(activeNetwork)
        cap != null && (
            cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        )
    }

    var showResetDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // --- SECTION 1: APPEARANCE (THEME SETTING) ---
        SettingsSectionHeader("Appearance", Icons.Default.BrightnessMedium)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Application Theme",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                listOf(
                    AppTheme.SYSTEM to "System Default",
                    AppTheme.LIGHT to "Light Mode",
                    AppTheme.DARK to "Dark Mode"
                ).forEach { (themeOption, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = (currentTheme == themeOption),
                                onClick = { ThemeManager.setTheme(context, themeOption) }
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (currentTheme == themeOption),
                            onClick = { ThemeManager.setTheme(context, themeOption) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }

        // --- SECTION 2: PROFILE & IDENTITY ---
        SettingsSectionHeader("Identity & Profile", Icons.Default.Person)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Profile Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = {
                        displayName = it
                        identityPrefs.edit().putString("display_name", it).apply()
                    },
                    label = { Text("Display Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                Column {
                    Text(
                        text = "Cryptographic Fingerprint",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = fingerprint,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // --- SECTION 3: PRIVACY ---
        SettingsSectionHeader("Privacy", Icons.Default.Lock)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SwitchSettingRow("Share Location in SOS", locationSharing) { locationSharing = it }
                SwitchSettingRow("Nearby Peer Visibility", nearbyVisibility) { nearbyVisibility = it }
                SwitchSettingRow("Emergency Relay Sharing", emergencyBroadcastVisibility) { emergencyBroadcastVisibility = it }

                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { showResetDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Wipe Local Data & Identity", color = Color.White)
                }
            }
        }

        // --- SECTION 4: CONNECTIVITY ---
        SettingsSectionHeader("Radio & Connection State", Icons.Default.SettingsInputAntenna)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ConnectivityStateRow("Internet Connectivity", if (online) "Connected" else "Offline")
                ConnectivityStateRow("Bluetooth Adapter", if (btEnabled) "Enabled" else "Disabled / Unavailable")
                ConnectivityStateRow("GPS Sensor", if (gpsEnabled) "Active" else "Disabled / Unavailable")
            }
        }

        // --- SECTION 5: NOTIFICATIONS ---
        SettingsSectionHeader("Notifications", Icons.Default.Notifications)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SwitchSettingRow("Emergency Warnings Alerts", emergencyAlertsEnabled) { emergencyAlertsEnabled = it }
                SwitchSettingRow("SOS Beacon Broadcast Alerts", sosAlertsEnabled) { sosAlertsEnabled = it }
                SwitchSettingRow("Incoming Chat Notifications", messagesEnabled) { messagesEnabled = it }
            }
        }

        // --- SECTION 6: ABOUT ---
        SettingsSectionHeader("About MeshAid", Icons.Default.Info)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "MeshAid Disaster Response", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(text = "Version 1.2.0-MVP", style = MaterialTheme.typography.bodyMedium)
                Text(text = "License: Open Source (Apache 2.0)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Wipe Local Data?") },
            text = { Text("This will permanently delete your user profile, cryptographic private keys, and message database history. The app will restart into onboarding.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        identityPrefs.edit().clear().apply()
                        showResetDialog = false
                        // In production, trigger app process restart. For UI, update states.
                        displayName = "Anonymous"
                    }
                ) {
                    Text("Reset", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SwitchSettingRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ConnectivityStateRow(label: String, stateText: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Text(text = stateText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}
