package com.meshaid.app.ui.screens.sos

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meshaid.core.model.MessagePriority
import com.meshaid.core.model.MessageType
import com.meshaid.core.util.Constants
import com.meshaid.mesh.routing.MeshRouter
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SosState(
    val isActive: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val statusMessage: String = "",
    val broadcastCount: Int = 0,
    val lastBroadcastTime: Long = 0
)

@HiltViewModel
class SosViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val meshRouter: MeshRouter
) : ViewModel() {

    private val _state = MutableStateFlow(SosState())
    val state: StateFlow<SosState> = _state.asStateFlow()

    private var sosJob: Job? = null
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            _state.value = _state.value.copy(
                latitude = location.latitude,
                longitude = location.longitude
            )
        }

        @Deprecated("Deprecated but required for older APIs")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    init {
        startLocationUpdates()
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        try {
            // Try GPS first (works without network)
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    5000L,  // 5 second interval
                    10f,    // 10 meter minimum distance
                    locationListener
                )
            }

            // Get last known location as initial value
            val lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            lastKnown?.let {
                _state.value = _state.value.copy(
                    latitude = it.latitude,
                    longitude = it.longitude
                )
            }
        } catch (e: SecurityException) {
            // Location permission not granted
        }
    }

    fun updateStatusMessage(message: String) {
        _state.value = _state.value.copy(statusMessage = message)
    }

    /**
     * Activate the SOS beacon.
     * Creates a signed, repeating broadcast with GPS coordinates.
     */
    fun activateSos() {
        if (_state.value.isActive) return

        _state.value = _state.value.copy(isActive = true, broadcastCount = 0)

        sosJob = viewModelScope.launch {
            while (isActive && _state.value.isActive) {
                broadcastSos()
                delay(Constants.SOS_REBROADCAST_INTERVAL_MS)
            }
        }
    }

    /**
     * Deactivate the SOS beacon.
     */
    fun deactivateSos() {
        sosJob?.cancel()
        _state.value = _state.value.copy(isActive = false)
    }

    private suspend fun broadcastSos() {
        val current = _state.value
        val payload = buildString {
            append("SOS")
            if (current.latitude != null && current.longitude != null) {
                append("|LAT:${current.latitude}")
                append("|LON:${current.longitude}")
            }
            if (current.statusMessage.isNotBlank()) {
                append("|MSG:${current.statusMessage}")
            }
            append("|T:${System.currentTimeMillis()}")
        }

        meshRouter.sendMessage(
            messageType = MessageType.SOS,
            payload = payload.toByteArray(Charsets.UTF_8),
            destination = null, // Broadcast
            priority = MessagePriority.SOS
        )

        _state.value = current.copy(
            broadcastCount = current.broadcastCount + 1,
            lastBroadcastTime = System.currentTimeMillis()
        )
    }

    override fun onCleared() {
        sosJob?.cancel()
        locationManager.removeUpdates(locationListener)
        super.onCleared()
    }
}
