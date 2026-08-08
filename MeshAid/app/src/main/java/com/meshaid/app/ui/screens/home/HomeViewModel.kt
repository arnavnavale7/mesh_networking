package com.meshaid.app.ui.screens.home

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meshaid.transport.api.Transport
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TelemetryState(
    val isWifiOnline: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val isGpsEnabled: Boolean = false,
    val nearbyDeviceCount: Int = 0
)

data class EmergencyAlert(
    val id: String,
    val title: String,
    val severity: String, // Critical, Major, Minor
    val description: String,
    val timestamp: Long
)

data class HelpRequestItem(
    val id: String,
    val title: String,
    val priority: String, // High, Medium, Low
    val distance: String,
    val peopleAffected: Int,
    val status: String // OPEN, IN PROGRESS
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val transports: List<@JvmSuppressWildcards Transport>
) : ViewModel() {

    private val _telemetry = MutableStateFlow(TelemetryState())
    val telemetry: StateFlow<TelemetryState> = _telemetry.asStateFlow()

    private val _alerts = MutableStateFlow<List<EmergencyAlert>>(emptyList())
    val alerts: StateFlow<List<EmergencyAlert>> = _alerts.asStateFlow()

    private val _helpRequests = MutableStateFlow<List<HelpRequestItem>>(emptyList())
    val helpRequests: StateFlow<List<HelpRequestItem>> = _helpRequests.asStateFlow()

    init {
        // Periodic check for connectivity statuses
        viewModelScope.launch {
            while (isActive) {
                updateTelemetry()
                delay(4000)
            }
        }

        // Mock emergency alerts for presentation
        _alerts.value = listOf(
            EmergencyAlert(
                id = "alert_1",
                title = "Flash Flood Warning",
                severity = "Critical",
                description = "Rapid water level rise detected near the central river basin. Move to higher ground immediately.",
                timestamp = System.currentTimeMillis() - 10 * 60 * 1000
            ),
            EmergencyAlert(
                id = "alert_2",
                title = "Road Blockage on NH-66",
                severity = "Major",
                description = "Landslide blocked NH-66 near Mile 45. Evacuation teams routing through local detour bypass.",
                timestamp = System.currentTimeMillis() - 45 * 60 * 1000
            )
        )

        // Mock help requests for presentation
        _helpRequests.value = listOf(
            HelpRequestItem(
                id = "req_1",
                title = "Medical Supplies Needed",
                priority = "High",
                distance = "150 m",
                peopleAffected = 3,
                status = "OPEN"
            ),
            HelpRequestItem(
                id = "req_2",
                title = "Clean Water Request",
                priority = "Medium",
                distance = "320 m",
                peopleAffected = 5,
                status = "IN PROGRESS"
            )
        )
    }

    private fun updateTelemetry() {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = connectivityManager?.activeNetwork
        val capabilities = connectivityManager?.getNetworkCapabilities(activeNetwork)
        val online = capabilities != null && (
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        )

        val btAdapter = BluetoothAdapter.getDefaultAdapter()
        val btEnabled = try {
            btAdapter?.isEnabled == true
        } catch (e: SecurityException) {
            false
        }

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val gpsEnabled = locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true

        // Sum nearby devices across all transports
        val count = transports.sumOf { it.discoveredPeers.value.size }

        _telemetry.value = TelemetryState(
            isWifiOnline = online,
            isBluetoothEnabled = btEnabled,
            isGpsEnabled = gpsEnabled,
            nearbyDeviceCount = count
        )
    }
}
