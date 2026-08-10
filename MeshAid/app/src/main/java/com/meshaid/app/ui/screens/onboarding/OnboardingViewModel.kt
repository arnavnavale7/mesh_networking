package com.meshaid.app.ui.screens.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meshaid.core.crypto.CryptoManager
import com.meshaid.mesh.service.MeshService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingState(
    val currentStep: Int = 0,
    val totalSteps: Int = 4,
    val blePermissionGranted: Boolean = false,
    val locationPermissionGranted: Boolean = false,
    val wifiPermissionGranted: Boolean = false,
    val notificationPermissionGranted: Boolean = false,
    val batteryOptimizationExempt: Boolean = false,
    val identityGenerated: Boolean = false,
    val displayName: String = "",
    val fingerprint: String = ""
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cryptoManager: CryptoManager
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    /**
     * Permissions needed at each step, with user-facing explanations.
     */
    fun getRequiredPermissions(): List<PermissionInfo> {
        val permissions = mutableListOf<PermissionInfo>()

        // BLE permissions
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(
                PermissionInfo(
                    permission = Manifest.permission.BLUETOOTH_SCAN,
                    title = "Bluetooth Scanning",
                    explanation = "Needed to discover nearby MeshAid devices. " +
                        "This is how your phone finds other people's phones " +
                        "to relay messages through the mesh."
                )
            )
            permissions.add(
                PermissionInfo(
                    permission = Manifest.permission.BLUETOOTH_ADVERTISE,
                    title = "Bluetooth Advertising",
                    explanation = "Lets other nearby devices discover your phone. " +
                        "Without this, you can find others but they can't find you."
                )
            )
            permissions.add(
                PermissionInfo(
                    permission = Manifest.permission.BLUETOOTH_CONNECT,
                    title = "Bluetooth Connections",
                    explanation = "Required to exchange messages with nearby devices " +
                        "over Bluetooth."
                )
            )
        }

        // Location (required for BLE scanning on older APIs)
        permissions.add(
            PermissionInfo(
                permission = Manifest.permission.ACCESS_FINE_LOCATION,
                title = "Location Access",
                explanation = "Required by Android for Bluetooth scanning, and used to " +
                    "attach your GPS coordinates to SOS beacons so rescuers " +
                    "can find you. Your location is never sent to any server."
            )
        )

        // Wi-Fi (API 33+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(
                PermissionInfo(
                    permission = Manifest.permission.NEARBY_WIFI_DEVICES,
                    title = "Nearby Wi-Fi Devices",
                    explanation = "Allows higher-speed connections with nearby devices " +
                        "over Wi-Fi Direct when there are many messages to exchange."
                )
            )

            // Notification permission
            permissions.add(
                PermissionInfo(
                    permission = Manifest.permission.POST_NOTIFICATIONS,
                    title = "Notifications",
                    explanation = "Shows a persistent notification while the mesh relay " +
                        "is running, and alerts you to incoming SOS beacons."
                )
            )
        }

        return permissions
    }

    fun updatePermissionStatus(permission: String, granted: Boolean) {
        val current = _state.value
        _state.value = when {
            permission.contains("BLUETOOTH") -> current.copy(blePermissionGranted = granted)
            permission.contains("LOCATION") -> current.copy(locationPermissionGranted = granted)
            permission.contains("NEARBY_WIFI") -> current.copy(wifiPermissionGranted = granted)
            permission.contains("NOTIFICATION") -> current.copy(notificationPermissionGranted = granted)
            else -> current
        }
    }

    fun nextStep() {
        val current = _state.value
        if (current.currentStep < current.totalSteps - 1) {
            _state.value = current.copy(currentStep = current.currentStep + 1)
        }
    }

    fun prevStep() {
        val current = _state.value
        if (current.currentStep > 0) {
            _state.value = current.copy(currentStep = current.currentStep - 1)
        }
    }

    fun checkBatteryOptimization() {
        val exempt = MeshService.isIgnoringBatteryOptimizations(context)
        _state.value = _state.value.copy(batteryOptimizationExempt = exempt)
    }

    fun requestBatteryOptimizationExemption(): Intent {
        return Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    }

    fun generateIdentity(displayName: String) {
        viewModelScope.launch {
            val keyPair = cryptoManager.generateKeyPair()
            val fingerprint = cryptoManager.getOwnFingerprint()

            // Store keys in SharedPreferences (in production, use EncryptedSharedPreferences)
            val prefs = context.getSharedPreferences("meshaid_identity", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("display_name", displayName)
                .putString("fingerprint", fingerprint)
                .putString("public_key", android.util.Base64.encodeToString(
                    cryptoManager.getPublicKeyBytes(), android.util.Base64.NO_WRAP
                ))
                .putString("private_key", android.util.Base64.encodeToString(
                    cryptoManager.getPrivateKeyBytes(), android.util.Base64.NO_WRAP
                ))
                .commit()

            _state.value = _state.value.copy(
                identityGenerated = true,
                displayName = displayName,
                fingerprint = fingerprint
            )
        }
    }

    fun setDisplayName(name: String) {
        _state.value = _state.value.copy(displayName = name)
    }
}

data class PermissionInfo(
    val permission: String,
    val title: String,
    val explanation: String
)
