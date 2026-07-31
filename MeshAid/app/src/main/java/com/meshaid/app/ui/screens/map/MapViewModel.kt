package com.meshaid.app.ui.screens.map

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.lifecycle.ViewModel
import com.meshaid.core.model.MessageEnvelope
import com.meshaid.mesh.routing.MeshRouter
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MapState(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val hasLocation: Boolean = false,
    val sosMarkers: List<SosMarker> = emptyList()
)

data class SosMarker(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val message: String,
    val senderFingerprint: String,
    val timestamp: Long
)

@HiltViewModel
class MapViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val meshRouter: MeshRouter
) : ViewModel() {

    private val _state = MutableStateFlow(MapState())
    val state: StateFlow<MapState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            _state.value = _state.value.copy(
                latitude = location.latitude,
                longitude = location.longitude,
                hasLocation = true
            )
        }

        @Deprecated("Required for older APIs")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    init {
        startLocationUpdates()
        listenForSosBeacons()
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    5000L, 10f, locationListener
                )
            }
            val lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            lastKnown?.let {
                _state.value = _state.value.copy(
                    latitude = it.latitude,
                    longitude = it.longitude,
                    hasLocation = true
                )
            }
        } catch (_: SecurityException) {
            // Location permission not granted
        }
    }

    private fun listenForSosBeacons() {
        scope.launch {
            meshRouter.sosBeacons.collect { envelope ->
                parseSosBeacon(envelope)?.let { marker ->
                    val current = _state.value
                    val updated = current.sosMarkers
                        .filter { it.id != marker.id } + marker
                    _state.value = current.copy(sosMarkers = updated)
                }
            }
        }
    }

    private fun parseSosBeacon(envelope: MessageEnvelope): SosMarker? {
        val text = envelope.payloadText()
        val parts = text.split("|")

        var lat: Double? = null
        var lon: Double? = null
        var msg = ""

        for (part in parts) {
            when {
                part.startsWith("LAT:") -> lat = part.removePrefix("LAT:").toDoubleOrNull()
                part.startsWith("LON:") -> lon = part.removePrefix("LON:").toDoubleOrNull()
                part.startsWith("MSG:") -> msg = part.removePrefix("MSG:")
            }
        }

        return if (lat != null && lon != null) {
            SosMarker(
                id = envelope.id,
                latitude = lat,
                longitude = lon,
                message = msg,
                senderFingerprint = "", // Would need CryptoManager to compute
                timestamp = envelope.createdAt
            )
        } else null
    }

    override fun onCleared() {
        locationManager.removeUpdates(locationListener)
        super.onCleared()
    }
}
